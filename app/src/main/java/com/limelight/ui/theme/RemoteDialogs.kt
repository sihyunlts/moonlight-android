package com.limelight.ui.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.limelight.R

/** Dialog state for activities that already have a Compose/Material window. Main thread only. */
class RemoteDialogs {
    interface Owner {
        fun getRemoteDialogs(): RemoteDialogs?
    }

    data class Prompt(
        val title: String?,
        val message: String,
        val confirm: String? = null,
        val dismiss: String? = null,
        val onConfirm: Runnable? = null,
        val onDismiss: Runnable? = null,
        val showHelp: Boolean = false,
        val cancelable: Boolean = false,
        val progressKey: Any? = null,
    )

    private val prompts = mutableStateListOf<Prompt>()
    internal val current: Prompt? get() = prompts.lastOrNull()

    fun add(prompt: Prompt) {
        prompts.add(prompt)
    }

    fun showMessage(title: String, message: String, onDismiss: Runnable) {
        add(Prompt(title, message, onConfirm = onDismiss, showHelp = true))
    }

    fun showConfirmation(title: String?, message: String, confirm: String, dismiss: String,
                         onConfirm: Runnable?, onDismiss: Runnable?) {
        add(Prompt(title, message, confirm, dismiss, onConfirm, onDismiss, cancelable = true))
    }

    fun showProgress(key: Any, title: String, message: String, onCancel: Runnable?) {
        add(Prompt(title, message, cancelable = onCancel != null, onDismiss = onCancel, progressKey = key))
    }

    fun updateProgress(key: Any, message: String) {
        val index = prompts.indexOfLast { it.progressKey === key }
        if (index >= 0) prompts[index] = prompts[index].copy(message = message)
    }

    fun removeProgress(key: Any) {
        prompts.removeAll { it.progressKey === key }
    }

    fun clear() {
        prompts.clear()
    }

    internal fun remove(prompt: Prompt) {
        prompts.removeAll { it === prompt }
    }

    companion object {
        @JvmStatic
        fun from(owner: Any): RemoteDialogs? = (owner as? Owner)?.getRemoteDialogs()
    }
}

@Composable
fun RemoteDialogHost(dialogs: RemoteDialogs, onHelp: () -> Unit) {
    val prompt = dialogs.current ?: return
    val progress = prompt.progressKey != null
    val close = { dialogs.remove(prompt) }
    AlertDialog(
        titleContentColor = remoteTextColor(),
        textContentColor = remoteMutedTextColor(),
        onDismissRequest = {
            if (prompt.cancelable) {
                close()
                if (progress) prompt.onDismiss?.run()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = prompt.cancelable,
            dismissOnClickOutside = prompt.cancelable && !progress,
        ),
        title = prompt.title?.let { title -> { Text(title) } },
        text = {
            if (progress) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator()
                    Text(prompt.message)
                }
            } else {
                Text(
                    prompt.message,
                    modifier = Modifier.heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                )
            }
        },
        confirmButton = {
            if (!progress) {
                TextButton(onClick = { close(); prompt.onConfirm?.run() }) {
                    Text(prompt.confirm ?: stringResource(android.R.string.ok))
                }
            }
        },
        dismissButton = when {
            prompt.showHelp -> {
                {
                    TextButton(onClick = { close(); prompt.onConfirm?.run(); onHelp() }) {
                        Text(stringResource(R.string.help))
                    }
                }
            }
            prompt.dismiss != null -> {
                {
                    TextButton(onClick = { close(); prompt.onDismiss?.run() }) { Text(prompt.dismiss) }
                }
            }
            else -> null
        },
    )
}
