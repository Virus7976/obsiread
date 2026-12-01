package app.obsiread.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.obsiread.pdf.PdfText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Shows the pages of a PDF as pictures, top to bottom, so a scan or a diagram can be looked at as it
 * was made. Each page is drawn when it comes into view and is not kept after that.
 *
 * @param file the PDF on the phone.
 * @param onClose called when the close button is tapped.
 */
@Composable
fun PdfPagesDialog(file: File, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        PdfPages(file, onClose)
    }
}

/** The page list itself, without the dialog around it. */
@Composable
private fun PdfPages(file: File, onClose: () -> Unit) {
    val count = remember(file) { PdfText.pageCount(file) }
    Surface(Modifier.fillMaxSize(), color = Color.Black) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, "Close", tint = Color.White) }
                Text(
                    if (count == 1) "1 page" else "$count pages",
                    color = Color.White, style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f),
                )
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                items(count) { i -> PdfPage(file, i + 1, Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)) }
            }
        }
    }
}

/** One page, drawn when it scrolls into view. */
@Composable
private fun PdfPage(file: File, page: Int, modifier: Modifier = Modifier) {
    val bmp by produceState<android.graphics.Bitmap?>(initialValue = null, file, page) {
        value = withContext(Dispatchers.IO) { PdfText.render(file, page) }
    }
    val got = bmp
    if (got == null) {
        // A blank page keeps the list from jumping while the page is drawn.
        Box(modifier.fillMaxWidth().height(460.dp).background(Color(0xFF101010), RoundedCornerShape(8.dp)))
    } else {
        Image(
            bitmap = got.asImageBitmap(),
            contentDescription = "Page $page",
            contentScale = ContentScale.FillWidth,
            modifier = modifier.background(Color.White, RoundedCornerShape(8.dp)),
        )
    }
}
