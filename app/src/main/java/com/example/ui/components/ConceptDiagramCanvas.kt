package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BlueprintCanvasBg
import com.example.ui.theme.BlueprintGridStroke
import com.example.ui.theme.FolioShape
import com.example.ui.theme.FormulaMonoStyle
import com.example.ui.theme.MonoEyebrowStyle
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConceptVisualizationCard(
    conceptTitle: String,
    visualizationPrompt: String,
    diagramType: String,
    keyEquation: String,
    keyLabels: List<String>,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = FolioShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Concept blueprint diagram",
                    tint = secondary,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "CONCEPT BLUEPRINT",
                        style = MonoEyebrowStyle,
                        color = secondary
                    )
                    Text(
                        text = conceptTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(184.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(BlueprintCanvasBg)
                    .border(1.dp, primary.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height

                    // Architectural Blueprint Grid
                    val gridStep = 22.dp.toPx()
                    var gx = gridStep
                    while (gx < w) {
                        drawLine(BlueprintGridStroke, Offset(gx, 0f), Offset(gx, h), 1f)
                        gx += gridStep
                    }
                    var gy = gridStep
                    while (gy < h) {
                        drawLine(BlueprintGridStroke, Offset(0f, gy), Offset(w, gy), 1f)
                        gy += gridStep
                    }

                    when (diagramType) {
                        "acid_base_scale" -> {
                            val barLeft = w * 0.08f
                            val barWidth = w * 0.84f
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFFE53935),
                                        Color(0xFFFB8C00),
                                        Color(0xFFFDD835),
                                        Color(0xFF43A047),
                                        Color(0xFF1E88E5),
                                        Color(0xFF0B5D56)
                                    )
                                ),
                                topLeft = Offset(barLeft, h * 0.78f),
                                size = Size(barWidth, 14f)
                            )
                            val curve = Path().apply {
                                moveTo(barLeft, h * 0.65f)
                                cubicTo(
                                    w * 0.35f, h * 0.63f,
                                    w * 0.48f, h * 0.58f,
                                    w * 0.50f, h * 0.38f
                                )
                                cubicTo(
                                    w * 0.52f, h * 0.18f,
                                    w * 0.68f, h * 0.16f,
                                    w * 0.92f, h * 0.15f
                                )
                            }
                            drawPath(curve, color = Color(0xFF5AD2C5), style = Stroke(width = 5f, cap = StrokeCap.Round))
                            drawLine(
                                color = Color.White.copy(alpha = 0.4f),
                                start = Offset(w * 0.50f, h * 0.10f),
                                end = Offset(w * 0.50f, h * 0.75f),
                                strokeWidth = 2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                            )
                            drawCircle(color = Color(0xFFF09D7E), radius = 10f, center = Offset(w * 0.50f, h * 0.38f))
                        }

                        "prism_refraction" -> {
                            val prism = Path().apply {
                                moveTo(w * 0.50f, h * 0.16f)
                                lineTo(w * 0.32f, h * 0.82f)
                                lineTo(w * 0.68f, h * 0.82f)
                                close()
                            }
                            drawPath(prism, color = Color(0x3370D6FF))
                            drawPath(prism, color = Color(0xFF90E0EF), style = Stroke(width = 4f))
                            drawLine(Color.White, Offset(w * 0.08f, h * 0.58f), Offset(w * 0.40f, h * 0.48f), strokeWidth = 5f)
                            drawLine(
                                Color.White.copy(alpha = 0.45f),
                                Offset(w * 0.30f, h * 0.38f),
                                Offset(w * 0.52f, h * 0.58f),
                                strokeWidth = 2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                            )
                            val spectrum = listOf(
                                Color(0xFFFF5252),
                                Color(0xFFFFAB40),
                                Color(0xFFFFEE58),
                                Color(0xFF69F0AE),
                                Color(0xFF40C4FF),
                                Color(0xFF8BBCE8)
                            )
                            spectrum.forEachIndexed { idx, col ->
                                val yOut = h * (0.45f + idx * 0.065f)
                                drawLine(col, Offset(w * 0.40f, h * 0.48f), Offset(w * 0.59f, yOut), strokeWidth = 3f)
                                drawLine(col, Offset(w * 0.59f, yOut), Offset(w * 0.92f, yOut + idx * 7f), strokeWidth = 4f)
                            }
                        }

                        "circuit_ohms" -> {
                            drawRoundRect(
                                color = Color(0xFF5AD2C5),
                                topLeft = Offset(w * 0.12f, h * 0.24f),
                                size = Size(w * 0.76f, h * 0.54f),
                                style = Stroke(width = 4f)
                            )
                            drawLine(Color(0xFFFFB74D), Offset(w * 0.08f, h * 0.44f), Offset(w * 0.16f, h * 0.44f), strokeWidth = 6f)
                            drawLine(Color(0xFFFFB74D), Offset(w * 0.10f, h * 0.54f), Offset(w * 0.14f, h * 0.54f), strokeWidth = 6f)
                            for (i in 0..5) {
                                val cx = w * (0.34f + i * 0.065f)
                                drawOval(
                                    color = Color(0xFFF09D78),
                                    topLeft = Offset(cx, h * 0.15f),
                                    size = Size(w * 0.05f, h * 0.18f),
                                    style = Stroke(width = 4f)
                                )
                            }
                            drawOval(
                                color = Color(0xFF8BBCE8).copy(alpha = 0.55f),
                                topLeft = Offset(w * 0.28f, h * 0.06f),
                                size = Size(w * 0.44f, h * 0.36f),
                                style = Stroke(width = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
                            )
                        }

                        "cell_energy" -> {
                            drawOval(
                                color = Color(0x285AD2C5),
                                topLeft = Offset(w * 0.12f, h * 0.18f),
                                size = Size(w * 0.76f, h * 0.64f)
                            )
                            drawOval(
                                color = Color(0xFF5AD2C5),
                                topLeft = Offset(w * 0.12f, h * 0.18f),
                                size = Size(w * 0.76f, h * 0.64f),
                                style = Stroke(width = 4f)
                            )
                            val cristae = Path().apply {
                                moveTo(w * 0.22f, h * 0.50f)
                                cubicTo(w * 0.30f, h * 0.28f, w * 0.38f, h * 0.72f, w * 0.46f, h * 0.44f)
                                cubicTo(w * 0.54f, h * 0.22f, w * 0.62f, h * 0.72f, w * 0.74f, h * 0.46f)
                            }
                            drawPath(cristae, color = Color(0xFFFFB74D), style = Stroke(width = 5f, cap = StrokeCap.Round))
                            drawCircle(color = Color(0xFF69F0AE), radius = 14f, center = Offset(w * 0.74f, h * 0.46f))
                        }

                        "quadratic_curve" -> {
                            drawLine(Color.White.copy(alpha = 0.4f), Offset(w * 0.1f, h * 0.65f), Offset(w * 0.9f, h * 0.65f), 2f)
                            drawLine(Color.White.copy(alpha = 0.4f), Offset(w * 0.5f, h * 0.10f), Offset(w * 0.5f, h * 0.90f), 2f)
                            val parabola = Path().apply {
                                moveTo(w * 0.22f, h * 0.16f)
                                quadraticTo(w * 0.50f, h * 1.02f, w * 0.78f, h * 0.16f)
                            }
                            drawPath(parabola, color = Color(0xFF5AD2C5), style = Stroke(width = 5f, cap = StrokeCap.Round))
                            drawCircle(Color(0xFFFFB74D), 9f, Offset(w * 0.36f, h * 0.65f))
                            drawCircle(Color(0xFFFFB74D), 9f, Offset(w * 0.64f, h * 0.65f))
                            drawCircle(Color(0xFFF09D78), 9f, Offset(w * 0.50f, h * 0.59f))
                        }

                        else -> {
                            val cx = w * 0.5f
                            val cy = h * 0.5f
                            drawCircle(color = Color(0xFFF09D7E), radius = 18f, center = Offset(cx, cy))
                            listOf(0.24f, 0.42f).forEachIndexed { idx, rFactor ->
                                val rx = h * rFactor
                                drawCircle(
                                    color = if (idx == 0) Color(0xFF5AD2C5) else Color(0xFF8BBCE8),
                                    radius = rx,
                                    center = Offset(cx, cy),
                                    style = Stroke(width = 3f)
                                )
                                val count = if (idx == 0) 2 else 6
                                for (k in 0 until count) {
                                    val ang = (2.0 * Math.PI * k / count) + 0.4
                                    drawCircle(
                                        color = Color(0xFFFFEE58),
                                        radius = 6f,
                                        center = Offset(
                                            cx + (rx * cos(ang)).toFloat(),
                                            cy + (rx * sin(ang)).toFloat()
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                if (keyEquation.isNotBlank()) {
                    Surface(
                        color = Color(0xCC06101C),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, Color(0x665AD2C5)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = keyEquation,
                            style = FormulaMonoStyle,
                            color = Color(0xFF8CE6DB),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            if (keyLabels.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    keyLabels.forEach { label ->
                        AssistChip(
                            onClick = {},
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "VISUAL DESIGN SPEC: $visualizationPrompt",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
