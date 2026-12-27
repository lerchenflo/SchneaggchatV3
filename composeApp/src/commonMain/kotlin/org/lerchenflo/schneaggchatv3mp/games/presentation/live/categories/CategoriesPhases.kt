package org.lerchenflo.schneaggchatv3mp.games.presentation.live.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.AnswerCategory
import org.lerchenflo.schneaggchatv3mp.games.domain.live.AnswerState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoriesMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoriesScore
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoryPreset
import org.lerchenflo.schneaggchatv3mp.games.domain.live.FEWEST_CATEGORIES
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MOST_CATEGORIES
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RatedAnswer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.VotedWord
import org.lerchenflo.schneaggchatv3mp.games.domain.live.beginsWith
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LIVE_CONTENT_MAX_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveNextRoundButton
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveWatchingNote
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.*

// ── Before the first round ──

/** Everybody adds and removes categories until the host starts. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CategoryPicker(state: CategoriesState, onAction: (CategoriesAction) -> Unit, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Title(stringResource(Res.string.live_categories_pick))
            Hint(stringResource(Res.string.live_categories_pick_hint, FEWEST_CATEGORIES, MOST_CATEGORIES))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.categories.forEach { category ->
                    ChosenCategory(
                        category = category,
                        canRemove = state.canRemoveCategory,
                        onRemove = { onAction(CategoriesAction.OnRemoveClick(category.id)) },
                    )
                }
            }
            if (state.canAddCategory) {
                OwnCategoryField(state = state, onAction = onAction)
                if (state.offeredPresets.isNotEmpty()) Hint(stringResource(Res.string.live_categories_suggestions))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.offeredPresets.forEach { preset ->
                        AssistChip(
                            onClick = { onAction(CategoriesAction.OnPresetClick(preset)) },
                            label = { Text(stringResource(preset.title)) },
                            leadingIcon = { Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        )
                    }
                }
            }
        }
        when {
            !state.isPlayer -> LiveWatchingNote()
            state.isHost -> NormalButton(
                text = stringResource(Res.string.live_start),
                onClick = { onAction(CategoriesAction.OnStartClick) },
                modifier = Modifier.fillMaxWidth(),
            )
            else -> Hint(stringResource(Res.string.live_categories_host_starts))
        }
    }
}

@Composable
private fun ChosenCategory(category: AnswerCategory, canRemove: Boolean, onRemove: () -> Unit) {
    val name = category.name()
    InputChip(
        selected = true,
        onClick = onRemove,
        enabled = canRemove,
        label = { Text(name) },
        trailingIcon = if (canRemove) {
            { Icon(imageVector = Icons.Default.Close, contentDescription = stringResource(Res.string.remove), modifier = Modifier.size(18.dp)) }
        } else {
            null
        },
    )
}

@Composable
private fun OwnCategoryField(state: CategoriesState, onAction: (CategoriesAction) -> Unit) {
    val typedPreset = presetNamed(state.typedCategory.trim())
    val canAdd = state.isTypedCategoryNew && (typedPreset == null || typedPreset in state.offeredPresets)
    val add = {
        when {
            !canAdd -> Unit
            typedPreset == null -> onAction(CategoriesAction.OnAddOwnClick)
            else -> {
                onAction(CategoriesAction.OnPresetClick(typedPreset))
                onAction(CategoriesAction.OnCategoryTextChange(""))
            }
        }
    }
    OutlinedTextField(
        value = state.typedCategory,
        onValueChange = { onAction(CategoriesAction.OnCategoryTextChange(it)) },
        label = { Text(stringResource(Res.string.live_categories_own)) },
        singleLine = true,
        trailingIcon = {
            IconButton(onClick = add, enabled = canAdd) {
                Icon(imageVector = Icons.Default.Add, contentDescription = stringResource(Res.string.add))
            }
        },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        // The keyboard stays for the next one
        keyboardActions = KeyboardActions(onDone = { add() }),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    )
}

// ── Writing ──

@Composable
internal fun AnswerSheet(state: CategoriesState, match: CategoriesMatch, onAction: (CategoriesAction) -> Unit, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.fillMaxWidth()) {
        Letter(match.letter)
        match.hurryingUserId?.takeIf { it != state.ownUserId }?.let { userId ->
            Text(
                text = stringResource(Res.string.live_categories_hurry, state.users[userId]?.name.text()),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            match.categories.forEachIndexed { index, category ->
                AnswerField(
                    category = category,
                    text = state.answers[category.id].orEmpty(),
                    letter = match.letter,
                    isLast = index == match.categories.lastIndex,
                    isEnabled = state.canWrite,
                    onChange = { onAction(CategoriesAction.OnAnswerChange(category.id, it)) },
                )
            }
        }
        DoneButton(isDone = state.isDone, onAction = onAction)
    }
}

@Composable
private fun Letter(letter: String) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.medium) {
        Text(
            text = letter,
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun AnswerField(category: AnswerCategory, text: String, letter: String, isLast: Boolean, isEnabled: Boolean, onChange: (String) -> Unit) {
    val isWrongLetter = text.isNotBlank() && !text.beginsWith(letter)
    OutlinedTextField(
        value = text,
        onValueChange = onChange,
        enabled = isEnabled,
        label = { Text(category.name()) },
        singleLine = true,
        isError = isWrongLetter,
        supportingText = if (isWrongLetter) {
            { Text(stringResource(Res.string.live_categories_must_begin, letter)) }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = if (isLast) ImeAction.Done else ImeAction.Next),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun DoneButton(isDone: Boolean, onAction: (CategoriesAction) -> Unit) {
    NormalButton(
        text = stringResource(if (isDone) Res.string.live_who_change else Res.string.live_who_done),
        onClick = { onAction(CategoriesAction.OnDoneClick(!isDone)) },
        primary = !isDone,
        modifier = Modifier.fillMaxWidth(),
    )
}

// ── Voting ──

/** All words that only one player had. */
@Composable
internal fun WordVote(state: CategoriesState, match: CategoriesMatch, onAction: (CategoriesAction) -> Unit, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = modifier) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
            item(key = "title") {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Title(stringResource(if (state.isDone) Res.string.live_guess_waiting else Res.string.live_categories_vote))
                    if (state.canVote) Hint(stringResource(Res.string.live_categories_vote_hint, match.letter))
                }
            }
            items(match.categories.filter { category -> match.words.any { it.categoryId == category.id } }, key = { it.id }) { category ->
                CategoryCard(category) {
                    match.words.filter { it.categoryId == category.id }.forEach { word -> WordLine(state = state, word = word, onAction = onAction) }
                }
            }
        }
        if (state.isPlayer) DoneButton(isDone = state.isDone, onAction = onAction) else LiveWatchingNote()
    }
}

