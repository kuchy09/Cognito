package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "course_progress")
data class CourseProgressEntity(
    @PrimaryKey val bookId: String,
    val subject: String,
    val title: String,
    val completedChapters: Int,
    val totalChapters: Int,
    val masteryPercent: Int,
    val minutesStudied: Int,
    val lastAccessedEpoch: Long,
    val syncedToSupabase: Boolean = false
)

@Entity(tableName = "assessment_attempts")
data class AssessmentAttemptEntity(
    @PrimaryKey val id: String,
    val quizId: String,
    val subject: String,
    val title: String,
    val score: Int,
    val totalQuestions: Int,
    val completedEpoch: Long,
    val syncedToSupabase: Boolean = false
)

@Entity(tableName = "community_posts")
data class CommunityPostEntity(
    @PrimaryKey val id: String,
    val circleName: String,
    val authorName: String,
    val authorRole: String,
    val title: String,
    val body: String,
    val subjectTag: String,
    val upvotes: Int,
    val isBookmarked: Boolean = false,
    val createdEpoch: Long,
    val syncedToSupabase: Boolean = false
)

@Entity(tableName = "converted_books")
data class ConvertedBookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val sourceFileName: String,
    val epubPath: String,
    val chapterCount: Int,
    val chaptersJson: String,
    val createdEpoch: Long
)

@Entity(tableName = "tutor_messages")
data class TutorMessageEntity(
    @PrimaryKey val id: String,
    val sessionId: String = "session_initial",
    val subject: String,
    val role: String, // "user" or "assistant"
    val content: String,
    val visualizationPrompt: String? = null,
    val diagramType: String? = null,
    val timestampEpoch: Long
)
