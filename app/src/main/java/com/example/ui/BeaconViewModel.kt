package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BeaconRepository
import com.example.data.SageKnowledgeGrounder
import com.example.data.curriculum.CurriculumRepository
import com.example.data.curriculum.Textbook
import com.example.data.local.AssessmentAttemptEntity
import com.example.data.local.BeaconDatabase
import com.example.data.local.CommunityPostEntity
import com.example.data.local.ConvertedBookEntity
import com.example.data.local.CourseProgressEntity
import com.example.data.local.SessionPreferences
import com.example.data.local.TutorMessageEntity
import com.example.data.local.UserSession
import com.example.data.remote.BackblazeB2Service
import com.example.data.remote.CloudLibraryBook
import com.example.data.remote.GeneratedQuizItem
import com.example.data.remote.MultimodalLessonDesign
import com.example.data.remote.QwenAiService
import com.example.data.remote.SupabaseService
import com.example.utils.PdfToEpubConverter
import com.example.utils.SpeechAndAudioManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BeaconViewModel(application: Application) : AndroidViewModel(application) {
    private val db = BeaconDatabase.getInstance(application)
    private val sessionPrefs = SessionPreferences(application)
    private val qwenAiService = QwenAiService()
    private val supabaseService = SupabaseService(application)
    private val backblazeB2Service = BackblazeB2Service(application)
    private val repository = BeaconRepository(
        dao = db.beaconDao(),
        sessionPrefs = sessionPrefs,
        qwenAiService = qwenAiService,
        supabaseService = supabaseService,
        backblazeB2Service = backblazeB2Service
    )
    private val pdfToEpubConverter = PdfToEpubConverter(application)
    val audioManager = SpeechAndAudioManager(application)

    val session: StateFlow<UserSession> = repository.sessionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSession())

    val courseProgress: StateFlow<List<CourseProgressEntity>> = repository.courseProgressFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val assessmentAttempts: StateFlow<List<AssessmentAttemptEntity>> = repository.assessmentAttemptsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val communityPosts: StateFlow<List<CommunityPostEntity>> = repository.communityPostsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val convertedBooks: StateFlow<List<ConvertedBookEntity>> = repository.convertedBooksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tutorMessages: StateFlow<List<TutorMessageEntity>> = repository.tutorMessagesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _isTutorLoading = MutableStateFlow(false)
    val isTutorLoading: StateFlow<Boolean> = _isTutorLoading.asStateFlow()

    private val _streamingTutorText = MutableStateFlow<String?>(null)
    val streamingTutorText: StateFlow<String?> = _streamingTutorText.asStateFlow()

    private val _tutorError = MutableStateFlow<String?>(null)
    val tutorError: StateFlow<String?> = _tutorError.asStateFlow()

    private val _activeChatSessionId = MutableStateFlow("session_initial")
    val activeChatSessionId: StateFlow<String> = _activeChatSessionId.asStateFlow()

    private val _offlineChatSessionIds = MutableStateFlow<Set<String>>(emptySet())
    val offlineChatSessionIds: StateFlow<Set<String>> = _offlineChatSessionIds.asStateFlow()

    private val _chatDownloadStatus = MutableStateFlow<String?>(null)
    val chatDownloadStatus: StateFlow<String?> = _chatDownloadStatus.asStateFlow()

    private val _isSyncingCloudBooks = MutableStateFlow(false)
    val isSyncingCloudBooks: StateFlow<Boolean> = _isSyncingCloudBooks.asStateFlow()

    private val _cloudBookSyncStatus = MutableStateFlow<String?>(null)
    val cloudBookSyncStatus: StateFlow<String?> = _cloudBookSyncStatus.asStateFlow()

    private val _cloudCatalog = MutableStateFlow<List<CloudLibraryBook>>(emptyList())
    val cloudCatalog: StateFlow<List<CloudLibraryBook>> = _cloudCatalog.asStateFlow()

    private val _downloadingBookKeys = MutableStateFlow<Set<String>>(emptySet())
    val downloadingBookKeys: StateFlow<Set<String>> = _downloadingBookKeys.asStateFlow()

    private val _qwenAudiobooks = MutableStateFlow<Map<String, MultimodalLessonDesign>>(emptyMap())
    val qwenAudiobooks: StateFlow<Map<String, MultimodalLessonDesign>> = _qwenAudiobooks.asStateFlow()

    private val _isDesigningAudiobook = MutableStateFlow(false)
    val isDesigningAudiobook: StateFlow<Boolean> = _isDesigningAudiobook.asStateFlow()

    private val _audiobookError = MutableStateFlow<String?>(null)
    val audiobookError: StateFlow<String?> = _audiobookError.asStateFlow()

    private val _customQuiz = MutableStateFlow<GeneratedQuizItem?>(null)
    val customQuiz: StateFlow<GeneratedQuizItem?> = _customQuiz.asStateFlow()

    private val _isGeneratingQuiz = MutableStateFlow(false)
    val isGeneratingQuiz: StateFlow<Boolean> = _isGeneratingQuiz.asStateFlow()

    private val _quizError = MutableStateFlow<String?>(null)
    val quizError: StateFlow<String?> = _quizError.asStateFlow()

    val isSupabaseConfigured: Boolean get() = supabaseService.isConfigured()
    val isQwenConfigured: Boolean get() = qwenAiService.isConfigured()
    val isBackblazeConfigured: Boolean get() = backblazeB2Service.isConfigured()
    fun isDeviceOnline(): Boolean = supabaseService.isOnline()

    init {
        _offlineChatSessionIds.value = loadSavedOfflineChatIds()
        viewModelScope.launch {
            repository.ensureSeeded()
            if (backblazeB2Service.isConfigured() && backblazeB2Service.isOnline()) {
                syncBackblazeBooks()
            }
        }
    }

    fun updateLocalProfile(name: String, role: String, dailyGoal: Int) {
        viewModelScope.launch {
            sessionPrefs.updateLocalProfile(name.ifBlank { "Scholar" }, role, dailyGoal.coerceIn(10, 180))
        }
    }

    fun toggleSerifReader(enabled: Boolean) {
        viewModelScope.launch { sessionPrefs.toggleSerifReader(enabled) }
    }

    fun setThemeMode(mode: com.example.ui.theme.AppThemeMode) {
        viewModelScope.launch { sessionPrefs.setThemeMode(mode) }
    }

    fun signInSupabase(email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            val res = supabaseService.signIn(email, password)
            _authLoading.value = false
            res.onSuccess { auth ->
                val user = auth.user
                val fullName = (user?.userMetadata?.get("full_name") as? String)
                    ?: email.substringBefore("@")
                val role = (user?.userMetadata?.get("role") as? String) ?: "Student"
                sessionPrefs.saveSupabaseSession(
                    userId = user?.id ?: email,
                    email = user?.email ?: email,
                    fullName = fullName,
                    role = role,
                    accessToken = auth.accessToken.orEmpty()
                )
                onSuccess()
                syncWithSupabase()
            }.onFailure { err ->
                _authError.value = err.message
            }
        }
    }

    fun signUpSupabase(email: String, password: String, fullName: String, role: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            val res = supabaseService.signUp(email, password, fullName, role)
            _authLoading.value = false
            res.onSuccess { auth ->
                if (!auth.accessToken.isNullOrBlank()) {
                    sessionPrefs.saveSupabaseSession(
                        userId = auth.user?.id ?: email,
                        email = auth.user?.email ?: email,
                        fullName = fullName,
                        role = role,
                        accessToken = auth.accessToken
                    )
                    onSuccess()
                } else {
                    _authError.value = "Account created! Verify your email in Supabase if confirmation is enabled, then sign in."
                }
            }.onFailure { err ->
                _authError.value = err.message
            }
        }
    }

    fun signOutSupabase() {
        viewModelScope.launch { sessionPrefs.signOutSupabase() }
    }

    fun syncWithSupabase() {
        viewModelScope.launch {
            _isSyncing.value = true
            val res = repository.syncWithSupabase()
            _isSyncing.value = false
            _syncMessage.value = res.fold(
                onSuccess = { it },
                onFailure = { it.message ?: "Sync failed." }
            )
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    fun markChapterStudied(bookId: String, chapterNumber: Int) {
        val book = CurriculumRepository.textbooks.find { it.id == bookId } ?: return
        viewModelScope.launch {
            repository.recordChapterCompletion(
                bookId = book.id,
                subject = book.subject,
                title = book.title,
                completedChapters = chapterNumber,
                totalChapters = book.chapters.size,
                minutesAdded = 8
            )
        }
    }

    fun logQuickStudyMinutes(minutes: Int) {
        viewModelScope.launch { repository.logQuickStudyMinutes(minutes) }
    }

    fun generateQwenAudiobook(chapterId: String, subject: String, title: String, prose: String) {
        viewModelScope.launch {
            _isDesigningAudiobook.value = true
            _audiobookError.value = null
            val res = repository.generateQwenMultimodalAudiobook(subject, title, prose)
            _isDesigningAudiobook.value = false
            res.onSuccess { design ->
                _qwenAudiobooks.value = _qwenAudiobooks.value + (chapterId to design)
            }.onFailure { err ->
                _audiobookError.value = err.message
            }
        }
    }

    fun syncBackblazeBooks() {
        viewModelScope.launch {
            _isSyncingCloudBooks.value = true
            _cloudBookSyncStatus.value = "Refreshing Backblaze B2 book catalog..."
            val res = repository.fetchCloudCatalog()
            _isSyncingCloudBooks.value = false
            res.onSuccess { books ->
                _cloudCatalog.value = books
                _cloudBookSyncStatus.value = if (books.isEmpty()) {
                    "No PDF or EPUB books found in Backblaze B2 bucket yet."
                } else {
                    "Found ${books.size} book(s) in Backblaze B2 ready to download as EPUB."
                }
            }.onFailure { err ->
                _cloudBookSyncStatus.value = err.message ?: "Backblaze B2 catalog check failed."
            }
        }
    }

    fun downloadCloudBookForOffline(
        book: CloudLibraryBook,
        forceReconvertFromPdf: Boolean = false
    ) {
        viewModelScope.launch {
            _downloadingBookKeys.value = _downloadingBookKeys.value + book.stemKey
            _cloudBookSyncStatus.value = if (!forceReconvertFromPdf && book.isAlreadyEpubInB2) {
                "Downloading '${book.title}' EPUB for offline study..."
            } else {
                "Converting all pages of '${book.title}' PDF → EPUB..."
            }
            val res = repository.downloadCloudBookAsEpub(
                book = book,
                converter = pdfToEpubConverter,
                forceReconvertFromPdf = forceReconvertFromPdf,
                onProgress = { statusMsg -> _cloudBookSyncStatus.value = statusMsg }
            )
            _downloadingBookKeys.value = _downloadingBookKeys.value - book.stemKey
            res.onSuccess { epub ->
                if (epub.uploadedToB2) {
                    repository.fetchCloudCatalog().onSuccess { updated ->
                        _cloudCatalog.value = updated
                    }
                    _cloudBookSyncStatus.value = "'${epub.title}' (${epub.chapters.size} pages) saved offline & updated permanently in Backblaze B2."
                } else if (epub.b2SyncWarning != null) {
                    _cloudBookSyncStatus.value = "'${epub.title}' (${epub.chapters.size} pages) saved offline on this device. B2 cloud update skipped: ${epub.b2SyncWarning}"
                } else {
                    _cloudBookSyncStatus.value = "'${epub.title}' ready offline (${epub.chapters.size} numbered pages)."
                }
            }.onFailure { err ->
                _cloudBookSyncStatus.value = err.message ?: "Offline download failed."
            }
        }
    }

    fun downloadCurriculumBookForOffline(book: Textbook) {
        viewModelScope.launch {
            _downloadingBookKeys.value = _downloadingBookKeys.value + book.id
            val res = repository.saveCurriculumBookAsOfflineEpub(book, pdfToEpubConverter)
            _downloadingBookKeys.value = _downloadingBookKeys.value - book.id
            res.onSuccess { epub ->
                _cloudBookSyncStatus.value = "Saved '${epub.title}' EPUB offline (${epub.chapters.size} chapters)."
            }.onFailure { err ->
                _cloudBookSyncStatus.value = "Could not package EPUB: ${err.message}"
            }
        }
    }

    fun exportEpubToUri(epubPath: String, title: String, targetUri: Uri) {
        viewModelScope.launch {
            val res = pdfToEpubConverter.copyEpubToUri(epubPath, targetUri)
            _cloudBookSyncStatus.value = res.fold(
                onSuccess = { "Exported '$title.epub' to device storage for offline sharing." },
                onFailure = { "Export failed: ${errMsg(it)}" }
            )
        }
    }

    private fun errMsg(t: Throwable): String = t.message ?: "Unknown error"

    fun deleteConvertedBook(bookId: String) {
        viewModelScope.launch { repository.deleteConvertedBook(bookId, pdfToEpubConverter) }
    }

    fun clearCloudBookSyncStatus() {
        _cloudBookSyncStatus.value = null
    }

    fun askQwenTutor(subject: String, question: String, fastMode: Boolean = true) {
        val clean = question.trim()
        if (clean.isEmpty()) return
        val currentSessionId = _activeChatSessionId.value
        viewModelScope.launch {
            _tutorError.value = null
            val priorMessages = tutorMessages.value
            val history = priorMessages
                .filter { it.sessionId == currentSessionId }
                .map { it.role to it.content }
            repository.addTutorMessage(subject, "user", clean, sessionId = currentSessionId)
            _isTutorLoading.value = true
            _streamingTutorText.value = ""
            val grounding = withContext(Dispatchers.Default) {
                SageKnowledgeGrounder.buildPromptBundle(
                    subject = subject,
                    question = clean,
                    session = session.value,
                    courseProgress = courseProgress.value,
                    attempts = assessmentAttempts.value,
                    convertedBooks = convertedBooks.value,
                    cloudCatalog = _cloudCatalog.value,
                    allMessages = priorMessages,
                    fastMode = fastMode
                )
            }
            val res = repository.askQwenTutor(
                subject = subject,
                question = clean,
                history = history,
                libraryContext = grounding.libraryContextPrompt,
                learnerProfileContext = grounding.learnerContextPrompt,
                fastMode = fastMode,
                onPartialResponse = { partial ->
                    _streamingTutorText.value = partial
                }
            )
            _streamingTutorText.value = null
            _isTutorLoading.value = false
            res.onSuccess { reply ->
                repository.addTutorMessage(subject, "assistant", reply, sessionId = currentSessionId)
            }.onFailure { err ->
                _tutorError.value = err.message
            }
        }
    }

    fun startNewChatSession() {
        val existingInCurrent = tutorMessages.value.any { it.sessionId == _activeChatSessionId.value }
        if (existingInCurrent) {
            _activeChatSessionId.value = "session_${System.currentTimeMillis()}"
        }
        _tutorError.value = null
    }

    fun selectChatSession(sessionId: String) {
        _activeChatSessionId.value = sessionId
        _tutorError.value = null
    }

    fun deleteChatSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteTutorSession(sessionId)
            withContext(Dispatchers.IO) {
                File(offlineChatsDir(), "$sessionId.md").delete()
            }
            _offlineChatSessionIds.value = _offlineChatSessionIds.value - sessionId
            if (_activeChatSessionId.value == sessionId) {
                val remaining = tutorMessages.value
                    .filter { it.sessionId != sessionId }
                    .maxByOrNull { it.timestampEpoch }
                    ?.sessionId
                _activeChatSessionId.value = remaining ?: "session_initial"
            }
        }
    }

    fun saveChatSessionOffline(sessionId: String, title: String) {
        val sessionMsgs = tutorMessages.value
            .filter { it.sessionId == sessionId }
            .sortedBy { it.timestampEpoch }
        if (sessionMsgs.isEmpty()) {
            _chatDownloadStatus.value = "Send a message in this conversation before saving offline."
            return
        }
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = offlineChatsDir()
                    val markdown = buildSessionMarkdown(title, sessionMsgs)
                    File(dir, "$sessionId.md").writeText(markdown, Charsets.UTF_8)
                }.isSuccess
            }
            if (saved) {
                _offlineChatSessionIds.value = _offlineChatSessionIds.value + sessionId
                _chatDownloadStatus.value = "'$title' saved offline on this device for study without internet."
            } else {
                _chatDownloadStatus.value = "Could not save offline copy of '$title'."
            }
        }
    }

    fun exportChatSessionToUri(sessionId: String, title: String, targetUri: Uri) {
        val sessionMsgs = tutorMessages.value
            .filter { it.sessionId == sessionId }
            .sortedBy { it.timestampEpoch }
        if (sessionMsgs.isEmpty()) {
            _chatDownloadStatus.value = "This conversation has no messages to download yet."
            return
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val markdown = buildSessionMarkdown(title, sessionMsgs)
                    File(offlineChatsDir(), "$sessionId.md").writeText(markdown, Charsets.UTF_8)
                    val out = getApplication<Application>().contentResolver.openOutputStream(targetUri)
                        ?: throw IllegalStateException("Unable to open destination file.")
                    out.use { stream ->
                        stream.write(markdown.toByteArray(Charsets.UTF_8))
                    }
                }
            }
            result.onSuccess {
                _offlineChatSessionIds.value = _offlineChatSessionIds.value + sessionId
                _chatDownloadStatus.value = "Downloaded '$title' offline (.md study notes saved)."
            }.onFailure { err ->
                _chatDownloadStatus.value = "Download failed: ${errMsg(err)}"
            }
        }
    }

    fun exportAllChatsToUri(targetUri: Uri) {
        val allMsgs = tutorMessages.value.sortedBy { it.timestampEpoch }
        if (allMsgs.isEmpty()) {
            _chatDownloadStatus.value = "No Sage conversations available to download yet."
            return
        }
        viewModelScope.launch {
            val grouped = allMsgs.groupBy { it.sessionId }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                    val sb = StringBuilder()
                    sb.append("# Cognito — All Offline Sage Tutor Sessions\n")
                    sb.append("Exported: ${fmt.format(Date())}\n")
                    sb.append("Total Conversations: ${grouped.size}\n\n---\n\n")
                    grouped.entries
                        .sortedByDescending { (_, msgs) -> msgs.maxOfOrNull { it.timestampEpoch } ?: 0L }
                        .forEachIndexed { idx, (sid, msgs) ->
                            val firstUser = msgs.firstOrNull { it.role == "user" }?.content?.take(60)
                                ?: "Sage Study Session ${idx + 1}"
                            val sessionMd = buildSessionMarkdown(firstUser, msgs)
                            File(offlineChatsDir(), "$sid.md").writeText(sessionMd, Charsets.UTF_8)
                            sb.append(sessionMd).append("\n\n---\n\n")
                        }
                    val out = getApplication<Application>().contentResolver.openOutputStream(targetUri)
                        ?: throw IllegalStateException("Unable to open destination file.")
                    out.use { it.write(sb.toString().toByteArray(Charsets.UTF_8)) }
                }
            }
            result.onSuccess {
                _offlineChatSessionIds.value = _offlineChatSessionIds.value + grouped.keys
                _chatDownloadStatus.value = "Downloaded ${grouped.size} Sage session(s) for offline study."
            }.onFailure { err ->
                _chatDownloadStatus.value = "Export failed: ${errMsg(err)}"
            }
        }
    }

    fun clearChatDownloadStatus() {
        _chatDownloadStatus.value = null
    }

    fun clearTutorChat() {
        viewModelScope.launch {
            repository.clearTutorHistory()
            withContext(Dispatchers.IO) {
                offlineChatsDir().listFiles()?.forEach { it.delete() }
            }
            _offlineChatSessionIds.value = emptySet()
            _activeChatSessionId.value = "session_initial"
        }
    }

    private fun offlineChatsDir(): File {
        val dir = File(getApplication<Application>().filesDir, "offline_chats")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun loadSavedOfflineChatIds(): Set<String> {
        val dir = File(getApplication<Application>().filesDir, "offline_chats")
        if (!dir.exists()) return emptySet()
        return dir.listFiles()
            ?.filter { it.isFile && it.extension == "md" }
            ?.map { it.nameWithoutExtension }
            ?.toSet()
            ?: emptySet()
    }

    private fun buildSessionMarkdown(title: String, msgs: List<TutorMessageEntity>): String {
        val fmt = SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.getDefault())
        val subject = msgs.firstOrNull()?.subject ?: "STEM"
        val started = fmt.format(Date(msgs.firstOrNull()?.timestampEpoch ?: System.currentTimeMillis()))
        val sb = StringBuilder()
        sb.append("# $title\n")
        sb.append("**Subject:** $subject  \n")
        sb.append("**Started:** $started  \n")
        sb.append("**Messages:** ${msgs.size}  \n\n")
        msgs.forEach { msg ->
            val speaker = if (msg.role == "user") "Student" else "Sage AI Tutor"
            val time = fmt.format(Date(msg.timestampEpoch))
            sb.append("### $speaker ($time)\n")
            sb.append(msg.content.trim()).append("\n\n")
        }
        return sb.toString()
    }

    fun recordQuizScore(quizId: String, subject: String, title: String, score: Int, total: Int) {
        viewModelScope.launch {
            repository.recordAssessmentAttempt(quizId, subject, title, score, total)
        }
    }

    fun generateQwenQuiz(subject: String, topic: String) {
        viewModelScope.launch {
            _isGeneratingQuiz.value = true
            _quizError.value = null
            val grounding = SageKnowledgeGrounder.buildPromptBundle(
                subject = subject,
                question = topic,
                session = session.value,
                courseProgress = courseProgress.value,
                attempts = assessmentAttempts.value,
                convertedBooks = convertedBooks.value,
                cloudCatalog = _cloudCatalog.value,
                allMessages = tutorMessages.value
            )
            val res = repository.generateQwenQuiz(
                subject = subject,
                topic = topic,
                libraryContext = grounding.libraryContextPrompt,
                learnerProfileContext = grounding.learnerContextPrompt
            )
            _isGeneratingQuiz.value = false
            res.onSuccess { _customQuiz.value = it }
                .onFailure { _quizError.value = it.message }
        }
    }

    fun publishCommunityPost(circle: String, title: String, body: String, subject: String) {
        if (title.isBlank() || body.isBlank()) return
        val currentSession = session.value
        viewModelScope.launch {
            repository.publishCommunityPost(
                circleName = circle,
                authorName = currentSession.fullName,
                authorRole = currentSession.role,
                title = title,
                body = body,
                subjectTag = subject
            )
        }
    }

    fun upvotePost(postId: String) {
        viewModelScope.launch { repository.upvotePost(postId) }
    }

    fun toggleBookmark(postId: String) {
        viewModelScope.launch { repository.toggleBookmark(postId) }
    }

    override fun onCleared() {
        super.onCleared()
        audioManager.release()
    }
}
