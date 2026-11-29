package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvLiveEmerald
import com.example.ui.theme.TvOnPrimary
import com.example.ui.theme.TvPrimary
import com.example.ui.theme.TvSurfaceVariant
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.ui.theme.TvWarningAmber

/**
 * Unified interactive container that works reliably with BOTH touchscreen taps/long-press
 * (Android Mobile / Tablet) AND hardware D-pad navigation / OK key presses (Android TV),
 * with crisp high-contrast focus borders.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DualSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(12.dp),
    containerColor: Color,
    contentColor: Color,
    focusedContainerColor: Color = containerColor,
    focusedContentColor: Color = contentColor,
    disabledContainerColor: Color = containerColor,
    disabledContentColor: Color = contentColor,
    borderStroke: BorderStroke? = null,
    focusedBorderStroke: BorderStroke = BorderStroke(3.dp, Color.White),
    focusedScale: Float = 1.0f,
    onFocusChange: ((Boolean) -> Unit)? = null,
    content: @Composable (isFocused: Boolean, resolvedContentColor: Color) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    if (onFocusChange != null) {
        LaunchedEffect(isFocused) {
            onFocusChange(isFocused)
        }
    }

    val resolvedContainer = when {
        !enabled -> disabledContainerColor
        isFocused -> focusedContainerColor
        else -> containerColor
    }
    val resolvedContent = when {
        !enabled -> disabledContentColor
        isFocused -> focusedContentColor
        else -> contentColor
    }
    val resolvedBorder = if (isFocused && enabled) focusedBorderStroke else borderStroke

    Surface(
        modifier = modifier
            .then(
                if (focusedScale != 1.0f && isFocused && enabled) {
                    Modifier.graphicsLayer {
                        scaleX = focusedScale
                        scaleY = focusedScale
                    }
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                enabled = enabled,
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = shape,
        color = resolvedContainer,
        contentColor = resolvedContent,
        border = resolvedBorder
    ) {
        CompositionLocalProvider(LocalContentColor provides resolvedContent) {
            content(isFocused, resolvedContent)
        }
    }
}

@Composable
fun TvPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    DualSurface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(14.dp),
        containerColor = TvPrimary,
        contentColor = TvOnPrimary,
        focusedContainerColor = Color(0xFF7DD3FC),
        focusedContentColor = TvOnPrimary,
        disabledContainerColor = TvSurfaceVariant,
        disabledContentColor = TvTextSecondary,
        focusedBorderStroke = BorderStroke(3.dp, Color.White),
        focusedScale = 1.03f
    ) { _, resolvedColor ->
        Row(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = resolvedColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = resolvedColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TvActionChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selected: Boolean = false,
    highlightAmber: Boolean = false,
    largeMode: Boolean = false
) {
    val containerColor = when {
        highlightAmber -> Color(0xFF452906)
        selected -> Color(0xFF0C4A6E)
        else -> Color(0xFF142033)
    }
    val contentColor = when {
        highlightAmber -> Color(0xFFFDE68A)
        selected -> Color(0xFFBAE6FD)
        else -> TvTextPrimary
    }
    val borderColor = when {
        highlightAmber -> TvWarningAmber
        selected -> TvPrimary
        else -> Color(0xFF475569)
    }
    val focusedContainer = if (highlightAmber) TvWarningAmber else TvPrimary

    DualSurface(
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(12.dp),
        containerColor = containerColor,
        contentColor = contentColor,
        focusedContainerColor = focusedContainer,
        focusedContentColor = TvOnPrimary,
        borderStroke = BorderStroke(1.5.dp, borderColor),
        focusedBorderStroke = BorderStroke(3.dp, Color.White),
        focusedScale = if (largeMode) 1.07f else 1.04f
    ) { _, resolvedColor ->
        Row(
            modifier = Modifier.padding(
                horizontal = if (largeMode) 16.dp else 14.dp,
                vertical = if (largeMode) 11.dp else 10.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (largeMode) 9.dp else 8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = resolvedColor,
                    modifier = Modifier.size(if (largeMode) 20.dp else 18.dp)
                )
            }
            Text(
                text = label,
                color = resolvedColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                style = if (largeMode) {
                    MaterialTheme.typography.labelLarge.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    MaterialTheme.typography.labelLarge
                }
            )
        }
    }
}

@Composable
fun TvIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    tint: Color = TvTextPrimary
) {
    DualSurface(
        onClick = onClick,
        modifier = modifier
            .size(48.dp)
            .minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(12.dp),
        containerColor = if (selected) Color(0xFF0C4A6E) else Color(0xFF142033),
        contentColor = if (selected) Color(0xFFBAE6FD) else tint,
        focusedContainerColor = TvPrimary,
        focusedContentColor = TvOnPrimary,
        borderStroke = BorderStroke(1.dp, if (selected) TvPrimary else TvBorderSubtle),
        focusedBorderStroke = BorderStroke(3.dp, Color.White),
        focusedScale = 1.08f
    ) { _, resolvedColor ->
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = resolvedColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun LiveStatusBadge(
    label: String,
    isLive: Boolean = true,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (isLive) TvLiveEmerald.copy(alpha = 0.18f)
                else TvSurfaceVariant
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (isLive) TvLiveEmerald else TvTextSecondary)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isLive) TvLiveEmerald else TvTextSecondary
        )
    }
}
