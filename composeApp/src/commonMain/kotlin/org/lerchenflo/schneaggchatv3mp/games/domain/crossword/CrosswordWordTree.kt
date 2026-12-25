package org.lerchenflo.schneaggchatv3mp.games.domain.crossword

internal const val ALPHABET_SIZE = 26
private const val NO_WORD = -1

/** How probable it is that one more letter of an unfinished word also fits the word crossing it. */
private const val LETTER_FITS_CHANCE = 0.22

/** All words (A-Z only) as a tree of their letters. Node 0 is the beginning of every word. */
internal class CrosswordWordTree(words: List<String>) {
    private val children: IntArray
    private val wordIndexAt: IntArray

    /** How many letters are missing at least until a word is complete. */
    private val missingLetters: IntArray

    /** How easily words beginning like this can still be completed: many and short ones count most. */
    private val completions: DoubleArray

    init {
        val nodeLimit = words.sumOf { it.length } + 1
        val growingChildren = IntArray(nodeLimit * ALPHABET_SIZE)
        val growingWords = IntArray(nodeLimit) { NO_WORD }
        var nodeCount = 1
        words.forEachIndexed { index, word ->
            var node = 0
            word.forEach { letter ->
                val slot = node * ALPHABET_SIZE + (letter - 'A')
                if (growingChildren[slot] == 0) growingChildren[slot] = nodeCount++
                node = growingChildren[slot]
            }
            growingWords[node] = index
        }
        children = growingChildren.copyOf(nodeCount * ALPHABET_SIZE)
        wordIndexAt = growingWords.copyOf(nodeCount)
        missingLetters = IntArray(nodeCount) { Int.MAX_VALUE / 2 }
        completions = DoubleArray(nodeCount)
        // A child always comes after its parent, so backwards every child is ready first
        for (node in nodeCount - 1 downTo 0) {
            if (isWord(node)) {
                missingLetters[node] = 0
                completions[node] = 1.0
            }
            for (letter in 0 until ALPHABET_SIZE) {
                val child = child(node, letter)
                if (child == 0) continue
                missingLetters[node] = minOf(missingLetters[node], missingLetters[child] + 1)
                completions[node] += LETTER_FITS_CHANCE * completions[child]
            }
        }
    }

    val nodeCount: Int get() = wordIndexAt.size

    /** 0: no word goes on like this. */
    fun child(node: Int, letter: Int): Int = children[node * ALPHABET_SIZE + letter]

    fun isWord(node: Int): Boolean = wordIndexAt[node] != NO_WORD

    fun wordIndex(node: Int): Int = wordIndexAt[node]

    fun missingLetters(node: Int): Int = missingLetters[node]

    fun completions(node: Int): Double = completions[node]
}
