package app.obsiread.ui

import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.obsi.core.ui.StateRing
import app.obsi.core.ui.springPress

/*
 * Second moves for ObsiRead's buttons: a tap still does what it always did, a hold or a double tap does one
 * more thing. Each move gives a tick you feel when it catches, and screen readers get it in the actions menu
 * under its own short name, so nothing here needs the gesture.
 */

/** True when the phone's "Remove animations" is on: then jumps are instant instead of gliding. */
@Composable
internal fun stillMotion(): Boolean {
    val context = LocalContext.current
    return remember {
        runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }.getOrDefault(false)
    }
}

/**
 * The round button at the top of Home, with a hold: the same look as the core round button (ring, dot), plus
 * [onHold] under [holdLabel]. A null [onHold] makes it a plain button.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HoldRoundButton(
    icon: ImageVector,
    description: String,
    holdLabel: String,
    onHold: (() -> Unit)?,
    progress: Float? = null,
    ring: Boolean = false,
    badge: Boolean = false,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val scheme = MaterialTheme.colorScheme
    StateRing(visible = ring, progress = progress, diameter = 40.dp) {
        Box {
            Box(
                Modifier.size(40.dp).springPress(source, 0.9f).clip(CircleShape).background(scheme.surfaceContainerHigh)
                    .combinedClickable(
                        interactionSource = source,
                        indication = androidx.compose.material3.ripple(),
                        role = Role.Button,
                        onClickLabel = null,
                        onLongClickLabel = if (onHold != null) holdLabel else null,
                        onLongClick = onHold?.let { h -> { haptic.performHapticFeedback(HapticFeedbackType.LongPress); h() } },
                        onClick = onClick,
                    ),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, description, Modifier.size(22.dp), tint = scheme.onSurface) }
            if (badge) Box(
                Modifier.align(Alignment.TopEnd).offset(x = 1.dp, y = (-1).dp).size(10.dp)
                    .border(2.dp, scheme.surface, CircleShape)
                    .background(scheme.primary, CircleShape),
            )
        }
    }
}

/**
 * A bare icon button, like the ones in the reader's top row, with a hold. It sinks a little while pressed so
 * a hold feels like it is going somewhere. A null [onHold] makes it a plain button.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HoldIconButton(
    holdLabel: String,
    onHold: (() -> Unit)?,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    Box(
        Modifier.size(48.dp).springPress(source, 0.88f).clip(CircleShape)
            .combinedClickable(
                interactionSource = source,
                indication = androidx.compose.material3.ripple(bounded = false, radius = 20.dp),
                role = Role.Button,
                onLongClickLabel = if (onHold != null) holdLabel else null,
                onLongClick = onHold?.let { h -> { haptic.performHapticFeedback(HapticFeedbackType.LongPress); h() } },
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * A double tap on something that has no tap of its own, like a page title: [action], with a tick. Screen
 * readers get it as [label] in the actions menu.
 */
@Composable
internal fun Modifier.doubleTapTo(label: String, enabled: Boolean = true, action: () -> Unit): Modifier {
    val haptic = LocalHapticFeedback.current
    val now by rememberUpdatedState(action)
    if (!enabled) return this
    return this
        .semantics { customActions = listOf(CustomAccessibilityAction(label) { now(); true }) }
        .pointerInput(Unit) {
            detectTapGestures(onDoubleTap = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); now() })
        }
}

/** Scrolls a list back to its top: a glide when it is near, a jump most of the way first when it is far. */
internal suspend fun LazyListState.glideToTop(still: Boolean) {
    if (still) { scrollToItem(0); return }
    if (firstVisibleItemIndex > ReadMoves.GLIDE_ROWS) scrollToItem(ReadMoves.GLIDE_ROWS)
    animateScrollToItem(0)
}

/** The plain rules behind the moves, kept apart so they can be tested. */
internal object ReadMoves {
    /** A far list jumps to this row, then glides the rest, so going to the top never takes long. */
    const val GLIDE_ROWS = 8

    /** How many words past where you are a mark must be to count as "next", so the one on screen is skipped. */
    const val SLACK = 20

    /**
     * The word of the next mark (bookmark or highlight) after [here], going round to the first one after
     * the last. Null when there is none, or the only one is where you are now.
     */
    fun nextMark(words: List<Int>, here: Int, slack: Int = SLACK): Int? {
        val sorted = words.filter { it >= 0 }.distinct().sorted()
        if (sorted.isEmpty()) return null
        val from = here.coerceAtLeast(0)
        sorted.firstOrNull { it > from + slack }?.let { return it }
        val first = sorted.first()
        return first.takeIf { it < from - slack }
    }
}
