package app.obsiread.ui

import app.obsi.core.lock.PrivateUi
import app.obsi.core.widget.WidgetActions
import app.obsi.core.nfc.NfcScreens

import app.obsiread.web.WebReader
import app.obsiread.web.WebWords
import app.obsi.core.ui.WhatsNewAfterUpdate
import app.obsi.core.ui.ObsiOnLeave
import app.obsi.core.ui.Onboarding as ObsiOnboarding
import app.obsi.core.ui.OnboardingScreen as ObsiOnboardingScreen

import app.obsi.core.*
import app.obsi.core.data.*
import app.obsi.core.obsidian.*
import app.obsi.core.ui.*
import app.obsi.core.update.*
import app.obsi.core.link.*
import app.obsi.core.share.*

import androidx.compose.material.icons.rounded.Headphones
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.obsiread.UNDO_MS
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import app.obsiread.ObsiReadApp
import app.obsiread.data.Clipper
import app.obsiread.data.WaitingLinks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

val LocalApp = staticCompositionLocalOf<ObsiReadApp> { error("ObsiReadApp not provided") }

/** Ways to move around that any screen can use. */
class Nav(
    val openVideo: (String) -> Unit,
    /** Opens a page in the app's own browser. [note] says why, at the bottom, once. */
    val openBrowser: (url: String, note: String?) -> Unit = { _, _ -> },
    val openReview: () -> Unit = {},
    val openHighlights: () -> Unit = {},
    val openStats: () -> Unit = {},
)

val LocalNav = staticCompositionLocalOf<Nav> { error("Nav not provided") }

/** The one Undo line of the app. Home shows it above its tabs; every other screen at the bottom. */
val LocalUndoSnackbar = staticCompositionLocalOf { androidx.compose.material3.SnackbarHostState() }

sealed interface Screen {
    data object Home : Screen
    /** The first-run walk-through. */
    data object Welcome : Screen
    data class Reader(val id: String) : Screen
    data object Settings : Screen
    data object Review : Screen
    data object Highlights : Screen
    data object Stats : Screen
    data object Listen : Screen
    data class Template(val id: String) : Screen
    data class Browser(val url: String, val note: String? = null) : Screen
}

/**
 * The open screens as text, so the stack comes back after Android closed the app in the background.
 * Each screen is a kind and its one value, split by a tab.
 */
private val ScreenStackSaver = androidx.compose.runtime.saveable.listSaver<androidx.compose.runtime.snapshots.SnapshotStateList<Screen>, String>(
    save = { list ->
        list.map { s ->
            when (s) {
                Screen.Home -> "home"
                Screen.Welcome -> "welcome"
                is Screen.Reader -> "reader\t" + s.id
                Screen.Settings -> "settings"
                Screen.Review -> "review"
                Screen.Highlights -> "highlights"
                Screen.Stats -> "stats"
                Screen.Listen -> "listen"
                is Screen.Template -> "template\t" + s.id
                is Screen.Browser -> "browser\t" + s.url + "\t" + s.note.orEmpty()
            }
        }
    },
    restore = { saved ->
        val screens = saved.mapNotNull { line ->
            val p = line.split('\t')
            when (p[0]) {
                "home" -> Screen.Home
                "welcome" -> Screen.Welcome
                "reader" -> p.getOrNull(1)?.let { Screen.Reader(it) }
                "settings" -> Screen.Settings
                "review" -> Screen.Review
                "highlights" -> Screen.Highlights
                "stats" -> Screen.Stats
                "listen" -> Screen.Listen
                "template" -> p.getOrNull(1)?.let { Screen.Template(it) }
                "browser" -> p.getOrNull(1)?.let { Screen.Browser(it, p.getOrNull(2)?.ifBlank { null }) }
                else -> null
            }
        }
        // Home is always underneath.
        mutableStateListOf<Screen>().apply { add(Screen.Home); addAll(screens.filter { it != Screen.Home }) }
    },
)

