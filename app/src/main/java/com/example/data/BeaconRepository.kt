package com.example.data

import com.example.data.curriculum.CurriculumRepository
import com.example.data.curriculum.CurriculumSamples
import com.example.data.curriculum.Textbook
import com.example.data.local.AssessmentAttemptEntity
import com.example.data.local.BeaconDao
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
import com.example.data.remote.SupabaseAssessmentDto
import com.example.data.remote.SupabaseCommunityPostDto
import com.example.data.remote.SupabaseProgressDto
import com.example.data.remote.SupabaseService
import com.example.utils.ConvertedEpubResult
import com.example.utils.PdfToEpubConverter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID

class BeaconRepository(
    private val dao: BeaconDao,
    val sessionPrefs: SessionPreferences,
    val qwenAiService: QwenAiService,
    val supabaseService: SupabaseService,
    val backblazeB2Service: BackblazeB2Service
) {
    val sessionFlow: Flow<UserSession> = sessionPrefs.sessionFlow
    val courseProgressFlow: Flow<List<CourseProgressEntity>> = dao.observeCourseProgress()
    val assessmentAttemptsFlow: Flow<List<AssessmentAttemptEntity>> = dao.observeAssessmentAttempts()
    val communityPostsFlow: Flow<List<CommunityPostEntity>> = dao.observeCommunityPosts()
    val convertedBooksFlow: Flow<List<ConvertedBookEntity>> = dao.observeConvertedBooks()
    val tutorMessagesFlow: Flow<List<TutorMessageEntity>> = dao.observeTutorMessages()

    suspend fun ensureSeeded() {
        val now = System.currentTimeMillis()
        if (dao.observeCourseProgress().first().isEmpty()) {
            CurriculumRepository.textbooks.forEachIndexed { idx, book ->
                dao.upsertCourseProgress(
                    CourseProgressEntity(
                        bookId = book.id,
                        subject = book.subject,
                        title = book.title,
                        completedChapters = if (idx == 0) 1 else 0,
                        totalChapters = book.chapters.size,
                        masteryPercent = if (idx == 0) 50 else 0,
                        minutesStudied = if (idx == 0) 18 else 0,
                        lastAccessedEpoch = now - idx * 3_600_000L,
                        syncedToSupabase = true
                    )
                )
            }
        }
        if (dao.observeCommunityPosts().first().isEmpty()) {
            dao.upsertCommunityPosts(CurriculumSamples.initialCommunityPosts(now))
        }
    }

    suspend fun recordChapterCompletion(
        bookId: String,
        subject: String,
        title: String,
        completedChapters: Int,
        totalChapters: Int,
        minutesAdded: Int
    ) {
        val existing = dao.observeCourseProgress().first().find { it.bookId == bookId }
        val newCompleted = maxOf(existing?.completedChapters ?: 0, completedChapters).coerceAtMost(totalChapters)
        val mastery = ((newCompleted.toFloat() / totalChapters.coerceAtLeast(1)) * 100).toInt()
        dao.upsertCourseProgress(
            CourseProgressEntity(
                bookId = bookId,
                subject = subject,
                title = title,
                completedChapters = newCompleted,
                totalChapters = totalChapters,
                masteryPercent = mastery,
                minutesStudied = (existing?.minutesStudied ?: 0) + minutesAdded,
                lastAccessedEpoch = System.currentTimeMillis(),
                syncedToSupabase = false
            )
        )
    }

    suspend fun logQuickStudyMinutes(minutes: Int) {
        val target = dao.observeCourseProgress().first().firstOrNull() ?: return
        dao.upsertCourseProgress(
            target.copy(
                minutesStudied = (target.minutesStudied + minutes).coerceAtLeast(0),
                lastAccessedEpoch = System.currentTimeMillis(),
                syncedToSupabase = false
            )
        )
    }

    suspend fun recordAssessmentAttempt(
        quizId: String,
        subject: String,
        title: String,
        score: Int,
        totalQuestions: Int
    ) {
        dao.insertAssessmentAttempt(
            AssessmentAttemptEntity(
                id = UUID.randomUUID().toString(),
                quizId = quizId,
                subject = subject,
                title = title,
                score = score,
                totalQuestions = totalQuestions,
                completedEpoch = System.currentTimeMillis(),
                syncedToSupabase = false
            )
        )
    }

    suspend fun saveConvertedBook(result: ConvertedEpubResult, converter: PdfToEpubConverter) {
        val targetStem = backblazeB2Service.normalizeStem(result.sourceFileName)
        dao.observeConvertedBooks().first()
            .filter { backblazeB2Service.normalizeStem(it.sourceFileName) == targetStem || it.id == result.id }
            .forEach { old ->
                dao.deleteConvertedBook(old.id)
                if (old.id != result.id) {
                    converter.cleanupBookFiles(old.id, old.epubPath)
                }
            }

        dao.insertConvertedBook(
            ConvertedBookEntity(
                id = result.id,
                title = result.title,
                sourceFileName = result.sourceFileName,
                epubPath = result.epubPath,
                chapterCount = result.chapters.size,
                chaptersJson = converter.serializeChaptersForStorage(result.id, result.chapters),
                createdEpoch = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteConvertedBook(bookId: String, converter: PdfToEpubConverter) {
        val existing = dao.observeConvertedBooks().first().find { it.id == bookId }
        dao.deleteConvertedBook(bookId)
        converter.cleanupBookFiles(bookId, existing?.epubPath)
    }

    suspend fun fetchCloudCatalog(): Result<List<CloudLibraryBook>> =
        backblazeB2Service.fetchCatalog()

    suspend fun downloadCloudBookAsEpub(
        book: CloudLibraryBook,
        converter: PdfToEpubConverter,
        forceReconvertFromPdf: Boolean = false,
        onProgress: (String) -> Unit = {}
    ): Result<ConvertedEpubResult> {
        val result = backblazeB2Service.downloadBookAsOfflineEpub(
            book = book,
            converter = converter,
            forceReconvertFromPdf = forceReconvertFromPdf,
            onProgress = onProgress
        )
        result.onSuccess { epub -> saveConvertedBook(epub, converter) }
        return result
    }

    suspend fun saveCurriculumBookAsOfflineEpub(
        book: Textbook,
        converter: PdfToEpubConverter
    ): Result<ConvertedEpubResult> {
        val result = converter.createCurriculumEpub(book)
        result.onSuccess { epub -> saveConvertedBook(epub, converter) }
        return result
    }

    suspend fun publishCommunityPost(
        circleName: String,
        authorName: String,
        authorRole: String,
        title: String,
        body: String,
        subjectTag: String
    ) {
        dao.upsertCommunityPost(
            CommunityPostEntity(
                id = UUID.randomUUID().toString(),
                circleName = circleName,
                authorName = authorName,
                authorRole = authorRole,
                title = title.trim(),
                body = body.trim(),
                subjectTag = subjectTag,
                upvotes = 1,
                createdEpoch = System.currentTimeMillis(),
                syncedToSupabase = false
            )
        )
    }

    suspend fun upvotePost(postId: String) = dao.upvotePost(postId)
    suspend fun toggleBookmark(postId: String) = dao.toggleBookmark(postId)

    suspend fun addTutorMessage(
        subject: String,
        role: String,
        content: String,
        visualizationPrompt: String? = null,
        diagramType: String? = null,
        sessionId: String = "session_initial"
    ) {
        dao.insertTutorMessage(
            TutorMessageEntity(
                id = UUID.randomUUID().toString(),
                sessionId = sessionId,
                subject = subject,
                role = role,
                content = content,
                visualizationPrompt = visualizationPrompt,
                diagramType = diagramType,
                timestampEpoch = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteTutorSession(sessionId: String) = dao.deleteTutorSession(sessionId)

    suspend fun clearTutorHistory() = dao.clearTutorMessages()

    suspend fun askQwenTutor(
        subject: String,
        question: String,
        history: List<Pair<String, String>>,
        libraryContext: String = "",
        learnerProfileContext: String = "",
        fastMode: Boolean = true,
        onPartialResponse: (String) -> Unit = {}
    ): Result<String> = qwenAiService.askTutor(
        subject = subject,
        studentQuestion = question,
        history = history,
        libraryContext = libraryContext,
        learnerProfileContext = learnerProfileContext,
        fastMode = fastMode,
        onPartialResponse = onPartialResponse
    )

    suspend fun generateQwenMultimodalAudiobook(
        subject: String,
        chapterTitle: String,
        prose: String
    ): Result<MultimodalLessonDesign> =
        qwenAiService.designMultimodalAudiobook(subject, chapterTitle, prose)

    suspend fun generateQwenQuiz(
        subject: String,
        topic: String,
        libraryContext: String = "",
        learnerProfileContext: String = ""
    ): Result<GeneratedQuizItem> =
        qwenAiService.generateAdaptiveQuiz(
            subject = subject,
            topic = topic,
            libraryContext = libraryContext,
            learnerProfileContext = learnerProfileContext
        )

    suspend fun syncWithSupabase(): Result<String> {
        val session = sessionPrefs.sessionFlow.first()
        val unProgress = dao.getUnsyncedProgress()
        val unAssessments = dao.getUnsyncedAssessments()
        val unPosts = dao.getUnsyncedPosts()

        if (!supabaseService.isConfigured()) {
            val totalLocal = unProgress.size + unAssessments.size + unPosts.size
            return Result.success(
                "Offline-first active: $totalLocal local record(s) secured in Room DB. Connect SUPABASE_URL in Secrets for cloud sync."
            )
        }
        if (!supabaseService.isOnline()) {
            return Result.failure(IllegalStateException("Device is offline. $unProgress record(s) queued for sync."))
        }

        val progress = unProgress.map {
            SupabaseProgressDto(
                id = "${session.userId}_${it.bookId}",
                userId = session.userId,
                bookId = it.bookId,
                subject = it.subject,
                title = it.title,
                completedChapters = it.completedChapters,
                totalChapters = it.totalChapters,
                masteryPercent = it.masteryPercent,
                minutesStudied = it.minutesStudied,
                updatedAt = it.lastAccessedEpoch
            )
        }
        val assessments = unAssessments.map {
            SupabaseAssessmentDto(
                id = it.id,
                userId = session.userId,
                quizId = it.quizId,
                subject = it.subject,
                title = it.title,
                score = it.score,
                totalQuestions = it.totalQuestions,
                completedEpoch = it.completedEpoch
            )
        }
        val posts = unPosts.map {
            SupabaseCommunityPostDto(
                id = it.id,
                circleName = it.circleName,
                authorName = it.authorName,
                authorRole = it.authorRole,
                title = it.title,
                body = it.body,
                subjectTag = it.subjectTag,
                upvotes = it.upvotes,
                createdEpoch = it.createdEpoch
            )
        }

        val result = supabaseService.syncAll(
            accessToken = session.accessToken,
            progress = progress,
            assessments = assessments,
            posts = posts
        )
        return result.map { remotePosts ->
            dao.getUnsyncedProgress().forEach { dao.upsertCourseProgress(it.copy(syncedToSupabase = true)) }
            dao.getUnsyncedAssessments().forEach { dao.insertAssessmentAttempt(it.copy(syncedToSupabase = true)) }
            dao.getUnsyncedPosts().forEach { dao.upsertCommunityPost(it.copy(syncedToSupabase = true)) }
            if (remotePosts.isNotEmpty()) {
                dao.upsertCommunityPosts(
                    remotePosts.map {
                        CommunityPostEntity(
                            id = it.id,
                            circleName = it.circleName,
                            authorName = it.authorName,
                            authorRole = it.authorRole,
                            title = it.title,
                            body = it.body,
                            subjectTag = it.subjectTag,
                            upvotes = it.upvotes,
                            createdEpoch = it.createdEpoch,
                            syncedToSupabase = true
                        )
                    }
                )
            }
            val count = progress.size + assessments.size + posts.size
            if (count > 0) {
                "Cloud synchronized: $count local update(s) synced with Supabase."
            } else {
                "Cloud synchronized: Everything is up to date."
            }
        }
    }
}
