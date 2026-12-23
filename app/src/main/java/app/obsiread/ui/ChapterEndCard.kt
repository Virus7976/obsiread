package app.obsiread.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.obsi.core.data.Highlight
import app.obsi.core.data.HighlightColors
import app.obsi.core.ui.reduceMotion
import app.obsiread.data.ChapterEnd
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Your highlights from the chapter you just finished, on a small card over the page. A tap on one goes back to
 * it; "more" opens all your highlights. Swipe it either way to read on; it also goes by itself as you read on.
 */
@Composable
fun ChapterEndCard(card: ChapterEnd.Card, onJump: (Highlight) -> Unit, onMore: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val still = reduceMotion()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dx = remember(card.at) { Animatable(0f) }
    val away = with(density) { 110.dp.toPx() }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = scheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
        shadowElevation = 6.dp,
        modifier = modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .offset { IntOffset(dx.value.roundToInt(), 0) }
            .graphicsLayer { alpha = (1f - abs(dx.value) / (away * 2.4f)).coerceIn(0f, 1f) }
            .draggable(
                rememberDraggableState { d -> scope.launch { dx.snapTo(dx.value + d) } },
                Orientation.Horizontal,
                onDragStopped = { v ->
                    if (abs(dx.value) > away || abs(v) > 1600f) {
                        if (still) onDismiss()
                        else {
                            dx.animateTo(if (dx.value + v * 0.1f > 0) away * 4 else -away * 4, spring(stiffness = 600f))
                            onDismiss()
                        }
                    } else if (still) dx.snapTo(0f) else dx.animateTo(0f, spring(dampingRatio = 0.75f))
                },
            )
            .semantics { customActions = listOf(CustomAccessibilityAction("Read on") { onDismiss(); true }) },
    ) {
        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                card.title?.let { "Your highlights in $it" } ?: "Your highlights in this chapter",
                style = MaterialTheme.typography.labelLarge, color = scheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            card.highlights.take(ChapterEnd.SHOWN).forEach { h ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = "Go to this highlight") { onJump(h) }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(Modifier.padding(top = 6.dp).size(10.dp).clip(CircleShape).background(Color(HighlightColors.getOrNull(h.color)?.ui ?: HighlightColors[0].ui)))
                    Text(
                        h.text.trim().ifBlank { h.note.trim() },
                        Modifier.padding(start = 10.dp), style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val more = card.highlights.size - ChapterEnd.SHOWN
                if (more > 0) Text(
                    "$more more",
                    Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClickLabel = "Show all highlights") { onMore() }.padding(vertical = 4.dp, horizontal = 2.dp),
                    style = MaterialTheme.typography.labelMedium, color = scheme.primary,
                )
                Text(
                    "Swipe to read on",
                    Modifier.weight(1f).padding(vertical = 4.dp), style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant, textAlign = TextAlign.End,
                )
            }
        }
    }
}
