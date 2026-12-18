package com.limelight.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.preference.DialogPreference
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceScreen
import androidx.preference.TwoStatePreference
import com.limelight.R
import com.limelight.ui.theme.RemoteScaffold
import com.limelight.ui.theme.RemoteTopAppBar
import com.limelight.ui.theme.RemoteTheme
import com.limelight.ui.theme.remoteMutedTextColor
import com.limelight.ui.theme.remoteTextColor
import com.limelight.ui.theme.remoteRowColors
import com.limelight.ui.theme.remoteRowShape
import kotlin.math.roundToInt

internal class SettingsUi(context: Context, private val onBack: Runnable) {
    private var screen by mutableStateOf<PreferenceScreen?>(null)

    val view: ComposeView = ComposeView(context).apply {
        id = R.id.settings_compose_view
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            RemoteTheme {
                StandaloneSettings(screen, onBack::run)
            }
        }
    }

    fun bindScreen(screen: PreferenceScreen) {
        this.screen = screen
    }
}

private fun PreferenceGroup.children() =
    (0 until preferenceCount).map(::getPreference).filter(Preference::isVisible)

@Composable
private fun StandaloneSettings(screen: PreferenceScreen?, onBack: () -> Unit) {
    RemoteScaffold(topBar = {
        RemoteTopAppBar(
            title = { Text(stringResource(R.string.desktop_settings_title)) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(painterResource(R.drawable.ic_desktop_settings_back), stringResource(R.string.remote_navigate_up))
                }
            },
        )
    }) { insets ->
        SettingsContent(screen, Modifier.padding(insets))
    }
}

@Composable
internal fun SettingsContent(screen: PreferenceScreen?, modifier: Modifier = Modifier) {
    var dialogPreference by remember(screen) { mutableStateOf<DialogPreference?>(null) }
    var revision by remember(screen) { mutableIntStateOf(0) }
    DisposableEffect(screen) {
        val prefs = screen?.sharedPreferences
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> revision++ }
        prefs?.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs?.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    // Dependency rules and current values belong to the model, not to the UI.
    val sections = remember(screen, revision) {
        screen?.children()?.filterIsInstance<PreferenceCategory>()?.map { section ->
            section.title.toString() to section.children().map(::PreferenceRowData)
        }.orEmpty()
    }
    // AOSP SettingsLib android-17.0.0_r1: grouped preference backgrounds,
    // 16 dp list inset and 2 dp item decoration, with no line dividers.
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        sections.forEachIndexed { sectionIndex, (title, rows) ->
            if (rows.isNotEmpty()) {
                item {
                    Text(
                        text = title,
                        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 16.dp, bottom = 8.dp)
                            .semantics { heading() },
                        style = MaterialTheme.typography.titleSmall,
                        color = remoteMutedTextColor(),
                    )
                }
                rows.forEachIndexed { index, row ->
                    val rowKey = row.preference.key ?: "preference:$sectionIndex:$index"
                    // The pinned Switch thumb keeps its animation state when a lazy slot
                    // is recycled. Reuse it only for the same preference, while keeping
                    // the same node to animate deliberate changes to its checked value.
                    item(key = rowKey, contentType = if (row.checked != null) rowKey else null) {
                        PreferenceRow(row, first = index == 0, last = index == rows.lastIndex) {
                            val preference = row.preference
                            when {
                                preference is LanguagePreference && preference.openSystemSettings() -> Unit
                                preference is DialogPreference -> dialogPreference = preference
                                preference is TwoStatePreference -> {
                                    val checked = !preference.isChecked
                                    if (preference.callChangeListener(checked)) preference.isChecked = checked
                                }
                                preference is WebLauncherPreference -> preference.onClick()
                            }
                        }
                    }
                }
            }
        }
    }
    val dialog = dialogPreference
    if (dialog != null) {
        val dismiss = { dialogPreference = null }
        when (dialog) {
            is ListPreference -> ListPreferenceDialog(dialog, dismiss)
            is SeekBarPreference -> RangePreferenceDialog(dialog, dismiss)
            is ConfirmDeleteOscPreference -> AlertDialog(
                onDismissRequest = dismiss,
                titleContentColor = remoteTextColor(),
                textContentColor = remoteMutedTextColor(),
                title = { Text(dialog.dialogTitle.toString()) },
                text = { Text(dialog.dialogMessage.toString()) },
                confirmButton = {
                    TextButton(onClick = { dismiss(); dialog.resetLayout() }) {
                        Text(dialog.positiveButtonText.toString())
                    }
                },
                dismissButton = {
                    TextButton(onClick = dismiss) { Text(dialog.negativeButtonText.toString()) }
                },
            )
        }
    }
}

private class PreferenceRowData(val preference: Preference) {
    val title = preference.title?.toString().orEmpty()
    val summary = preference.summary?.toString().orEmpty()
    val enabled = preference.isEnabled && preference.isSelectable
    val checked = (preference as? TwoStatePreference)?.isChecked
}