@Composable
fun AppRoot(app: ObsiReadApp, incomingLink: String?, onLinkConsumed: () -> Unit) {
    val settings by app.settings.state.collectAsState()
    MarginaliaTheme(settings) {
        CompositionLocalProvider(LocalApp provides app) {
            // After an update: what changed, one time.
            WhatsNewAfterUpdate()
            ObsiOnLeave()
            val stack = androidx.compose.runtime.saveable.rememberSaveable(saver = ScreenStackSaver) {
                mutableStateListOf<Screen>(Screen.Home).also { if (ObsiOnboarding.needed(app.settings.value)) it.add(Screen.Welcome) }
            }
            // The library file is read off the main thread at start. Screens wait for it, so a reader
            // brought back after the app was closed never finds an empty library and closes itself.
            val loaded by app.library.loaded.collectAsState()
            // Home stays underneath. A second Back in the same frame must not take it away too.
            fun pop() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }
            BackHandler(enabled = stack.size > 1 && stack.last() != Screen.Welcome) { pop() }
            // Each screen keeps its place while another one is on top: open tab, scroll, search box.
            val saved = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
            val ctx = androidx.compose.ui.platform.LocalContext.current
            fun toast(text: String) = android.widget.Toast.makeText(ctx, text, android.widget.Toast.LENGTH_SHORT).show()

            // The reader on top is replaced by the next video, so Back still goes home.
            fun pushReader(id: String) {
                val top = stack.last()
                if (top is Screen.Reader) { if (top.id != id) stack[stack.lastIndex] = Screen.Reader(id) }
                else stack.add(Screen.Reader(id))
            }
            // Review's place in its session, held here so opening a card's source and coming back keeps it.
            // A new session starts once Review is closed.
            var reviewSession by remember { androidx.compose.runtime.mutableStateOf(ReviewSessionState()) }
            val inReview = Screen.Review in stack
            androidx.compose.runtime.LaunchedEffect(inReview) { if (!inReview) reviewSession = ReviewSessionState() }
            val nav = remember {
                Nav(
                    openVideo = { id -> if (app.library.get(id) != null) pushReader(id) },
                    openBrowser = { url, note -> stack.add(Screen.Browser(url, note)) },
                    openReview = { if (stack.last() != Screen.Review) stack.add(Screen.Review) },
                    openHighlights = { if (stack.last() != Screen.Highlights) stack.add(Screen.Highlights) },
                    openStats = { if (stack.last() != Screen.Stats) stack.add(Screen.Stats) },
                )
            }

            // An article or book tapped in Settings › Private.
            val privateAsk by PrivateUi.opening.collectAsState()
            androidx.compose.runtime.LaunchedEffect(privateAsk) {
                val p = privateAsk ?: return@LaunchedEffect
                PrivateUi.opening.value = null
                nav.openVideo(p.id)
            }
            // An article another Obsi app asked to open.
            val openItem by app.openItem.collectAsState()
            androidx.compose.runtime.LaunchedEffect(openItem) {
                val (id, at) = openItem ?: return@LaunchedEffect
                app.openItem.value = null
                if (at >= 0) app.pendingSeek.value = id to at
                nav.openVideo(id)
            }

            // A page shared from a browser. It is read in the background and opens when it is ready,
            // whatever screen is open. If it fails, the reason shows. It is read on the app's own scope, so
            // leaving the app while it loads never drops it. With no internet it is saved at once as
            // "Waiting for internet" and read when the phone is online (WaitingLinks).
            androidx.compose.runtime.LaunchedEffect(incomingLink) {
                val link = incomingLink ?: return@LaunchedEffect
                onLinkConsumed()
                if (!WaitingLinks.online(app) && app.library.get(Clipper.idFor(link)) == null) {
                    WaitingLinks.save(app, link)
                    toast("No internet. It is in your library and is read when you are online.")
                    return@LaunchedEffect
                }
                app.appScope.launch {
                    val got = runCatching { app.addFromUrl(link) }
                    withContext(Dispatchers.Main) {
                        got.onSuccess { id -> nav.openVideo(id) }
                            .onFailure { e ->
                                when {
                                    e is kotlinx.coroutines.CancellationException -> Unit
                                    e is WebReader.Check -> nav.openBrowser(link, CHECK_NOTE)
                                    // The connection went while it loaded: it waits for the internet.
                                    WebWords.offline(e) && !WaitingLinks.online(app) -> {
                                        WaitingLinks.save(app, link)
                                        toast("No internet. It is in your library and is read when you are online.")
                                    }
                                    // Online, but the address leads nowhere: the browser cannot show it either.
                                    WebWords.offline(e) -> toast(HttpWords.error(e, "Could not read that page."))
                                    else -> nav.openBrowser(link, HttpWords.error(e, "Could not read it by itself."))
                                }
                            }
                    }
                }
            }
            // Links still waiting for the internet from before: listen for the network again.
            androidx.compose.runtime.LaunchedEffect(Unit) { app.appScope.launch { WaitingLinks.resume(app) } }
            // The Continue widget's Add or Search: Home opens the sheet, so go back to Home first.
            val widgetAsk by WidgetActions.asked.collectAsState()
            androidx.compose.runtime.LaunchedEffect(widgetAsk) {
                if (widgetAsk != null) while (stack.size > 1 && stack.last() != Screen.Welcome) stack.removeAt(stack.lastIndex)
            }
            CompositionLocalProvider(LocalNav provides nav) {
            // The daily reminder opens Review.
            val wantReview by app.openReview.collectAsState()
            androidx.compose.runtime.LaunchedEffect(wantReview) {
                if (wantReview) { app.openReview.value = false; nav.openReview() }
            }
            // An NFC tag asked for one of ObsiRead's screens.
            val nfcAsk by NfcScreens.ask.collectAsState()
            androidx.compose.runtime.LaunchedEffect(nfcAsk) {
                val k = nfcAsk ?: return@LaunchedEffect
                NfcScreens.ask.value = null
                when (k) {
                    "highlights" -> nav.openHighlights()
                    "stats" -> nav.openStats()
                    "review" -> nav.openReview()
                    "listen" -> { if (stack.last() != Screen.Listen) stack.add(Screen.Listen) }
                }
            }
            val spring = LocalSpring.current

            // Self-healing: when a new release is found (for example a playback fix), say so right away.
            val update by app.updates.state.collectAsState()
            var later by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf<String?>(null) }
            // A skipped version does not pop up. Settings still shows it.
            (update as? app.obsi.core.update.UpdateState.Available)?.takeIf { !it.skipped }?.info?.let { info ->
                if (later != info.version) UpdateSheet(
                    info,
                    onInstall = { later = info.version; app.updates.installFlow(info) },
                    onLater = { later = info.version },
                    onSkip = { later = info.version; app.updates.ignore(info) },
                )
            }

            // Undo, over every screen: removing an article from the reader shows it on the screen below.
            val undoSnackbar = remember { androidx.compose.material3.SnackbarHostState() }
            androidx.compose.runtime.LaunchedEffect(Unit) {
                app.undoable.collect { u ->
                    if (u == null) return@collect
                    app.undoable.value = null
                    // Undo is offered a little less long than the removal waits, so a late tap never finds the files gone.
                    val left = UNDO_MS - 1_000 - (System.currentTimeMillis() - u.at)
                    if (left < 1_500) return@collect
                    launch {
                        undoSnackbar.currentSnackbarData?.dismiss()
                        val r = kotlinx.coroutines.withTimeoutOrNull(left) {
                            undoSnackbar.showSnackbar(u.said, actionLabel = "Undo", duration = androidx.compose.material3.SnackbarDuration.Indefinite)
                        }
                        if (r == null) undoSnackbar.currentSnackbarData?.dismiss()
                        if (r == androidx.compose.material3.SnackbarResult.ActionPerformed) u.undo()
                    }
                }
            }

            CompositionLocalProvider(LocalUndoSnackbar provides undoSnackbar) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                if (!loaded) return@Surface
                AnimatedContent(
                    targetState = stack.last(),
                    // Like an iPhone: a new screen slides in over the old one from the right edge, and the old one
                    // drifts a little to the left under it. Back is the same in reverse. Nothing scales and nothing
                    // fades out from under you, so the page you are looking at stays solid the whole way.
                    transitionSpec = {
                        val deeper = depth(targetState) >= depth(initialState)
                        val move = androidx.compose.animation.core.tween<androidx.compose.ui.unit.IntOffset>(380, easing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0.9f, 0.1f, 1f))
                        if (deeper) {
                            (slideInHorizontally(move) { it } togetherWith slideOutHorizontally(move) { -it / 4 })
                                .apply { targetContentZIndex = 1f }
                        } else {
                            (slideInHorizontally(move) { -it / 4 } togetherWith slideOutHorizontally(move) { it })
                                .apply { targetContentZIndex = -1f }
                        }
                    },
                    label = "screens",
                ) { screen ->
                    // Each screen is solid, so the one underneath never shows through while they slide.
                    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    saved.SaveableStateProvider(screen.toString()) {
                    when (screen) {
                        Screen.Welcome -> ObsiOnboardingScreen(pitch = "Read articles from the web without the clutter. Highlight what matters, and save it to your Obsidian vault.", steps = emptyList(), onDone = { stack.remove(Screen.Welcome) })
                        Screen.Home -> HomeScreen(
                            onOpen = nav.openVideo,
                            onSettings = { stack.add(Screen.Settings) },
                        )
                        // The reader also goes back by itself when its video is removed, so it checks that it is on top.
                        is Screen.Reader -> ReaderScreen(screen.id, onBack = { if (stack.last() == screen) pop() })
                        Screen.Settings -> SettingsScreen(
                            onBack = { pop() },
                            onEditTemplate = { stack.add(Screen.Template(it)) },
                            appPages = listOf(SettingsEntry("listen", "Read aloud", "Voice, speed, offline audio", androidx.compose.material.icons.Icons.Rounded.Headphones, rememberListenValue())),
                            onAppPage = { if (it == "listen") stack.add(Screen.Listen) },
                        )
                        Screen.Listen -> ListenSettingsScreen(onBack = { pop() })
                        is Screen.Template -> TemplateEditorScreen(screen.id, onBack = { pop() })
                        // When the page is read, the reader takes the browser's place, so Back goes home.
                        is Screen.Browser -> BrowserScreen(screen.url, screen.note, onBack = { pop() }, onRead = { id ->
                            if (stack.last() == screen) stack[stack.lastIndex] = Screen.Reader(id)
                        })
                        Screen.Review -> ReviewScreen(onBack = { pop() }, session = reviewSession)
                        Screen.Highlights -> HighlightsScreen(onBack = { pop() })
                        Screen.Stats -> StatsScreen(onBack = { pop() })
                    }
                    }
                    }
                }
            }
            // Home shows Undo above its tabs; every other screen here.
            if (stack.last() != Screen.Home) androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
                androidx.compose.material3.SnackbarHost(
                    undoSnackbar,
                    Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 16.dp),
                ) { ObsiSnackbar(it) }
            }
            }
            }
            // Long jobs show as a ring round the reader's ⋮. This asks for the notification permission and says when one fails.
            JobsWatch()
        }
    }
}

