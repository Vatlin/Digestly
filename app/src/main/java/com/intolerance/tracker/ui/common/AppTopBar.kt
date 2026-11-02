package com.intolerance.tracker.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R

private val BaseTopBarHeight = 32.dp
private val BaseTopBarIconSize = 20.dp
private val BaseTopBarHorizontalPadding = 8.dp
private const val TOP_BAR_SIZE_SCALE = 1.5f

private val AppTopBarHeight = BaseTopBarHeight * TOP_BAR_SIZE_SCALE
private val AppTopBarIconSize = BaseTopBarIconSize * TOP_BAR_SIZE_SCALE
private val AppTopBarHorizontalPadding = BaseTopBarHorizontalPadding * TOP_BAR_SIZE_SCALE

@Composable
private fun appTopBarTitleStyle(): TextStyle {
    val base = MaterialTheme.typography.titleSmall
    return base.copy(
        fontSize = base.fontSize * TOP_BAR_SIZE_SCALE,
        lineHeight = base.lineHeight * TOP_BAR_SIZE_SCALE,
        letterSpacing = base.letterSpacing * TOP_BAR_SIZE_SCALE,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
fun AppTopBar(
    title: String,
    primaryStyle: Boolean = false,
    navigationIcon: @Composable (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor = if (primaryStyle) {
        colorScheme.primary
    } else {
        colorScheme.surface
    }
    val contentColor = if (primaryStyle) {
        colorScheme.onPrimary
    } else {
        colorScheme.onSurface
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(AppTopBarHeight)
            .background(containerColor)
            .padding(horizontal = AppTopBarHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (navigationIcon != null) {
            navigationIcon()
        }
        Text(
            text = title,
            style = appTopBarTitleStyle(),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp * TOP_BAR_SIZE_SCALE)
                .semantics { heading() }
        )
        actions()
    }
}

@Composable
fun AppTopBarBackButton(onClick: () -> Unit, primaryStyle: Boolean = false) {
    val colorScheme = MaterialTheme.colorScheme
    val tint = if (primaryStyle) {
        colorScheme.onPrimary
    } else {
        colorScheme.onSurface
    }
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(AppTopBarHeight)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.cd_back),
            tint = tint,
            modifier = Modifier.size(AppTopBarIconSize)
        )
    }
}
