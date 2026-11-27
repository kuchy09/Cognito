package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.AtlasPageHeader
import com.example.ui.components.FolioCard
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.SubjectMonogramStamp
import com.example.ui.components.subjectAccentColor
import com.example.ui.theme.BlueprintCanvasBg
import com.example.ui.theme.BlueprintGridStroke
import com.example.ui.theme.FolioShape
import com.example.ui.theme.FormulaMonoStyle
import com.example.ui.theme.MonoEyebrowStyle
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.log10
import kotlin.math.sin

@Composable
fun VirtualLabScreen(modifier: Modifier = Modifier) {
    var selectedExperiment by remember { mutableIntStateOf(0) }

    var yawDegrees by remember { mutableFloatStateOf(24f) }
    var pitchDegrees by remember { mutableFloatStateOf(16f) }

    var naohAddedMl by remember { mutableFloatStateOf(10f) }
    var isDripping by remember { mutableStateOf(false) }

    var incidentAngleDeg by remember { mutableFloatStateOf(38f) }
    var refractiveIndex by remember { mutableFloatStateOf(1.52f) }

    var voltageV by remember { mutableFloatStateOf(12f) }
    var resistanceOhm by remember { mutableFloatStateOf(4f) }
    var coilTurns by remember { mutableFloatStateOf(6f) }
    var animPhase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isDripping, selectedExperiment) {
        while (true) {
            delay(50L)
            animPhase = (animPhase + 0.14f) % (2f * PI.toFloat())
            if (isDripping && selectedExperiment == 0) {
                naohAddedMl = (naohAddedMl + 0.45f).coerceAtMost(45f)
                if (naohAddedMl >= 45f) isDripping = false
            }
        }
    }

    val activeSubject = if (selectedExperiment == 0) "Chemistry" else "Physics"

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                AtlasPageHeader(
                    eyebrow = "PILLAR 03 // DRAFTING SCIENCE LAB",
                    title = "Virtual 3D Laboratory",
                    subtitle = "Drag inside the blueprint viewport to orbit apparatus. Zero physical reagents needed."
                )
            }

            item {
                Surface(
                    shape = FolioShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_lab_banner),
                            contentDescription = "Virtual 3D Science Lab Bench",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0x990B192C))
                                .padding(14.dp),
                            contentAlignment = Alignment.BottomStart
                        ) {
                            Text(
                                text = "SIMULATION BENCH • REAL STOICHIOMETRY, OPTICS & ELECTROMAGNETISM",
                                style = MonoEyebrowStyle,
                                color = Color(0xFF9FE7DE)
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedExperiment == 0,
                        onClick = { selectedExperiment = 0 },
                        label = { Text("Acid-Base 3D") },
                        modifier = Modifier.testTag("lab_exp_titration")
                    )
                    FilterChip(
                        selected = selectedExperiment == 1,
                        onClick = { selectedExperiment = 1 },
                        label = { Text("Optics Prism") },
                        modifier = Modifier.testTag("lab_exp_optics")
                    )
                    FilterChip(
                        selected = selectedExperiment == 2,
                        onClick = { selectedExperiment = 2 },
                        label = { Text("Circuit & Coil") },
                        modifier = Modifier.testTag("lab_exp_circuit")
                    )
                }
            }

            item {
                Surface(
                    shape = FolioShape,
                    color = BlueprintCanvasBg,
                    border = BorderStroke(1.5.dp, subjectAccentColor(activeSubject).copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .testTag("virtual_3d_canvas")
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                yawDegrees = (yawDegrees + dragAmount.x * 0.25f).coerceIn(-65f, 65f)
                                pitchDegrees = (pitchDegrees + dragAmount.y * 0.2f).coerceIn(-30f, 45f)
                            }
                        }
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Blueprint drafting grid background
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val step = 24.dp.toPx()
                            var x = step
                            while (x < size.width) {
                                drawLine(BlueprintGridStroke, Offset(x, 0f), Offset(x, size.height), 1f)
                                x += step
                            }
                            var y = step
                            while (y < size.height) {
                                drawLine(BlueprintGridStroke, Offset(0f, y), Offset(size.width, y), 1f)
                                y += step
                            }
                        }

                        when (selectedExperiment) {
                            0 -> Titration3DCanvas(
                                naohMl = naohAddedMl,
                                yaw = yawDegrees,
                                pitch = pitchDegrees,
                                animPhase = animPhase,
                                isDripping = isDripping
                            )
                            1 -> Prism3DCanvas(
                                incidentDeg = incidentAngleDeg,
                                nGlass = refractiveIndex,
                                yaw = yawDegrees,
                                pitch = pitchDegrees
                            )
                            else -> Solenoid3DCanvas(
                                voltage = voltageV,
                                resistance = resistanceOhm,
                                turns = coilTurns.toInt(),
                                yaw = yawDegrees,
                                pitch = pitchDegrees,
                                animPhase = animPhase
                            )
                        }

                        Surface(
                            color = Color(0xCC06101C),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, Color(0x558BBCE8)),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "ORBIT YAW ${yawDegrees.toInt()}° / PITCH ${pitchDegrees.toInt()}°",
                                style = MonoEyebrowStyle,
                                color = Color(0xFF9FE7DE),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            item {
                FolioCard(spineColor = subjectAccentColor(activeSubject)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SubjectMonogramStamp(subject = activeSubject)
                        when (selectedExperiment) {
                            0 -> {
                                val ph = computeStrongAcidBasePh(naohAddedMl)
                                Text(
                                    text = "pH = ${"%.2f".format(ph)}  |  NaOH = ${"%.1f".format(naohAddedMl)} mL",
                                    style = FormulaMonoStyle,
                                    color = subjectAccentColor("Chemistry")
                                )
                                Text(
                                    text = "Flask: 25.0 mL of 0.10 M HCl + Phenolphthalein indicator. Equivalence point at 25.0 mL (pH 7.00).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Slider(
                                    value = naohAddedMl,
                                    onValueChange = { naohAddedMl = it },
                                    valueRange = 0f..45f
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    LiquidGlassButton(
                                        text = if (isDripping) "Close Stopcock" else "Open Stopcock",
                                        tintColor = subjectAccentColor("Chemistry"),
                                        onClick = { isDripping = !isDripping },
                                        modifier = Modifier.weight(1f).testTag("titration_drip_button")
                                    )
                                    LiquidGlassPill(
                                        text = "Reset Flask",
                                        accentColor = subjectAccentColor("Chemistry"),
                                        onClick = {
                                            isDripping = false
                                            naohAddedMl = 0f
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            1 -> {
                                val theta1Rad = incidentAngleDeg * PI / 180.0
                                val sinTheta2 = (sin(theta1Rad) / refractiveIndex).coerceIn(-1.0, 1.0)
                                val theta2Deg = asin(sinTheta2) * 180.0 / PI
                                Text(
                                    text = "n₁ sin(${incidentAngleDeg.toInt()}°) = ${"%.2f".format(refractiveIndex)} sin(${"%.1f".format(theta2Deg)}°)",
                                    style = FormulaMonoStyle,
                                    color = subjectAccentColor("Physics")
                                )
                                Text("Incident Angle θ₁ (${incidentAngleDeg.toInt()}°)", style = MaterialTheme.typography.labelMedium)
                                Slider(
                                    value = incidentAngleDeg,
                                    onValueChange = { incidentAngleDeg = it },
                                    valueRange = 10f..75f
                                )
                                Text("Glass Refractive Index n₂ (${"%.2f".format(refractiveIndex)})", style = MaterialTheme.typography.labelMedium)
                                Slider(
                                    value = refractiveIndex,
                                    onValueChange = { refractiveIndex = it },
                                    valueRange = 1.33f..1.85f
                                )
                            }

                            else -> {
                                val current = voltageV / resistanceOhm.coerceAtLeast(0.5f)
                                val power = voltageV * current
                                Text(
                                    text = "I = ${"%.2f".format(current)} A  |  P = ${"%.1f".format(power)} W",
                                    style = FormulaMonoStyle,
                                    color = subjectAccentColor("Physics")
                                )
                                Text("Voltage EMF: ${voltageV.toInt()} V", style = MaterialTheme.typography.labelMedium)
                                Slider(value = voltageV, onValueChange = { voltageV = it }, valueRange = 1f..24f)
                                Text("Load Resistance: ${resistanceOhm.toInt()} Ω", style = MaterialTheme.typography.labelMedium)
                                Slider(value = resistanceOhm, onValueChange = { resistanceOhm = it }, valueRange = 1f..20f)
                                Text("Solenoid Turns (N): ${coilTurns.toInt()}", style = MaterialTheme.typography.labelMedium)
                                Slider(value = coilTurns, onValueChange = { coilTurns = it }, valueRange = 3f..10f)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun computeStrongAcidBasePh(naohMl: Float): Double {
    val molesAcid = 0.025 * 0.10
    val molesBase = (naohMl / 1000.0) * 0.10
    val totalVol = 0.025 + (naohMl / 1000.0)
    return when {
        molesAcid - molesBase > 1e-6 -> {
            val h = (molesAcid - molesBase) / totalVol
            -log10(h)
        }
        molesBase - molesAcid > 1e-6 -> {
            val oh = (molesBase - molesAcid) / totalVol
            14.0 + log10(oh)
        }
        else -> 7.0
    }
}

@Composable
private fun Titration3DCanvas(
    naohMl: Float,
    yaw: Float,
    pitch: Float,
    animPhase: Float,
    isDripping: Boolean
) {
    val ph = computeStrongAcidBasePh(naohMl)
    val liquidColor = when {
        ph < 6.8 -> Color(0x664FC3F7)
        ph < 8.2 -> Color(0x88F48FB1)
        else -> Color(0xCCE91E63)
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val shiftX = yaw * 1.4f
        val shiftY = pitch * 0.8f

        val bench = Path().apply {
            moveTo(w * 0.08f, h * 0.88f)
            lineTo(w * 0.22f + shiftX * 0.3f, h * 0.72f + shiftY * 0.2f)
            lineTo(w * 0.86f + shiftX * 0.3f, h * 0.72f + shiftY * 0.2f)
            lineTo(w * 0.94f, h * 0.88f)
            close()
        }
        drawPath(bench, color = Color(0xFF172C46))
        drawPath(bench, color = Color(0xFF5AD2C5).copy(alpha = 0.45f), style = Stroke(width = 2f))

        val standX = w * 0.32f + shiftX * 0.35f
        drawLine(Color(0xFF90A4AE), Offset(standX, h * 0.14f), Offset(standX, h * 0.78f), strokeWidth = 8f)
        drawLine(Color(0xFF90A4AE), Offset(standX, h * 0.26f), Offset(w * 0.50f + shiftX * 0.4f, h * 0.26f), strokeWidth = 6f)

        val burX = w * 0.50f + shiftX * 0.4f
        drawRect(
            color = Color(0x4480DEEA),
            topLeft = Offset(burX - 10f, h * 0.12f),
            size = Size(20f, h * 0.32f)
        )
        drawRect(
            color = Color(0xFFB2EBF2),
            topLeft = Offset(burX - 10f, h * 0.12f),
            size = Size(20f, h * 0.32f),
            style = Stroke(width = 2.5f)
        )

        if (isDripping) {
            val dropY = h * (0.45f + ((animPhase / (2f * PI.toFloat())) * 0.17f))
            drawCircle(color = Color(0xFF80DEEA), radius = 5f, center = Offset(burX, dropY))
        }

        val flaskCx = burX
        val flaskBaseY = h * 0.78f + shiftY * 0.2f
        val flaskPath = Path().apply {
            moveTo(flaskCx - 14f, h * 0.52f)
            lineTo(flaskCx + 14f, h * 0.52f)
            lineTo(flaskCx + 14f, h * 0.59f)
            lineTo(flaskCx + 52f, flaskBaseY)
            lineTo(flaskCx - 52f, flaskBaseY)
            lineTo(flaskCx - 14f, h * 0.59f)
            close()
        }
        val fillPath = Path().apply {
            moveTo(flaskCx - 34f, flaskBaseY - 40f)
            lineTo(flaskCx + 34f, flaskBaseY - 40f)
            lineTo(flaskCx + 50f, flaskBaseY - 2f)
            lineTo(flaskCx - 50f, flaskBaseY - 2f)
            close()
        }
        drawPath(fillPath, color = liquidColor)
        drawOval(
            color = liquidColor.copy(alpha = 0.9f),
            topLeft = Offset(flaskCx - 34f, flaskBaseY - 47f),
            size = Size(68f, 14f)
        )
        drawPath(flaskPath, color = Color(0xFFE0F7FA), style = Stroke(width = 3f))
    }
}

@Composable
private fun Prism3DCanvas(
    incidentDeg: Float,
    nGlass: Float,
    yaw: Float,
    pitch: Float
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val depthX = yaw * 0.65f
        val depthY = -18f + pitch * 0.45f

        val pTop = Offset(w * 0.50f, h * 0.20f)
        val pLeft = Offset(w * 0.34f, h * 0.78f)
        val pRight = Offset(w * 0.66f, h * 0.78f)

        val bTop = pTop + Offset(depthX, depthY)
        val bLeft = pLeft + Offset(depthX, depthY)
        val bRight = pRight + Offset(depthX, depthY)

        val backFace = Path().apply {
            moveTo(bTop.x, bTop.y); lineTo(bLeft.x, bLeft.y); lineTo(bRight.x, bRight.y); close()
        }
        drawPath(backFace, color = Color(0x2290E0EF))
        drawPath(backFace, color = Color(0x6690E0EF), style = Stroke(2f))

        drawLine(Color(0x8890E0EF), pTop, bTop, 2f)
        drawLine(Color(0x8890E0EF), pLeft, bLeft, 2f)
        drawLine(Color(0x8890E0EF), pRight, bRight, 2f)

        val frontFace = Path().apply {
            moveTo(pTop.x, pTop.y); lineTo(pLeft.x, pLeft.y); lineTo(pRight.x, pRight.y); close()
        }
        drawPath(frontFace, Brush.linearGradient(listOf(Color(0x44CAF0F8), Color(0x2200B4D8))))
        drawPath(frontFace, color = Color(0xFF90E0EF), style = Stroke(3.5f))

        val hitIn = Offset(w * 0.42f, h * 0.49f)
        val beamStart = Offset(w * 0.08f, hitIn.y + sin((incidentDeg - 35f) * PI / 180.0).toFloat() * 95f)
        drawLine(Color.White, beamStart, hitIn, strokeWidth = 5f, cap = StrokeCap.Round)

        drawLine(
            Color.White.copy(alpha = 0.45f),
            hitIn + Offset(-45f, -30f),
            hitIn + Offset(45f, 30f),
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
        )

        val spread = (nGlass - 1.25f) * 28f
        val spectrum = listOf(
            Color(0xFFFF5252),
            Color(0xFFFFAB40),
            Color(0xFFFFEE58),
            Color(0xFF69F0AE),
            Color(0xFF40C4FF),
            Color(0xFF8BBCE8)
        )
        spectrum.forEachIndexed { idx, col ->
            val exitPt = Offset(w * 0.58f, h * (0.47f + idx * 0.032f))
            drawLine(col, hitIn, exitPt, strokeWidth = 3f)
            drawLine(col, exitPt, Offset(w * 0.94f, exitPt.y + idx * spread), strokeWidth = 4.5f, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun Solenoid3DCanvas(
    voltage: Float,
    resistance: Float,
    turns: Int,
    yaw: Float,
    pitch: Float,
    animPhase: Float
) {
    val current = voltage / resistance.coerceAtLeast(0.5f)
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val shiftX = yaw * 0.7f
        val shiftY = pitch * 0.5f

        drawRoundRect(
            color = Color(0xFF5AD2C5),
            topLeft = Offset(w * 0.14f, h * 0.26f),
            size = Size(w * 0.72f, h * 0.54f),
            style = Stroke(width = 4f)
        )

        val dotCount = 8
        for (i in 0 until dotCount) {
            val t = ((animPhase / (2f * PI.toFloat())) * (0.5f + current * 0.15f) + i.toFloat() / dotCount) % 1f
            val x = w * (0.14f + t * 0.72f)
            drawCircle(Color(0xFFFFEE58), radius = 5.5f, center = Offset(x, h * 0.80f))
        }

        val coreLeft = w * 0.28f + shiftX * 0.2f
        val coreWidth = w * 0.44f
        val coreTop = h * 0.21f + shiftY * 0.2f
        drawRoundRect(
            color = Color(0xFF455A64),
            topLeft = Offset(coreLeft, coreTop),
            size = Size(coreWidth, 34f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(16f, 16f)
        )

        val step = coreWidth / (turns + 1)
        for (i in 1..turns) {
            val cx = coreLeft + i * step
            drawOval(
                color = Color(0xFFF09D78),
                topLeft = Offset(cx - 10f, coreTop - 10f),
                size = Size(20f, 54f),
                style = Stroke(width = 4.5f)
            )
        }

        val fluxAlpha = (0.25f + (current * turns) * 0.015f).coerceIn(0.25f, 0.95f)
        listOf(1.2f, 1.55f).forEach { scale ->
            drawOval(
                color = Color(0xFF8BBCE8).copy(alpha = fluxAlpha),
                topLeft = Offset(
                    coreLeft - coreWidth * (scale - 1f) * 0.5f,
                    coreTop - 26f * scale
                ),
                size = Size(coreWidth * scale, 52f * scale + 34f),
                style = Stroke(width = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f)))
            )
        }
    }
}
