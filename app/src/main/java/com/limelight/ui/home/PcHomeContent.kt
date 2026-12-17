package com.limelight.ui.home

import android.app.Activity
import android.database.DataSetObserver
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.limelight.PcView
import com.limelight.R
import com.limelight.grid.PcGridAdapter
import com.limelight.nvstream.http.ComputerDetails
import com.limelight.nvstream.http.PairingManager.PairState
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
                    val surface = MaterialTheme.colorScheme.surface.toArgb()
                    val lightBars = !isSystemInDarkTheme() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                    SideEffect {
                        activity.findViewById<android.view.View>(android.R.id.content).setBackgroundColor(surface)
                        val window = activity.window
                        WindowCompat.getInsetsController(window, window.decorView).apply {
                            isAppearanceLightStatusBars = lightBars
                            isAppearanceLightNavigationBars = lightBars
                        }
                    }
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
        containerColor = MaterialTheme.colorScheme.surface,
        // PcView's root already applies top/horizontal tappable insets on Q and later.
        contentWindowInsets = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)
        } else {
            WindowInsets(0)
        },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.app_label),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    IconButton(onClick = actions::onHelp) {
                        Icon(painterResource(R.drawable.ic_help), stringResource(R.string.help))
                    }
                    IconButton(onClick = actions::onSettings) {
                        Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.pc_home_settings))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                windowInsets = WindowInsets(0),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 306.dp),
                modifier = Modifier.widthIn(max = 1040.dp).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    HostsHeading(actions::onAdd)
                }
                if (hosts.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) { EmptyHosts() }
                } else {
                    items(hosts, key = Host::uuid) { HostCard(it, actions) }
                }
            }
        }
    }
}

@Composable
private fun HostsHeading(onAdd: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stringResource(R.string.pc_home_title),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                stringResource(R.string.pc_home_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(
            onClick = onAdd,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Icon(painterResource(R.drawable.ic_add), null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.pc_home_add))
        }
    }
}

@Composable
private fun EmptyHosts() {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                Text(
                    stringResource(R.string.pc_home_scanning),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            Text(stringResource(R.string.pc_home_discovery_hint), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun HostCard(host: Host, actions: PcHomeContent.Actions) {
    var expanded by remember { mutableStateOf(false) }
    val online = host.state == ComputerDetails.State.ONLINE
    val colors = MaterialTheme.colorScheme
    val stateText = stringResource(
        when (host.state) {
            ComputerDetails.State.ONLINE -> if (host.paired) R.string.pcview_menu_header_online else R.string.pc_home_unpaired
            ComputerDetails.State.OFFLINE -> R.string.pcview_menu_header_offline
            else -> R.string.pcview_menu_header_unknown
        },
    )
    val open = { if (online) actions.onOpen(host.uuid) else expanded = true }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerHigh),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f).heightIn(min = 88.dp).clickable(onClick = open).padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(44.dp).background(
                        if (online) colors.primaryContainer else colors.surfaceContainerHighest,
                        RoundedCornerShape(15.dp),
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_computer),
                        null,
                        modifier = Modifier.size(22.dp),
                        tint = if (online) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        host.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (online) colors.tertiaryContainer else colors.surfaceContainerHighest,
                        contentColor = if (online) colors.onTertiaryContainer else colors.onSurfaceVariant,
                    ) {
                        Text(
                            stateText,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Box(Modifier.padding(end = 8.dp)) {
                IconButton(onClick = { expanded = true }) {
                    Icon(
                        painterResource(R.drawable.pc_home_more),
                        contentDescription = stringResource(R.string.pc_home_manage, host.name),
                        modifier = Modifier.size(24.dp),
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
        }
    }
}
