package app.obsiread.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.obsi.core.ui.PdfPagesScreen
import java.io.File

/**
 * A PDF as it really looks, full screen, light or dark. The page view itself is the shared one in the
 * core, so it works the same as in ObsiLearn. Until you pick, the pages follow the app's light or dark look.
 */
@Composable
fun PdfPagesDialog(file: File, title: String, onClose: () -> Unit) {
    val app = LocalApp.current
    val settings by app.settings.state.collectAsState()
    val themeDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        PdfPagesScreen(
            file, title, dark = settings.darkPdf ?: themeDark,
            onDark = { d -> app.settings.update { it.copy(darkPdf = d) } },
            onClose = onClose,
        )
    }
}
