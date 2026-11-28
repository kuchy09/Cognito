package com.example.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.utils.ConvertedEpubResult
import com.example.utils.PdfToEpubConverter
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class B2AuthorizeResponse(
    val authorizationToken: String = "",
    val apiUrl: String = "",
    val downloadUrl: String = ""
)

@JsonClass(generateAdapter = true)
data class B2ListFilesResponse(
    val files: List<B2FileInfo> = emptyList(),
    val nextFileName: String? = null
)

@JsonClass(generateAdapter = true)
data class B2FileInfo(
    val fileId: String = "",
    val fileName: String = "",
    val contentLength: Long = 0L,
    val uploadTimestamp: Long = 0L
)

@JsonClass(generateAdapter = true)
data class B2UploadUrlResponse(
    val uploadUrl: String = "",
    val authorizationToken: String = ""
)

data class CloudLibraryBook(
    val stemKey: String,
    val title: String,
    val remoteFileName: String,
    val pdfFileName: String?,
    val epubFileName: String?,
    val sizeBytes: Long,
    val isAlreadyEpubInB2: Boolean
)

/**
 * Backend Backblaze B2 Cloud integration.
 * Lists book PDFs & EPUBs in the configured B2 bucket and downloads/converts all pages
 * (e.g., 309-page textbooks) into standard EPUB 3.0 archives for offline reading in Library.
 */
class BackblazeB2Service(private val context: Context) {
    companion object {
        private const val TAG = "BackblazeB2Service"
        private const val AUTHORIZE_URL = "https://api.backblazeb2.com/b2api/v2/b2_authorize_account"
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
        private val EPUB_MEDIA = "application/epub+zip".toMediaType()
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(300, TimeUnit.SECONDS)
            .writeTimeout(300, TimeUnit.SECONDS)
            .build()
    }

    fun isConfigured(): Boolean {
        val keyId = BuildConfig.B2_KEY_ID.trim()
        val appKey = BuildConfig.B2_APPLICATION_KEY.trim()
        val bucketId = BuildConfig.B2_BUCKET_ID.trim()
        val bucketName = BuildConfig.B2_BUCKET_NAME.trim()
        return keyId.isNotEmpty() && keyId != "YOUR_B2_KEY_ID" &&
            appKey.isNotEmpty() && appKey != "YOUR_B2_APPLICATION_KEY" &&
            bucketId.isNotEmpty() && bucketId != "YOUR_B2_BUCKET_ID" &&
            bucketName.isNotEmpty() && bucketName != "YOUR_B2_BUCKET_NAME"
    }

    fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun fetchCatalog(): Result<List<CloudLibraryBook>> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Configure B2_KEY_ID, B2_APPLICATION_KEY, B2_BUCKET_ID, and B2_BUCKET_NAME in AI Studio Secrets to browse Backblaze B2 books."
                )
            )
        }
        if (!isOnline()) {
            return@withContext Result.failure(IllegalStateException("Device is offline. Already-downloaded EPUBs remain readable below."))
        }

        try {
            withTimeout(60_000L) {
                val auth = authorize()
                val bucketId = BuildConfig.B2_BUCKET_ID.trim()
                val allFiles = listBucketFiles(auth, bucketId)

                val epubsByStem = linkedMapOf<String, B2FileInfo>()
                val pdfsByStem = linkedMapOf<String, B2FileInfo>()

                allFiles.forEach { file ->
                    val lower = file.fileName.lowercase()
                    val stem = normalizeStem(file.fileName)
                    when {
                        lower.endsWith(".epub") -> {
                            val existing = epubsByStem[stem]
                            if (existing == null || file.uploadTimestamp >= existing.uploadTimestamp) {
                                epubsByStem[stem] = file
                            }
                        }
                        lower.endsWith(".pdf") -> {
                            val existing = pdfsByStem[stem]
                            if (existing == null || file.uploadTimestamp >= existing.uploadTimestamp) {
                                pdfsByStem[stem] = file
                            }
                        }
                    }
                }

                val stems = (epubsByStem.keys + pdfsByStem.keys).distinct()
                val catalog = stems.mapNotNull { stem ->
                    val epub = epubsByStem[stem]
                    val pdf = pdfsByStem[stem]
                    val chosen = epub ?: pdf ?: return@mapNotNull null
                    CloudLibraryBook(
                        stemKey = stem,
                        title = formatTitle(chosen.fileName),
                        remoteFileName = chosen.fileName,
                        pdfFileName = pdf?.fileName,
                        epubFileName = epub?.fileName,
                        sizeBytes = chosen.contentLength,
                        isAlreadyEpubInB2 = epub != null
                    )
                }
                Result.success(catalog)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Backblaze B2 catalog fetch failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Backblaze B2 catalog refresh failed."))
        }
    }

    suspend fun downloadBookAsOfflineEpub(
        book: CloudLibraryBook,
        converter: PdfToEpubConverter,
        forceReconvertFromPdf: Boolean = false,
        onProgress: (String) -> Unit = {}
    ): Result<ConvertedEpubResult> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Backblaze B2 is not configured."))
        }
        if (!isOnline()) {
            return@withContext Result.failure(IllegalStateException("Connect to the internet once to download '${book.title}' for offline use."))
        }

        try {
            withTimeout(900_000L) {
                val auth = authorize()
                val bucketId = BuildConfig.B2_BUCKET_ID.trim()
                val bucketName = BuildConfig.B2_BUCKET_NAME.trim()

                var shouldConvertPdf = forceReconvertFromPdf && book.pdfFileName != null

                if (!shouldConvertPdf && book.isAlreadyEpubInB2 && book.epubFileName != null) {
                    val tempEpub = File(context.cacheDir, "b2_${UUID.randomUUID()}.epub")
                    try {
                        onProgress("Downloading '${book.title}' EPUB from Backblaze B2...")
                        downloadFile(auth, bucketName, book.epubFileName, tempEpub)
                        onProgress("Unpacking EPUB chapters in exact spine order...")
                        val imported = converter.importEpubFile(tempEpub, book.epubFileName).getOrThrow()
                        if (imported.isLegacyTruncatedPipeline && book.pdfFileName != null) {
                            // Auto-heal older 32-page B2 EPUBs from the original PDF
                            converter.cleanupBookFiles(imported.id, imported.epubPath)
                            shouldConvertPdf = true
                        } else {
                            return@withTimeout Result.success(imported)
                        }
                    } finally {
                        tempEpub.delete()
                    }
                }

                val pdfTarget = book.pdfFileName ?: book.remoteFileName
                val tempPdf = File(context.cacheDir, "b2_${UUID.randomUUID()}.pdf")
                try {
                    onProgress("Downloading '${book.title}' PDF from Backblaze B2...")
                    downloadFile(auth, bucketName, pdfTarget, tempPdf)
                    val converted = converter.convertPdfFileToEpub(tempPdf, pdfTarget) { cur, total ->
                        onProgress("Converting '${book.title}': page $cur of $total...")
                    }.getOrThrow()

                    val fileBase = pdfTarget.substringAfterLast("/").substringBeforeLast(".")
                    val remoteEpubPath = book.epubFileName ?: "epubs/$fileBase.epub"
                    onProgress("Uploading full ${converted.chapters.size}-page EPUB permanently to B2...")

                    var uploaded = false
                    var warning: String? = null
                    runCatching {
                        uploadFile(auth, bucketId, remoteEpubPath, File(converted.epubPath))
                    }.onSuccess {
                        uploaded = true
                    }.onFailure { uploadErr ->
                        warning = uploadErr.localizedMessage ?: "B2 upload failed"
                        Log.w(TAG, "Full EPUB saved locally; B2 upload failed: $warning", uploadErr)
                    }

                    Result.success(
                        converted.copy(
                            uploadedToB2 = uploaded,
                            b2SyncWarning = warning
                        )
                    )
                } finally {
                    tempPdf.delete()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Backblaze B2 book download failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Download failed for ${book.title}."))
        }
    }

    private fun authorize(): B2AuthorizeResponse {
        val creds = "${BuildConfig.B2_KEY_ID.trim()}:${BuildConfig.B2_APPLICATION_KEY.trim()}"
        val basic = Base64.encodeToString(creds.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val req = Request.Builder()
            .url(AUTHORIZE_URL)
            .header("Authorization", "Basic $basic")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("B2 auth failed (${resp.code}): $bodyStr")
            }
            return moshi.adapter(B2AuthorizeResponse::class.java).fromJson(bodyStr)
                ?: throw IllegalStateException("Invalid B2 auth response.")
        }
    }

    private fun listBucketFiles(auth: B2AuthorizeResponse, bucketId: String): List<B2FileInfo> {
        val collected = mutableListOf<B2FileInfo>()
        var nextFileName: String? = null
        val adapter = moshi.adapter(B2ListFilesResponse::class.java)
        var pageCount = 0
        do {
            val payloadMap = if (nextFileName != null) {
                """{"bucketId":"$bucketId","maxFileCount":500,"startFileName":${JSONObjectQuote(nextFileName)}}"""
            } else {
                """{"bucketId":"$bucketId","maxFileCount":500}"""
            }
            val req = Request.Builder()
                .url("${auth.apiUrl}/b2api/v2/b2_list_file_names")
                .header("Authorization", auth.authorizationToken)
                .post(payloadMap.toRequestBody(JSON_MEDIA))
                .build()
            val pageResp = client.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("B2 list failed (${resp.code}): $bodyStr")
                }
                adapter.fromJson(bodyStr)
            } ?: break
            collected.addAll(pageResp.files)
            nextFileName = pageResp.nextFileName
            pageCount++
        } while (!nextFileName.isNullOrBlank() && pageCount < 10)
        return collected
    }

    private fun JSONObjectQuote(value: String): String =
        org.json.JSONObject.quote(value)

    private fun downloadFile(
        auth: B2AuthorizeResponse,
        bucketName: String,
        fileName: String,
        destination: File
    ) {
        val encodedPath = fileName.split("/")
            .joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
        val url = "${auth.downloadUrl}/file/$bucketName/$encodedPath"
        val req = Request.Builder()
            .url(url)
            .header("Authorization", auth.authorizationToken)
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("B2 download failed (${resp.code}) for $fileName")
            }
            val stream = resp.body?.byteStream()
                ?: throw IllegalStateException("Empty download body for $fileName")
            stream.use { input ->
                FileOutputStream(destination).use { output -> input.copyTo(output) }
            }
        }
    }

    private fun uploadFile(
        auth: B2AuthorizeResponse,
        bucketId: String,
        remoteFileName: String,
        localFile: File
    ) {
        val urlPayload = """{"bucketId":"$bucketId"}""".toRequestBody(JSON_MEDIA)
        val urlReq = Request.Builder()
            .url("${auth.apiUrl}/b2api/v2/b2_get_upload_url")
            .header("Authorization", auth.authorizationToken)
            .post(urlPayload)
            .build()
        val uploadInfo = client.newCall(urlReq).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("B2 get_upload_url failed (${resp.code}): $bodyStr")
            }
            moshi.adapter(B2UploadUrlResponse::class.java).fromJson(bodyStr)
                ?: throw IllegalStateException("Invalid B2 upload URL response.")
        }

        val sha1 = sha1Hex(localFile)
        val encodedName = remoteFileName.split("/")
            .joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
        val uploadReq = Request.Builder()
            .url(uploadInfo.uploadUrl)
            .header("Authorization", uploadInfo.authorizationToken)
            .header("X-Bz-File-Name", encodedName)
            .header("Content-Type", "application/epub+zip")
            .header("X-Bz-Content-Sha1", sha1)
            .post(localFile.asRequestBody(EPUB_MEDIA))
            .build()
        client.newCall(uploadReq).execute().use { resp ->
            if (!resp.isSuccessful) {
                val err = resp.body?.string().orEmpty()
                throw IllegalStateException("B2 upload failed (${resp.code}): $err")
            }
        }
    }

    private fun sha1Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-1")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            var read = input.read(buffer)
            while (read > 0) {
                digest.update(buffer, 0, read)
                read = input.read(buffer)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun formatTitle(fileName: String): String {
        return fileName.substringAfterLast("/")
            .substringBeforeLast(".")
            .replace('_', ' ')
            .replace('-', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifBlank { "Cloud Textbook" }
    }

    fun normalizeStem(fileName: String): String {
        return fileName.substringAfterLast("/")
            .substringBeforeLast(".")
            .replace('_', ' ')
            .replace('-', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase()
    }
}
