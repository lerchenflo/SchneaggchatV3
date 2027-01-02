package org.lerchenflo.schneaggchatv3mp.sharedUi.text

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Rounded one-line search field with a search icon, [placeholder] while empty and a clear button
 * (clears the focus and sends ""). The text stays in the caller's state ([value] + [onValueChange]).
 */
@Composable
fun SearchPillTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val state = rememberSyncedTextFieldState(value, onValueChange)

    BasicTextField(
        state = state,
        modifier = modifier
            .height(40.dp)
            .background(
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f),
                shape = RoundedCornerShape(20.dp)
            ),
        textStyle = LocalTextStyle.current.copy(
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface
        ),
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        decorator = { innerTextField ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    modifier = Modifier.size(20.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    innerTextField()
                }

                if (value.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cancel search",
                        modifier = Modifier
                            .size(20.dp)
                            .clickable {
                                focusManager.clearFocus()
                                onValueChange("")
                            }
                    )
                }
            }
        },
    )
}

/**
 * Whether every word of [query] is somewhere in [texts], also in the middle of a word. Case and accents make no difference. An empty [query] finds everything.
 * Keywords: search, match, find, filter, query, accents, umlauts
 */
fun matchesSearch(query: String, texts: List<String>): Boolean {
    val searched = texts.joinToString(" ").withoutAccents()
    return query.withoutAccents().split(' ').all { it in searched }
}

private val LETTERS_WITH_ACCENTS = mapOf('a' to "àáâãäå", 'c' to "ç", 'e' to "èéêë", 'i' to "ìíîï", 'n' to "ñ", 'o' to "òóôõöø", 'u' to "ùúûü")

private val LETTER_OF_ACCENT = LETTERS_WITH_ACCENTS.flatMap { (letter, accents) -> accents.map { it to letter } }.toMap()

/**
 * In lower case and with plain letters: "Würfel" is "wurfel", "Straße" is "strasse".
 * Keywords: normalize, lowercase, accents, umlauts, plain, letters
 */
private fun String.withoutAccents(): String =
    lowercase().replace("ß", "ss").map { LETTER_OF_ACCENT[it] ?: it }.joinToString("")
