package org.lerchenflo.schneaggchatv3mp.games.domain.crossword

import org.lerchenflo.schneaggchatv3mp.games.domain.SplitMix64
import kotlin.math.ln

/** So many beginnings of a grid are followed at the same time. */
private const val MAX_DRAFTS = 1000

/** So many of them may come from the same one, else all soon differ only in their last letters. */
private const val MAX_FOLLOWERS = 2

/** So often the search goes back some rows when nothing fits any more. */
private const val MAX_STEPS_BACK = 20
private const val FIRST_STEP_BACK_ROWS = 2

// What makes a draft good, found by trying: long words that cross each other, few cells without a letter
private const val COST_CLUE_CELL = 1.3
private const val COST_IDLE_CELL = 0.93
private const val COST_UNCROSSED_LETTER = 0.67
private const val GAIN_CROSSING = 0.65
private const val GAIN_LONG_WORD = 0.9
private const val WEIGHT_OPEN_DOWN = 1.02
private const val WEIGHT_OPEN_ACROSS = 0.69
private const val CHANCE_STAYS_SINGLE = 0.16
private const val NOISE = 1.4
private const val SCORE_STEPS = 4096.0
private const val CANDIDATE_BITS = 20
private const val CANDIDATE_MASK = (1L shl CANDIDATE_BITS) - 1

private const val CLUE_CELL = -1
private const val NOTHING = -1

/** Rows of letters, null where no letter stands. */
internal class CrosswordLetterGrid(val rows: Int, val cols: Int, private val letters: List<Char?>) {
    fun letterAt(row: Int, col: Int): Char? =
        if (row in 0 until rows && col in 0 until cols) letters[row * cols + col] else null
}

/**
 * Fills a grid cell by cell, row by row, with letters or cells for clues, so that all letters beside
 * and below each other are words, no word is there twice, and no letter stands alone. It follows
 * [MAX_DRAFTS] at once (beam search) and goes back some rows when it is stuck. The work is limited by
 * steps and not by time, so the same [seed] gives the same grid on every device.
 */
