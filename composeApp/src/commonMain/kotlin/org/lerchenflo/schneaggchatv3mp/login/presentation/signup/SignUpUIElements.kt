@file:OptIn(ExperimentalTime::class)

package org.lerchenflo.schneaggchatv3mp.login.presentation.signup

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.decodeToImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.ProminentButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.DatePickerPopup
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.accept_agb_pt1
import schneaggchatv3mp.composeapp.generated.resources.accept_agb_pt2
import schneaggchatv3mp.composeapp.generated.resources.create_account
import schneaggchatv3mp.composeapp.generated.resources.icon_nutzer
import schneaggchatv3mp.composeapp.generated.resources.profile_picture
import schneaggchatv3mp.composeapp.generated.resources.profile_picture_add_photo
import schneaggchatv3mp.composeapp.generated.resources.select_gebi_date
import schneaggchatv3mp.composeapp.generated.resources.signup_step_picture_choose
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** Field-like button showing the picked birthday; opens the date picker. */
@Composable
fun BirthdayStepContent(
    birthday: LocalDate?,
    errorText: String?,
    onDateSelected: (LocalDate) -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }

    OutlinedButton(
        onClick = { showDatePicker = true },
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Cake,
            contentDescription = null
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = birthday?.toDisplayString() ?: stringResource(Res.string.select_gebi_date),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
    }

    if (errorText != null) {
        Text(
            text = errorText,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(top = 6.dp)
        )
    }

    if (showDatePicker) {
        BirthdatePickerPopup(
            defaultDate = birthday,
            onDateSelected = { selectedDate ->
                onDateSelected(selectedDate)
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }
}

private fun LocalDate.toDisplayString(): String =
    "${day.toString().padStart(2, '0')}.${month.number.toString().padStart(2, '0')}.$year"

/** Big round picture (or placeholder) with an add badge; the whole block is one tap area. */
@Composable
fun ProfilePictureStepContent(
    profilePic: ByteArray?,
    errorText: String?,
    onPickClick: () -> Unit
) {
    val profilePicBitmap = remember(profilePic) { profilePic?.decodeToImageBitmap() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        // Picture, badge and text are one tap area: a new iOS user needed several tries
        // on the picture alone (user, 2026-12-05)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .clip(MaterialTheme.shapes.large)
                .clickable(role = Role.Button, onClick = onPickClick)
                .padding(8.dp)
        ) {
            Box(modifier = Modifier.size(168.dp)) {
                Image(
                    painter = if (profilePicBitmap != null) BitmapPainter(profilePicBitmap) else painterResource(Res.drawable.icon_nutzer),
                    contentDescription = stringResource(Res.string.profile_picture),
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )

                if (profilePic == null) {
                    Icon(
                        imageVector = Icons.Default.AddAPhoto,
                        contentDescription = stringResource(Res.string.profile_picture_add_photo),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(10.dp),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }

            Text(
                text = stringResource(Res.string.signup_step_picture_choose),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (errorText != null) {
            Text(
                text = errorText,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

/** Short info line in a tinted box, e.g. the spam folder hint. */
@Composable
fun SignupInfoHint(
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Terms checkbox with the privacy policy link, and right below it the Create account button,
 * greyed out until the terms are accepted.
 */
@Composable
fun TermsStepContent(
    accepted: Boolean,
    errorText: String?,
    privacyPolicyUrl: String,
    onAcceptedChange: (Boolean) -> Unit,
    createEnabled: Boolean,
    isLoading: Boolean,
    onCreateClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = accepted,
            onCheckedChange = onAcceptedChange
        )

        val text1 = stringResource(Res.string.accept_agb_pt1)
        val text2 = stringResource(Res.string.accept_agb_pt2)
        val linkColor = MaterialTheme.colorScheme.primary
        val annotatedString = buildAnnotatedString {
            append(text1)
            withLink(
                LinkAnnotation.Url(
                    url = privacyPolicyUrl,
                    styles = TextLinkStyles(
                        style = SpanStyle(
                            color = linkColor,
                            textDecoration = TextDecoration.Underline
                        )
                    )
                )
            ) {
                append(text2)
            }
        }

        Text(
            text = annotatedString,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(end = 8.dp)
        )
    }

    if (errorText != null) {
        Text(
            text = errorText,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(top = 6.dp)
        )
    }

    ProminentButton(
        text = stringResource(Res.string.create_account),
        onClick = onCreateClick,
        enabled = createEnabled,
        isLoading = isLoading,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
    )
}

@Composable
fun BirthdatePickerPopup(
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    defaultDate: LocalDate? = null
) {
    val today = remember {
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    }

    // Avoid .minus(DateTimeUnit.YEAR), which is unstable on iOS: subtract the years by hand,
    // clamping Feb 29 to Feb 28 in non-leap years
    fun yearsBefore(years: Int): LocalDate {
        val targetYear = today.year - years
        val targetDay = if (today.month == Month.FEBRUARY &&
            today.day == 29 &&
            !LocalDate.isLeapYear(targetYear)
        ) 28 else today.day
        return LocalDate(targetYear, today.month, targetDay)
    }

    // Oldest birthday that can be picked: 80 years back
    val earliestDate = remember(today) { yearsBefore(80) }
    val safeDefaultDate = remember(defaultDate, today) {
        (defaultDate ?: yearsBefore(18)).coerceIn(earliestDate, today)
    }

    DatePickerPopup(
        initialDate = safeDefaultDate,
        minDate = earliestDate,
        // A birthday can't be in the future
        maxDate = today,
        onConfirm = onDateSelected,
        onDismiss = onDismiss,
    )
}

// Helper — kotlinx-datetime doesn't expose this directly
private fun LocalDate.Companion.isLeapYear(year: Int): Boolean =
    (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
