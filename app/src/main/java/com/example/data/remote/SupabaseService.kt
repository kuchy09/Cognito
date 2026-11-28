package com.example.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class SupabaseAuthRequest(
    val email: String,
    val password: String,
    val data: Map<String, String>? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseUserDto(
    val id: String = "",
    val email: String? = null,
    @Json(name = "user_metadata") val userMetadata: Map<String, Any?>? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthResponse(
    @Json(name = "access_token") val accessToken: String? = null,
    val user: SupabaseUserDto? = null,
    @Json(name = "error_description") val errorDescription: String? = null,
    val msg: String? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseProgressDto(
    val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "book_id") val bookId: String,
    val subject: String,
    val title: String,
    @Json(name = "completed_chapters") val completedChapters: Int,
    @Json(name = "total_chapters") val totalChapters: Int,
    @Json(name = "mastery_percent") val masteryPercent: Int,
    @Json(name = "minutes_studied") val minutesStudied: Int,
    @Json(name = "updated_at") val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class SupabaseAssessmentDto(
    val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "quiz_id") val quizId: String,
    val subject: String,
    val title: String,
    val score: Int,
    @Json(name = "total_questions") val totalQuestions: Int,
    @Json(name = "completed_epoch") val completedEpoch: Long
)

@JsonClass(generateAdapter = true)
data class SupabaseCommunityPostDto(
    val id: String,
    @Json(name = "circle_name") val circleName: String,
    @Json(name = "author_name") val authorName: String,
    @Json(name = "author_role") val authorRole: String,
    val title: String,
    val body: String,
    @Json(name = "subject_tag") val subjectTag: String,
    val upvotes: Int,
    @Json(name = "created_epoch") val createdEpoch: Long
)

interface SupabaseRestApi {
    @POST("auth/v1/signup")
    suspend fun signUp(
        @Header("apikey") apiKey: String,
        @Body body: SupabaseAuthRequest
    ): SupabaseAuthResponse

    @POST("auth/v1/token?grant_type=password")
    suspend fun signInWithPassword(
        @Header("apikey") apiKey: String,
        @Body body: SupabaseAuthRequest
    ): SupabaseAuthResponse

    @Headers("Prefer: resolution=merge-duplicates")
    @POST("rest/v1/learning_progress")
    suspend fun upsertProgress(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("on_conflict") onConflict: String = "id",
        @Body rows: List<SupabaseProgressDto>
    )

    @Headers("Prefer: resolution=merge-duplicates")
    @POST("rest/v1/assessment_results")
    suspend fun upsertAssessments(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("on_conflict") onConflict: String = "id",
        @Body rows: List<SupabaseAssessmentDto>
    )

    @Headers("Prefer: resolution=merge-duplicates")
    @POST("rest/v1/community_posts")
    suspend fun upsertCommunityPosts(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("on_conflict") onConflict: String = "id",
        @Body rows: List<SupabaseCommunityPostDto>
    )

    @GET("rest/v1/community_posts")
    suspend fun fetchCommunityPosts(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_epoch.desc",
        @Query("limit") limit: Int = 40
    ): List<SupabaseCommunityPostDto>
}

class SupabaseService(private val context: Context) {
    companion object {
        private const val TAG = "SupabaseService"
        private const val PLACEHOLDER_URL = "https://your-project.supabase.co"
        private const val PLACEHOLDER_KEY = "YOUR_SUPABASE_ANON_KEY"
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val api: SupabaseRestApi? by lazy {
        if (!isConfigured()) return@lazy null
        val base = BuildConfig.SUPABASE_URL.trim().let { if (it.endsWith("/")) it else "$it/" }
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
            .build()
        Retrofit.Builder()
            .baseUrl(base)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SupabaseRestApi::class.java)
    }

    fun isConfigured(): Boolean {
        val url = BuildConfig.SUPABASE_URL.trim()
        val key = BuildConfig.SUPABASE_ANON_KEY.trim()
        return url.startsWith("https://") &&
            url != PLACEHOLDER_URL &&
            key.isNotEmpty() &&
            key != PLACEHOLDER_KEY
    }

    fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun signIn(email: String, password: String): Result<SupabaseAuthResponse> =
        withContext(Dispatchers.IO) {
            val service = api ?: return@withContext Result.failure(
                IllegalStateException("Configure SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets first.")
            )
            try {
                val res = withTimeout(25_000L) {
                    service.signInWithPassword(
                        apiKey = BuildConfig.SUPABASE_ANON_KEY.trim(),
                        body = SupabaseAuthRequest(email = email.trim(), password = password)
                    )
                }
                if (!res.accessToken.isNullOrBlank()) {
                    Result.success(res)
                } else {
                    Result.failure(Exception(res.errorDescription ?: res.msg ?: "Sign-in failed."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Supabase sign-in failed", e)
                Result.failure(Exception(e.localizedMessage ?: "Supabase sign-in failed."))
            }
        }

    suspend fun signUp(
        email: String,
        password: String,
        fullName: String,
        role: String
    ): Result<SupabaseAuthResponse> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext Result.failure(
            IllegalStateException("Configure SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets first.")
        )
        try {
            val res = withTimeout(25_000L) {
                service.signUp(
                    apiKey = BuildConfig.SUPABASE_ANON_KEY.trim(),
                    body = SupabaseAuthRequest(
                        email = email.trim(),
                        password = password,
                        data = mapOf("full_name" to fullName, "role" to role)
                    )
                )
            }
            Result.success(res)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Supabase sign-up failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Supabase registration failed."))
        }
    }

    suspend fun syncAll(
        accessToken: String,
        progress: List<SupabaseProgressDto>,
        assessments: List<SupabaseAssessmentDto>,
        posts: List<SupabaseCommunityPostDto>
    ): Result<List<SupabaseCommunityPostDto>> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext Result.failure(
            IllegalStateException("Supabase is not configured.")
        )
        if (!isOnline()) {
            return@withContext Result.failure(IllegalStateException("Device is offline."))
        }
        val key = BuildConfig.SUPABASE_ANON_KEY.trim()
        val bearer = "Bearer ${accessToken.ifBlank { key }}"
        try {
            withTimeout(30_000L) {
                if (progress.isNotEmpty()) service.upsertProgress(key, bearer, "id", progress)
                if (assessments.isNotEmpty()) service.upsertAssessments(key, bearer, "id", assessments)
                if (posts.isNotEmpty()) service.upsertCommunityPosts(key, bearer, "id", posts)
                val remotePosts = runCatching { service.fetchCommunityPosts(key, bearer) }.getOrDefault(emptyList())
                Result.success(remotePosts)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Supabase sync failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Supabase sync failed."))
        }
    }
}
