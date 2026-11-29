package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.LocalContentColor as TvLocalContentColor
import androidx.tv.material3.Surface
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvLiveEmerald
import com.example.ui.theme.TvOnPrimary
import com.example.ui.theme.TvPrimary
import com.example.ui.theme.TvSurfaceVariant
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.ui.theme.TvWarningAmber

@Composable
fun TvPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = ButtonDefaults.shape(shape = RoundedCornerShape(14.dp)),
        colors = ButtonDefaults.colors(
            containerColor = TvPrimary,
            contentColor = TvOnPrimary,
            focusedContainerColor = Color(0xFF7DD3FC),
            focusedContentColor = TvOnPrimary,
            disabledContainerColor = TvSurfaceVariant,
            disabledContentColor = TvTextSecondary
        ),
        border = ButtonDefaults.border(
            focusedBorder = Border(
                border = BorderStroke(3.dp, Color.White),
                shape = RoundedCornerShape(14.dp)
            )
        ),
        scale = ButtonDefaults.scale(focusedScale = 1.03f),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp)
    ) {
        val resolvedColor = TvLocalContentColor.current
        CompositionLocalProvider(LocalContentColor provides resolvedColor) {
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
                fontWeight = FontWeight.Bold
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

    Surface(
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(12.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = containerColor,
            contentColor = contentColor,
            focusedContainerColor = focusedContainer,
            focusedContentColor = TvOnPrimary
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(1.5.dp, borderColor),
                shape = RoundedCornerShape(12.dp)
            ),
            focusedBorder = Border(
                border = BorderStroke(3.dp, Color.White),
                shape = RoundedCornerShape(12.dp)
            )
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = if (largeMode) 1.07f else 1.04f)
    ) {
        val resolvedColor = TvLocalContentColor.current
        CompositionLocalProvider(LocalContentColor provides resolvedColor) {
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
    Surface(
        onClick = onClick,
        modifier = modifier
            .size(48.dp)
            .minimumInteractiveComponentSize(),
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(12.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) Color(0xFF0C4A6E) else Color(0xFF142033),
            contentColor = if (selected) Color(0xFFBAE6FD) else tint,
            focusedContainerColor = TvPrimary,
            focusedContentColor = TvOnPrimary
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(1.dp, if (selected) TvPrimary else TvBorderSubtle),
                shape = RoundedCornerShape(12.dp)
            ),
            focusedBorder = Border(
                border = BorderStroke(3.dp, Color.White),
                shape = RoundedCornerShape(12.dp)
            )
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.08f)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(10.dp)
        ) {
            val resolvedColor = TvLocalContentColor.current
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
