package com.intolerance.tracker.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.intolerance.tracker.R
import com.intolerance.tracker.ui.theme.Spacing

/** Titled gas slider: preview card for the chosen level, then the 1–3 slider. */
@Composable
fun GasSliderPicker(
    selectedLevel: Int,
    onLevelSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.gas_severity_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { heading() }
        )
        GasSeveritySlider(selectedLevel = selectedLevel, onLevelSelected = onLevelSelected)
    }
}

/** Titled Bristol slider: preview card for the chosen type, then the 1–7 slider. */
@Composable
fun BristolSliderPicker(
    selectedType: Int,
    onTypeSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.bristol_scale_label),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { heading() }
        )
        BristolSelectedPreview(
            selectedType = selectedType,
            modifier = Modifier.padding(top = Spacing.s)
        )
        Slider(
            value = selectedType.toFloat(),
            onValueChange = { raw ->
                val snapped = snapBristolSliderValue(raw)
                if (snapped != selectedType) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTypeSelected(snapped)
                }
            },
            valueRange = BRISTOL_TYPE_MIN.toFloat()..BRISTOL_TYPE_MAX.toFloat(),
            steps = BRISTOL_SLIDER_STEPS,
            colors = greenSliderColors()
        )
    }
}

/** Slider colors shared by the gas and stool sliders: brand green thumb/track on a pale green rail. */
@Composable
fun greenSliderColors(): SliderColors {
    val scheme = MaterialTheme.colorScheme
    return SliderDefaults.colors(
        thumbColor = scheme.primary,
        activeTrackColor = scheme.primary,
        activeTickColor = scheme.onPrimary,
        inactiveTrackColor = scheme.primaryContainer,
        inactiveTickColor = scheme.primary.copy(alpha = 0.4f)
    )
}
