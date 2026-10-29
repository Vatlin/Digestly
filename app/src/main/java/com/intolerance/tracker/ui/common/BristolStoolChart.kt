package com.intolerance.tracker.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R
import com.intolerance.tracker.ui.theme.Spacing
import com.intolerance.tracker.ui.theme.appSemanticColors
import kotlin.math.roundToInt

const val BRISTOL_TYPE_MIN = 1
const val BRISTOL_TYPE_MAX = 7
const val BRISTOL_SLIDER_STEPS = 5

fun snapBristolSliderValue(value: Float): Int =
    value.roundToInt().coerceIn(BRISTOL_TYPE_MIN, BRISTOL_TYPE_MAX)

data class BristolType(
    val number: Int
)

val BRISTOL_TYPES = (1..7).map { BristolType(it) }

fun bristolTypeInfo(type: Int): BristolType =
    BRISTOL_TYPES.firstOrNull { it.number == type } ?: BRISTOL_TYPES[3]

@Composable
fun BristolTypeIcon(
    type: Int,
    modifier: Modifier = Modifier,
    tint: Color? = null
) {
    val semantic = appSemanticColors()
    val iconTint = tint ?: semantic.stoolAccent
    val description = stringResource(R.string.cd_bristol_type, type)
    Canvas(
        modifier = modifier
            .size(40.dp)
            .semantics { contentDescription = description }
    ) {
        val w = size.width
        val h = size.height
        val light = iconTint.copy(alpha = 0.5f)

        when (type.coerceIn(1, 7)) {
            1 -> {
                val r = w * 0.1f
                listOf(
                    Offset(w * 0.25f, h * 0.55f),
                    Offset(w * 0.45f, h * 0.35f),
                    Offset(w * 0.65f, h * 0.5f),
                    Offset(w * 0.4f, h * 0.65f),
                    Offset(w * 0.6f, h * 0.7f)
                ).forEach { drawCircle(iconTint, r, center = it) }
            }
            2 -> {
                drawRoundRect(
                    color = iconTint,
                    topLeft = Offset(w * 0.15f, h * 0.4f),
                    size = Size(w * 0.7f, h * 0.22f),
                    cornerRadius = CornerRadius(h * 0.11f)
                )
                for (i in 0..3) {
                    drawCircle(light, w * 0.07f, Offset(w * 0.22f + i * w * 0.18f, h * 0.35f))
                }
            }
            3 -> {
                drawRoundRect(
                    color = iconTint,
                    topLeft = Offset(w * 0.12f, h * 0.42f),
                    size = Size(w * 0.76f, h * 0.18f),
                    cornerRadius = CornerRadius(h * 0.09f)
                )
                listOf(
                    Pair(Offset(w * 0.3f, h * 0.42f), Offset(w * 0.35f, h * 0.58f)),
                    Pair(Offset(w * 0.5f, h * 0.4f), Offset(w * 0.48f, h * 0.6f)),
                    Pair(Offset(w * 0.68f, h * 0.44f), Offset(w * 0.72f, h * 0.58f))
                ).forEach { (start, end) ->
                    drawLine(semantic.stoolAccentDeep, start, end, w * 0.025f)
                }
            }
            4 -> {
                val path = Path().apply {
                    moveTo(w * 0.15f, h * 0.55f)
                    cubicTo(w * 0.35f, h * 0.25f, w * 0.55f, h * 0.75f, w * 0.85f, h * 0.45f)
                }
                drawPath(path, iconTint, style = Stroke(width = w * 0.14f))
                drawPath(path, light, style = Stroke(width = w * 0.05f))
            }
            5 -> {
                drawOval(iconTint, topLeft = Offset(w * 0.1f, h * 0.45f), size = Size(w * 0.3f, h * 0.22f))
                drawOval(light, topLeft = Offset(w * 0.3f, h * 0.38f), size = Size(w * 0.32f, h * 0.24f))
                drawOval(iconTint, topLeft = Offset(w * 0.52f, h * 0.48f), size = Size(w * 0.28f, h * 0.2f))
            }
            6 -> {
                val path = Path().apply {
                    moveTo(w * 0.2f, h * 0.55f)
                    quadraticTo(w * 0.15f, h * 0.35f, w * 0.35f, h * 0.38f)
                    quadraticTo(w * 0.5f, h * 0.28f, w * 0.65f, h * 0.42f)
                    quadraticTo(w * 0.8f, h * 0.35f, w * 0.78f, h * 0.55f)
                    quadraticTo(w * 0.7f, h * 0.72f, w * 0.5f, h * 0.68f)
                    quadraticTo(w * 0.28f, h * 0.75f, w * 0.2f, h * 0.55f)
                    close()
                }
                drawPath(path, light)
                drawPath(path, iconTint, style = Stroke(width = w * 0.04f))
            }
            else -> {
                val path = Path().apply {
                    moveTo(w * 0.1f, h * 0.55f)
                    cubicTo(w * 0.15f, h * 0.4f, w * 0.85f, h * 0.38f, w * 0.9f, h * 0.55f)
                    cubicTo(w * 0.85f, h * 0.68f, w * 0.15f, h * 0.7f, w * 0.1f, h * 0.55f)
                    close()
                }
                drawPath(path, light)
                drawLine(iconTint, Offset(w * 0.2f, h * 0.48f), Offset(w * 0.4f, h * 0.52f), w * 0.025f)
                drawLine(iconTint, Offset(w * 0.4f, h * 0.52f), Offset(w * 0.6f, h * 0.47f), w * 0.025f)
                drawLine(iconTint, Offset(w * 0.6f, h * 0.47f), Offset(w * 0.8f, h * 0.5f), w * 0.025f)
            }
        }
    }
}

