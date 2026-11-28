package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalAppThemeMode
import kotlin.math.abs
import kotlin.math.roundToInt

data class GlassDockDestination(
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

/**
 * Round-edge hovering glassmorphism navigation dock with a fluid, stretching
 * liquid glass capsule that glides smoothly between destinations.
 */
@Composable
fun LiquidGlassBottomDock(
    destinations: List<GlassDockDestination>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val themeMode = LocalAppThemeMode.current
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val secondary = MaterialTheme.colorScheme.secondary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant

    val dockShape = RoundedCornerShape(32.dp)
    val capsuleShape = RoundedCornerShape(24.dp)

    val dockFillBrush = when (themeMode) {
        AppThemeMode.LIGHT -> Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.78f),
                Color(0xFFF1F5F3).copy(alpha = 0.64f)
            )
        )
        AppThemeMode.WHITE_BROWN -> Brush.verticalGradient(
            listOf(
                Color(0xFFFFFAF2).copy(alpha = 0.80f),
                Color(0xFFEADBC8).copy(alpha = 0.66f)
            )
        )
        AppThemeMode.DARK -> Brush.verticalGradient(
            listOf(
                Color(0xFF1D292E).copy(alpha = 0.82f),
                Color(0xFF131C20).copy(alpha = 0.72f)
            )
        )
    }

    val dockRimBrush = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (themeMode == AppThemeMode.DARK) 0.34f else 0.90f),
            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            Color.White.copy(alpha = if (themeMode == AppThemeMode.DARK) 0.16f else 0.45f)
        )
    )

    val capsuleFillBrush = Brush.linearGradient(
        listOf(
            primary.copy(alpha = 0.84f),
            primary.copy(alpha = 0.94f),
            secondary.copy(alpha = 0.76f)
        )
    )

    val capsuleRimBrush = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (themeMode == AppThemeMode.DARK) 0.60f else 0.85f),
            primary.copy(alpha = 0.42f),
            Color.White.copy(alpha = 0.32f)
        )
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(
                horizontal = 8.dp,
                vertical = 6.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        val isNarrow = maxWidth < 380.dp
        Box(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .height(if (isNarrow) 66.dp else 72.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = dockShape,
                    ambientColor = primary.copy(alpha = 0.24f),
                    spotColor = Color.Black.copy(alpha = 0.30f)
                )
                .clip(dockShape)
                .background(dockFillBrush, dockShape)
                .border(width = 1.25.dp, brush = dockRimBrush, shape = dockShape)
                .drawBehind {
                    // Upper glass refraction sheen across the hovering dock
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (themeMode == AppThemeMode.DARK) 0.12f else 0.44f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = size.height * 0.46f
                        ),
                        topLeft = Offset(4.dp.toPx(), 2.dp.toPx()),
                        size = Size(size.width - 8.dp.toPx(), size.height * 0.44f),
                        cornerRadius = CornerRadius(28.dp.toPx(), 28.dp.toPx())
                    )
                }
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val count = destinations.size.coerceAtLeast(1)
                val slotWidth = maxWidth / count
                val isNarrowSlot = maxWidth < 360.dp

                val animatedPos by animateFloatAsState(
                    targetValue = selectedIndex.toFloat(),
                    animationSpec = spring(dampingRatio = 0.64f, stiffness = 340f),
                    label = "liquidCapsulePosition"
                )
                // Droplet elongation factor peaks mid-flight between tabs
                val travelFactor = (abs(animatedPos - animatedPos.roundToInt()) * 2f).coerceIn(0f, 1f)
                val capsuleScaleX = 1f + (0.14f * travelFactor)
                val capsuleScaleY = 1f - (0.08f * travelFactor)

                // Sliding Liquid Glass Capsule
                Box(
                    modifier = Modifier
                        .offset(x = slotWidth * animatedPos)
                        .width(slotWidth)
                        .fillMaxHeight()
                        .padding(horizontal = 2.dp)
                        .graphicsLayer {
                            scaleX = capsuleScaleX
                            scaleY = capsuleScaleY
                        }
                        .clip(capsuleShape)
                        .background(capsuleFillBrush, capsuleShape)
                        .border(width = 1.2.dp, brush = capsuleRimBrush, shape = capsuleShape)
                        .drawBehind {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = if (themeMode == AppThemeMode.DARK) 0.28f else 0.42f),
                                        Color.Transparent
                                    ),
                                    startY = 0f,
                                    endY = size.height * 0.50f
                                ),
                                topLeft = Offset(3.dp.toPx(), 2.dp.toPx()),
                                size = Size(size.width - 6.dp.toPx(), size.height * 0.46f),
                                cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx())
                            )
                        }
                )

                // Dock Destinations
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    destinations.forEachIndexed { idx, item ->
                        val isSelected = selectedIndex == idx
                        val tintColor by animateColorAsState(
                            targetValue = if (isSelected) onPrimary else inactiveColor,
                            animationSpec = spring(stiffness = 420f),
                            label = "dockItemColor"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.12f else 0.96f,
                            animationSpec = spring(dampingRatio = 0.6f, stiffness = 420f),
                            label = "dockIconScale"
                        )
                        val interactionSource = remember { MutableInteractionSource() }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(capsuleShape)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = { onSelect(idx) }
                                )
                                .testTag(item.testTag),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = tintColor,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = item.label,
                                color = tintColor,
                                fontSize = if (isNarrowSlot) 9.5.sp else 11.sp,
                                lineHeight = if (isNarrowSlot) 10.sp else 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
