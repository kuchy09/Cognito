package com.example.data

import com.example.data.curriculum.CurriculumRepository
import com.example.data.local.AssessmentAttemptEntity
import com.example.data.local.ConvertedBookEntity
import com.example.data.local.CourseProgressEntity
import com.example.data.local.TutorMessageEntity
import com.example.data.local.UserSession
import com.example.data.remote.CloudLibraryBook
import com.example.utils.PdfToEpubConverter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class SageLibraryBookInfo(
    val title: String,
    val subject: String,
    val sourceLabel: String, // e.g., "Curriculum Text", "Offline EPUB • 309 pages", "Cloud Library"
    val chapterOrPageCount: Int
)

data class SageGroundingSnapshot(
    val subject: String,
    val connectedBooks: List<SageLibraryBookInfo>,
    val understandingTier: String,
    val subjectMasteryPercent: Int,
    val quizAveragePercent: Int?,
    val totalMinutesStudied: Int
)

data class SageGroundingBundle(
    val libraryContextPrompt: String,
    val learnerContextPrompt: String,
    val snapshot: SageGroundingSnapshot
)

object SageKnowledgeGrounder {

    fun normalizeSubject(raw: String): String {
        val lower = raw.trim().lowercase(Locale.ROOT)
        return when {
            lower == "math" || lower.contains("mathematics") || lower.contains("algebra") || lower.contains("calc") -> "Mathematics"
            lower.contains("chem") -> "Chemistry"
            lower.contains("phys") -> "Physics"
            lower.contains("bio") -> "Biology"
            lower.contains("hist") -> "History"
            lower.contains("geo") -> "Geography"
            lower.contains("eng") -> "English"
            lower.contains("comp") -> "Computer Science"
            lower.contains("econ") -> "Economics"
            else -> raw.trim().ifBlank { "STEM" }
        }
    }

    fun inferBookSubject(title: String): String {
        val lower = title.lowercase(Locale.ROOT)
        return when {
            lower.contains("chem") || lower.contains("acid") || lower.contains("stoich") -> "Chemistry"
            lower.contains("phys") || lower.contains("optic") || lower.contains("circuit") -> "Physics"
            lower.contains("bio") || lower.contains("cell") || lower.contains("ecolog") -> "Biology"
            lower.contains("math") || lower.contains("quadrat") || lower.contains("algeb") || lower.contains("calc") -> "Mathematics"
            lower.contains("hist") || lower.contains("civic") -> "History"
            lower.contains("geo") -> "Geography"
            lower.contains("english") -> "English"
            lower.contains("comp") -> "Computer Science"
            lower.contains("econ") -> "Economics"
            else -> "STEM"
        }
    }

    /**
     * Lightweight UI snapshot for displaying active Library books and learning track status on Sage screen.
     */
    fun buildSnapshot(
        subject: String,
        convertedBooks: List<ConvertedBookEntity>,
        cloudCatalog: List<CloudLibraryBook>,
        courseProgress: List<CourseProgressEntity>,
        attempts: List<AssessmentAttemptEntity>
    ): SageGroundingSnapshot {
        val canonicalSubject = normalizeSubject(subject)
        val connected = collectLibraryBooksForSubject(
            canonicalSubject = canonicalSubject,
            convertedBooks = convertedBooks,
            cloudCatalog = cloudCatalog
        )
        val metrics = computeLearningMetrics(
            canonicalSubject = canonicalSubject,
            courseProgress = courseProgress,
            attempts = attempts
        )
        return SageGroundingSnapshot(
            subject = canonicalSubject,
            connectedBooks = connected,
            understandingTier = metrics.tierLabel,
            subjectMasteryPercent = metrics.subjectMastery,
            quizAveragePercent = metrics.subjectQuizAvg,
            totalMinutesStudied = metrics.totalMinutes
        )
    }

