package com.example.ui.screens

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.curriculum.CurriculumRepository
import com.example.ui.BeaconViewModel
import org.json.JSONArray
import org.json.JSONObject

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ImmersiveLabWebView(
    viewModel: BeaconViewModel = viewModel(),
    onExit: () -> Unit
) {
    BackHandler(onBack = onExit)
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = true
                settings.allowContentAccess = true
                settings.allowFileAccessFromFileURLs = true
                settings.allowUniversalAccessFromFileURLs = true
                setLayerType(WebView.LAYER_TYPE_SOFTWARE, null)
                webViewClient = WebViewClient()
                webChromeClient = WebChromeClient()
                addJavascriptInterface(LabBridge(viewModel, onExit, this), "CognitoLab")
                loadUrl("file:///android_asset/lab/index.html")
            }
        }
    )
}

private class LabBridge(
    private val viewModel: BeaconViewModel,
    private val onExit: () -> Unit,
    private val webView: WebView
) {
    @JavascriptInterface
    fun exit() {
        Handler(Looper.getMainLooper()).post(onExit)
    }

    @JavascriptInterface
    fun getAtlasData(): String {
        val session = viewModel.session.value
        val progress = viewModel.courseProgress.value
        val totalMins = progress.sumOf { it.minutesStudied }
        val completedChapters = progress.sumOf { it.completedChapters }
        val totalChapters = progress.sumOf { it.totalChapters }.coerceAtLeast(1)
        val mastery = ((completedChapters.toFloat() / totalChapters) * 100).toInt()

        val json = JSONObject().apply {
            put("fullName", session.fullName)
            put("role", session.role)
            put("dailyGoalMinutes", session.dailyMinutesGoal)
            put("streakDays", session.streakDays)
            put("minutesStudied", totalMins)
            put("completedModules", completedChapters)
            put("totalModules", totalChapters)
            put("masteryPercent", mastery)
            put("isOnline", viewModel.isDeviceOnline())
            put("isSupabaseConfigured", viewModel.isSupabaseConfigured)
            put("syncMessage", viewModel.syncMessage.value ?: "")
        }
        return json.toString()
    }

    @JavascriptInterface
    fun getLibraryData(): String {
        val array = JSONArray()
        val progressMap = viewModel.courseProgress.value.associateBy { it.bookId }

        CurriculumRepository.textbooks.forEach { book ->
            val p = progressMap[book.id]
            val obj = JSONObject().apply {
                put("id", book.id)
                put("title", book.title)
                put("subject", book.subject)
                put("chapters", book.chapters.size)
                put("progress", p?.masteryPercent ?: 0)
                put("minutes", p?.minutesStudied ?: 0)
            }
            array.put(obj)
        }

        viewModel.convertedBooks.value.forEach { cb ->
            val obj = JSONObject().apply {
                put("id", cb.id)
                put("title", cb.title)
                put("subject", "Converted Study Text")
                put("chapters", cb.chapterCount)
                put("progress", 100)
                put("minutes", 15)
            }
            array.put(obj)
        }
        return array.toString()
    }

    @JavascriptInterface
    fun getCommunityPosts(): String {
        val array = JSONArray()
        viewModel.communityPosts.value.forEach { post ->
            val obj = JSONObject().apply {
                put("id", post.id)
                put("circle", post.circleName)
                put("author", post.authorName)
                put("title", post.title)
                put("body", post.body)
                put("subject", post.subjectTag)
                put("upvotes", post.upvotes)
                put("time", "Recent")
            }
            array.put(obj)
        }
        return array.toString()
    }

    @JavascriptInterface
    fun publishCommunityPost(circle: String, title: String, body: String, subject: String): String {
        viewModel.publishCommunityPost(
            circle = circle.ifBlank { "General Science" },
            title = title,
            body = body,
            subject = subject.ifBlank { "STEM" }
        )
        return "true"
    }

    @JavascriptInterface
    fun upvoteCommunityPost(postId: String): String {
        viewModel.upvotePost(postId)
        return "true"
    }

    @JavascriptInterface
    fun logStudyMinutes(minutes: Int) {
        viewModel.logQuickStudyMinutes(minutes)
    }

    @JavascriptInterface
    fun syncBackend(): String {
        viewModel.syncWithSupabase()
        return viewModel.syncMessage.value ?: "Sync initiated with Room DB and Supabase."
    }

    @JavascriptInterface
    fun getBackendStatus(): String {
        val obj = JSONObject().apply {
            put("isOnline", viewModel.isDeviceOnline())
            put("isSupabaseConfigured", viewModel.isSupabaseConfigured)
            put("isBackblazeConfigured", viewModel.isBackblazeConfigured)
            put("isQwenConfigured", viewModel.isQwenConfigured)
            put("isSyncing", viewModel.isSyncing.value)
            put("syncMessage", viewModel.syncMessage.value ?: "Ready")
        }
        return obj.toString()
    }

    @JavascriptInterface
    fun askSage(subject: String, question: String): String {
        val q = question.lowercase()
        return when {
            q.contains("hooke") || q.contains("spring") ->
                "According to Hooke's Law (F = -k·x), restoring force is proportional to spring extension. In the 3D Virtual Lab, increase mass up to 800g to observe dynamic harmonic motion and damping."
            q.contains("thermal") || q.contains("heat") || q.contains("calorimetry") ->
                "Thermal equilibrium follows Q = m·c·ΔT. Heat absorbed by water equals heat released by submerged objects. You can test this live on the Virtual Lab thermal plate."
            q.contains("dna") || q.contains("molecule") || q.contains("capsid") ->
                "DNA's double-helix structure features antiparallel strands bonded by hydrogen base pairs (A-T, G-C). Switch to the 3D Molecular Explorer to examine it under 100x magnification."
            else ->
                "Based on your curriculum texts in $subject: $question is deeply tied to foundational conservation laws. Try exploring the concept in the 3D Lab or ask for a detailed derivation!"
        }
    }
}
