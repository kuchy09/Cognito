package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class ScienceExperiment(
    val id: String,
    val title: String,
    val category: String,
    val description: String,
    val difficulty: String,
    val durationMinutes: Int,
    val apparatus: List<String>,
    val steps: List<String>
)

@Composable
fun VirtualLabScreen(modifier: Modifier = Modifier) {
    var showImmersiveLab by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("All") }
    var activeExperiment by remember { mutableStateOf<ScienceExperiment?>(null) }
    var completedSteps by remember { mutableStateOf(setOf<Int>()) }

    val experiments = remember {
        listOf(
            ScienceExperiment(
                id = "exp_1",
                title = "Acid-Base Neutralization Titration",
                category = "Chemistry",
                description = "Determine the concentration of an unknown hydrochloric acid solution using sodium hydroxide with a phenolphthalein indicator.",
                difficulty = "Intermediate",
                durationMinutes = 25,
                apparatus = listOf("Burette", "Pipette", "Conical Flask", "Phenolphthalein Indicator", "NaOH Solution", "HCl Solution"),
                steps = listOf(
                    "Rinse and fill the burette with 0.1M NaOH solution, ensuring no air bubbles are trapped at the tip.",
                    "Pipette 25.0 mL of HCl solution into a clean conical flask and add 2 drops of phenolphthalein indicator.",
                    "Slowly titrate NaOH into the HCl while swirling the flask until the solution turns a permanent pale pink.",
                    "Record the final burette reading and repeat for concordant titre values (within 0.1 mL)."
                )
            ),
            ScienceExperiment(
                id = "exp_2",
                title = "Hooke's Law & Spring Elasticity",
                category = "Physics",
                description = "Investigate the linear relationship between stretching force and spring extension to calculate the spring constant k.",
                difficulty = "Beginner",
                durationMinutes = 20,
                apparatus = listOf("Retort Stand", "Helical Spring", "Slotted Mass Set (100g-1kg)", "Metre Rule", "Pointer Mass Hanger"),
                steps = listOf(
                    "Mount the helical spring vertically on the retort stand and align the metre rule alongside it.",
                    "Record the initial zero-load position of the pointer on the metre rule.",
                    "Hang a 100g mass onto the hanger and record the new extended position.",
                    "Increment the mass in 100g steps up to 800g, recording the extension x for each load F.",
                    "Plot Force (F) versus Extension (x) to determine gradient k."
                )
            ),
            ScienceExperiment(
                id = "exp_3",
                title = "Microscopic Observation of Plant Mitosis",
                category = "Biology",
                description = "Examine onion root tip squash preparations to identify chromosomes in different phases of cell division (mitosis).",
                difficulty = "Advanced",
                durationMinutes = 30,
                apparatus = listOf("Compound Light Microscope", "Prepared Onion Root Tip Slide", "Immersion Oil", "Lens Paper"),
                steps = listOf(
                    "Place the prepared slide on the microscope stage and secure with stage clips.",
                    "Focus using the 10x objective lens to locate the zone of cell division (meristem).",
                    "Switch to the 40x objective lens and use the fine adjustment knob to sharpen cellular details.",
                    "Identify cells in prophase, metaphase, anaphase, and telophase stages."
                )
            ),
            ScienceExperiment(
                id = "exp_4",
                title = "Electrolysis of Copper(II) Sulfate",
                category = "Chemistry",
                description = "Explore electrochemical deposition of pure copper onto a cathode using copper electrodes and aqueous CuSO4.",
                difficulty = "Intermediate",
                durationMinutes = 30,
                apparatus = listOf("DC Power Supply", "Copper Electrodes (Anode & Cathode)", "Aqueous CuSO4 Beaker", "Connecting Wires", "Ammeter"),
                steps = listOf(
                    "Clean both copper electrodes with fine sandpaper and weigh the initial mass of the cathode.",
                    "Connect the cathode to the negative terminal and anode to the positive terminal of the DC supply.",
                    "Immerse electrodes into 0.5M CuSO4 solution and set current to 0.5A for 15 minutes.",
                    "Remove, rinse with distilled water, dry with acetone, and re-weigh cathode to calculate deposited copper mass."
                )
            )
        )
    }

    val categories = listOf("All", "Chemistry", "Physics", "Biology")
    val filteredExperiments = if (selectedCategory == "All") experiments else experiments.filter { it.category == selectedCategory }

    if (showImmersiveLab) {
        ImmersiveLabWebView(onExit = { showImmersiveLab = false })
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (activeExperiment != null) {
            // Interactive Experiment Session view
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(activeExperiment!!.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("${activeExperiment!!.category} • ${activeExperiment!!.durationMinutes} mins • ${activeExperiment!!.difficulty}", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                    }
                    Button(
                        onClick = {
                            activeExperiment = null
                            completedSteps = emptySet()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                    ) {
                        Text("Exit Lab")
                    }
                }

                Spacer(Modifier.height(16.dp))

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Required Apparatus", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            activeExperiment!!.apparatus.forEach { app ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                ) {
                                    Text(app, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Text("Procedure & Steps", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(activeExperiment!!.steps.indices.toList()) { idx ->
                        val stepText = activeExperiment!!.steps[idx]
                        val isDone = completedSteps.contains(idx)
                        Surface(
                            color = if (isDone) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    completedSteps = if (isDone) completedSteps - idx else completedSteps + idx
                                }
                                .testTag("lab_step_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Step ${idx + 1}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                    Text(stepText, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = {
                        activeExperiment = null
                        completedSteps = emptySet()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("finish_experiment_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Complete & Save Report")
                }
            }
        } else {
            // Laboratory Experiment Catalog view
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Virtual Science Lab", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("Conduct interactive curriculum experiments safely in-app", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    }
                    Icon(
                        Icons.Rounded.Science,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(Modifier.height(16.dp))

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showImmersiveLab = true }
                        .testTag("immersive_lab_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Interactive 3D Lab", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text("Explore physics, chemistry and molecular models", fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f))
                        }
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Open interactive 3D lab", tint = MaterialTheme.colorScheme.primary)
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Category filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val selected = selectedCategory == cat
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { selectedCategory = cat }
                                .testTag("cat_chip_$cat")
                        ) {
                            Text(
                                text = cat,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredExperiments) { exp ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { activeExperiment = exp }
                                .testTag("experiment_card_${exp.id}")
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            exp.category,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text("${exp.durationMinutes} mins • ${exp.difficulty}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }

                                Text(exp.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(exp.description, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Start Experiment →", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
