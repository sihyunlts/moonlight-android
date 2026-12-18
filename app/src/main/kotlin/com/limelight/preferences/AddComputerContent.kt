package com.limelight.preferences

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.limelight.R
import com.limelight.ui.theme.RemoteDialogHost
import com.limelight.ui.theme.RemoteDialogs
import com.limelight.ui.theme.RemoteTheme
import com.limelight.utils.HelpLauncher

internal object AddComputerContent {
    fun interface Submit {
        fun add(host: String)
    }

    @JvmStatic
    fun create(activity: Activity, submit: Submit, dialogs: RemoteDialogs): ComposeView = ComposeView(activity).apply {
        id = R.id.add_computer_compose_view
        setContent {
            RemoteTheme {
                AddComputerScreen(submit, activity::finish)
                RemoteDialogHost(dialogs) { HelpLauncher.launchTroubleshooting(activity) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddComputerScreen(submit: AddComputerContent.Submit, onBack: () -> Unit) {
    var address by rememberSaveable { mutableStateOf("") }
    var missingAddress by rememberSaveable { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val add = {
        val host = address.trim()
        missingAddress = host.isEmpty()
        if (!missingAddress) {
            keyboard?.hide()
            submit.add(host)
        }
    }
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.title_add_pc)) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(painterResource(R.drawable.ic_desktop_settings_back), stringResource(R.string.remote_navigate_up))
                }
            },
        )
    }) { insets ->
        Box(
            Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets).imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                Modifier.widthIn(max = 480.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.End,
            ) {
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it; missingAddress = false },
                    label = { Text(stringResource(R.string.ip_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = missingAddress,
                    supportingText = if (missingAddress) {
                        { Text(stringResource(R.string.addpc_enter_ip)) }
                    } else null,
                    keyboardOptions = KeyboardOptions(
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { add() }),
                )
                Button(onClick = add) { Text(stringResource(android.R.string.ok)) }
            }
        }
    }
}