    /**
     * Builds the full Library grounding excerpts + Personalized Learning Track prompt for Qwen 3.
     */
    suspend fun buildPromptBundle(
        subject: String,
        question: String,
        session: UserSession,
        courseProgress: List<CourseProgressEntity>,
        attempts: List<AssessmentAttemptEntity>,
        convertedBooks: List<ConvertedBookEntity>,
        cloudCatalog: List<CloudLibraryBook>,
        allMessages: List<TutorMessageEntity>,
        fastMode: Boolean = true
    ): SageGroundingBundle = withContext(Dispatchers.IO) {
        val canonicalSubject = normalizeSubject(subject)
        val queryTokens = tokenizeQuery(question)

        // 1. Collect Library books for this subject
        val connected = collectLibraryBooksForSubject(
            canonicalSubject = canonicalSubject,
            convertedBooks = convertedBooks,
            cloudCatalog = cloudCatalog
        )

        // 2. Gather relevant passages from built-in Curriculum Textbooks
        val matchingCurriculum = CurriculumRepository.textbooks.filter {
            normalizeSubject(it.subject).equals(canonicalSubject, ignoreCase = true)
        }
        val otherCurriculum = CurriculumRepository.textbooks.filterNot {
            normalizeSubject(it.subject).equals(canonicalSubject, ignoreCase = true)
        }

        val librarySb = StringBuilder()
        librarySb.append("=== CONNECTED LIBRARY BOOKS FOR ").append(canonicalSubject.uppercase(Locale.ROOT)).append(" ===\n")
        if (connected.isEmpty()) {
            librarySb.append("No books found specifically tagged under $canonicalSubject in the Library yet.\n")
        } else {
            connected.forEachIndexed { idx, info ->
                librarySb.append("${idx + 1}. ${info.title} (${info.sourceLabel}, ${info.chapterOrPageCount} sections/pages)\n")
            }
        }
        librarySb.append("\n=== RETRIEVED LIBRARY BOOK PASSAGES ===\n")

        var extractedExcerptCount = 0

        val maxCurriculumChapters = if (fastMode) 1 else 2
        val maxCharsPerExcerpt = if (fastMode) 380 else 550

        // Score & append Curriculum Textbook chapters
        matchingCurriculum.forEach { book ->
            val scoredChapters = book.chapters
                .map { ch ->
                    val haystack = "${ch.title} ${ch.complexConceptTitle} ${ch.textbookProse} ${ch.keyEquation}"
                    ch to scoreRelevance(haystack, queryTokens)
                }
                .sortedByDescending { it.second }

            scoredChapters.take(maxCurriculumChapters).forEach { (ch, _) ->
                extractedExcerptCount++
                librarySb.append("\n[Book: \"${book.title}\" (${book.gradeLevel}) | Chapter ${ch.number}: ${ch.title}]\n")
                if (ch.keyEquation.isNotBlank()) {
                    librarySb.append("Key Equation: ${ch.keyEquation}\n")
                }
                librarySb.append("Textbook Content: ${ch.textbookProse.take(maxCharsPerExcerpt)}\n")
            }
        }

        // Also check other subject curriculum books ONLY if query keywords match strongly
        if (!fastMode) {
            otherCurriculum.forEach { book ->
                book.chapters.forEach { ch ->
                    val haystack = "${book.title} ${ch.title} ${ch.textbookProse}"
                    if (scoreRelevance(haystack, queryTokens) >= 2 && extractedExcerptCount < 4) {
                        extractedExcerptCount++
                        librarySb.append("\n[Cross-Reference Library Book: \"${book.title}\" (${book.subject}) | Chapter ${ch.number}: ${ch.title}]\n")
                        if (ch.keyEquation.isNotBlank()) librarySb.append("Key Equation: ${ch.keyEquation}\n")
                        librarySb.append("Textbook Content: ${ch.textbookProse.take(400)}\n")
                    }
                }
            }
        }

        // Score & append Downloaded / Converted EPUB books in Room (skip parsing full 300+ page image scans)
        val subjectConverted = convertedBooks.filter { epub ->
            !epub.id.startsWith("curriculum_") &&
                (inferBookSubject(epub.title).equals(canonicalSubject, ignoreCase = true) ||
                    scoreRelevance(epub.title, queryTokens) >= 1)
        }
        subjectConverted.take(2).forEach { epub ->
            val looksLikeScannedPdf = epub.sourceFileName.endsWith(".pdf", ignoreCase = true) && epub.chapterCount > 5
            if (looksLikeScannedPdf) {
                librarySb.append("\n[Offline Library Book Present (Image-Scanned EPUB): \"${epub.title}\" — ${epub.chapterCount} numbered pages saved offline; full searchable OCR text is not embedded in this scanned book.]\n")
            } else {
                val chapters = PdfToEpubConverter.loadChapters(epub.chaptersJson)
                val textChapters = chapters.filter { ch ->
                    val body = ch.body.trim()
                    body.length > 40 && !body.startsWith("Page ") && !body.contains("rendered from PDF page", ignoreCase = true)
                }
                if (textChapters.isNotEmpty()) {
                    val topChapters = textChapters
                        .map { ch -> ch to scoreRelevance("${ch.title} ${ch.body}", queryTokens) }
                        .sortedByDescending { it.second }
                        .take(if (fastMode) 1 else 2)
                    topChapters.forEach { (ch, _) ->
                        extractedExcerptCount++
                        librarySb.append("\n[Offline Library EPUB: \"${epub.title}\" | ${ch.title}]\n")
                        librarySb.append(ch.body.trim().take(maxCharsPerExcerpt)).append("\n")
                    }
                } else if (chapters.isNotEmpty()) {
                    librarySb.append("\n[Offline Library Book Present (Image-Scanned EPUB): \"${epub.title}\" — ${chapters.size} numbered pages saved offline; full searchable OCR text is not embedded in this scanned book.]\n")
                }
            }
        }

        if (extractedExcerptCount == 0) {
            librarySb.append("\n(No direct text passage matched this query inside the currently indexed Library books.)\n")
        }

        // 3. Build Personalized Learning Track Context
        val metrics = computeLearningMetrics(canonicalSubject, courseProgress, attempts)
        val subjectProgress = courseProgress.filter {
            normalizeSubject(it.subject).equals(canonicalSubject, ignoreCase = true)
        }
        val subjectAttempts = attempts.filter {
            normalizeSubject(it.subject).equals(canonicalSubject, ignoreCase = true)
        }
        val recentUserQuestions = allMessages
            .filter { it.role == "user" && normalizeSubject(it.subject).equals(canonicalSubject, ignoreCase = true) }
            .sortedByDescending { it.timestampEpoch }
            .take(5)
            .map { it.content.replace("\n", " ").take(110) }

        val learnerSb = StringBuilder()
        learnerSb.append("=== LEARNER PROFILE & ADAPTIVE LEARNING TRACK ===\n")
        learnerSb.append("Learner Name: ${session.fullName} | Role: ${session.role}\n")
        learnerSb.append("Study Routine: ${session.streakDays}-day streak | Daily Goal: ${session.dailyMinutesGoal} min/day | Total Logged Study: ${metrics.totalMinutes} mins\n")
        learnerSb.append("Computed Level in $canonicalSubject: ${metrics.tierLabel} (Subject Mastery: ${metrics.subjectMastery}%")
        if (metrics.subjectQuizAvg != null) {
            learnerSb.append(", Quiz Average: ${metrics.subjectQuizAvg}%")
        }
        learnerSb.append(")\n")

        if (subjectProgress.isNotEmpty()) {
            learnerSb.append("Active $canonicalSubject Books Studied:\n")
            subjectProgress.forEach { p ->
                learnerSb.append("- \"${p.title}\": ${p.completedChapters}/${p.totalChapters} chapters (${p.masteryPercent}% mastery, ${p.minutesStudied} mins)\n")
            }
        }

        if (subjectAttempts.isNotEmpty()) {
            learnerSb.append("Recent $canonicalSubject Quiz Scores:\n")
            subjectAttempts.take(4).forEach { a ->
                val pct = if (a.totalQuestions > 0) (a.score * 100) / a.totalQuestions else 0
                learnerSb.append("- ${a.title}: ${a.score}/${a.totalQuestions} ($pct%)\n")
            }
        } else if (attempts.isNotEmpty()) {
            val latest = attempts.first()
            val pct = if (latest.totalQuestions > 0) (latest.score * 100) / latest.totalQuestions else 0
            learnerSb.append("Latest Overall Quiz (${latest.subject} - ${latest.title}): ${latest.score}/${latest.totalQuestions} ($pct%)\n")
        }

        if (recentUserQuestions.isNotEmpty()) {
            learnerSb.append("Recent Topics Explored by ${session.fullName} in $canonicalSubject:\n")
            recentUserQuestions.forEach { q ->
                learnerSb.append("- \"$q\"\n")
            }
        }

        learnerSb.append("Adaptation Directive: ${metrics.pedagogicalDirective}\n")
        if (session.role.equals("Teacher", ignoreCase = true)) {
            learnerSb.append("Role Adaptation: Because the user is a Teacher, also note clear classroom/board explanation structure where helpful.\n")
        }

        SageGroundingBundle(
            libraryContextPrompt = librarySb.toString(),
            learnerContextPrompt = learnerSb.toString(),
            snapshot = SageGroundingSnapshot(
                subject = canonicalSubject,
                connectedBooks = connected,
                understandingTier = metrics.tierLabel,
                subjectMasteryPercent = metrics.subjectMastery,
                quizAveragePercent = metrics.subjectQuizAvg,
                totalMinutesStudied = metrics.totalMinutes
            )
        )
    }

