package com.plainsuite.plainkeep.security

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import com.plainsuite.plainkeep.domain.ClipboardTimeout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ClipboardToastState(
    val label: String,
    val remainingSeconds: Int,
    val totalSeconds: Int
)

class ClipboardSafetyManager(
    context: Context,
    private val scope: CoroutineScope
) {
    private val clipboardManager =
        context.applicationContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

    private val _toastState = MutableStateFlow<ClipboardToastState?>(null)
    val toastState: StateFlow<ClipboardToastState?> = _toastState.asStateFlow()

    private var countdownJob: Job? = null

    fun copySecret(
        text: String,
        timeout: ClipboardTimeout,
        label: String = "Copied"
    ) {
        if (text.isEmpty()) return

        val clip = ClipData.newPlainText("Plain Keep", text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        clipboardManager.setPrimaryClip(clip)

        countdownJob?.cancel()
        countdownJob = scope.launch {
            if (timeout == ClipboardTimeout.OFF) {
                _toastState.value = ClipboardToastState(
                    label = label,
                    remainingSeconds = 0,
                    totalSeconds = 0
                )
                delay(2_200L)
                _toastState.value = null
                return@launch
            }

            val total = timeout.seconds
            for (remaining in total downTo 1) {
                _toastState.value = ClipboardToastState(
                    label = label,
                    remainingSeconds = remaining,
                    totalSeconds = total
                )
                delay(1_000L)
            }
            clearClipboardNow()
            _toastState.value = null
        }
    }

    fun dismissToast() {
        _toastState.value = null
    }

    private fun clearClipboardNow() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                clipboardManager.clearPrimaryClip()
            } else {
                clipboardManager.setPrimaryClip(ClipData.newPlainText("", ""))
            }
        }
    }
}