@Composable
private fun WordLine(state: CategoriesState, word: VotedWord, onAction: (CategoriesAction) -> Unit) {
    val vote = state.votes[word.id]
    Column {
        PlayerWord(user = state.users[word.authorId], word = word.text)
        when {
            word.authorId == state.ownUserId -> Hint(stringResource(Res.string.live_categories_own_word))
            state.isPlayer -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(true to Res.string.live_categories_accept, false to Res.string.live_categories_refuse).forEach { (isAccepted, label) ->
                    FilterChip(
                        selected = vote == isAccepted,
                        onClick = { onAction(CategoriesAction.OnVoteClick(word.id, isAccepted)) },
                        enabled = state.canVote,
                        label = { Text(stringResource(label)) },
                    )
                }
            }
        }
    }
}

// ── Answers of a round ──

@Composable
internal fun CategoriesAnswers(state: CategoriesState, match: CategoriesMatch, serverNow: () -> Long, onAction: (CategoriesAction) -> Unit) {
    val reveal = match.reveal ?: return
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).fillMaxSize().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 8.dp), modifier = Modifier.weight(1f)) {
            item(key = "letter") {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) { Letter(reveal.letter) }
            }
            item(key = "scores") { Scores(scores = match.scores.sortedByDescending { it.points }, users = state.users) }
            items(match.categories, key = { it.id }) { category ->
                CategoryCard(category) {
                    reveal.answers.filter { it.categoryId == category.id }.forEach { answer -> AnswerLine(user = state.users[answer.userId], answer = answer) }
                }
            }
        }
        val nextAt = reveal.nextAt
        if (match.end != null || nextAt == null) {
            NormalButton(
                text = stringResource(Res.string.live_who_to_result),
                onClick = { onAction(CategoriesAction.OnNextClick) },
                disabled = match.end == null,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            LiveNextRoundButton(nextAt = nextAt, hasContinued = !state.isHost, serverNow = serverNow, onClick = { onAction(CategoriesAction.OnNextClick) })
        }
    }
}

@Composable
private fun Scores(scores: List<CategoriesScore>, users: Map<String, UserIdentity>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        scores.forEach { score ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                LiveAvatar(user = users[score.userId], size = 28.dp)
                Text(text = users[score.userId]?.name.text(), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text(text = "+${score.gained}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                Text(text = pluralStringResource(Res.plurals.live_points, score.points, score.points), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun AnswerLine(user: UserIdentity?, answer: RatedAnswer) {
    val hasPoints = answer.points > 0
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PlayerWord(user = user, word = answer.text.ifBlank { "–" }, modifier = Modifier.weight(1f))
            Text(
                text = "+${answer.points}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (hasPoints) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val votes = if (answer.yes + answer.no > 0) " · " + stringResource(Res.string.live_categories_votes, answer.yes, answer.no) else ""
        answer.state.label?.let { Hint(stringResource(it) + votes) }
    }
}

private val AnswerState.label: StringResource?
    get() = when (this) {
        AnswerState.EMPTY -> null
        AnswerState.WRONG_LETTER -> Res.string.live_categories_wrong_letter
        AnswerState.REFUSED -> Res.string.live_categories_refused
        AnswerState.SHARED -> Res.string.live_categories_shared
        AnswerState.UNIQUE -> Res.string.live_categories_unique
        AnswerState.ONLY -> Res.string.live_categories_only
    }

// ── Shared parts ──

/** The server doesn't know what the predefined ones are called in the language of this phone. */
@Composable
private fun presetNamed(name: String): CategoryPreset? = CategoryPreset.entries.find { stringResource(it.title).equals(name, ignoreCase = true) }

private val CategoryPreset.title: StringResource
    get() = when (this) {
        CategoryPreset.CITY -> Res.string.live_category_city
        CategoryPreset.COUNTRY -> Res.string.live_category_country
        CategoryPreset.RIVER -> Res.string.live_category_river
        CategoryPreset.NAME -> Res.string.live_category_name
        CategoryPreset.ANIMAL -> Res.string.live_category_animal
        CategoryPreset.JOB -> Res.string.live_category_job
        CategoryPreset.PLANT -> Res.string.live_category_plant
        CategoryPreset.FOOD -> Res.string.live_category_food
        CategoryPreset.BRAND -> Res.string.live_category_brand
        CategoryPreset.SPORT -> Res.string.live_category_sport
    }

@Composable
private fun AnswerCategory.name(): String = preset?.let { stringResource(it.title) } ?: text

@Composable
private fun CategoryCard(category: AnswerCategory, content: @Composable ColumnScope.() -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
            Text(text = category.name(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun PlayerWord(user: UserIdentity?, word: String, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        LiveAvatar(user = user, size = 28.dp)
        Text(text = word, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun Title(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Hint(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