internal class CrosswordGridSearch(
    private val tree: CrosswordWordTree,
    private val rows: Int,
    private val cols: Int,
    seed: Long,
) {
    private val random = SplitMix64(seed)

    private var drafts = Drafts(cols)
    private var nextDrafts = Drafts(cols)
    private val draftsAtRowStart = List(rows) { Drafts(cols) }

    private val candidates = Candidates()

    /** The cells and the words of all drafts, each entry knows the one before it. */
    private val cellHistory = History()
    private val wordHistory = History()

    /** How probably an unfinished word gets complete, for a weight in the score. */
    private val openWordScores = DoubleArray(tree.nodeCount) { ln(tree.completions(it) + ALMOST_NOTHING) }
    private val openFirstLetterScores = DoubleArray(tree.nodeCount) { ln(tree.completions(it) + CHANCE_STAYS_SINGLE + ALMOST_NOTHING) }

    private var stepsBackLeft = MAX_STEPS_BACK
    private var deepestRow = 0
    private var rowsToGoBack = FIRST_STEP_BACK_ROWS

    /** Null when nothing was found within the limit. */
    fun findGrid(): CrosswordLetterGrid? {
        drafts.startEmpty()
        var cell = 0
        while (cell < rows * cols) {
            val row = cell / cols
            val col = cell % cols
            if (col == 0) draftsAtRowStart[row].copyFrom(drafts)
            collectCandidates(row, col)
            keepBestCandidates(row, col)
            if (nextDrafts.size > 0) {
                drafts = nextDrafts.also { nextDrafts = drafts }
                cell++
            } else {
                cell = rowToGoBackTo(row)?.let { it * cols } ?: return null
            }
        }
        return bestGrid()
    }

    /** Further back every time it gets stuck without having come further. */
    private fun rowToGoBackTo(stuckRow: Int): Int? {
        if (stepsBackLeft-- <= 0) return null
        if (stuckRow > deepestRow) {
            deepestRow = stuckRow
            rowsToGoBack = FIRST_STEP_BACK_ROWS
        } else {
            rowsToGoBack++
        }
        val row = (stuckRow - rowsToGoBack).coerceAtLeast(0)
        drafts.copyFrom(draftsAtRowStart[row])
        return row
    }

    private fun collectCandidates(row: Int, col: Int) {
        candidates.clear()
        for (draft in 0 until drafts.size) {
            val across = drafts.across(draft, col)
            val down = drafts.down(draft, col)
            val baseScore = drafts.score[draft] - WEIGHT_OPEN_DOWN * openScore(down) - WEIGHT_OPEN_ACROSS * openScore(across)
            collectClueCell(draft, row, col, across, down, baseScore)
            collectLetters(draft, row, col, across, down, baseScore)
        }
    }

    private fun collectClueCell(draft: Int, row: Int, col: Int, across: Run, down: Run, baseScore: Double) {
        val leavesLetterAlone = across.length == 1 && drafts.down(draft, col - 1).length == 1
        if (leavesLetterAlone && row == rows - 1) return
        if (!canEnd(draft, across) || !canEnd(draft, down)) return
        if (across.length > 1 && down.length > 1 && tree.wordIndex(across.node) == tree.wordIndex(down.node)) return

        var score = baseScore - COST_CLUE_CELL + noise()
        if (across.length == 0) score -= COST_IDLE_CELL
        if (down.length == 0) score -= COST_IDLE_CELL
        if (col == cols - 1) score -= COST_IDLE_CELL / 2
        if (row == rows - 1) score -= COST_IDLE_CELL / 2
        if (across.length == 1) score -= COST_UNCROSSED_LETTER
        if (down.length == 1) score -= COST_UNCROSSED_LETTER
        if (leavesLetterAlone) {
            val lonely = drafts.down(draft, col - 1)
            score += WEIGHT_OPEN_DOWN * (openWordScores[lonely.node] - openFirstLetterScores[lonely.node])
        }
        candidates.add(score, draft, CLUE_CELL)
    }

    private fun collectLetters(draft: Int, row: Int, col: Int, across: Run, down: Run, baseScore: Double) {
        val isLastCol = col == cols - 1
        val isLastRow = row == rows - 1
        val isAloneAcross = isLastCol && across.length == 0
        val isAloneDown = isLastRow && down.length == 0
        if (isAloneAcross && isAloneDown) return

        for (letter in 0 until ALPHABET_SIZE) {
            val acrossNode = tree.child(across.node, letter)
            val downNode = tree.child(down.node, letter)
            if (acrossNode == 0 || downNode == 0) continue
            val fitsAcross = tree.missingLetters(acrossNode) <= cols - 1 - col
            val fitsDown = tree.missingLetters(downNode) <= rows - 1 - row
            if (!fitsAcross && (across.length > 0 || isAloneDown)) continue
            if (!fitsDown && down.length > 0) continue
            val completesAcross = isLastCol && across.length > 0
            val completesDown = isLastRow && down.length > 0
            if (completesAcross && !isUnusedWord(draft, acrossNode)) continue
            if (completesDown && !isUnusedWord(draft, downNode)) continue
            if (completesAcross && completesDown && tree.wordIndex(acrossNode) == tree.wordIndex(downNode)) continue

            var score = baseScore + noise()
            if (across.length > 0 && down.length > 0) score += GAIN_CROSSING
            if (across.length >= LONG_WORD_LENGTH - 1) score += GAIN_LONG_WORD
            if (down.length >= LONG_WORD_LENGTH - 1) score += GAIN_LONG_WORD
            score += when {
                isAloneDown -> -COST_UNCROSSED_LETTER
                isLastRow -> 0.0
                else -> WEIGHT_OPEN_DOWN * openScore(Run(downNode, down.length + 1, mustGrow = isAloneAcross && down.length == 0))
            }
            score += when {
                isAloneAcross -> -COST_UNCROSSED_LETTER
                isLastCol -> 0.0
                else -> WEIGHT_OPEN_ACROSS * openScore(Run(acrossNode, across.length + 1))
            }
            candidates.add(score, draft, letter)
        }
    }

    private fun keepBestCandidates(row: Int, col: Int) {
        nextDrafts.size = 0
        val followers = IntArray(drafts.size)
        val knownDrafts = HashSet<Long>()
        candidates.forEachBestFirst { score, draft, letter ->
            if (followers[draft] < MAX_FOLLOWERS) {
                val new = nextDrafts.size
                if (letter == CLUE_CELL) addClueCell(draft, new, col) else addLetter(draft, new, row, col, letter)
                if (knownDrafts.add(nextDrafts.fingerprint(new, col))) {
                    nextDrafts.score[new] = score
                    nextDrafts.lastCell[new] = cellHistory.add(letter, before = drafts.lastCell[draft])
                    nextDrafts.size++
                    followers[draft]++
                }
            }
            nextDrafts.size < MAX_DRAFTS
        }
    }

    private fun addClueCell(draft: Int, new: Int, col: Int) {
        val across = drafts.across(draft, col)
        val down = drafts.down(draft, col)
        nextDrafts.copyDraft(new, drafts, draft)
        addWord(new, across)
        addWord(new, down)
        val lengthLeftOfIt = if (col > 0) drafts.down(draft, col - 1).length else 0
        if (across.length == 1 && lengthLeftOfIt == 1) nextDrafts.setMustGrow(new, col - 1)
        nextDrafts.setDown(new, col, NO_RUN)
        nextDrafts.setAcross(new, NO_RUN)
    }

    private fun addLetter(draft: Int, new: Int, row: Int, col: Int, letter: Int) {
        val across = drafts.across(draft, col)
        val down = drafts.down(draft, col)
        val isAlone = col == cols - 1 && across.length == 0 && down.length == 0
        val longerAcross = Run(tree.child(across.node, letter), across.length + 1)
        val longerDown = Run(tree.child(down.node, letter), down.length + 1, mustGrow = isAlone)
        nextDrafts.copyDraft(new, drafts, draft)
        nextDrafts.setAcross(new, longerAcross)
        nextDrafts.setDown(new, col, longerDown)
        if (col == cols - 1) addWord(new, longerAcross)
        if (row == rows - 1) addWord(new, longerDown)
    }

    private fun addWord(draft: Int, run: Run) {
        if (run.length > 1) nextDrafts.lastWord[draft] = wordHistory.add(tree.wordIndex(run.node), before = nextDrafts.lastWord[draft])
    }

    /** A single letter may stand in one direction, as long as it belongs to a word in the other one. */
    private fun canEnd(draft: Int, run: Run): Boolean = when (run.length) {
        0 -> true
        1 -> !run.mustGrow
        else -> isUnusedWord(draft, run.node)
    }

    private fun isUnusedWord(draft: Int, node: Int): Boolean =
        tree.isWord(node) && !wordHistory.contains(tree.wordIndex(node), from = drafts.lastWord[draft])

    private fun openScore(run: Run): Double = when {
        run.length == 0 -> 0.0
        run.length == 1 && !run.mustGrow -> openFirstLetterScores[run.node]
        else -> openWordScores[run.node]
    }

    private fun noise(): Double = NOISE * random.nextInt(NOISE_STEPS) / NOISE_STEPS

    private fun bestGrid(): CrosswordLetterGrid {
        val best = (0 until drafts.size).maxBy { drafts.score[it] }
        val letters = cellHistory.valuesUpTo(drafts.lastCell[best]).map { if (it == CLUE_CELL) null else 'A' + it }
        return CrosswordLetterGrid(rows, cols, letters)
    }

    private companion object {
        const val ALMOST_NOTHING = 1e-4
        const val LONG_WORD_LENGTH = 4
        const val NOISE_STEPS = 1000
        val NO_RUN = Run(node = 0, length = 0)
    }
}

