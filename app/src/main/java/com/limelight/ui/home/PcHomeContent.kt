package com.limelight.ui.home

import android.app.Activity
import android.database.DataSetObserver
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.limelight.PcView
import com.limelight.R
import com.limelight.grid.PcGridAdapter
import com.limelight.nvstream.http.ComputerDetails
import com.limelight.nvstream.http.PairingManager.PairState
import com.limelight.preferences.PreferenceConfiguration
import com.limelight.preferences.SettingsContent
import com.limelight.preferences.StreamSettings
import com.limelight.ui.theme.RemoteDialogs
import com.limelight.ui.theme.RemoteDialogHost
import com.limelight.ui.theme.RemoteNavigation
import com.limelight.ui.theme.RemoteScaffold
import com.limelight.ui.theme.RemoteTopAppBar
import com.limelight.ui.theme.RemoteTheme
import com.limelight.ui.theme.remoteRowColors
import com.limelight.ui.theme.remoteMutedTextColor
import com.limelight.ui.theme.remoteRowColor
import com.limelight.utils.HelpLauncher

object PcHomeContent {
    interface Actions {
        fun onAdd()
        fun onHelp()
        fun onOpen(uuid: String)
        fun menuFor(uuid: String): List<MenuAction>
        fun onMenuAction(uuid: String, actionId: Int)
    }

    data class MenuAction(val id: Int, @param:StringRes val labelRes: Int)

    @JvmStatic
    fun create(activity: Activity, adapter: PcGridAdapter, actions: Actions, dialogs: RemoteDialogs): ComposeView =
        ComposeView(activity).apply {
            id = R.id.home_compose_view
            setContent {
                RemoteTheme {
                    RemoteHome(activity, rememberDeviceList(adapter), actions)
                    RemoteDialogHost(dialogs) { HelpLauncher.launchTroubleshooting(activity) }
                }
            }
        }
}

private data class Host(
    val uuid: String,
    val name: String,
    val state: ComputerDetails.State,
    val paired: Boolean,
)

private fun snapshotHosts(adapter: PcGridAdapter): List<Host> =
    List(adapter.count) { index ->
        val details = (adapter.getItem(index) as PcView.ComputerObject).details
        Host(
            details.uuid,
            details.name,
            details.state,
            details.pairState == PairState.PAIRED,
        )
    }

private data class DeviceListState(val hosts: List<Host>, val initialHostsLoaded: Boolean)

private fun snapshotDeviceList(adapter: PcGridAdapter) =
    DeviceListState(snapshotHosts(adapter), adapter.isInitialHostsLoaded)

@Composable
private fun rememberDeviceList(adapter: PcGridAdapter): DeviceListState {
    var deviceList by remember(adapter) { mutableStateOf(snapshotDeviceList(adapter)) }
    DisposableEffect(adapter) {
        val observer = object : DataSetObserver() {
            override fun onChanged() {
                deviceList = snapshotDeviceList(adapter)
            }
            override fun onInvalidated() {
                deviceList = DeviceListState(emptyList(), initialHostsLoaded = false)
            }
        }
        adapter.registerDataSetObserver(observer)
        deviceList = snapshotDeviceList(adapter)
        onDispose { adapter.unregisterDataSetObserver(observer) }
    }
    return deviceList
}