private fun depth(s: Screen) = when (s) {
    Screen.Welcome -> 3
    Screen.Home -> 0
    is Screen.Reader -> 1
    Screen.Settings -> 1
    Screen.Review -> 1
    Screen.Highlights -> 1
    Screen.Stats -> 1
    Screen.Listen -> 2
    is Screen.Template -> 2
    is Screen.Browser -> 1
}

/** A new version is ready: what changed, drawn as the notes are written, then Install or Not now. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun UpdateSheet(info: app.obsi.core.update.UpdateInfo, onInstall: () -> Unit, onLater: () -> Unit, onSkip: () -> Unit) {
    val sheet = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = false)
    SmoothSheet(onDismissRequest = onLater, sheetState = sheet) {
        androidx.compose.foundation.layout.Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = Space.l).padding(bottom = Space.l),
        ) {
            SheetHeader("Update ready", info.version)
            androidx.compose.foundation.layout.Box(
                Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = Space.xs, vertical = Space.s),
            ) {
                MarkdownText(info.notes.trim().ifBlank { "A new version is ready." })
            }
            androidx.compose.foundation.layout.Spacer(Modifier.height(Space.m))
            PillButton("Install", onInstall)
            androidx.compose.foundation.layout.Spacer(Modifier.height(Space.s))
            PillButton("Not now", onLater, tone = PillTone.Quiet)
            androidx.compose.material3.Text(
                "Skip this version",
                Modifier.fillMaxWidth().padding(top = Space.s).clip(androidx.compose.foundation.shape.CircleShape)
                    .clickable(onClick = onSkip).padding(vertical = Space.m),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}