@Composable
fun BristolSelectedPreview(
    selectedType: Int,
    modifier: Modifier = Modifier
) {
    val semantic = appSemanticColors()
    val info = bristolTypeInfo(selectedType)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(semantic.stoolAccentPale)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BristolTypeIcon(type = selectedType, modifier = Modifier.size(48.dp))
        Column {
            Text(
                text = stringResource(
                    R.string.bristol_type_title,
                    info.number,
                    LocalizedLabels.bristolLabel(info.number)
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = semantic.stoolAccentDeep
            )
            Text(
                text = LocalizedLabels.bristolHint(info.number),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun BristolStoolChart(
    selectedType: Int? = null,
    onTypeSelected: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val semantic = appSemanticColors()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, semantic.stoolAccentLight.copy(alpha = 0.5f), MaterialTheme.shapes.medium)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = stringResource(R.string.bristol_scale_label),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = semantic.stoolAccentDeep,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Text(
            text = stringResource(R.string.bristol_scale_legend),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        BRISTOL_TYPES.forEach { type ->
            val isSelected = selectedType == type.number
            BristolChartRow(
                type = type,
                isSelected = isSelected,
                onClick = onTypeSelected?.let { { it(type.number) } }
            )
        }
    }
}

@Composable
private fun BristolChartRow(
    type: BristolType,
    isSelected: Boolean,
    onClick: (() -> Unit)?
) {
    val semantic = appSemanticColors()
    val background = if (isSelected) semantic.stoolAccentPale else Color.Transparent
    val borderColor = if (isSelected) semantic.stoolAccent else Color.Transparent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.minTouchTarget)
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .then(
                if (isSelected) {
                    Modifier.border(1.dp, borderColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                } else {
                    Modifier
                }
            )
            .then(
                if (onClick != null) {
                    Modifier.selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "${type.number}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) semantic.stoolAccentDeep else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        BristolTypeIcon(type = type.number, modifier = Modifier.size(36.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = LocalizedLabels.bristolLabel(type.number),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isSelected) semantic.stoolAccentDeep else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = LocalizedLabels.bristolHint(type.number),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