@Composable
private fun RemoteHome(activity: Activity, devices: DeviceListState, actions: PcHomeContent.Actions) {
    var settingsSelected by rememberSaveable { mutableStateOf(false) }
    val savedTabs = rememberSaveableStateHolder()
    var previousLanguage by rememberSaveable {
        mutableStateOf(PreferenceConfiguration.readPreferences(activity).language)
    }
    val showDevices: () -> Unit = {
        settingsSelected = false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU &&
            previousLanguage != PreferenceConfiguration.readPreferences(activity).language
        ) {
            activity.recreate()
        }
    }
    BackHandler(enabled = settingsSelected, onBack = showDevices)

    RemoteScaffold(
        topBar = {
            RemoteTopAppBar(
                titleStartPadding = 8.dp,
                title = {
                    Text(stringResource(if (settingsSelected) R.string.desktop_settings_title else R.string.remote_home_title))
                },
                actions = {
                    if (!settingsSelected) {
                        IconButton(onClick = actions::onHelp) {
                            Icon(
                                painterResource(R.drawable.ic_help),
                                stringResource(R.string.help),
                                Modifier.size(24.dp),
                            )
                        }
                        IconButton(onClick = actions::onAdd) {
                            Icon(
                                painterResource(R.drawable.ic_add),
                                stringResource(R.string.title_add_pc),
                                Modifier.size(24.dp),
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            RemoteNavigation(settingsSelected, onDevices = showDevices, onSettings = {
                if (!settingsSelected) {
                    previousLanguage = PreferenceConfiguration.readPreferences(activity).language
                    settingsSelected = true
                }
            })
        },
    ) { innerPadding ->
        if (settingsSelected) {
            savedTabs.SaveableStateProvider("settings") {
                val configuration = LocalConfiguration.current
                var modelVersion by remember { mutableIntStateOf(0) }
                val screen = remember(configuration, modelVersion) {
                    StreamSettings.createScreen(activity) { modelVersion++ }
                }
                SettingsContent(screen, Modifier.padding(innerPadding))
            }
        } else {
            savedTabs.SaveableStateProvider("devices") {
                DeviceList(devices, actions, Modifier.padding(innerPadding))
            }
        }
    }
}

@Composable
private fun DeviceList(devices: DeviceListState, actions: PcHomeContent.Actions, modifier: Modifier) {
    if (devices.hosts.isEmpty()) {
        if (!devices.initialHostsLoaded) return
        Box(modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Row(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator()
                Text(stringResource(R.string.searching_pc), style = MaterialTheme.typography.bodyLarge)
            }
        }
    } else {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 306.dp),
                modifier = Modifier.widthIn(max = 1040.dp).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(devices.hosts, key = Host::uuid) { HostCard(it, actions) }
            }
        }
    }
}

@Composable
private fun HostCard(host: Host, actions: PcHomeContent.Actions) {
    var expanded by remember { mutableStateOf(false) }
    val online = host.state == ComputerDetails.State.ONLINE

    val status = when (host.state) {
        ComputerDetails.State.ONLINE ->
            if (host.paired) R.string.pcview_menu_header_online else R.string.pc_home_unpaired
        ComputerDetails.State.OFFLINE -> R.string.pcview_menu_header_offline
        else -> R.string.pcview_menu_header_unknown
    }
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = remoteRowColor()),
    ) {
        ListItem(
            modifier = Modifier.combinedClickable(
                onClick = { if (online) actions.onOpen(host.uuid) else expanded = true },
                onLongClick = { expanded = true },
                onLongClickLabel = stringResource(R.string.pc_home_manage, host.name),
            ),
            colors = remoteRowColors(container = Color.Transparent),
            headlineContent = {
                Text(host.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
            },
            supportingContent = { Text(stringResource(status)) },
            leadingContent = {
                Icon(
                    painterResource(R.drawable.ic_computer),
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = if (online) MaterialTheme.colorScheme.primary else remoteMutedTextColor(),
                )
            },
            trailingContent = {
                Box {
                    IconButton(onClick = { expanded = true }) {
                        Icon(
                            painterResource(R.drawable.pc_home_more),
                            contentDescription = stringResource(R.string.pc_home_manage, host.name),
                        )
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        actions.menuFor(host.uuid).forEach { action ->
                            DropdownMenuItem(
                                text = { Text(stringResource(action.labelRes)) },
                                onClick = {
                                    expanded = false
                                    actions.onMenuAction(host.uuid, action.id)
                                },
                            )
                        }
                    }
                }
            },
        )
    }
}
