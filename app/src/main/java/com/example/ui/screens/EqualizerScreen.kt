package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.example.audio.AudioSpectrumFrame
import com.example.audio.EqCatalog
import com.example.audio.EqPreset
import com.example.audio.EqualizerSettings
import com.example.ui.components.EqFrequencyCurve
import com.example.ui.components.MiniSpectrumStrip
import com.example.ui.theme.AcidLime
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.NebulaCard
import com.example.ui.theme.NebulaElevated
import com.example.ui.theme.NebulaOutline
import com.example.ui.theme.Ultraviolet
import com.example.ui.theme.VoidBlack

@Composable
fun EqualizerScreen(
    settings: EqualizerSettings,
    customPresets: List<EqPreset>,
    spectrum: AudioSpectrumFrame,
    isPlaying: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onBandChange: (Int, Float) -> Unit,
    onPreampChange: (Float) -> Unit,
    onBassBoostChange: (Float) -> Unit,
    onReverbChange: (Float) -> Unit,
    onSelectPreset: (EqPreset) -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onDeleteCustomPreset: (EqPreset) -> Unit,
    onResetFlat: () -> Unit,
    onSharePreset: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }
    val allPresets = remember(customPresets) {
        EqCatalog.builtInPresets + customPresets
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .widthIn(max = 720.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(10.dp))

        // Header + Master Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "10-BAND BIQUAD DSP",
                    style = MaterialTheme.typography.labelMedium,
                    color = AcidLime
                )
                Text(
                    text = "Sound Equalizer",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onSharePreset,
                    modifier = Modifier.testTag("eq_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share EQ preset",
                        tint = ElectricCyan
                    )
                }
                Switch(
                    checked = settings.enabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = VoidBlack,
                        checkedTrackColor = AcidLime,
                        uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        uncheckedTrackColor = NebulaElevated
                    ),
                    modifier = Modifier.testTag("eq_master_switch")
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Combined Parametric Frequency Response Curve Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(185.dp)
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        listOf(
                            HyperMagenta.copy(alpha = 0.55f),
                            ElectricCyan.copy(alpha = 0.55f),
                            AcidLime.copy(alpha = 0.55f)
                        )
                    ),
                    shape = RoundedCornerShape(24.dp)
                ),
            shape = RoundedCornerShape(24.dp),
            color = VoidBlack.copy(alpha = 0.72f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                EqFrequencyCurve(
                    settings = settings,
                    spectrum = spectrum,
                    isPlaying = isPlaying,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 14.dp)
                )
                // Active Profile Pill + dB Axis markers
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "+12 dB",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = NebulaElevated.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = if (settings.enabled) settings.activePresetName.uppercase() else "BYPASSED",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (settings.enabled) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "20Hz – 20kHz",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "-12 dB",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Sound Profile Presets Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Sound Profiles",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Row {
                TextButton(
                    onClick = onResetFlat,
                    modifier = Modifier.testTag("eq_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Flat", style = MaterialTheme.typography.labelLarge)
                }
                TextButton(
                    onClick = {
                        presetNameInput = ""
                        showSaveDialog = true
                    },
                    modifier = Modifier.testTag("eq_save_preset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = null,
                        tint = AcidLime,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Save", style = MaterialTheme.typography.labelLarge, color = AcidLime)
                }
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(allPresets, key = { it.id }) { preset ->
                val isSelected = settings.activePresetName.equals(preset.name, ignoreCase = true)
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectPreset(preset) },
                    label = {
                        Text(
                            text = preset.name,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    },
                    trailingIcon = if (preset.isCustom) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Delete preset ${preset.name}",
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(16.dp)
                                    .clickable { onDeleteCustomPreset(preset) }
                            )
                        }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = HyperMagenta.copy(alpha = 0.25f),
                        selectedLabelColor = HyperMagenta,
                        containerColor = NebulaCard,
                        labelColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = NebulaOutline,
                        selectedBorderColor = HyperMagenta
                    ),
                    modifier = Modifier.testTag("eq_preset_${preset.id}")
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // 10-Band Vertical Fader Bank
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, NebulaOutline.copy(alpha = 0.65f), RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            color = NebulaCard.copy(alpha = 0.85f)
        ) {
            Column(modifier = Modifier.padding(vertical = 14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Frequency Bands",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    MiniSpectrumStrip(
                        spectrum = spectrum,
                        isPlaying = isPlaying,
                        modifier = Modifier
                            .width(96.dp)
                            .height(20.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EqCatalog.bands.forEachIndexed { idx, band ->
                        val gain = settings.gainsDb.getOrElse(idx) { 0f }
                        val bandColor = when {
                            idx <= 2 -> HyperMagenta
                            idx <= 6 -> ElectricCyan
                            else -> AcidLime
                        }
                        VerticalEqFader(
                            label = band.label,
                            gainDb = gain,
                            accent = bandColor,
                            enabled = settings.enabled,
                            onGainChange = { onBandChange(idx, it) },
                            modifier = Modifier
                                .width(52.dp)
                                .testTag("eq_band_${band.label.lowercase()}")
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Macro Tone Controls: Preamp, Bass Boost, Space Reverb
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, NebulaOutline.copy(alpha = 0.65f), RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            color = NebulaCard.copy(alpha = 0.85f)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Harmonic Shapers",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                MacroToneSlider(
                    title = "Bass Boost",
                    subtitle = "Low-shelf punch @ 85 Hz",
                    valueText = "${settings.bassBoostPercent.toInt()}%",
                    value = settings.bassBoostPercent,
                    valueRange = 0f..100f,
                    accent = HyperMagenta,
                    enabled = settings.enabled,
                    icon = Icons.Rounded.GraphicEq,
                    onValueChange = onBassBoostChange,
                    testTag = "eq_bass_boost_slider"
                )

                MacroToneSlider(
                    title = "Space Reverb",
                    subtitle = "Stereo psychedelic tail",
                    valueText = "${settings.reverbPercent.toInt()}%",
                    value = settings.reverbPercent,
                    valueRange = 0f..100f,
                    accent = Ultraviolet,
                    enabled = settings.enabled,
                    icon = Icons.Rounded.SurroundSound,
                    onValueChange = onReverbChange,
                    testTag = "eq_reverb_slider"
                )

                MacroToneSlider(
                    title = "Preamp Gain",
                    subtitle = "Headroom compensation",
                    valueText = "${if (settings.preampDb >= 0f) "+" else ""}${"%.1f".format(settings.preampDb)} dB",
                    value = settings.preampDb,
                    valueRange = EqCatalog.MIN_PREAMP_DB..EqCatalog.MAX_PREAMP_DB,
                    accent = AcidLime,
                    enabled = settings.enabled,
                    icon = Icons.Rounded.Tune,
                    onValueChange = onPreampChange,
                    testTag = "eq_preamp_slider"
                )
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = NebulaElevated,
            title = {
                Text(
                    text = "Save Custom EQ Preset",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Store your current 10-band curve, bass boost, preamp, and reverb settings locally.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = presetNameInput,
                        onValueChange = { presetNameInput = it },
                        label = { Text("Preset name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("eq_preset_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCustomPreset(presetNameInput)
                        showSaveDialog = false
                    },
                    enabled = presetNameInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidBlack),
                    modifier = Modifier.testTag("eq_save_confirm_button")
                ) {
                    Text("Save Preset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun VerticalEqFader(
    label: String,
    gainDb: Float,
    accent: Color,
    enabled: Boolean,
    onGainChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = if (enabled) accent else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "${if (gainDb > 0.05f) "+" else ""}${"%.0f".format(gainDb)}",
            style = MaterialTheme.typography.labelSmall,
            color = activeColor,
            textAlign = TextAlign.Center
        )
        Box(
            modifier = Modifier
                .height(172.dp)
                .width(48.dp),
            contentAlignment = Alignment.Center
        ) {
            // Subtle center 0dB marker
            Box(
                modifier = Modifier
                    .width(22.dp)
                    .height(1.dp)
                    .background(NebulaOutline)
            )
            Slider(
                value = gainDb,
                onValueChange = onGainChange,
                valueRange = EqCatalog.MIN_GAIN_DB..EqCatalog.MAX_GAIN_DB,
                enabled = enabled,
                colors = SliderDefaults.colors(
                    thumbColor = activeColor,
                    activeTrackColor = activeColor,
                    inactiveTrackColor = NebulaOutline.copy(alpha = 0.55f)
                ),
                modifier = Modifier
                    .graphicsLayer {
                        rotationZ = 270f
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    }
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(
                            Constraints(
                                minWidth = constraints.minHeight,
                                maxWidth = constraints.maxHeight,
                                minHeight = constraints.minWidth,
                                maxHeight = constraints.maxWidth
                            )
                        )
                        layout(placeable.height, placeable.width) {
                            placeable.place(
                                x = -(placeable.width - placeable.height) / 2,
                                y = -(placeable.height - placeable.width) / 2
                            )
                        }
                    }
                    .width(164.dp)
                    .height(48.dp)
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(NebulaElevated.copy(alpha = 0.7f))
                .padding(horizontal = 6.dp, vertical = 3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun MacroToneSlider(
    title: String,
    subtitle: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color,
    enabled: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) accent else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = NebulaOutline.copy(alpha = 0.55f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}
