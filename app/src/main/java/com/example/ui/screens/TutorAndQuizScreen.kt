package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.SageKnowledgeGrounder
import com.example.data.curriculum.CurriculumRepository
import com.example.data.local.AssessmentAttemptEntity
import com.example.data.local.ConvertedBookEntity
import com.example.data.local.CourseProgressEntity
import com.example.data.local.TutorMessageEntity
import com.example.data.local.UserSession
import com.example.data.remote.CloudLibraryBook
import com.example.data.remote.GeneratedQuizItem
import com.example.ui.components.FolioCard
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LucideIcons
import com.example.ui.components.SageMarkdownMathContent
import com.example.ui.components.SubjectMonogramStamp
import com.example.ui.components.subjectAccentColor
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LoraSerifFontFamily
import com.example.ui.theme.MonoEyebrowStyle
import com.example.ui.theme.SuccessEmerald
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class ChatSessionSummary(
    val sessionId: String,
    val title: String,
    val subject: String,
    val messageCount: Int,
    val lastUpdatedEpoch: Long,
    val isSavedOffline: Boolean
)

@Composable
fun TutorAndQuizScreen(
    messages: List<TutorMessageEntity>,
    session: UserSession,
    courseProgress: List<CourseProgressEntity>,
    convertedBooks: List<ConvertedBookEntity>,
    cloudCatalog: List<CloudLibraryBook>,
    activeChatSessionId: String,
    offlineChatSessionIds: Set<String>,
    chatDownloadStatus: String?,
    isTutorLoading: Boolean,
    streamingTutorText: String?,
    tutorError: String?,
    isQwenConfigured: Boolean,
    isListening: Boolean,
    speechStatus: String?,
    attempts: List<AssessmentAttemptEntity>,
    customQuiz: GeneratedQuizItem?,
    isGeneratingQuiz: Boolean,
    quizError: String?,
    onSendQuestion: (String, String, Boolean) -> Unit,
    onSelectChatSession: (String) -> Unit,
    onNewChatSession: () -> Unit,
    onDeleteChatSession: (String) -> Unit,
    onSaveChatOffline: (String, String) -> Unit,
    onExportChatSession: (String, String, Uri) -> Unit,
    onExportAllChats: (Uri) -> Unit,
    onClearChatDownloadStatus: () -> Unit,
    onClearChat: () -> Unit,
    onStartVoiceInput: (onResult: (String) -> Unit, onError: (String) -> Unit) -> Unit,
    onStopVoiceInput: () -> Unit,
    onSpeakReply: (String) -> Unit,
    onRecordQuizScore: (String, String, String, Int, Int) -> Unit,
    onGenerateCustomQuiz: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Sage Tutor, 1 = Knowledge Quiz
    var selectedSubject by remember { mutableStateOf("Chemistry") }
    var questionInput by remember { mutableStateOf("") }
    var micNotice by remember { mutableStateOf<String?>(null) }
    var subjectMenuExpanded by remember { mutableStateOf(false) }
    var copiedMessageId by remember { mutableStateOf<String?>(null) }
    var pendingExportSession by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showGroundingDialog by remember { mutableStateOf(false) }
    var isFastMode by remember { mutableStateOf(true) }

    val indigoAccent = Color(0xFF4F46E5)
    val violetAccent = Color(0xFF7C3AED)
    val listState = rememberLazyListState()

    val groundingSnapshot = remember(
        selectedSubject,
        convertedBooks,
        cloudCatalog,
        courseProgress,
        attempts
    ) {
        SageKnowledgeGrounder.buildSnapshot(
            subject = selectedSubject,
            convertedBooks = convertedBooks,
            cloudCatalog = cloudCatalog,
            courseProgress = courseProgress,
            attempts = attempts
        )
    }

    val activeMessages = remember(messages, activeChatSessionId) {
        messages.filter { it.sessionId == activeChatSessionId }.sortedBy { it.timestampEpoch }
    }

    val sessionSummaries = remember(messages, activeChatSessionId, offlineChatSessionIds) {
        val grouped = messages.groupBy { it.sessionId }
        val built = grouped.entries.map { (sid, msgs) ->
            val sorted = msgs.sortedBy { it.timestampEpoch }
            val firstQuestion = sorted.firstOrNull { it.role == "user" }?.content?.trim()
            val subject = sorted.lastOrNull()?.subject ?: "STEM"
            val title = firstQuestion?.take(58)?.let {
                if (firstQuestion.length > 58) "$it..." else it
            } ?: "$subject Study Session"
            ChatSessionSummary(
                sessionId = sid,
                title = title,
                subject = subject,
                messageCount = sorted.size,
                lastUpdatedEpoch = sorted.maxOfOrNull { it.timestampEpoch } ?: 0L,
                isSavedOffline = sid in offlineChatSessionIds
            )
        }.sortedByDescending { it.lastUpdatedEpoch }

        if (grouped.containsKey(activeChatSessionId)) {
            built
        } else {
            listOf(
                ChatSessionSummary(
                    sessionId = activeChatSessionId,
                    title = "New $selectedSubject Conversation",
                    subject = selectedSubject,
                    messageCount = 0,
                    lastUpdatedEpoch = System.currentTimeMillis(),
                    isSavedOffline = false
                )
            ) + built
        }
    }

    LaunchedEffect(activeMessages.size, streamingTutorText?.length, isTutorLoading, activeTab, activeChatSessionId) {
        if (activeTab == 0) {
            val totalItems = (if (activeMessages.isEmpty()) 1 else activeMessages.size) +
                if (isTutorLoading || !streamingTutorText.isNullOrBlank()) 1 else 0
            if (totalItems > 0 && (activeMessages.isNotEmpty() || isTutorLoading || !streamingTutorText.isNullOrBlank())) {
                listState.scrollToItem(totalItems - 1)
            }
        }
    }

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

    val exportSingleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        val target = pendingExportSession
        if (uri != null && target != null) {
            onExportChatSession(target.first, target.second, uri)
        }
        pendingExportSession = null
    }

    val exportAllLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri != null) {
            onExportAllChats(uri)
        }
    }

    if (drawerState.isOpen) {
        BackHandler {
            scope.launch { drawerState.close() }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = activeTab == 0,
        drawerContent = {
            ModalDrawerSheet(
                windowInsets = WindowInsets(0, 0, 0, 0),
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxHeight()
                    .testTag("chat_history_drawer")
            ) {
                ChatHistoryDrawerContent(
                    sessions = sessionSummaries,
                    activeChatSessionId = activeChatSessionId,
                    totalMessagesCount = messages.size,
                    chatDownloadStatus = chatDownloadStatus,
                    onCloseDrawer = { scope.launch { drawerState.close() } },
                    onNewChat = {
                        onNewChatSession()
                        activeTab = 0
                        scope.launch { drawerState.close() }
                    },
                    onSelectSession = { sid, subj ->
                        onSelectChatSession(sid)
                        if (subj in listOf("Chemistry", "Physics", "Biology", "Math")) {
                            selectedSubject = subj
                        }
                        activeTab = 0
                        scope.launch { drawerState.close() }
                    },
                    onSaveOffline = { session ->
                        onSaveChatOffline(session.sessionId, session.title)
                    },
                    onDownloadSession = { session ->
                        pendingExportSession = session.sessionId to session.title
                        val safeName = session.title
                            .replace(Regex("[^A-Za-z0-9_-]+"), "_")
                            .trim('_')
                            .take(36)
                            .ifBlank { "sage_session" }
                        exportSingleLauncher.launch("Cognito_Sage_$safeName.md")
                    },
                    onDeleteSession = { sid -> onDeleteChatSession(sid) },
                    onDownloadAll = {
                        exportAllLauncher.launch("Cognito_All_Sage_Chats.md")
                    },
                    onClearAll = {
                        onClearChat()
                        scope.launch { drawerState.close() }
                    },
                    onDismissDownloadStatus = onClearChatDownloadStatus
                )
            }
        },
        modifier = modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp)
        ) {
            // 1. Top Bar: Chat History Pill + Sage Tutor / Knowledge Quiz Segmented Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .clickable { scope.launch { drawerState.open() } }
                        .testTag("chat_history_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forum,
                            contentDescription = "Chat History",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Chat History",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Sage Tutor / Knowledge Quiz pill switcher
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        listOf(
                            0 to "Sage Tutor",
                            1 to "Knowledge Quiz"
                        ).forEach { (idx, label) ->
                            val selected = activeTab == idx
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable { activeTab = idx }
                                    .testTag(if (idx == 0) "tab_qwen_tutor" else "tab_assessments")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (activeTab == 0) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Connected Library & Adaptive Learning Track Pill
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showGroundingDialog = true }
                            .testTag("sage_grounding_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MenuBook,
                                    contentDescription = "Connected Library books",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Library: ${groundingSnapshot.connectedBooks.size} ${groundingSnapshot.subject} book(s) • ${session.fullName}: ${groundingSnapshot.understandingTier}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Psychology,
                                    contentDescription = null,
                                    tint = indigoAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${groundingSnapshot.subjectMasteryPercent}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = indigoAccent
                                )
                            }
                        }
                    }

                    if (!isQwenConfigured) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Configure QWEN_API_KEY & QWEN_ACCOUNT_ID in AI Studio Secrets for live Qwen 3 responses. Knowledge Quiz remains ready offline.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    // 2. Conversation Area
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (activeMessages.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        Brush.linearGradient(listOf(indigoAccent, violetAccent))
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = LucideIcons.Astroid,
                                                    contentDescription = "Sage AI",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = "Sage AI • Socratic STEM Tutor",
                                                    fontFamily = LoraSerifFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.titleMedium
                                                )
                                                Text(
                                                    text = "Powered by Qwen 3 • Step-by-step formulas & voice narration",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                                        Text(
                                            text = "TRY ASKING SAGE:",
                                            style = MonoEyebrowStyle,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        listOf(
                                            "Why does pH change by 10x per unit during titration?",
                                            "Provide a detailed step-by-step derivation for Snell's Law.",
                                            "Walk me through glycolysis and ATP yield step by step."
                                        ).forEach { prompt ->
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { questionInput = prompt }
                                            ) {
                                                Text(
                                                    text = prompt,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    modifier = Modifier.padding(12.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            items(activeMessages, key = { it.id }) { msg ->
                                val isUser = msg.role == "user"
                                if (isUser) {
                                    // Right-aligned dark teal user bubble + Retry / Copy / Edit bar (Screenshot)
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.End,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(
                                                topStart = 18.dp,
                                                topEnd = 4.dp,
                                                bottomStart = 18.dp,
                                                bottomEnd = 18.dp
                                            ),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.widthIn(max = 520.dp)
                                        ) {
                                            SageMarkdownMathContent(
                                                markdown = msg.content,
                                                textColor = MaterialTheme.colorScheme.onPrimary,
                                                isUserBubble = true,
                                                baseTextStyle = MaterialTheme.typography.bodyLarge,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp)
                                            )
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(99.dp),
                                                color = Color(0xFFFEF3C7),
                                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(99.dp))
                                                    .clickable(enabled = !isTutorLoading) {
                                                        onSendQuestion(msg.subject, msg.content, isFastMode)
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Refresh,
                                                        contentDescription = "Retry",
                                                        tint = Color(0xFFB45309),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = "Retry",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFFB45309)
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    clipboard.setText(AnnotatedString(msg.content))
                                                    copiedMessageId = msg.id
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ContentCopy,
                                                    contentDescription = "Copy prompt",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { questionInput = msg.content },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = "Edit prompt",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    // Left-aligned Sage avatar + crisp white card with Copy / Listen footer (Screenshot)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(listOf(indigoAccent, violetAccent))
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = LucideIcons.Astroid,
                                                contentDescription = "Sage Tutor",
                                                tint = Color.White,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(
                                                topStart = 4.dp,
                                                topEnd = 18.dp,
                                                bottomStart = 18.dp,
                                                bottomEnd = 18.dp
                                            ),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                SageMarkdownMathContent(
                                                    markdown = msg.content,
                                                    textColor = MaterialTheme.colorScheme.onSurface,
                                                    isUserBubble = false,
                                                    baseTextStyle = MaterialTheme.typography.bodyLarge
                                                )
                                                HorizontalDivider(
                                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .clickable {
                                                                    clipboard.setText(AnnotatedString(msg.content))
                                                                    copiedMessageId = msg.id
                                                                }
                                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.ContentCopy,
                                                                contentDescription = "Copy response",
                                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Text(
                                                                text = if (copiedMessageId == msg.id) "Copied" else "Copy",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }

                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .clickable { onSpeakReply(msg.content) }
                                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                                                contentDescription = "Listen",
                                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                            Text(
                                                                text = "Listen",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }

                                                    Text(
                                                        text = "SAGE TUTOR",
                                                        style = MonoEyebrowStyle,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        val liveText = streamingTutorText
                        if (!liveText.isNullOrBlank()) {
                            item(key = "streaming_sage_reply") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 4.dp)
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(listOf(indigoAccent, violetAccent))
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = LucideIcons.Astroid,
                                            contentDescription = "Sage Tutor Streaming",
                                            tint = Color.White,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(
                                            topStart = 4.dp,
                                            topEnd = 18.dp,
                                            bottomStart = 18.dp,
                                            bottomEnd = 18.dp
                                        ),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, indigoAccent.copy(alpha = 0.45f)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(12.dp),
                                                    strokeWidth = 1.8.dp,
                                                    color = indigoAccent
                                                )
                                                Text(
                                                    text = "STREAMING LIVE",
                                                    style = MonoEyebrowStyle,
                                                    color = indigoAccent
                                                )
                                            }
                                            SageMarkdownMathContent(
                                                markdown = liveText,
                                                textColor = MaterialTheme.colorScheme.onSurface,
                                                isUserBubble = false,
                                                baseTextStyle = MaterialTheme.typography.bodyLarge
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (isTutorLoading) {
                            item(key = "loading_sage_reply") {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(vertical = 4.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text(
                                        text = if (isFastMode) {
                                            "Connecting to Sage..."
                                        } else {
                                            "Sage is deriving a deep step-by-step response..."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
                        )
                    }

                    // 3. Quick Prompt Chips Row (above composer, matching Screenshot)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple("Explain Simply", Icons.Rounded.AutoAwesome, "Explain simply with a concrete analogy: "),
                            Triple("Solve with LaTeX", Icons.Rounded.GraphicEq, "Provide a detailed step-by-step mathematical derivation using LaTeX notation for: "),
                            Triple("Real-World Example", Icons.Rounded.Lightbulb, "Give a real-world $selectedSubject example of: "),
                            Triple("Test My Knowledge", Icons.Rounded.Quiz, "__OPEN_QUIZ__"),
                            Triple("Summarize Key Points", Icons.Rounded.CheckCircle, "Summarize the key laws and formulas for: ")
                        ).forEach { (label, icon, template) ->
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable {
                                        if (template == "__OPEN_QUIZ__") {
                                            activeTab = 1
                                        } else {
                                            questionInput = template
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = indigoAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // 4. Floating Rounded Composer Card (matching Screenshot)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            TextField(
                                value = questionInput,
                                onValueChange = { questionInput = it },
                                placeholder = {
                                    Text(
                                        text = "Ask Sage AI about $selectedSubject concepts, formulas, summaries...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                    )
                                },
                                maxLines = 4,
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tutor_question_input")
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Left: Subject selector chip
                                Box {
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(99.dp))
                                            .clickable { subjectMenuExpanded = true }
                                    ) {
                                        Text(
                                            text = "+ $selectedSubject",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = subjectMenuExpanded,
                                        onDismissRequest = { subjectMenuExpanded = false }
                                    ) {
                                        listOf("Chemistry", "Physics", "Biology", "Math").forEach { subj ->
                                            DropdownMenuItem(
                                                text = { Text(subj) },
                                                onClick = {
                                                    selectedSubject = subj
                                                    subjectMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                // Right: Fast pill, Qwen 3 badge, Mic, Send button
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = if (isFastMode) Color(0xFFFEF3C7) else indigoAccent.copy(alpha = 0.12f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isFastMode) GoldAccent.copy(alpha = 0.45f) else indigoAccent.copy(alpha = 0.4f)
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(99.dp))
                                            .clickable(enabled = !isTutorLoading) { isFastMode = !isFastMode }
                                            .testTag("sage_speed_mode_toggle")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isFastMode) Icons.Rounded.Bolt else Icons.Rounded.Psychology,
                                                contentDescription = if (isFastMode) "Fast mode" else "Deep mode",
                                                tint = if (isFastMode) Color(0xFFD97706) else indigoAccent,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = if (isFastMode) "Fast" else "Deep",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isFastMode) Color(0xFFB45309) else indigoAccent
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Text(
                                            text = if (isQwenConfigured) "Qwen 3" else "Qwen 3 (Setup)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }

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
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("voice_input_mic_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                            contentDescription = "Voice question input",
                                            tint = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = if (questionInput.isNotBlank() && !isTutorLoading) {
                                            indigoAccent
                                        } else {
                                            indigoAccent.copy(alpha = 0.45f)
                                        },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .clickable(enabled = questionInput.isNotBlank() && !isTutorLoading) {
                                                onSendQuestion(selectedSubject, questionInput, isFastMode)
                                                questionInput = ""
                                            }
                                            .testTag("tutor_send_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                                contentDescription = "Send to Sage AI",
                                                tint = Color.White,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 5. Subtle Footer Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${activeMessages.size} messages in conversation",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "LaTeX math formulas & markdown supported",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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

    if (showGroundingDialog) {
        AlertDialog(
            onDismissRequest = { showGroundingDialog = false },
            title = {
                Text(
                    text = "Sage Library & Learning Track",
                    fontFamily = LoraSerifFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Sage prioritizes your Library books for ${groundingSnapshot.subject} first and only brings outside knowledge when a topic is missing from those books.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "CONNECTED ${groundingSnapshot.subject.uppercase()} BOOKS (${groundingSnapshot.connectedBooks.size})",
                        style = MonoEyebrowStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (groundingSnapshot.connectedBooks.isEmpty()) {
                        Text(
                            text = "No ${groundingSnapshot.subject} books downloaded or listed in Library yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        groundingSnapshot.connectedBooks.take(5).forEach { bk ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = bk.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${bk.sourceLabel} • ${bk.chapterOrPageCount} sections/pages",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                    Text(
                        text = "PERSONALIZED ADAPTATION",
                        style = MonoEyebrowStyle,
                        color = indigoAccent
                    )
                    Text(
                        text = "Learner: ${session.fullName} (${session.role})\n" +
                            "Level in ${groundingSnapshot.subject}: ${groundingSnapshot.understandingTier} (${groundingSnapshot.subjectMasteryPercent}% mastery" +
                            (groundingSnapshot.quizAveragePercent?.let { ", $it% quiz avg" } ?: "") +
                            ")\nStudy Streak: ${session.streakDays} day(s) • ${groundingSnapshot.totalMinutesStudied} mins logged",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showGroundingDialog = false }) {
                    Text("Got it")
                }
            }
        )
    }
}

@Composable
private fun ChatHistoryDrawerContent(
    sessions: List<ChatSessionSummary>,
    activeChatSessionId: String,
    totalMessagesCount: Int,
    chatDownloadStatus: String?,
    onCloseDrawer: () -> Unit,
    onNewChat: () -> Unit,
    onSelectSession: (sessionId: String, subject: String) -> Unit,
    onSaveOffline: (ChatSessionSummary) -> Unit,
    onDownloadSession: (ChatSessionSummary) -> Unit,
    onDeleteSession: (String) -> Unit,
    onDownloadAll: () -> Unit,
    onClearAll: () -> Unit,
    onDismissDownloadStatus: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("MMM d • HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Drawer Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Chat History",
                    fontFamily = LoraSerifFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "${sessions.size} session(s) • Offline-ready",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onCloseDrawer,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close chat history",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // + New Chat & Download All row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onNewChat)
                    .testTag("new_chat_session_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "New Chat",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }

            if (totalMessagesCount > 0) {
                OutlinedButton(
                    onClick = onDownloadAll,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Download all chats",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Export All",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        if (chatDownloadStatus != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = chatDownloadStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismissDownloadStatus,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss status",
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

        // Conversation List
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(sessions, key = { it.sessionId }) { session ->
                val isSelected = session.sessionId == activeChatSessionId
                val subjColor = subjectAccentColor(session.subject)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectSession(session.sessionId, session.subject) }
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = subjColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = session.subject.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = subjColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                if (session.isSavedOffline) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = SuccessEmerald.copy(alpha = 0.15f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.OfflinePin,
                                                contentDescription = null,
                                                tint = SuccessEmerald,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = "Offline",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = SuccessEmerald
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = dateFmt.format(Date(session.lastUpdatedEpoch)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = session.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (session.messageCount == 0) {
                                    "Active draft"
                                } else {
                                    "${session.messageCount} messages"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (session.messageCount > 0) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onSaveOffline(session) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.OfflinePin,
                                                contentDescription = "Save conversation offline",
                                                tint = if (session.isSavedOffline) SuccessEmerald else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = if (session.isSavedOffline) "Saved" else "Save",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onDownloadSession(session) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Download,
                                                contentDescription = "Download offline study file",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = ".md",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = { onDeleteSession(session.sessionId) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete conversation",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (totalMessagesCount > 0) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            TextButton(
                onClick = onClearAll,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Clear All Chat History",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelMedium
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
                        Text("KNOWLEDGE QUIZ // VERIFICATION", style = MonoEyebrowStyle, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(
                        text = "Verify mastery offline across Chemistry, Physics, Biology & Math, or generate a custom Qwen 3 challenge.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    LiquidGlassButton(
                        text = if (isGeneratingQuiz) "Generating Qwen 3 Question..." else "Generate Qwen 3 Practice Question",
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
                        Text("QWEN 3 CUSTOM PRACTICE", style = MonoEyebrowStyle, color = MaterialTheme.colorScheme.secondary)
                        SageMarkdownMathContent(
                            markdown = customQuiz.question,
                            textColor = MaterialTheme.colorScheme.onSurface,
                            baseTextStyle = MaterialTheme.typography.titleSmall
                        )
                        customQuiz.options.forEachIndexed { idx, opt ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { customChoice = idx }
                            ) {
                                RadioButton(selected = customChoice == idx, onClick = { customChoice = idx })
                                SageMarkdownMathContent(
                                    markdown = opt,
                                    textColor = MaterialTheme.colorScheme.onSurface,
                                    baseTextStyle = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (customChoice != null) {
                            val correct = customChoice == customQuiz.correctIndex
                            val feedbackColor = if (correct) SuccessEmerald else MaterialTheme.colorScheme.error
                            val prefix = if (correct) "**Verified!** " else "**Review:** "
                            SageMarkdownMathContent(
                                markdown = prefix + customQuiz.explanation,
                                textColor = feedbackColor,
                                baseTextStyle = MaterialTheme.typography.bodySmall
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
