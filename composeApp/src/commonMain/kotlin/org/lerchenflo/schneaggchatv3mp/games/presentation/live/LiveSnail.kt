package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.ProfilePictureView

/** Room for the head in front of the shell, in heights of the snail. */
private const val WIDTH_TO_HEIGHT = 1.4f
private const val SHELL_SHARE = 0.78f
private const val FADED_ALPHA = 0.45f

/**
 * A player as a snail with their profile picture as its shell. [isOut] false: it hides inside, so a
 * look at the row tells who is ready.
 */
@Composable
internal fun LiveSnail(
    user: UserIdentity?,
    isOut: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 64.dp,
    isFaded: Boolean = false,
    isBot: Boolean = false,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    val eyeColor = MaterialTheme.colorScheme.onSurface
    val out = animateFloatAsState(
        targetValue = if (isOut) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
    )
    Box(
        contentAlignment = Alignment.BottomStart,
        modifier = modifier.size(width = height * WIDTH_TO_HEIGHT, height = height).alpha(if (isFaded) FADED_ALPHA else 1f),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) { drawSnailBody(out = out.value, color = color, eyeColor = eyeColor) }
        LiveAvatar(
            user = user,
            isBot = isBot,
            size = height * SHELL_SHARE,
            modifier = Modifier
                .offset(x = height * 0.12f, y = -height * 0.1f)
                .border(width = height * 0.05f, color = color, shape = CircleShape)
                .padding(height * 0.04f),
        )
    }
}

/** The foot along the ground, and with [out] towards 1 the neck with its two feelers in front of the shell. */
private fun DrawScope.drawSnailBody(out: Float, color: Color, eyeColor: Color) {
    val unit = size.height
    val footHeight = unit * 0.17f
    val footEnd = unit * (0.85f + 0.4f * out)
    drawRoundRect(
        color = color,
        topLeft = Offset(unit * 0.04f, unit - footHeight),
        size = Size(footEnd - unit * 0.04f, footHeight),
        cornerRadius = CornerRadius(footHeight / 2),
    )
    if (out <= 0f) return
    val neckStart = Offset(footEnd - footHeight / 2, unit - footHeight / 2)
    val head = neckStart + Offset(unit * 0.02f * out, -unit * 0.38f * out)
    drawLine(color, neckStart, head, strokeWidth = footHeight * 1.05f, cap = StrokeCap.Round)
    listOf(-0.07f, 0.09f).forEach { side ->
        val tip = head + Offset(unit * side * out, -unit * 0.24f * out)
        drawLine(color, head, tip, strokeWidth = unit * 0.045f, cap = StrokeCap.Round)
        drawCircle(eyeColor, unit * 0.04f, tip)
    }
}

/** The profile picture, or a robot for a computer player. [isBot]: one the server gives no id. */
@Composable
internal fun LiveAvatar(user: UserIdentity?, modifier: Modifier = Modifier, size: Dp = 40.dp, isBot: Boolean = false) {
    if (isBot || user?.isComputer == true) {
        Icon(
            imageVector = Icons.Default.SmartToy,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = modifier.size(size).background(MaterialTheme.colorScheme.surface, CircleShape).padding(size * 0.2f),
        )
        return
    }
    ProfilePictureView(
        filepath = user?.profilePictureUrl.orEmpty(),
        contentDescription = null,
        modifier = modifier.size(size).clip(CircleShape),
    )
}

@Preview
@Composable
private fun LiveSnailPreview() {
    SchneaggchatTheme {
        Row {
            LiveSnail(user = previewUser("a", "Anna"), isOut = true)
            LiveSnail(user = previewUser("b", "Ben"), isOut = false)
            LiveSnail(user = previewUser("c", "Clara"), isOut = false, isFaded = true)
            LiveSnail(user = null, isOut = true, isBot = true)
        }
    }
}
