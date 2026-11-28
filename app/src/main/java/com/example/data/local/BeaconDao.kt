package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BeaconDao {
    @Query("SELECT * FROM course_progress ORDER BY lastAccessedEpoch DESC")
    fun observeCourseProgress(): Flow<List<CourseProgressEntity>>

    @Query("SELECT * FROM course_progress WHERE syncedToSupabase = 0")
    suspend fun getUnsyncedProgress(): List<CourseProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCourseProgress(progress: CourseProgressEntity)

    @Query("SELECT * FROM assessment_attempts ORDER BY completedEpoch DESC")
    fun observeAssessmentAttempts(): Flow<List<AssessmentAttemptEntity>>

    @Query("SELECT * FROM assessment_attempts WHERE syncedToSupabase = 0")
    suspend fun getUnsyncedAssessments(): List<AssessmentAttemptEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssessmentAttempt(attempt: AssessmentAttemptEntity)

    @Query("SELECT * FROM community_posts ORDER BY createdEpoch DESC")
    fun observeCommunityPosts(): Flow<List<CommunityPostEntity>>

    @Query("SELECT * FROM community_posts WHERE syncedToSupabase = 0")
    suspend fun getUnsyncedPosts(): List<CommunityPostEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCommunityPost(post: CommunityPostEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCommunityPosts(posts: List<CommunityPostEntity>)

    @Query("UPDATE community_posts SET upvotes = upvotes + 1, syncedToSupabase = 0 WHERE id = :postId")
    suspend fun upvotePost(postId: String)

    @Query("UPDATE community_posts SET isBookmarked = NOT isBookmarked WHERE id = :postId")
    suspend fun toggleBookmark(postId: String)

    @Query("SELECT * FROM converted_books ORDER BY createdEpoch DESC")
    fun observeConvertedBooks(): Flow<List<ConvertedBookEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConvertedBook(book: ConvertedBookEntity)

    @Query("DELETE FROM converted_books WHERE id = :bookId")
    suspend fun deleteConvertedBook(bookId: String)

    @Query("SELECT * FROM tutor_messages ORDER BY timestampEpoch ASC")
    fun observeTutorMessages(): Flow<List<TutorMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTutorMessage(message: TutorMessageEntity)

    @Query("DELETE FROM tutor_messages WHERE sessionId = :sessionId")
    suspend fun deleteTutorSession(sessionId: String)

    @Query("DELETE FROM tutor_messages")
    suspend fun clearTutorMessages()
}