/** Letters standing next to each other so far, as a node of the word tree. */
private class Run(
    val node: Int,
    val length: Int,
    /** Its only letter belongs to no word in the other direction. */
    val mustGrow: Boolean = false,
)

/** Beginnings of a grid. Plain arrays, because millions of them are looked at. */
private class Drafts(private val cols: Int) {
    var size = 0
    val score = DoubleArray(MAX_DRAFTS + 1)
    val lastCell = IntArray(MAX_DRAFTS + 1)
    val lastWord = IntArray(MAX_DRAFTS + 1)
    private val acrossNode = IntArray(MAX_DRAFTS + 1)
    private val acrossLength = IntArray(MAX_DRAFTS + 1)
    private val downNode = IntArray((MAX_DRAFTS + 1) * cols)
    private val downLength = IntArray((MAX_DRAFTS + 1) * cols)
    private val mustGrow = BooleanArray((MAX_DRAFTS + 1) * cols)

    fun startEmpty() {
        size = 1
        score[0] = 0.0
        lastCell[0] = NOTHING
        lastWord[0] = NOTHING
        acrossNode[0] = 0
        acrossLength[0] = 0
        downNode.fill(0, 0, cols)
        downLength.fill(0, 0, cols)
        mustGrow.fill(false, 0, cols)
    }