@Composable
private fun PreferenceRow(
    data: PreferenceRowData,
    first: Boolean,
    last: Boolean,
    onClick: () -> Unit,
) {
    val checked = data.checked
    val interaction = if (checked != null) {
        Modifier.toggleable(
            value = checked, enabled = data.enabled, role = Role.Switch,
            onValueChange = { onClick() },
        )
    } else Modifier.clickable(enabled = data.enabled, role = Role.Button, onClick = onClick)
    val labelModifier = if (data.enabled) Modifier else Modifier.alpha(0.38f)
    // The pinned Material3 ListItem has no shape parameter. Clip before
    // attaching the interaction to contain the stock ripple in the segment.
    val rowColors = remoteRowColors()
    ListItem(
        modifier = Modifier.heightIn(min = 72.dp).clip(remoteRowShape(first, last)).then(interaction),
        colors = rowColors,
        headlineContent = { Text(data.title, modifier = labelModifier) },
        supportingContent = if (data.summary.isBlank()) null else {
            { Text(data.summary, modifier = labelModifier) }
        },
        trailingContent = if (checked == null) null else {
            {
                Switch(
                    checked = checked,
                    onCheckedChange = null,
                    enabled = data.enabled,
                    colors = if (data.enabled) SwitchDefaults.colors()
                    else disabledSwitchColors(rowColors.containerColor),
                )
            }
        },
    )
}

@Composable
private fun disabledSwitchColors(rowColor: Color): SwitchColors {
    // Android 17 SettingsLib tints the disabled track over the preference
    // background and then the thumb over that track, not over the base surface.
    val scheme = MaterialTheme.colorScheme
    val checkedTrack = scheme.onSurface.copy(alpha = 0.12f).compositeOver(rowColor)
    val uncheckedTrack = scheme.surfaceContainerHighest.copy(alpha = 0.12f).compositeOver(rowColor)
    return SwitchDefaults.colors(
        disabledCheckedTrackColor = checkedTrack,
        disabledCheckedThumbColor = scheme.surface.copy(alpha = 0.38f).compositeOver(checkedTrack),
        disabledUncheckedTrackColor = uncheckedTrack,
        disabledUncheckedThumbColor = scheme.outline.copy(alpha = 0.38f).compositeOver(uncheckedTrack),
        disabledUncheckedBorderColor = scheme.onSurface.copy(alpha = 0.12f).compositeOver(rowColor),
    )
}

@Composable
private fun ListPreferenceDialog(preference: ListPreference, dismiss: () -> Unit) {
    val choices = preference.entries.orEmpty()
    val values = preference.entryValues.orEmpty()
    AlertDialog(
        onDismissRequest = dismiss,
        titleContentColor = remoteTextColor(),
        textContentColor = remoteMutedTextColor(),
        title = { Text((preference.dialogTitle ?: preference.title).toString()) },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp).selectableGroup()) {
                items(minOf(choices.size, values.size)) { index ->
                    val value = values[index].toString()
                    val selected = preference.value == value
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .selectable(selected = selected, role = Role.RadioButton) {
                                dismiss()
                                if (preference.callChangeListener(value)) preference.value = value
                            }
                            .heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Text(choices[index].toString(), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = dismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}

@Composable
private fun RangePreferenceDialog(preference: SeekBarPreference, dismiss: () -> Unit) {
    val min = preference.min
    val max = preference.max
    val step = preference.step
    var value by remember(preference) { mutableIntStateOf(preference.progress.coerceIn(min, max)) }
    AlertDialog(
        onDismissRequest = dismiss,
        titleContentColor = remoteTextColor(),
        textContentColor = remoteMutedTextColor(),
        title = { Text((preference.dialogTitle ?: preference.title).toString()) },
        text = {
            Column {
                (preference.dialogMessage ?: preference.summary)?.let { Text(it.toString()) }
                Text(
                    preference.formatProgress(value),
                    Modifier.padding(top = 16.dp),
                    style = MaterialTheme.typography.headlineSmall,
                )
                val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                Slider(
                    value = value.toFloat(),
                    onValueChange = { value = it.roundToInt().coerceIn(min, max) },
                    valueRange = min.toFloat()..max.toFloat(),
                    steps = ((max - min) / step - 1).coerceAtLeast(0),
                    modifier = Modifier.onPreviewKeyEvent { key ->
                        if (key.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        val delta = when (key.key) {
                            Key.DirectionLeft -> if (rtl) preference.keyStep else -preference.keyStep
                            Key.DirectionRight -> if (rtl) -preference.keyStep else preference.keyStep
                            else -> return@onPreviewKeyEvent false
                        }
                        value = (value + delta).coerceIn(min, max)
                        true
                    },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { preference.saveProgress(value); dismiss() }) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = dismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}
