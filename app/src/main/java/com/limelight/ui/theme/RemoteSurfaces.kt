package com.limelight.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// The phone Clock reference from Google Play has a tone-4 dark backdrop and
// slightly raised rows. Keep this contrast but use the user's system palette.
@Composable
internal fun remotePageColor(): Color {
    val dark = isSystemInDarkTheme()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val color = if (dark) android.R.color.system_surface_container_lowest_dark
                    else android.R.color.system_surface_container_light
        return Color(LocalContext.current.getColor(color))
    }
    val colors = MaterialTheme.colorScheme
    return if (dark) colors.surfaceContainerLowest else colors.surfaceContainer
}

@Composable
fun remoteRowColor(): Color {
    val colors = MaterialTheme.colorScheme
    return if (isSystemInDarkTheme()) colors.surfaceContainerLow else colors.surfaceBright
}

// Clock's Play Store phone screen uses tones near 85 for the title and rows,
// and near 61 for supporting labels and inactive tabs. Keep the system hues.
@Composable
fun remoteTextColor(): Color {
    val colors = MaterialTheme.colorScheme
    return if (isSystemInDarkTheme()) lerp(colors.onSurfaceVariant, colors.onSurface, .55f)
           else colors.onSurface
}

@Composable
fun remoteMutedTextColor(): Color {
    val colors = MaterialTheme.colorScheme
    return if (isSystemInDarkTheme()) lerp(colors.outline, colors.onSurfaceVariant, .10f)
           else colors.onSurfaceVariant
}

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
) {
    val background = remotePageColor()
    TopAppBar(
        title = {
            ProvideTextStyle(MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp), content = title)
        },
        expandedHeight = 64.dp,
        navigationIcon = navigationIcon,
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = background,
            scrolledContainerColor = background,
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
