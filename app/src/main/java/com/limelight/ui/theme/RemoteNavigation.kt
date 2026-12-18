package com.limelight.ui.theme

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.limelight.R

@Composable
fun RemoteNavigation(
    settingsSelected: Boolean,
    onDevices: () -> Unit,
    onSettings: () -> Unit,
) {
    NavigationBar(
        // The tab bar is app navigation, but its surface can continue into the
        // transparent system navigation area without a separate tonal strip.
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
    ) {
        NavigationBarItem(
            selected = !settingsSelected,
            onClick = onDevices,
            icon = { Icon(painterResource(R.drawable.ic_remote_tab_devices), contentDescription = null) },
            label = { Text(stringResource(R.string.remote_navigation_devices)) },
        )
        NavigationBarItem(
            selected = settingsSelected,
            onClick = onSettings,
            icon = { Icon(painterResource(R.drawable.ic_remote_tab_settings), contentDescription = null) },
            label = { Text(stringResource(R.string.desktop_settings_title)) },
        )
    }
}