    private fun collectLibraryBooksForSubject(
        canonicalSubject: String,
        convertedBooks: List<ConvertedBookEntity>,
        cloudCatalog: List<CloudLibraryBook>
    ): List<SageLibraryBookInfo> {
        val list = mutableListOf<SageLibraryBookInfo>()
        val seenTitles = mutableSetOf<String>()

        // 1. Curriculum books
        CurriculumRepository.textbooks
            .filter { normalizeSubject(it.subject).equals(canonicalSubject, ignoreCase = true) }
            .forEach { book ->
                val isOffline = convertedBooks.any { it.id == "curriculum_${book.id}" }
                seenTitles.add(book.title.lowercase(Locale.ROOT))
                list.add(
                    SageLibraryBookInfo(
                        title = book.title,
                        subject = canonicalSubject,
                        sourceLabel = if (isOffline) "Library Text • Offline EPUB" else "Library Text",
                        chapterOrPageCount = book.chapters.size
                    )
                )
            }

        // 2. Downloaded / converted EPUBs
        convertedBooks
            .filter { !it.id.startsWith("curriculum_") }
            .filter { inferBookSubject(it.title).equals(canonicalSubject, ignoreCase = true) }
            .forEach { epub ->
                seenTitles.add(epub.title.lowercase(Locale.ROOT))
                list.add(
                    SageLibraryBookInfo(
                        title = epub.title,
                        subject = canonicalSubject,
                        sourceLabel = "Offline EPUB",
                        chapterOrPageCount = epub.chapterCount
                    )
                )
            }

        // 3. Cloud shelf books not yet added
        cloudCatalog
            .filter { inferBookSubject(it.title).equals(canonicalSubject, ignoreCase = true) }
            .forEach { cloud ->
                if (cloud.title.lowercase(Locale.ROOT) !in seenTitles) {
                    list.add(
                        SageLibraryBookInfo(
                            title = cloud.title,
                            subject = canonicalSubject,
                            sourceLabel = "Library Cloud Shelf",
                            chapterOrPageCount = 1
                        )
                    )
                }
            }

        return list
    }