    /** Every row begins with a new word. */
    fun across(draft: Int, col: Int): Run = if (col == 0) Run(0, 0) else Run(acrossNode[draft], acrossLength[draft])

    fun down(draft: Int, col: Int): Run {
        val slot = draft * cols + col
        return Run(downNode[slot], downLength[slot], mustGrow[slot])
    }

    fun setAcross(draft: Int, run: Run) {
        acrossNode[draft] = run.node
        acrossLength[draft] = run.length
    }

    fun setDown(draft: Int, col: Int, run: Run) {
        val slot = draft * cols + col
        downNode[slot] = run.node
        downLength[slot] = run.length
        mustGrow[slot] = run.mustGrow
    }

    fun setMustGrow(draft: Int, col: Int) {
        mustGrow[draft * cols + col] = true
    }

    /** Same for drafts that can only go on in the same way. */
    fun fingerprint(draft: Int, col: Int): Long {
        var hash = acrossNode[draft].toLong()
        for (slot in draft * cols until (draft + 1) * cols) hash = hash * 1_000_003L + downNode[slot]
        return hash * 2 + if (mustGrow[draft * cols + col]) 1 else 0
    }

    fun copyDraft(to: Int, source: Drafts, from: Int) {
        score[to] = source.score[from]
        lastCell[to] = source.lastCell[from]
        lastWord[to] = source.lastWord[from]
        acrossNode[to] = source.acrossNode[from]
        acrossLength[to] = source.acrossLength[from]
        source.downNode.copyInto(downNode, to * cols, from * cols, (from + 1) * cols)
        source.downLength.copyInto(downLength, to * cols, from * cols, (from + 1) * cols)
        source.mustGrow.copyInto(mustGrow, to * cols, from * cols, (from + 1) * cols)
    }

    fun copyFrom(source: Drafts) {
        size = source.size
        source.score.copyInto(score, 0, 0, size)
        source.lastCell.copyInto(lastCell, 0, 0, size)
        source.lastWord.copyInto(lastWord, 0, 0, size)
        source.acrossNode.copyInto(acrossNode, 0, 0, size)
        source.acrossLength.copyInto(acrossLength, 0, 0, size)
        source.downNode.copyInto(downNode, 0, 0, size * cols)
        source.downLength.copyInto(downLength, 0, 0, size * cols)
        source.mustGrow.copyInto(mustGrow, 0, 0, size * cols)
    }
}

/** What could follow the drafts. Score and number share one Long, so sorting needs no objects. */
private class Candidates {
    private val limit = MAX_DRAFTS * (ALPHABET_SIZE + 1)
    private val scores = DoubleArray(limit)
    private val drafts = IntArray(limit)
    private val letters = IntArray(limit)
    private val order = LongArray(limit)
    private var size = 0

    fun clear() {
        size = 0
    }

    fun add(score: Double, draft: Int, letter: Int) {
        scores[size] = score
        drafts[size] = draft
        letters[size] = letter
        order[size] = ((score * SCORE_STEPS).toLong() shl CANDIDATE_BITS) + size
        size++
    }

    /** Until [action] returns false. */
    inline fun forEachBestFirst(action: (score: Double, draft: Int, letter: Int) -> Boolean) {
        order.sort(0, size)
        for (position in size - 1 downTo 0) {
            val candidate = (order[position] and CANDIDATE_MASK).toInt()
            if (!action(scores[candidate], drafts[candidate], letters[candidate])) return
        }
    }
}

/** Values that many drafts share: every entry only knows the one before it. */
private class History {
    private var values = IntArray(1 shl 16)
    private var before = IntArray(1 shl 16)
    private var size = 0

    fun add(value: Int, before: Int): Int {
        if (size == values.size) {
            values = values.copyOf(size * 2)
            this.before = this.before.copyOf(size * 2)
        }
        values[size] = value
        this.before[size] = before
        return size++
    }

    fun contains(value: Int, from: Int): Boolean {
        var entry = from
        while (entry != NOTHING) {
            if (values[entry] == value) return true
            entry = before[entry]
        }
        return false
    }

    fun valuesUpTo(last: Int): List<Int> = generateSequence(last.takeIf { it != NOTHING }) { entry -> before[entry].takeIf { it != NOTHING } }
        .map { values[it] }
        .toList()
        .asReversed()
}
