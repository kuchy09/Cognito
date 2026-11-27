package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.DotGridInk
import com.example.ui.theme.FolioShape
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppThemeMode
import com.example.ui.theme.MarginRuleRose
import com.example.ui.theme.MonoEyebrowStyle
import com.example.ui.theme.SubjectBiologyColor
import com.example.ui.theme.SubjectChemistryColor
import com.example.ui.theme.SubjectMathColor
import com.example.ui.theme.SubjectPhysicsColor

fun subjectAccentColor(subject: String): Color {
    return when {
        subject.contains("Chem", ignoreCase = true) -> SubjectChemistryColor
        subject.contains("Phys", ignoreCase = true) -> SubjectPhysicsColor
        subject.contains("Bio", ignoreCase = true) -> SubjectBiologyColor
        subject.contains("Math", ignoreCase = true) -> SubjectMathColor
        else -> SubjectPhysicsColor
    }
}

fun subjectCode(subject: String): String {
    return when {
        subject.contains("Chem", ignoreCase = true) -> "CH"
        subject.contains("Phys", ignoreCase = true) -> "PH"
        subject.contains("Bio", ignoreCase = true) -> "BI"
        subject.contains("Math", ignoreCase = true) -> "MA"
        else -> "ST"
    }
}

/**
 * Tactile archival paper backdrop adapting cleanly to Light, White-Brown, and Dark modes.
 */
@Composable
fun EduAiAtlasBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val themeMode = LocalAppThemeMode.current
    val bgColor = MaterialTheme.colorScheme.background
    val dotColor = when (themeMode) {
        AppThemeMode.LIGHT -> DotGridInk
        AppThemeMode.WHITE_BROWN -> Color(0x285B3A24)
        AppThemeMode.DARK -> Color(0x18FFFFFF)
    }
    val marginColor = when (themeMode) {
        AppThemeMode.LIGHT -> MarginRuleRose
        AppThemeMode.WHITE_BROWN -> Color(0x42B8542D)
        AppThemeMode.DARK -> Color(0x28F09D7E)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .drawBehind {
                val step = 28.dp.toPx()
                var x = step
                while (x < size.width) {
                    var y = step
                    while (y < size.height) {
                        drawCircle(color = dotColor, radius = 1.2.dp.toPx(), center = Offset(x, y))
                        y += step
                    }
                    x += step
                }
                val marginX = 20.dp.toPx()
                drawLine(
                    color = marginColor,
                    start = Offset(marginX, 0f),
                    end = Offset(marginX, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }
    ) {
        content()
    }
}

/**
 * Translucent Liquid Glass Button with specular top-edge refraction, glossy liquid gradient,
 * and spring press squish physics.
 */
@Composable
fun LiquidGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tintColor: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
) {
    val themeMode = LocalAppThemeMode.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 480f),
        label = "liquidGlassScale"
    )

    val shape = RoundedCornerShape(18.dp)
    val baseAlpha = if (enabled) 1f else 0.45f
    val glassFill = Brush.linearGradient(
        colors = listOf(
            tintColor.copy(alpha = 0.78f * baseAlpha),
            tintColor.copy(alpha = 0.92f * baseAlpha),
            tintColor.copy(alpha = 0.72f * baseAlpha)
        )
    )
    val rimHighlight = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = if (themeMode == AppThemeMode.DARK) 0.55f else 0.78f),
            tintColor.copy(alpha = 0.35f),
            Color.White.copy(alpha = 0.28f)
        )
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(glassFill, shape)
            .border(width = 1.3.dp, brush = rimHighlight, shape = shape)
            .drawBehind {
                // Liquid top-edge specular sheen arc
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.34f * baseAlpha),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.52f
                    ),
                    topLeft = Offset(3.dp.toPx(), 2.dp.toPx()),
                    size = Size(size.width - 6.dp.toPx(), size.height * 0.48f),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                )
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}

/**
 * Frosted Tinted Liquid Glass Pill for secondary actions and theme toggles.
 */
