package org.lerchenflo.schneaggchatv3mp.sharedUi.text

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp

/**
 * Text input that supports inline annotations (see [ComboAnnotationType]): typing `@` and a name
 * suggests matching names of every type in [annotationSources] (a type's trigger, e.g. `@map`,
 * narrows to that type, see [findAnnotationSuggestions]); selecting a suggestion inserts the raw
 * annotation (`@<key>/<id>`) into the text, while the field renders it as the name and edits it as
 * one token ([keepAnnotationsWhole]). A typed name that was not picked stays plain text.
 *
 * The raw annotated text is kept in [value] — callers send/store it unchanged.
 *
 * @param contextIds ids suggested first, e.g. the members of the chat the field is in.
 */
@Composable
fun ComboInputField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    annotationSources: List<ComboAnnotationSource> = rememberComboAnnotationSources(),
    contextIds: Set<String> = emptySet(),
    placeholder: @Composable (() -> Unit)? = null,
    label: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    singleLine: Boolean = false,
    shape: Shape = RoundedCornerShape(12.dp)
) {
    val suggestionState = remember(value, annotationSources, contextIds) {
        findAnnotationSuggestions(value, annotationSources, contextIds)
    }

    Column(modifier = modifier) {
        if (suggestionState != null && suggestionState.suggestions.isNotEmpty()) {
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    suggestionState.suggestions.forEach { suggestion ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onValueChange(applySuggestion(value, suggestionState, suggestion))
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = suggestion.label,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        val annotationColor = MaterialTheme.colorScheme.primary
        val placeholderColor = MaterialTheme.colorScheme.onSurfaceVariant
        val outputTransformation = remember(annotationSources, annotationColor, placeholderColor) {
            ComboAnnotationOutputTransformation(annotationSources, annotationColor, placeholderColor)
        }
        val inputTransformation = remember(annotationSources) {
            KeepAnnotationsWholeTransformation(annotationSources)
        }
        val textFieldState = rememberSyncedTextFieldState(value, onValueChange)

        OutlinedTextField(
            state = textFieldState,
            shape = shape,
            modifier = Modifier.fillMaxWidth(),
            placeholder = placeholder,
            label = label?.let { content -> { content() } },
            isError = isError,
            lineLimits = if (singleLine) TextFieldLineLimits.SingleLine else TextFieldLineLimits.Default,
            inputTransformation = inputTransformation,
            outputTransformation = outputTransformation,
        )
    }
}

/**
 * Edits an annotation as one token ([keepAnnotationsWhole]): an edit that touches part of an
 * annotation's raw text applies to the whole annotation.
 */
private class KeepAnnotationsWholeTransformation(
    private val sources: List<ComboAnnotationSource>
) : InputTransformation {

    override fun TextFieldBuffer.transformInput() {
        val old = TextFieldValue(originalText.toString(), originalSelection)
        val new = TextFieldValue(asCharSequence().toString(), selection)
        val kept = keepAnnotationsWhole(old, new, sources)
        if (kept.text != new.text) replace(0, length, kept.text)
        selection = kept.selection
    }
}

/**
 * Renders every annotation in the field as its highlighted display name (an unknown id as the
 * grey placeholder, like [ComboText]) while the underlying (raw) text keeps the annotation.
 * The cursor never goes inside a replaced annotation, so it behaves like a single token.
 */
class ComboAnnotationOutputTransformation(
    private val sources: List<ComboAnnotationSource>,
    private val annotationColor: Color,
    private val placeholderColor: Color
) : OutputTransformation {

    override fun TextFieldBuffer.transformOutput() {
        // From the end, so the replacements keep the earlier ranges valid
        findComboAnnotations(asCharSequence().toString(), sources).asReversed().forEach { match ->
            val display = match.source.type.displayName(match.name)
            val start = match.range.first
            replace(start, match.range.last + 1, display)
            addStyle(
                if (match.resolved) SpanStyle(color = annotationColor, fontWeight = FontWeight.Bold)
                else SpanStyle(color = placeholderColor, fontStyle = FontStyle.Italic),
                start,
                start + display.length
            )
        }
    }
}
