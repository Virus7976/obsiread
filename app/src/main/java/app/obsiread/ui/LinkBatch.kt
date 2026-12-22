package app.obsiread.ui

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Several links shared at once, while they are being saved: how many are done of how many. Home shows it as a
 * ring on its Add button, so the work sits on the control that owns it, not in a toast. Null when nothing runs.
 */
object LinkBatch {
    data class Progress(val done: Int, val total: Int) {
        val fraction: Float get() = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f
    }

    private val _progress = MutableStateFlow<Progress?>(null)
    val progress: StateFlow<Progress?> = _progress.asStateFlow()

    fun start(total: Int) { _progress.value = Progress(0, total) }
    fun step(done: Int) { _progress.value = _progress.value?.copy(done = done) }
    fun end() { _progress.value = null }
}
