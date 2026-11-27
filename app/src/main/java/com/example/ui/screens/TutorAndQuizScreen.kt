package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.curriculum.CurriculumRepository
import com.example.data.local.AssessmentAttemptEntity
import com.example.data.local.TutorMessageEntity
import com.example.data.remote.GeneratedQuizItem
import com.example.ui.components.AtlasPageHeader
import com.example.ui.components.FolioCard
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.SubjectMonogramStamp
import com.example.ui.components.subjectAccentColor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoEyebrowStyle
import com.example.ui.theme.SuccessEmerald

@Composable
fun TutorAndQuizScreen(
    messages: List<TutorMessageEntity>,
    isTutorLoading: Boolean,
    tutorError: String?,
    isQwenConfigured: Boolean,
    isListening: Boolean,
    speechStatus: String?,
    attempts: List<AssessmentAttemptEntity>,
    customQuiz: GeneratedQuizItem?,
    isGeneratingQuiz: Boolean,
    quizError: String?,
    onSendQuestion: (String, String) -> Unit,
    onClearChat: () -> Unit,
    onStartVoiceInput: (onResult: (String) -> Unit, onError: (String) -> Unit) -> Unit,
    onStopVoiceInput: () -> Unit,
    onSpeakReply: (String) -> Unit,
    onRecordQuizScore: (String, String, String, Int, Int) -> Unit,
    onGenerateCustomQuiz: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) }
    var selectedSubject by remember { mutableStateOf("Chemistry") }
    var questionInput by remember { mutableStateOf("") }
    var micNotice by remember { mutableStateOf<String?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micNotice = null
            onStartVoiceInput(
                { transcript -> questionInput = transcript },
                { err -> micNotice = err }
            )
        } else {
            micNotice = "Microphone permission is needed for voice questions. You can still type below."
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
        ) {
            AtlasPageHeader(
                eyebrow = "PILLAR 02 & 05 // SOCRATIC DESK",
                title = "Qwen3 Tutor & Quiz",
                subtitle = "Voice-enabled Socratic tutoring & curriculum mastery verification",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )

            TabRow(
                selectedTabIndex = activeTab,
                containerColor = Color.Transparent
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text("Qwen3 Tutor") },
                    modifier = Modifier.testTag("tab_qwen_tutor")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text("Knowledge Quiz") },
                    modifier = Modifier.testTag("tab_assessments")
                )
            }

            if (activeTab == 0) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Chemistry", "Physics", "Biology", "Math").forEach { subj ->
                                FilterChip(
                                    selected = selectedSubject == subj,
                                    onClick = { selectedSubject = subj },
                                    label = { Text(subj, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        if (messages.isNotEmpty()) {
                            IconButton(onClick = onClearChat) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear tutor chat")
                            }
                        }
                    }

                    if (!isQwenConfigured) {
                        FolioCard(
                            spineColor = MaterialTheme.colorScheme.secondary,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Configure QWEN_API_KEY & QWEN_ACCOUNT_ID in AI Studio Secrets for live Qwen3 tutoring. Offline textbooks & quizzes remain ready.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (messages.isEmpty()) {
                            item {
                                FolioCard(spineColor = subjectAccentColor(selectedSubject)) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Text("SUGGESTED STUDY PROMPTS", style = MonoEyebrowStyle, color = MaterialTheme.colorScheme.primary)
                                        }
                                        listOf(
                                            "Why does pH change by 10x per unit during titration?",
                                            "Explain Snell's Law when light enters glass from air.",
                                            "Walk me through glycolysis and ATP yield step by step."
                                        ).forEach { prompt ->
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                                shape = MaterialTheme.shapes.small,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { questionInput = prompt }
                                            ) {
                                                Text(
                                                    text = prompt,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    modifier = Modifier.padding(10.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            items(messages, key = { it.id }) { msg ->
                                val isUser = msg.role == "user"
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                                ) {
                                    FolioCard(
                                        spineColor = if (isUser) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                        containerColor = if (isUser) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        modifier = Modifier.widthIn(max = 330.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = if (isUser) "SCHOLAR NOTE" else "QWEN3 TUTOR // ${msg.subject.uppercase()}",
                                                style = MonoEyebrowStyle,
                                                color = if (isUser) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = msg.content,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (!isUser) {
                                                Spacer(modifier = Modifier.size(6.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.End
                                                ) {
                                                    LiquidGlassPill(
                                                        text = "Listen",
                                                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                                        onClick = { onSpeakReply(msg.content) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (isTutorLoading) {
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text("Qwen3 tutor is preparing a step-by-step guide...", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }

                        if (tutorError != null) {
                            item {
                                Text(
                                    text = tutorError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    val activeVoiceMsg = micNotice ?: speechStatus
                    if (activeVoiceMsg != null) {
                        Text(
                            text = activeVoiceMsg,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (isListening) {
                                        onStopVoiceInput()
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            micNotice = null
                                            onStartVoiceInput(
                                                { transcript -> questionInput = transcript },
                                                { err -> micNotice = err }
                                            )
                                        } else {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("voice_input_mic_button")
                            ) {
                                Icon(
                                    imageVector = if (isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                    contentDescription = "Voice question input",
                                    tint = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                                )
                            }
                            OutlinedTextField(
                                value = questionInput,
                                onValueChange = { questionInput = it },
                                placeholder = { Text("Ask $selectedSubject question...") },
                                maxLines = 3,
                                modifier = Modifier.weight(1f).testTag("tutor_question_input")
                            )
                            IconButton(
                                onClick = {
                                    onSendQuestion(selectedSubject, questionInput)
                                    questionInput = ""
                                },
                                enabled = questionInput.isNotBlank() && !isTutorLoading,
                                modifier = Modifier.testTag("tutor_send_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Send to Qwen3 Tutor",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            } else {
                AssessmentTabContent(
                    attempts = attempts,
                    customQuiz = customQuiz,
                    isGeneratingQuiz = isGeneratingQuiz,
                    quizError = quizError,
                    isQwenConfigured = isQwenConfigured,
                    onRecordQuizScore = onRecordQuizScore,
                    onGenerateCustomQuiz = onGenerateCustomQuiz
                )
            }
        }
    }
}

@Composable
private fun AssessmentTabContent(
    attempts: List<AssessmentAttemptEntity>,
    customQuiz: GeneratedQuizItem?,
    isGeneratingQuiz: Boolean,
    quizError: String?,
    isQwenConfigured: Boolean,
    onRecordQuizScore: (String, String, String, Int, Int) -> Unit,
    onGenerateCustomQuiz: (String, String) -> Unit
) {
    var selectedAnswers by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var submitted by remember { mutableStateOf(false) }
    var customChoice by remember { mutableStateOf<Int?>(null) }

    val questions = CurriculumRepository.quizzes

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            FolioCard(
                spineColor = MaterialTheme.colorScheme.primary,
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Quiz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("DIAGNOSTIC VERIFICATION", style = MonoEyebrowStyle, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(
                        text = "Verify mastery offline across Chemistry, Physics, Biology & Math, or generate a custom Qwen3 challenge.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    LiquidGlassButton(
                        text = if (isGeneratingQuiz) "Generating Qwen3 Question..." else "Generate Qwen3 Practice Question",
                        icon = if (isGeneratingQuiz) null else Icons.Rounded.AutoAwesome,
                        onClick = {
                            customChoice = null
                            onGenerateCustomQuiz("Physics & Chemistry", "Optics, Titration, and Ohm's Law")
                        },
                        enabled = !isGeneratingQuiz && isQwenConfigured,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("generate_qwen_quiz_button")
                    )
                    if (quizError != null) {
                        Text(quizError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        if (customQuiz != null) {
            item {
                FolioCard(
                    spineColor = MaterialTheme.colorScheme.secondary,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("QWEN3 CUSTOM PRACTICE", style = MonoEyebrowStyle, color = MaterialTheme.colorScheme.secondary)
                        Text(customQuiz.question, style = MaterialTheme.typography.titleSmall)
                        customQuiz.options.forEachIndexed { idx, opt ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { customChoice = idx }
                            ) {
                                RadioButton(selected = customChoice == idx, onClick = { customChoice = idx })
                                Text(opt, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        if (customChoice != null) {
                            val correct = customChoice == customQuiz.correctIndex
                            Text(
                                text = if (correct) "Verified! ${customQuiz.explanation}" else "Review: ${customQuiz.explanation}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (correct) SuccessEmerald else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        items(questions, key = { it.id }) { q ->
            val picked = selectedAnswers[q.id]
            val subjColor = subjectAccentColor(q.subject)
            FolioCard(spineColor = subjColor) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SubjectMonogramStamp(subject = q.subject)
                        Text(
                            text = q.topic.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(text = q.prompt, style = MaterialTheme.typography.titleSmall)
                    q.options.forEachIndexed { idx, opt ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !submitted) {
                                    selectedAnswers = selectedAnswers + (q.id to idx)
                                }
                        ) {
                            RadioButton(
                                selected = picked == idx,
                                onClick = { if (!submitted) selectedAnswers = selectedAnswers + (q.id to idx) }
                            )
                            Text(opt, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (submitted) {
                        val isCorrect = picked == q.correctIndex
                        Text(
                            text = if (isCorrect) "Correct! ${q.explanation}" else "Explanation: ${q.explanation}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isCorrect) SuccessEmerald else MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassButton(
                    text = "Verify Answers",
                    icon = Icons.Rounded.CheckCircle,
                    onClick = {
                        submitted = true
                        val score = questions.count { selectedAnswers[it.id] == it.correctIndex }
                        onRecordQuizScore("stem-diagnostic", "STEM Core", "Secondary STEM Verification", score, questions.size)
                    },
                    enabled = !submitted && selectedAnswers.isNotEmpty(),
                    modifier = Modifier.weight(1f).testTag("submit_quiz_button")
                )
                LiquidGlassPill(
                    text = "Retake",
                    onClick = {
                        selectedAnswers = emptyMap()
                        submitted = false
                    },
                    modifier = Modifier
                        .weight(0.75f)
                        .defaultMinSize(minHeight = 48.dp)
                )
            }
        }

        if (attempts.isNotEmpty()) {
            item {
                Text("VERIFIED LOGBOOK", style = MonoEyebrowStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(attempts.take(5), key = { it.id }) { attempt ->
                FolioCard(spineColor = SuccessEmerald) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessEmerald)
                            Column {
                                Text(attempt.title, style = MaterialTheme.typography.titleSmall)
                                Text(attempt.subject, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Text(
                            text = "${attempt.score}/${attempt.totalQuestions}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = SuccessEmerald
                        )
                    }
                }
            }
        }
    }
}
