package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.LocalContentColor as TvLocalContentColor
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TheaterSurface
import com.example.ui.theme.TheaterSurfaceElevated
import com.example.ui.theme.TheaterVoid

/**
 * Dual-input TV surface that responds reliably to BOTH mouse/touch clicks
 * and D-pad remote focus + OK/Enter key events.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvClickSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(12.dp),
    containerColor: Color = TheaterSurfaceElevated,
    contentColor: Color = CrispWhite,
    focusedContainerColor: Color = ElectricCyan,
    focusedContentColor: Color = TheaterVoid,
    borderColor: Color = SubtleBorder,
    focusedBorderColor: Color = CrispWhite,
    borderWidth: Dp = 1.dp,
    focusedBorderWidth: Dp = 2.5.dp,
    focusScale: Float = 1.03f,
    content: @Composable BoxScope.() -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused && enabled) focusScale else 1f, label = "tvSurfaceScale")
    val bg = if (focused && enabled) focusedContainerColor else containerColor
    val fg = when {
        !enabled -> MutedSlate.copy(alpha = 0.45f)
        focused -> focusedContentColor
        else -> contentColor
    }
    val strokeColor = if (focused && enabled) focusedBorderColor else borderColor
    val strokeWidth = if (focused && enabled) focusedBorderWidth else borderWidth

    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(bg, shape)
            .then(
                if (strokeWidth > 0.dp && strokeColor != Color.Transparent) {
                    Modifier.border(strokeWidth, strokeColor, shape)
                } else {
                    Modifier
                }
            )
            .onFocusChanged { focused = it.isFocused }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.CenterStart
    ) {
        CompositionLocalProvider(
            LocalContentColor provides fg,
            TvLocalContentColor provides fg
        ) {
            content()
        }
    }
}

@Composable
fun TvClickButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(12.dp),
    containerColor: Color = TheaterSurfaceElevated,
    contentColor: Color = CrispWhite,
    focusedContainerColor: Color = ElectricCyan,
    focusedContentColor: Color = TheaterVoid,
    borderColor: Color = SubtleBorder,
    focusedBorderColor: Color = CrispWhite,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    TvClickSurface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        containerColor = containerColor,
        contentColor = contentColor,
        focusedContainerColor = focusedContainerColor,
        focusedContentColor = focusedContentColor,
        borderColor = borderColor,
        focusedBorderColor = focusedBorderColor,
        modifier = modifier.defaultMinSize(minHeight = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
fun TvClickIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = TheaterSurfaceElevated,
    contentColor: Color = CrispWhite,
    focusedContainerColor: Color = ElectricCyan,
    focusedContentColor: Color = TheaterVoid,
    borderColor: Color = Color.Transparent,
    focusedBorderColor: Color = CrispWhite,
    content: @Composable BoxScope.() -> Unit
) {
    TvClickSurface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        containerColor = containerColor,
        contentColor = contentColor,
        focusedContainerColor = focusedContainerColor,
        focusedContentColor = focusedContentColor,
        borderColor = borderColor,
        focusedBorderColor = focusedBorderColor,
        borderWidth = if (borderColor == Color.Transparent) 0.dp else 1.dp,
        focusScale = 1.06f,
        modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
    ) {
        Box(
            modifier = Modifier.align(Alignment.Center),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

@Composable
fun TvClickCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = TheaterSurface,
    focusedContainerColor: Color = TheaterSurfaceElevated,
    borderColor: Color = SubtleBorder,
    focusedBorderColor: Color = ElectricCyan,
    content: @Composable BoxScope.() -> Unit
) {
    TvClickSurface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        containerColor = containerColor,
        contentColor = CrispWhite,
        focusedContainerColor = focusedContainerColor,
        focusedContentColor = CrispWhite,
        borderColor = borderColor,
        focusedBorderColor = focusedBorderColor,
        borderWidth = 1.5.dp,
        focusedBorderWidth = 3.dp,
        focusScale = 1.04f,
        modifier = modifier,
        content = content
    )
}
