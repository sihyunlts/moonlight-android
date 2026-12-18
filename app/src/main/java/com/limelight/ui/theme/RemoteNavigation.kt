package com.limelight.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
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
    val dark = isSystemInDarkTheme()
    val bottomInset = NavigationBarDefaults.windowInsets.asPaddingValues().calculateBottomPadding()
    val barHeight = if (LocalDensity.current.fontScale > 1.15f) 80.dp else 64.dp
    NavigationBar(
        modifier = Modifier.heightIn(max = barHeight + bottomInset),
        // Google Clock 9.3 uses the standard Material Expressive navigation roles:
        // SurfaceContainer, SecondaryContainer indicator, and Secondary active label.
        containerColor = if (dark) MaterialTheme.colorScheme.surfaceContainer else remotePageColor(),
        tonalElevation = 0.dp,
    ) {
        NavigationBarItem(
            selected = !settingsSelected,
            onClick = onDevices,
            icon = { Icon(painterResource(R.drawable.ic_remote_tab_devices), contentDescription = null) },
            label = { Text(stringResource(R.string.remote_navigation_devices), style = MaterialTheme.typography.labelMedium) },
        )
        NavigationBarItem(
            selected = settingsSelected,
            onClick = onSettings,
            icon = { Icon(painterResource(R.drawable.ic_remote_tab_settings), contentDescription = null) },
            label = { Text(stringResource(R.string.desktop_settings_title), style = MaterialTheme.typography.labelMedium) },
        )
    }
}