    private data class LearningMetrics(
        val tierLabel: String,
        val subjectMastery: Int,
        val subjectQuizAvg: Int?,
        val totalMinutes: Int,
        val pedagogicalDirective: String
    )

    private fun computeLearningMetrics(
        canonicalSubject: String,
        courseProgress: List<CourseProgressEntity>,
        attempts: List<AssessmentAttemptEntity>
    ): LearningMetrics {
        val subjectProgress = courseProgress.filter {
            normalizeSubject(it.subject).equals(canonicalSubject, ignoreCase = true)
        }
        val subjectMastery = if (subjectProgress.isNotEmpty()) {
            subjectProgress.map { it.masteryPercent }.average().toInt()
        } else {
            0
        }
        val subjectAttempts = attempts.filter {
            normalizeSubject(it.subject).equals(canonicalSubject, ignoreCase = true)
        }
        val subjectQuizAvg = if (subjectAttempts.isNotEmpty()) {
            subjectAttempts.map { a ->
                if (a.totalQuestions > 0) (a.score * 100) / a.totalQuestions else 0
            }.average().toInt()
        } else {
            null
        }
        val totalMinutes = courseProgress.sumOf { it.minutesStudied }

        val composite = if (subjectQuizAvg != null) {
            (subjectMastery * 0.5 + subjectQuizAvg * 0.5).toInt()
        } else {
            subjectMastery
        }

        return when {
            composite >= 80 -> LearningMetrics(
                tierLabel = "Proficient",
                subjectMastery = subjectMastery,
                subjectQuizAvg = subjectQuizAvg,
                totalMinutes = totalMinutes,
                pedagogicalDirective = "Learner has strong mastery. Provide concise, mathematically rigorous derivations, highlight subtle edge cases, and end with a higher-order exam application question."
            )
            composite >= 40 -> LearningMetrics(
                tierLabel = "Developing",
                subjectMastery = subjectMastery,
                subjectQuizAvg = subjectQuizAvg,
                totalMinutes = totalMinutes,
                pedagogicalDirective = "Learner is building intermediate fluency. Connect concrete intuition to each formal equation step-by-step, flag common calculation mistakes, and end with a mid-level practice check."
            )
            else -> LearningMetrics(
                tierLabel = "Foundational",
                subjectMastery = subjectMastery,
                subjectQuizAvg = subjectQuizAvg,
                totalMinutes = totalMinutes,
                pedagogicalDirective = "Learner is starting or reinforcing fundamentals. Greet warmly, define every symbol and unit clearly before substituting numbers, break math into small gentle steps with everyday analogies, and ask an encouraging foundational check question."
            )
        }
    }

    private fun tokenizeQuery(query: String): List<String> {
        val stopWords = setOf(
            "the", "and", "for", "with", "that", "this", "what", "why", "how", "when",
            "where", "which", "explain", "simply", "step", "steps", "using", "latex",
            "notation", "provide", "detailed", "about", "from", "into", "does", "are", "can"
        )
        return Regex("[a-z0-9]+")
            .findAll(query.lowercase(Locale.ROOT))
            .map { it.value }
            .filter { it.length >= 3 && it !in stopWords }
            .distinct()
            .toList()
    }

    private fun scoreRelevance(text: String, queryTokens: List<String>): Int {
        if (queryTokens.isEmpty()) return 1
        val lower = text.lowercase(Locale.ROOT)
        return queryTokens.count { token -> lower.contains(token) }
    }
}
