package com.limelight.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Google Clock 9.3's Gastown theme uses Surface for the dark page and app bar.
@Composable
internal fun remotePageColor(): Color {
    val colors = MaterialTheme.colorScheme
    return if (isSystemInDarkTheme()) colors.surface else colors.surfaceContainer
}

@Composable
fun remoteRowColor(): Color {
    val colors = MaterialTheme.colorScheme
    return if (isSystemInDarkTheme()) colors.surfaceContainerLow else colors.surfaceBright
}

@Composable
fun remoteTextColor(): Color = MaterialTheme.colorScheme.onSurface

@Composable
fun remoteMutedTextColor(): Color = MaterialTheme.colorScheme.onSurfaceVariant

@Composable
fun RemoteScaffold(
    topBar: @Composable () -> Unit,
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        containerColor = remotePageColor(),
        contentColor = remoteTextColor(),
        topBar = topBar,
        bottomBar = bottomBar,
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoteTopAppBar(
    title: @Composable () -> Unit,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    titleStartPadding: Dp = 0.dp,
) {
    val background = remotePageColor()
    TopAppBar(
        title = {
            Box(Modifier.padding(start = titleStartPadding)) {
                ProvideTextStyle(MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp), content = title)
            }
        },
        expandedHeight = 64.dp,
        navigationIcon = navigationIcon,
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = background,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            titleContentColor = remoteTextColor(),
            navigationIconContentColor = remoteTextColor(),
            actionIconContentColor = remoteMutedTextColor(),
        ),
    )
}

@Composable
fun remoteRowColors(container: Color = remoteRowColor()) = ListItemDefaults.colors(
    containerColor = container,
    headlineColor = remoteTextColor(),
    supportingColor = remoteMutedTextColor(),
    leadingIconColor = remoteMutedTextColor(),
    trailingIconColor = remoteMutedTextColor(),
)

fun remoteRowShape(first: Boolean = true, last: Boolean = true): RoundedCornerShape {
    val top = if (first) 20.dp else 4.dp
    val bottom = if (last) 20.dp else 4.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}
