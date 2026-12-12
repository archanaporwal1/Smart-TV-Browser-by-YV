package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.LocalContentColor as TvLocalContentColor
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalBrowserPalette
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.TheaterVoid

enum class RevealPlacement {
    Below,
    Above,
    End
}

/**
 * Dual-input TV surface that responds reliably to mouse/air-mouse hover,
 * touch clicks, and D-pad remote focus + OK/Enter key events.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvClickSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(12.dp),
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    focusedContainerColor: Color = Color.Unspecified,
    focusedContentColor: Color = Color.Unspecified,
    borderColor: Color = Color.Unspecified,
    focusedBorderColor: Color = Color.Unspecified,
    borderWidth: Dp = 1.dp,
    focusedBorderWidth: Dp = 2.5.dp,
    focusScale: Float = 1.03f,
    revealLabel: String? = null,
    revealPlacement: RevealPlacement = RevealPlacement.Below,
    revealActive: Boolean = false,
    revealActiveColor: Color = Color.Unspecified,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalBrowserPalette.current
    val resolvedContainer = if (containerColor == Color.Unspecified) palette.surfaceElevated else containerColor
    val resolvedContent = if (contentColor == Color.Unspecified) palette.crispWhite else contentColor
    val resolvedFocusedContainer = if (focusedContainerColor == Color.Unspecified) palette.electricCyan else focusedContainerColor
    val resolvedFocusedContent = if (focusedContentColor == Color.Unspecified) palette.void else focusedContentColor
    val resolvedBorder = if (borderColor == Color.Unspecified) palette.subtleBorder else borderColor
    val resolvedFocusedBorder = if (focusedBorderColor == Color.Unspecified) palette.crispWhite else focusedBorderColor
    val resolvedRevealActiveColor = if (revealActiveColor == Color.Unspecified) palette.electricCyan else revealActiveColor

    val interactionSource = remember { MutableInteractionSource() }
    var focused by remember { mutableStateOf(false) }
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val highlighted = (focused || hovered) && enabled
    val showReveal = enabled && (focused || hovered || pressed) && !revealLabel.isNullOrBlank()

    val scale by animateFloatAsState(if (highlighted) focusScale else 1f, label = "tvSurfaceScale")
    val bg = when {
        focused && enabled -> resolvedFocusedContainer
        hovered && enabled -> resolvedFocusedContainer.copy(alpha = 0.88f)
        else -> resolvedContainer
    }
    val fg = when {
        !enabled -> MutedSlate.copy(alpha = 0.45f)
        highlighted -> resolvedFocusedContent
        else -> resolvedContent
    }
    val strokeColor = if (highlighted) resolvedFocusedBorder else resolvedBorder
    val strokeWidth = if (highlighted) focusedBorderWidth else borderWidth

    val density = LocalDensity.current
    val gapPx = with(density) { 8.dp.roundToPx() }
    val edgeMarginPx = with(density) { 8.dp.roundToPx() }
    val positionProvider = remember(revealPlacement, gapPx, edgeMarginPx) {
        RevealLabelPositionProvider(
            placement = revealPlacement,
            gapPx = gapPx,
            edgeMarginPx = edgeMarginPx
        )
    }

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
            .hoverable(interactionSource = interactionSource, enabled = enabled)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        CompositionLocalProvider(
            LocalContentColor provides fg,
            TvLocalContentColor provides fg
        ) {
            content()
        }

        if (showReveal) {
            Popup(
                popupPositionProvider = positionProvider,
                properties = PopupProperties(
                    focusable = false,
                    dismissOnBackPress = false,
                    dismissOnClickOutside = false
                )
            ) {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn() + scaleIn(initialScale = 0.94f),
                    exit = fadeOut() + scaleOut(targetScale = 0.94f)
                ) {
                    Row(
                        modifier = Modifier
                            .shadow(10.dp, RoundedCornerShape(10.dp))
                            .background(TheaterVoid.copy(alpha = 0.96f), RoundedCornerShape(10.dp))
                            .border(
                                width = 1.5.dp,
                                color = if (revealActive) resolvedRevealActiveColor else ElectricCyan,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (revealActive) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(resolvedRevealActiveColor)
                            )
                        }
                        Text(
                            text = revealLabel.orEmpty(),
                            color = CrispWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean icon-only button whose name remains hidden until the user overlays a cursor
 * on it (hover), navigates to it via D-pad focus (moving button to button), or presses it.
 */
