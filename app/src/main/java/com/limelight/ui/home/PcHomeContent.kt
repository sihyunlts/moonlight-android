package com.limelight.ui.home

import android.app.Activity
import android.database.DataSetObserver
import androidx.annotation.StringRes
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.limelight.PcView
import com.limelight.R
import com.limelight.grid.PcGridAdapter
import com.limelight.nvstream.http.ComputerDetails
import com.limelight.nvstream.http.PairingManager.PairState
import com.limelight.ui.theme.RemoteNavigation
import com.limelight.ui.theme.RemoteTheme

object PcHomeContent {
    interface Actions {
        fun onSettings()
        fun onAdd()
        fun onHelp()
        fun onOpen(uuid: String)
        fun menuFor(uuid: String): List<MenuAction>
        fun onMenuAction(uuid: String, actionId: Int)
    }

    data class MenuAction(val id: Int, @StringRes val labelRes: Int)

    @JvmStatic
    fun create(activity: Activity, adapter: PcGridAdapter, actions: Actions): ComposeView =
        ComposeView(activity).apply {
            setContent {
                RemoteTheme {
                    HomeScreen(rememberHosts(adapter), actions)
                }
            }
        }
}

private data class Host(
    val uuid: String,
    val name: String,
    val state: ComputerDetails.State,
    val paired: Boolean,
    val runningGameId: Int,
    val nvidiaServer: Boolean,
)

private fun snapshotHosts(adapter: PcGridAdapter): List<Host> =
    List(adapter.count) { index ->
        val details = (adapter.getItem(index) as PcView.ComputerObject).details
        Host(
            details.uuid,
            details.name,
            details.state,
            details.pairState == PairState.PAIRED,
            details.runningGameId,
            details.nvidiaServer,
        )
    }

@Composable
private fun rememberHosts(adapter: PcGridAdapter): List<Host> {
    var hosts by remember(adapter) { mutableStateOf(snapshotHosts(adapter)) }
    DisposableEffect(adapter) {
        val observer = object : DataSetObserver() {
            override fun onChanged() {
                hosts = snapshotHosts(adapter)
            }
            override fun onInvalidated() {
                hosts = emptyList()
            }
        }
        adapter.registerDataSetObserver(observer)
        hosts = snapshotHosts(adapter)
        onDispose { adapter.unregisterDataSetObserver(observer) }
    }
    return hosts
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(hosts: List<Host>, actions: PcHomeContent.Actions) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                actions = {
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
                },
            )
        },
        bottomBar = {
            RemoteNavigation(settingsSelected = false, onDevices = {}, onSettings = actions::onSettings)
        },
    ) { innerPadding ->
        if (hosts.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator()
                    Text(
                        stringResource(R.string.searching_pc),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 160.dp),
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(hosts, key = Host::uuid) { HostCard(it, actions) }
            }
        }
    }
}

@Composable
private fun HostCard(host: Host, actions: PcHomeContent.Actions) {
    var expanded by remember { mutableStateOf(false) }
    val online = host.state == ComputerDetails.State.ONLINE

    Box {
        Card(
            modifier = Modifier.fillMaxWidth().combinedClickable(
                onClick = { if (online) actions.onOpen(host.uuid) else expanded = true },
                onLongClick = { expanded = true },
                onLongClickLabel = stringResource(R.string.pc_home_manage, host.name),
            ),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.size(80.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(R.drawable.ic_computer),
                        null,
                        modifier = Modifier.fillMaxSize().alpha(if (online) 1f else 0.4f),
                    )
                    if (host.state == ComputerDetails.State.UNKNOWN) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    } else if (!online || !host.paired) {
                        Icon(
                            painterResource(if (online) R.drawable.ic_lock else R.drawable.ic_pc_offline),
                            stringResource(if (online) R.string.pcview_menu_pair_pc else R.string.pcview_menu_header_offline),
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
                Text(
                    host.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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
}
