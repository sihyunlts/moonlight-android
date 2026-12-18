package com.limelight.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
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
    val colors = if (dark) NavigationBarItemDefaults.colors(
        selectedIconColor = remoteTextColor(),
        selectedTextColor = remoteTextColor(),
        // Clock's selected pill is a much darker accent than the selected icon.
        indicatorColor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Color(LocalContext.current.getColor(android.R.color.system_accent1_700))
        } else {
            lerp(MaterialTheme.colorScheme.primary, remotePageColor(), .62f)
        },
        unselectedIconColor = remoteMutedTextColor(),
        unselectedTextColor = remoteMutedTextColor(),
    ) else NavigationBarItemDefaults.colors()
    val bottomInset = NavigationBarDefaults.windowInsets.asPaddingValues().calculateBottomPadding()
    val barHeight = if (LocalDensity.current.fontScale > 1.15f) 80.dp else 64.dp
    NavigationBar(
        modifier = Modifier.heightIn(max = barHeight + bottomInset),
        // Pixel Clock separates the dark navigation surface from the body.
        // Continue this surface through the transparent gesture inset.
        containerColor = if (dark) MaterialTheme.colorScheme.surfaceContainerLow else remotePageColor(),
        tonalElevation = 0.dp,
    ) {
        NavigationBarItem(
            selected = !settingsSelected,
            colors = colors,
            onClick = onDevices,
            icon = { Icon(painterResource(R.drawable.ic_remote_tab_devices), contentDescription = null) },
            label = { Text(stringResource(R.string.remote_navigation_devices)) },
        )
        NavigationBarItem(
            selected = settingsSelected,
            colors = colors,
            onClick = onSettings,
            icon = { Icon(painterResource(R.drawable.ic_remote_tab_settings), contentDescription = null) },
            label = { Text(stringResource(R.string.desktop_settings_title)) },
        )
    }
}