@Composable
fun TvRevealIconButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    activeColor: Color = Color.Unspecified,
    shape: Shape = RoundedCornerShape(12.dp),
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    focusedContainerColor: Color = Color.Unspecified,
    focusedContentColor: Color = Color.Unspecified,
    borderColor: Color = Color.Unspecified,
    focusedBorderColor: Color = Color.Unspecified,
    showActiveDot: Boolean = false,
    badgeText: String? = null,
    revealPlacement: RevealPlacement = RevealPlacement.Below,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalBrowserPalette.current
    val resolvedActive = if (activeColor == Color.Unspecified) palette.electricCyan else activeColor
    val resolvedContainer = if (containerColor == Color.Unspecified) {
        if (active) resolvedActive.copy(alpha = 0.16f) else palette.surfaceElevated
    } else {
        containerColor
    }
    val resolvedContent = if (contentColor == Color.Unspecified) {
        if (active) resolvedActive else palette.crispWhite
    } else {
        contentColor
    }
    val resolvedBorder = if (borderColor == Color.Unspecified) {
        if (active) resolvedActive.copy(alpha = 0.72f) else palette.subtleBorder
    } else {
        borderColor
    }

    TvClickSurface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        containerColor = resolvedContainer,
        contentColor = resolvedContent,
        focusedContainerColor = focusedContainerColor,
        focusedContentColor = focusedContentColor,
        borderColor = resolvedBorder,
        focusedBorderColor = focusedBorderColor,
        borderWidth = if (resolvedBorder == Color.Transparent) 0.dp else 1.dp,
        focusScale = 1.05f,
        revealLabel = label,
        revealPlacement = revealPlacement,
        revealActive = active,
        revealActiveColor = resolvedActive,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = label }
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
            content = content
        )

        if (!badgeText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-3).dp, y = 3.dp)
                    .background(
                        color = resolvedActive,
                        shape = RoundedCornerShape(6.dp)
                    )
                    .padding(horizontal = 4.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TheaterVoid,
                    lineHeight = 11.sp
                )
            }
        } else if (showActiveDot && active) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(resolvedActive)
            )
        }
    }
}

private class RevealLabelPositionProvider(
    private val placement: RevealPlacement,
    private val gapPx: Int,
    private val edgeMarginPx: Int
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val rawX: Int
        val rawY: Int

        when (placement) {
            RevealPlacement.Below -> {
                rawX = anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2
                val belowY = anchorBounds.bottom + gapPx
                val aboveY = anchorBounds.top - popupContentSize.height - gapPx
                rawY = if (belowY + popupContentSize.height <= windowSize.height - edgeMarginPx || aboveY < edgeMarginPx) {
                    belowY
                } else {
                    aboveY
                }
            }
            RevealPlacement.Above -> {
                rawX = anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2
                val aboveY = anchorBounds.top - popupContentSize.height - gapPx
                val belowY = anchorBounds.bottom + gapPx
                rawY = if (aboveY >= edgeMarginPx || belowY + popupContentSize.height > windowSize.height - edgeMarginPx) {
                    aboveY
                } else {
                    belowY
                }
            }
            RevealPlacement.End -> {
                val endX = anchorBounds.right + gapPx
                val startX = anchorBounds.left - popupContentSize.width - gapPx
                rawX = if (endX + popupContentSize.width <= windowSize.width - edgeMarginPx || startX < edgeMarginPx) {
                    endX
                } else {
                    startX
                }
                rawY = anchorBounds.top + (anchorBounds.height - popupContentSize.height) / 2
            }
        }

        val maxX = (windowSize.width - popupContentSize.width - edgeMarginPx).coerceAtLeast(edgeMarginPx)
        val maxY = (windowSize.height - popupContentSize.height - edgeMarginPx).coerceAtLeast(edgeMarginPx)
        return IntOffset(
            x = rawX.coerceIn(edgeMarginPx, maxX),
            y = rawY.coerceIn(edgeMarginPx, maxY)
        )
    }
}

@Composable
fun TvClickButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(12.dp),
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    focusedContainerColor: Color = Color.Unspecified,
    focusedContentColor: Color = Color.Unspecified,
    borderColor: Color = Color.Unspecified,
    focusedBorderColor: Color = Color.Unspecified,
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
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    focusedContainerColor: Color = Color.Unspecified,
    focusedContentColor: Color = Color.Unspecified,
    borderColor: Color = Color.Transparent,
    focusedBorderColor: Color = Color.Unspecified,
    revealLabel: String? = null,
    revealPlacement: RevealPlacement = RevealPlacement.Below,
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
        revealLabel = revealLabel,
        revealPlacement = revealPlacement,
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
    containerColor: Color = Color.Unspecified,
    focusedContainerColor: Color = Color.Unspecified,
    borderColor: Color = Color.Unspecified,
    focusedBorderColor: Color = Color.Unspecified,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalBrowserPalette.current
    TvClickSurface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        containerColor = if (containerColor == Color.Unspecified) palette.surface else containerColor,
        contentColor = palette.crispWhite,
        focusedContainerColor = if (focusedContainerColor == Color.Unspecified) palette.surfaceElevated else focusedContainerColor,
        focusedContentColor = palette.crispWhite,
        borderColor = if (borderColor == Color.Unspecified) palette.subtleBorder else borderColor,
        focusedBorderColor = if (focusedBorderColor == Color.Unspecified) palette.electricCyan else focusedBorderColor,
        borderWidth = 1.5.dp,
        focusedBorderWidth = 3.dp,
        focusScale = 1.04f,
        modifier = modifier,
        content = content
    )
}
