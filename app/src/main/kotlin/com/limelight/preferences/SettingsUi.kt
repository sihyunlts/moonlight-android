package com.limelight.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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
import com.limelight.ui.theme.RemoteTheme
import kotlin.math.roundToInt

internal class SettingsUi(context: Context, private val onBack: Runnable) {
    private var screen by mutableStateOf<PreferenceScreen?>(null)

    val view: ComposeView = ComposeView(context).apply {
        id = R.id.settings_compose_view
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            RemoteTheme {
                SettingsScreen(screen, onBack::run)
            }
        }
    }

    fun bindScreen(screen: PreferenceScreen) {
        this.screen = screen
    }
}

private fun PreferenceGroup.children() =
    (0 until preferenceCount).map(::getPreference).filter(Preference::isVisible)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(screen: PreferenceScreen?, onBack: () -> Unit) {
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
    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars.only(WindowInsetsSides.Bottom),
        topBar = {
            TopAppBar(
                // The existing activity root applies status-bar / cutout padding.
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = { Text(stringResource(R.string.desktop_settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painterResource(R.drawable.ic_desktop_settings_back),
                            contentDescription = stringResource(R.string.desktop_settings_back),
                        )
                    }
                },
            )
        },
    ) { insets ->
        Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 672.dp).fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            ) {
                sections.forEachIndexed { index, (title, rows) ->
                    if (rows.isNotEmpty()) {
                        item {
                            val emphasized = index == 0
                            Text(
                                text = title,
                                modifier = Modifier.padding(
                                    start = 12.dp, end = 12.dp,
                                    top = if (emphasized) 12.dp else 28.dp, bottom = 8.dp,
                                ).semantics { heading() },
                                style = if (emphasized) MaterialTheme.typography.headlineSmall
                                else MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        rows.forEachIndexed { position, row ->
                            item {
                                PreferenceRow(
                                    data = row,
                                    first = position == 0,
                                    last = position == rows.lastIndex,
                                    emphasized = index == 0,
                                    onClick = {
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
                                    },
                                )
                                if (position != rows.lastIndex) Spacer(Modifier.size(2.dp))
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
    val value = when (preference) {
        is ListPreference -> preference.entry?.toString().orEmpty()
        is SeekBarPreference -> preference.formatProgress(preference.progress)
        else -> ""
    }
}

@Composable
private fun PreferenceRow(
    data: PreferenceRowData,
    first: Boolean,
    last: Boolean,
    emphasized: Boolean,
    onClick: () -> Unit,
) {
    val checked = data.checked
    val interaction = if (checked != null) {
        Modifier.toggleable(
            value = checked, enabled = data.enabled, role = Role.Switch,
            onValueChange = { onClick() },
        )
    } else Modifier.clickable(enabled = data.enabled, role = Role.Button, onClick = onClick)
    Surface(
        shape = RoundedCornerShape(
            topStart = if (first) 24.dp else 5.dp,
            topEnd = if (first) 24.dp else 5.dp,
            bottomStart = if (last) 24.dp else 5.dp,
            bottomEnd = if (last) 24.dp else 5.dp,
        ),
        color = if (emphasized) MaterialTheme.colorScheme.secondaryContainer
        else MaterialTheme.colorScheme.surfaceContainer,
        contentColor = if (emphasized) MaterialTheme.colorScheme.onSecondaryContainer
        else MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)
                .then(interaction).padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val color = if (emphasized) MaterialTheme.colorScheme.onSecondaryContainer
            else MaterialTheme.colorScheme.onSurface
            val alpha = if (data.enabled) 1f else 0.38f
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(data.title, style = MaterialTheme.typography.titleMedium, color = color.copy(alpha = alpha))
                if (data.value.isNotBlank() && data.value != data.summary) {
                    Text(
                        data.value, style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = alpha),
                    )
                }
                if (data.summary.isNotBlank()) {
                    Text(data.summary, style = MaterialTheme.typography.bodyMedium, color = color.copy(alpha = alpha * 0.82f))
                }
            }
            if (checked != null) {
                Switch(checked = checked, onCheckedChange = null, enabled = data.enabled)
            } else {
                val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                Canvas(Modifier.size(16.dp)) {
                    val inner = size.width * if (rtl) 0.65f else 0.35f
                    val outer = size.width - inner
                    val middle = Offset(outer, center.y)
                    drawLine(color.copy(alpha = alpha), Offset(inner, size.height * 0.2f), middle, 2.dp.toPx())
                    drawLine(color.copy(alpha = alpha), middle, Offset(inner, size.height * 0.8f), 2.dp.toPx())
                }
            }
        }
    }
}

@Composable
private fun ListPreferenceDialog(preference: ListPreference, dismiss: () -> Unit) {
    val choices = preference.entries.orEmpty()
    val values = preference.entryValues.orEmpty()
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text((preference.dialogTitle ?: preference.title).toString()) },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp).selectableGroup()) {
                items(minOf(choices.size, values.size)) { index ->
                    val value = values[index].toString()
                    val selected = preference.value == value
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(
                            selected = selected, role = Role.RadioButton,
                            onClick = {
                                dismiss()
                                if (preference.callChangeListener(value)) preference.value = value
                            },
                        ).padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Text(choices[index].toString())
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