@Composable
fun LiquidGlassPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selected: Boolean = false,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val themeMode = LocalAppThemeMode.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 480f),
        label = "liquidPillScale"
    )

    val shape = RoundedCornerShape(14.dp)
    val glassBrush = if (selected) {
        Brush.verticalGradient(
            listOf(
                accentColor.copy(alpha = 0.85f),
                accentColor.copy(alpha = 0.95f)
            )
        )
    } else {
        val frostedTint = when (themeMode) {
            AppThemeMode.DARK -> Color.White.copy(alpha = 0.12f)
            AppThemeMode.WHITE_BROWN -> Color(0xFFFFF8EE).copy(alpha = 0.72f)
            AppThemeMode.LIGHT -> Color.White.copy(alpha = 0.75f)
        }
        Brush.verticalGradient(
            listOf(
                frostedTint,
                accentColor.copy(alpha = 0.08f)
            )
        )
    }

    val borderBrush = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (selected) 0.7f else 0.85f),
            accentColor.copy(alpha = if (selected) 0.5f else 0.25f)
        )
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .defaultMinSize(minHeight = 40.dp)
            .clip(shape)
            .background(glassBrush, shape)
            .border(1.1.dp, borderBrush, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = accentColor),
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) Color.White else accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun ThemeModeSelectorRow(
    currentMode: AppThemeMode,
    onSelectMode: (AppThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AppThemeMode.entries.forEach { mode ->
            val icon = when (mode) {
                AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                AppThemeMode.WHITE_BROWN -> Icons.Rounded.AutoStories
                AppThemeMode.DARK -> Icons.Rounded.DarkMode
            }
            LiquidGlassPill(
                text = mode.label,
                icon = icon,
                selected = currentMode == mode,
                onClick = { onSelectMode(mode) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun EduAiBrandMark(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    Canvas(modifier = modifier.size(34.dp)) {
        val w = size.width
        val h = size.height
        drawArc(
            color = secondary,
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.14f, h * 0.08f),
            size = Size(w * 0.72f, h * 0.72f),
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )
        val pages = Path().apply {
            moveTo(w * 0.16f, h * 0.78f)
            lineTo(w * 0.16f, h * 0.44f)
            quadraticTo(w * 0.34f, h * 0.36f, w * 0.50f, h * 0.48f)
            quadraticTo(w * 0.66f, h * 0.36f, w * 0.84f, h * 0.44f)
            lineTo(w * 0.84f, h * 0.78f)
            quadraticTo(w * 0.66f, h * 0.70f, w * 0.50f, h * 0.80f)
            quadraticTo(w * 0.34f, h * 0.70f, w * 0.16f, h * 0.78f)
            close()
        }
        drawPath(pages, color = primary.copy(alpha = 0.14f))
        drawPath(pages, color = primary, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
        drawLine(primary, Offset(w * 0.50f, h * 0.48f), Offset(w * 0.50f, h * 0.80f), 1.8.dp.toPx())
        drawCircle(color = GoldAccent, radius = 3.2.dp.toPx(), center = Offset(w * 0.50f, h * 0.22f))
    }
}

@Composable
fun AtlasPageHeader(
    eyebrow: String,
    title: String,
    subtitle: String? = null,
    trailing: @Composable RowScope.() -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                EduAiBrandMark()
                Column {
                    Text(
                        text = eyebrow.uppercase(),
                        style = MonoEyebrowStyle,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
        }
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
    }
}

@Composable
fun FolioCard(
    modifier: Modifier = Modifier,
    spineColor: Color? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val clickableMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(clickableMod),
        shape = FolioShape,
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        if (spineColor != null) {
            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .fillMaxHeight()
                        .background(spineColor)
                )
                Box(modifier = Modifier.weight(1f)) {
                    content()
                }
            }
        } else {
            content()
        }
    }
}

@Composable
fun SubjectMonogramStamp(subject: String, modifier: Modifier = Modifier) {
    val color = subjectAccentColor(subject)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = "${subjectCode(subject)} • ${subject.uppercase()}",
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

@Composable
fun CircularMasteryDial(
    percent: Int,
    label: String,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(68.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 6.dp.toPx()
                drawArc(
                    color = track,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = stroke)
                )
                drawArc(
                    color = primary,
                    startAngle = -90f,
                    sweepAngle = (percent.coerceIn(0, 100) / 100f) * 360f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Text(
                text = "$percent%",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleSmall,
                color = primary
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
