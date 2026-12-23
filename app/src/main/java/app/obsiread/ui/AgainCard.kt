package app.obsiread.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.obsi.core.data.ColourNames
import app.obsi.core.data.Highlight
import app.obsi.core.data.HighlightColors
import app.obsi.core.ui.LocalSettings
import app.obsi.core.ui.notPrivate
import app.obsi.core.ui.reduceMotion
import app.obsiread.data.Again
import app.obsiread.data.Place
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

/**
 * One old highlight from something you finished, to read again: Got it or Fuzzy, and a tap opens the book or
 * article at it. Draws nothing when there is none today, so Home only changes when it has something to show.
 * [onAnswered] gets what to say and how to undo it.
 */
@Composable
fun AgainCard(onOpen: (String, Highlight) -> Unit, onAnswered: (String, () -> Unit) -> Unit, modifier: Modifier = Modifier) {
    val app = LocalApp.current
    val ctx = LocalContext.current
    val articles by app.library.articles.collectAsState()
    val cards by app.reviews.cards.collectAsState()
    val state by remember { Again.state(ctx) }.collectAsState()
    val still = reduceMotion()
    val names = LocalSettings.current.colourNames
    // Today, looked at again when the screen comes back and once a minute while it shows: a card left open past
    // midnight moves on to the new day's picks.
    val owner = LocalLifecycleOwner.current
    val day by produceState(Again.dayOf(System.currentTimeMillis()), owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = Again.dayOf(System.currentTimeMillis())
                delay(60_000L)
            }
        }
    }
    // notPrivate reads the private marks as Compose state, so it runs here and not inside remember.
    val open = articles.filter { it.done }.notPrivate("article") { it.meta.id }
    val picks = remember(open, cards, state, day) {
        val now = System.currentTimeMillis()
        val finished = open.map { it.meta.id to it.highlights }
        // The ones you memorize come up in Review already.
        Again.today(Again.candidates(finished, now) { h -> cards[h.id]?.let { it.chosen && !it.dropped } == true }, state, now)
    }
    val pick = picks.firstOrNull() ?: return
    val item = remember(articles, pick.itemId) { articles.firstOrNull { it.meta.id == pick.itemId } } ?: return
    val scheme = MaterialTheme.colorScheme
    val done = if (state.day == day) state.answered.size else 0
    val total = done + picks.size
    AnimatedContent(
        pick,
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        transitionSpec = {
            if (still) fadeIn() togetherWith fadeOut()
            else (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
        },
        contentKey = { it.highlight.id },
        label = "again",
    ) { p ->
        val h = p.highlight
        // This card's own article: the outgoing card keeps its title while the next one slides in.
        val shownItem = articles.firstOrNull { it.meta.id == p.itemId } ?: item
        val tone = Color(HighlightColors.getOrNull(h.color)?.ui ?: HighlightColors[0].ui)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(scheme.surfaceContainer)
                .clickable(onClickLabel = "Open at this highlight") { onOpen(p.itemId, h) }
                .height(IntrinsicSize.Min),
        ) {
            Box(Modifier.width(5.dp).fillMaxHeight().background(tone))
            Column(Modifier.weight(1f).padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    if (total > 1) "From your reading · ${done + 1} of $total" else "From your reading",
                    style = MaterialTheme.typography.labelMedium, color = scheme.primary,
                )
                Text(h.text.trim(), style = MaterialTheme.typography.bodyLarge, maxLines = 7, overflow = TextOverflow.Ellipsis)
                if (h.note.isNotBlank()) Text(
                    h.note.trim(), style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = scheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        listOfNotNull(
                            ColourNames.own(names, h.color),
                            shownItem.meta.title.trim().takeIf { it.isNotEmpty() },
                            Place.label(h.startSec, shownItem.meta.words).takeIf { it.isNotBlank() },
                        ).joinToString(" · "),
                        Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    TextButton(onClick = {
                        val before = Again.answer(ctx, h.id, gotIt = false)
                        onAnswered("Back in ${Again.FUZZY_DAYS} days") { Again.restore(ctx, before) }
                    }) { Text("Fuzzy") }
                    FilledTonalButton(onClick = {
                        val before = Again.answer(ctx, h.id, gotIt = true)
                        val days = Again.state(ctx).value.marks[h.id]?.days ?: Again.FIRST_DAYS
                        onAnswered(if (days >= 60) "Back in about ${days / 30} months" else "Back in $days days") { Again.restore(ctx, before) }
                    }, modifier = Modifier.padding(start = 4.dp)) { Text("Got it") }
                }
            }
        }
    }
}
