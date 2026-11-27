package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BeaconRepository
import com.example.data.curriculum.CurriculumRepository
import com.example.data.local.AssessmentAttemptEntity
import com.example.data.local.BeaconDatabase
import com.example.data.local.CommunityPostEntity
import com.example.data.local.ConvertedBookEntity
import com.example.data.local.CourseProgressEntity
import com.example.data.local.SessionPreferences
import com.example.data.local.TutorMessageEntity
import com.example.data.local.UserSession
import com.example.data.remote.GeneratedQuizItem
import com.example.data.remote.MultimodalLessonDesign
import com.example.data.remote.QwenAiService
import com.example.data.remote.SupabaseService
import com.example.utils.PdfToEpubConverter
import com.example.utils.SpeechAndAudioManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BeaconViewModel(application: Application) : AndroidViewModel(application) {
    private val db = BeaconDatabase.getInstance(application)
    private val sessionPrefs = SessionPreferences(application)
    private val qwenAiService = QwenAiService()
    private val supabaseService = SupabaseService(application)
    private val repository = BeaconRepository(
        dao = db.beaconDao(),
        sessionPrefs = sessionPrefs,
        qwenAiService = qwenAiService,
        supabaseService = supabaseService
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

    private val _tutorError = MutableStateFlow<String?>(null)
    val tutorError: StateFlow<String?> = _tutorError.asStateFlow()

    private val _isConvertingPdf = MutableStateFlow(false)
    val isConvertingPdf: StateFlow<Boolean> = _isConvertingPdf.asStateFlow()

    private val _pdfStatus = MutableStateFlow<String?>(null)
    val pdfStatus: StateFlow<String?> = _pdfStatus.asStateFlow()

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
    fun isDeviceOnline(): Boolean = supabaseService.isOnline()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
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

    fun convertPdfUriToEpub(uri: Uri) {
        viewModelScope.launch {
            _isConvertingPdf.value = true
            _pdfStatus.value = "Rendering pages & packaging EPUB 3.0 archive..."
            val res = pdfToEpubConverter.convertPdfToEpub(uri)
            _isConvertingPdf.value = false
            res.onSuccess { epub ->
                repository.saveConvertedBook(epub)
                _pdfStatus.value = "Converted '${epub.title}' (${epub.chapters.size} sections) to offline EPUB!"
            }.onFailure { err ->
                _pdfStatus.value = "PDF conversion failed: ${err.message}"
            }
        }
    }

    fun generateSamplePdfAndConvertToEpub() {
        viewModelScope.launch {
            _isConvertingPdf.value = true
            _pdfStatus.value = "Generating Secondary Optics PDF handout..."
            val pdfRes = pdfToEpubConverter.createSampleStemPdfUri()
            pdfRes.onSuccess { uri ->
                val epubRes = pdfToEpubConverter.convertPdfToEpub(uri)
                _isConvertingPdf.value = false
                epubRes.onSuccess { epub ->
                    repository.saveConvertedBook(epub)
                    _pdfStatus.value = "Sample PDF converted to EPUB: '${epub.title}' (${epub.chapters.size} sections)."
                }.onFailure { err ->
                    _pdfStatus.value = "Conversion error: ${err.message}"
                }
            }.onFailure { err ->
                _isConvertingPdf.value = false
                _pdfStatus.value = "Sample PDF error: ${err.message}"
            }
        }
    }

    fun deleteConvertedBook(bookId: String) {
        viewModelScope.launch { repository.deleteConvertedBook(bookId) }
    }

    fun clearPdfStatus() {
        _pdfStatus.value = null
    }

    fun askQwenTutor(subject: String, question: String) {
        val clean = question.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _tutorError.value = null
            repository.addTutorMessage(subject, "user", clean)
            _isTutorLoading.value = true
            val history = tutorMessages.value.map { it.role to it.content }
            val res = repository.askQwenTutor(subject, clean, history)
            _isTutorLoading.value = false
            res.onSuccess { reply ->
                repository.addTutorMessage(subject, "assistant", reply)
            }.onFailure { err ->
                _tutorError.value = err.message
            }
        }
    }

    fun clearTutorChat() {
        viewModelScope.launch { repository.clearTutorHistory() }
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
            val res = repository.generateQwenQuiz(subject, topic)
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
