package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.BeaconViewModel
import com.example.ui.components.EduAiAtlasBackdrop
import com.example.ui.components.GlassDockDestination
import com.example.ui.components.LiquidGlassBottomDock
import com.example.ui.components.LucideIcons
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.TutorAndQuizScreen
import com.example.ui.screens.VirtualLabScreen
import com.example.ui.theme.BeaconLearnTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: BeaconViewModel = viewModel()
            val session by vm.session.collectAsStateWithLifecycle()
            BeaconLearnTheme(themeMode = session.themeMode) {
                EduAiApp(viewModel = vm)
            }
        }
    }
}

@Composable
fun EduAiApp(viewModel: BeaconViewModel = viewModel()) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val session by viewModel.session.collectAsStateWithLifecycle()
    val courseProgress by viewModel.courseProgress.collectAsStateWithLifecycle()
    val assessmentAttempts by viewModel.assessmentAttempts.collectAsStateWithLifecycle()
    val communityPosts by viewModel.communityPosts.collectAsStateWithLifecycle()
    val convertedBooks by viewModel.convertedBooks.collectAsStateWithLifecycle()
    val tutorMessages by viewModel.tutorMessages.collectAsStateWithLifecycle()
    val syncMessage by viewModel.syncMessage.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val authLoading by viewModel.authLoading.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val isTutorLoading by viewModel.isTutorLoading.collectAsStateWithLifecycle()
    val tutorError by viewModel.tutorError.collectAsStateWithLifecycle()
    val isConvertingPdf by viewModel.isConvertingPdf.collectAsStateWithLifecycle()
    val pdfStatus by viewModel.pdfStatus.collectAsStateWithLifecycle()
    val qwenAudiobooks by viewModel.qwenAudiobooks.collectAsStateWithLifecycle()
    val isDesigningAudiobook by viewModel.isDesigningAudiobook.collectAsStateWithLifecycle()
    val audiobookError by viewModel.audiobookError.collectAsStateWithLifecycle()
    val customQuiz by viewModel.customQuiz.collectAsStateWithLifecycle()
    val isGeneratingQuiz by viewModel.isGeneratingQuiz.collectAsStateWithLifecycle()
    val quizError by viewModel.quizError.collectAsStateWithLifecycle()

    val isSpeaking by viewModel.audioManager.isSpeaking.collectAsStateWithLifecycle()
    val speechRate by viewModel.audioManager.speechRate.collectAsStateWithLifecycle()
    val isListening by viewModel.audioManager.isListening.collectAsStateWithLifecycle()
    val speechStatus by viewModel.audioManager.speechStatusMessage.collectAsStateWithLifecycle()

    val destinations = listOf(
        GlassDockDestination("Atlas", LucideIcons.House, "nav_hub"),
        GlassDockDestination("Library", LucideIcons.LibraryBig, "nav_library"),
        GlassDockDestination("Sage", LucideIcons.Astroid, "nav_tutor"),
        GlassDockDestination("Bookstore", LucideIcons.ShoppingCart, "nav_community"),
        GlassDockDestination("Lab", LucideIcons.FlaskConical, "nav_lab")
    )

    if (selectedTab != 0) {
        BackHandler { selectedTab = 0 }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        EduAiAtlasBackdrop {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useNavRail) {
                        LiquidGlassBottomDock(
                            destinations = destinations,
                            selectedIndex = selectedTab,
                            onSelect = { selectedTab = it }
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            destinations.forEachIndexed { idx, item ->
                                NavigationRailItem(
                                    selected = selectedTab == idx,
                                    onClick = { selectedTab = idx },
                                    icon = {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }

                    when (selectedTab) {
                        0 -> HubScreen(
                            session = session,
                            progressList = courseProgress,
                            attempts = assessmentAttempts,
                            isOnline = viewModel.isDeviceOnline(),
                            isSupabaseConfigured = viewModel.isSupabaseConfigured,
                            isQwenConfigured = viewModel.isQwenConfigured,
                            isSyncing = isSyncing,
                            syncMessage = syncMessage,
                            authLoading = authLoading,
                            authError = authError,
                            onSyncClick = { viewModel.syncWithSupabase() },
                            onDismissSyncMessage = { viewModel.clearSyncMessage() },
                            onSignIn = { email, pw, done -> viewModel.signInSupabase(email, pw, done) },
                            onSignUp = { email, pw, name, role, done -> viewModel.signUpSupabase(email, pw, name, role, done) },
                            onSignOut = { viewModel.signOutSupabase() },
                            onUpdateLocalProfile = { name, role, goal -> viewModel.updateLocalProfile(name, role, goal) },
                            onSelectThemeMode = { mode -> viewModel.setThemeMode(mode) },
                            onNavigateTab = { selectedTab = it }
                        )

                        1 -> LibraryScreen(
                            convertedBooks = convertedBooks,
                            isConvertingPdf = isConvertingPdf,
                            pdfStatus = pdfStatus,
                            serifReaderEnabled = session.serifReaderEnabled,
                            isSpeaking = isSpeaking,
                            speechRate = speechRate,
                            qwenAudiobooks = qwenAudiobooks,
                            isDesigningAudiobook = isDesigningAudiobook,
                            audiobookError = audiobookError,
                            isQwenConfigured = viewModel.isQwenConfigured,
                            onToggleSerif = { viewModel.toggleSerifReader(it) },
                            onPickPdfUri = { uri -> viewModel.convertPdfUriToEpub(uri) },
                            onGenerateSamplePdfToEpub = { viewModel.generateSamplePdfAndConvertToEpub() },
                            onDeleteConvertedBook = { viewModel.deleteConvertedBook(it) },
                            onClearPdfStatus = { viewModel.clearPdfStatus() },
                            onChapterStudied = { bookId, chNum -> viewModel.markChapterStudied(bookId, chNum) },
                            onGenerateQwenAudiobook = { chId, subj, title, prose ->
                                viewModel.generateQwenAudiobook(chId, subj, title, prose)
                            },
                            onSpeakText = { text -> viewModel.audioManager.speak(text) },
                            onStopSpeaking = { viewModel.audioManager.stopSpeaking() },
                            onSetSpeechRate = { rate -> viewModel.audioManager.setSpeechRate(rate) }
                        )

                        2 -> TutorAndQuizScreen(
                            messages = tutorMessages,
                            isTutorLoading = isTutorLoading,
                            tutorError = tutorError,
                            isQwenConfigured = viewModel.isQwenConfigured,
                            isListening = isListening,
                            speechStatus = speechStatus,
                            attempts = assessmentAttempts,
                            customQuiz = customQuiz,
                            isGeneratingQuiz = isGeneratingQuiz,
                            quizError = quizError,
                            onSendQuestion = { subj, q -> viewModel.askQwenTutor(subj, q) },
                            onClearChat = { viewModel.clearTutorChat() },
                            onStartVoiceInput = { onRes, onErr -> viewModel.audioManager.startListening(onRes, onErr) },
                            onStopVoiceInput = { viewModel.audioManager.stopListening() },
                            onSpeakReply = { text -> viewModel.audioManager.speak(text) },
                            onRecordQuizScore = { id, subj, title, score, total ->
                                viewModel.recordQuizScore(id, subj, title, score, total)
                            },
                            onGenerateCustomQuiz = { subj, topic -> viewModel.generateQwenQuiz(subj, topic) }
                        )

                        3 -> CommunityScreen(
                            posts = communityPosts,
                            isSyncing = isSyncing,
                            onSyncSupabase = { viewModel.syncWithSupabase() },
                            onPublishPost = { circle, title, body, subj ->
                                viewModel.publishCommunityPost(circle, title, body, subj)
                            },
                            onUpvotePost = { viewModel.upvotePost(it) },
                            onToggleBookmark = { viewModel.toggleBookmark(it) },
                            onOpenLibrary = { selectedTab = 1 }
                        )

                        else -> VirtualLabScreen()
                    }
                }
            }
        }
    }
}
