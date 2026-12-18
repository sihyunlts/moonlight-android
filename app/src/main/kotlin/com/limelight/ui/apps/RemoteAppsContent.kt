package com.limelight.ui.apps

import android.app.Activity
import android.database.DataSetObserver
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.limelight.AppView
import com.limelight.R
import com.limelight.grid.AppGridAdapter
import com.limelight.ui.theme.RemoteDialogHost
import com.limelight.ui.theme.RemoteDialogs
import com.limelight.ui.theme.RemoteScaffold
import com.limelight.ui.theme.RemoteTopAppBar
import com.limelight.ui.theme.RemoteTheme
import com.limelight.ui.theme.remoteRowColors
import com.limelight.ui.theme.remoteRowShape
import com.limelight.utils.HelpLauncher
import java.util.Locale

class RemoteAppsContent(
    activity: Activity,
    computerName: String?,
    showHidden: Boolean,
    actions: Actions,
    dialogs: RemoteDialogs,
) {
    interface Actions {
        fun openApp(id: Int): Boolean
        fun menuFor(id: Int): List<MenuAction>
        fun onMenuAction(id: Int, actionId: Int)
    }

    data class MenuAction(val id: Int, @param:StringRes val labelRes: Int)

    private var adapter by mutableStateOf<AppGridAdapter?>(null)
    private var loaded by mutableStateOf(false)

    val view: ComposeView = ComposeView(activity).apply {
        id = R.id.remote_apps_compose_view
        setContent {
            RemoteTheme {
                AppsScreen(computerName, showHidden, rememberEntries(adapter), loaded && adapter != null, actions, activity::finish)
                RemoteDialogHost(dialogs) { HelpLauncher.launchTroubleshooting(activity) }
            }
        }
    }

    fun bindAdapter(adapter: AppGridAdapter) {
        this.adapter = adapter
    }

    fun markLoaded() {
        loaded = true
    }
}

private data class Entry(val id: Int, val title: String, val running: Boolean, val hidden: Boolean)

private fun readEntries(adapter: AppGridAdapter?): List<Entry> {
    if (adapter == null) return emptyList()
    return List(adapter.count) { index ->
        val item = adapter.getItem(index) as AppView.AppObject
        Entry(item.app.appId, item.app.appName, item.isRunning, item.isHidden)
    }
}

@Composable
private fun rememberEntries(adapter: AppGridAdapter?): List<Entry> {
    var entries by remember(adapter) { mutableStateOf(readEntries(adapter)) }
    DisposableEffect(adapter) {
        val observer = object : DataSetObserver() {
            override fun onChanged() { entries = readEntries(adapter) }
            override fun onInvalidated() { entries = emptyList() }
        }
        adapter?.registerDataSetObserver(observer)
        entries = readEntries(adapter)
        onDispose { adapter?.unregisterDataSetObserver(observer) }
    }
    return entries
}

private val desktopNames = setOf("desktop", "remote desktop", "macos desktop", "데스크톱", "원격 데스크톱")

@Composable
private fun AppsScreen(
    computerName: String?,
    showHidden: Boolean,
    entries: List<Entry>,
    loaded: Boolean,
    actions: RemoteAppsContent.Actions,
    onBack: () -> Unit,
) {
    val desktop = entries.firstOrNull { !it.hidden && it.title.trim().lowercase(Locale.ROOT) in desktopNames }
    val otherApps = entries.filter { it.id != desktop?.id }
    RemoteScaffold(
        topBar = {
            RemoteTopAppBar(
                title = {
                    Text(
                        computerName ?: stringResource(R.string.remote_apps_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_desktop_settings_back), stringResource(R.string.remote_navigate_up))
                    }
                },
            )
        },
    ) { insets ->
        Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (desktop != null) {
                    item(key = desktop.id) { AppEntry(desktop, actions, desktop = true) }
                }
                if (otherApps.isNotEmpty()) {
                    item {
                        Text(
                            stringResource(if (showHidden) R.string.remote_apps_all_title else R.string.remote_apps_title),
                            modifier = Modifier.padding(start = 8.dp, top = 16.dp, bottom = 8.dp)
                                .semantics { heading() },
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                    itemsIndexed(otherApps, key = { _, entry -> entry.id }) { index, entry ->
                        AppEntry(entry, actions, first = index == 0, last = index == otherApps.lastIndex)
                    }
                } else if (loaded && desktop == null) {
                    item {
                        Text(stringResource(R.string.remote_apps_empty), Modifier.padding(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AppEntry(
    entry: Entry,
    actions: RemoteAppsContent.Actions,
    desktop: Boolean = false,
    first: Boolean = true,
    last: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }
    val open = { if (!actions.openApp(entry.id)) expanded = true }
    val status = when {
        entry.running -> R.string.remote_apps_active
        entry.hidden -> R.string.remote_apps_hidden
        else -> null
    }
    val segment = Modifier.heightIn(min = 72.dp).clip(remoteRowShape(first, last))
    if (desktop) {
        ListItem(
            modifier = segment,
            colors = remoteRowColors(),
            headlineContent = {
                Button(onClick = open) { Text(stringResource(R.string.remote_apps_open_desktop)) }
            },
            supportingContent = status?.let { { Text(stringResource(it)) } },
            trailingContent = { AppMenu(entry, actions, expanded) { expanded = it } },
        )
    } else {
        ListItem(
            headlineContent = { Text(entry.title) },
            modifier = segment.clickable(onClick = open),
            colors = remoteRowColors(),
            supportingContent = status?.let { { Text(stringResource(it)) } },
            trailingContent = { AppMenu(entry, actions, expanded) { expanded = it } },
        )
    }
}

@Composable
private fun AppMenu(entry: Entry, actions: RemoteAppsContent.Actions, expanded: Boolean, setExpanded: (Boolean) -> Unit) {
    Box {
        IconButton(onClick = { setExpanded(true) }) {
            Icon(painterResource(R.drawable.pc_home_more), stringResource(R.string.pc_home_manage, entry.title))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { setExpanded(false) }) {
            actions.menuFor(entry.id).forEach { action ->
                DropdownMenuItem(
                    text = { Text(stringResource(action.labelRes)) },
                    onClick = {
                        setExpanded(false)
                        actions.onMenuAction(entry.id, action.id)
                    },
                )
            }
        }
    }
}
