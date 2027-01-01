package app.obsiread.ui

import app.obsi.core.*
import app.obsi.core.data.*
import app.obsi.core.obsidian.*
import app.obsi.core.ui.*
import app.obsi.core.update.*
import app.obsi.core.link.*
import app.obsi.core.share.*

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import app.obsiread.ObsiReadApp
import app.obsiread.data.ArticleMeta
import coil3.compose.AsyncImage

/**
 * An article's picture. A page with no picture gets a quiet tile with the first letter of its site, so a
 * row never shows an empty hole. A cover hidden in Settings › Look gets that tile too, and is not downloaded;
 * [alwaysShow] is for a form where you pick the picture.
 */
@Composable
fun ArticleThumb(
    model: ArticleMeta,
    contentDescription: String?,
    contentScale: ContentScale = ContentScale.Crop,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
    alwaysShow: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val hidden = !alwaysShow && rememberCoverHidden(model)
    Box(modifier.background(scheme.surfaceContainerHigh).alpha(alpha), contentAlignment = Alignment.Center) {
        val letter = (model.siteName.ifBlank { model.host }.ifBlank { model.title }).trim().firstOrNull()?.uppercaseChar()?.toString() ?: ""
        Text(letter, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold), color = scheme.onSurfaceVariant.copy(alpha = 0.7f))
        if (model.thumb.isNotBlank() && !hidden) AsyncImage(model.thumb, contentDescription, contentScale = contentScale, modifier = Modifier.fillMaxSize())
    }
}

/** True when Settings › Look › Hide covers hides [model]'s cover. Changes as the setting does. */
@Composable
fun rememberCoverHidden(model: ArticleMeta): Boolean {
    // From the context, not LocalApp: a thumb also shows in sheets that may sit outside the app's screens.
    val app = LocalContext.current.applicationContext as? ObsiReadApp ?: return false
    val hide = app.settings.state.collectAsState().value.hideCovers
    return hide.isNotEmpty() && app.coverHidden(model, hide)
}

/** A folder's pictures from the items in it: the ones with a picture whose cover is not hidden. */
@Composable
fun shownCovers(items: List<ArticleMeta>): List<String> {
    val withPicture = items.filter { it.image.isNotBlank() }
    val app = LocalContext.current.applicationContext as? ObsiReadApp ?: return withPicture.map { it.image }
    val hide = app.settings.state.collectAsState().value.hideCovers
    return withPicture.filter { hide.isEmpty() || !app.coverHidden(it, hide) }.map { it.image }
}
