package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.data.MotionSensitivity
import com.example.ui.theme.TvBackground
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvLiveEmerald
import com.example.ui.theme.TvPrimary
import com.example.ui.theme.TvPrimaryContainer
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceElevated
import com.example.ui.theme.TvSurfaceVariant
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.ui.theme.TvWarningAmber

@Composable
fun MotionDetectionSettingsCard(
    settings: AppSettings,
    onSetDetectHuman: (Boolean) -> Unit,
    onSetDetectAnimal: (Boolean) -> Unit,
    onSetDetectVehicle: (Boolean) -> Unit,
    onSetDetectGeneralMotion: (Boolean) -> Unit,
    onSetMotionSensitivity: (MotionSensitivity) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(TvSurface)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Smart Motion & Sensitivity",
            style = MaterialTheme.typography.titleMedium,
            color = TvPrimary
        )

        SettingsSwitchRow(
            title = "Human Detection (SMD)",
            subtitle = "Notify when a person is detected by Dahua Smart Motion",
            icon = Icons.Rounded.DirectionsWalk,
            checked = settings.detectHuman,
            onToggle = { onSetDetectHuman(!settings.detectHuman) },
            modifier = Modifier.testTag("detect_human_toggle")
        )

        SettingsSwitchRow(
            title = "Animal Detection",
            subtitle = "Notify when an animal enters the camera view",
            icon = Icons.Rounded.Pets,
            checked = settings.detectAnimal,
            onToggle = { onSetDetectAnimal(!settings.detectAnimal) },
            modifier = Modifier.testTag("detect_animal_toggle")
        )

        SettingsSwitchRow(
            title = "Motor / Vehicle Detection (SMD)",
            subtitle = "Notify when a car, motorcycle, or vehicle is detected",
            icon = Icons.Rounded.DirectionsCar,
            checked = settings.detectVehicle,
            onToggle = { onSetDetectVehicle(!settings.detectVehicle) },
            modifier = Modifier.testTag("detect_vehicle_toggle")
        )

        MotionSensitivitySliderCard(
            sensitivity = settings.motionSensitivity,
            onSelectSensitivity = onSetMotionSensitivity
        )

        SettingsSwitchRow(
            title = "General Motion (Insects / Plants)",
            subtitle = "Keep OFF to block flying insects & swaying trees; turn ON only if DVR lacks SMD AI",
            icon = Icons.Rounded.Sensors,
            checked = settings.detectGeneralMotion,
            onToggle = { onSetDetectGeneralMotion(!settings.detectGeneralMotion) },
            modifier = Modifier.testTag("detect_general_motion_toggle")
        )
    }
}

@Composable
fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    DualSurface(
        onClick = onToggle,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        containerColor = TvSurfaceElevated,
        contentColor = TvTextPrimary,
        focusedContainerColor = TvSurfaceVariant,
        focusedContentColor = Color.White,
        borderStroke = BorderStroke(1.dp, if (checked) TvPrimary.copy(alpha = 0.5f) else TvBorderSubtle),
        focusedBorderStroke = BorderStroke(3.dp, Color.White)
    ) { _, _ ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) TvPrimary else TvTextSecondary,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TvTextSecondary
                    )
                }
            }

            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = TvBackground,
                    checkedTrackColor = TvPrimary,
                    uncheckedThumbColor = TvTextSecondary,
                    uncheckedTrackColor = TvPrimaryContainer.copy(alpha = 0.4f)
                )
            )
        }
    }
}

@Composable
private fun MotionSensitivitySliderCard(
    sensitivity: MotionSensitivity,
    onSelectSensitivity: (MotionSensitivity) -> Unit
) {
    val accentColor = when (sensitivity) {
        MotionSensitivity.LOW -> TvLiveEmerald
        MotionSensitivity.MEDIUM -> TvPrimary
        MotionSensitivity.HIGH -> TvWarningAmber
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(TvSurfaceElevated)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Motion Detection Sensitivity",
                        style = MaterialTheme.typography.titleSmall,
                        color = TvTextPrimary
                    )
                    Text(
                        text = sensitivity.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = TvTextSecondary
                    )
                }
            }

            Text(
                text = sensitivity.label,
                style = MaterialTheme.typography.titleSmall,
                color = accentColor,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(accentColor.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        Slider(
            value = sensitivity.sliderIndex.toFloat(),
            onValueChange = { value ->
                val resolved = MotionSensitivity.fromSliderValue(value)
                if (resolved != sensitivity) {
                    onSelectSensitivity(resolved)
                }
            },
            valueRange = 0f..2f,
            steps = 1,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = TvSurfaceVariant,
                activeTickColor = TvBackground,
                inactiveTickColor = TvTextSecondary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("motion_sensitivity_slider")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MotionSensitivity.entries.forEach { level ->
                val selected = level == sensitivity
                TvActionChip(
                    label = level.label,
                    selected = selected && level != MotionSensitivity.HIGH,
                    highlightAmber = selected && level == MotionSensitivity.HIGH,
                    onClick = { onSelectSensitivity(level) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("motion_sensitivity_${level.name.lowercase()}")
                )
            }
        }
    }
}
