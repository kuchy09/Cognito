package com.example.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.example.data.curriculum.EbookChapterContent
import com.example.data.curriculum.Textbook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.URLDecoder
import java.util.UUID
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ConvertedEpubResult(
    val id: String,
    val title: String,
    val sourceFileName: String,
    val epubPath: String,
    val chapters: List<EbookChapterContent>,
    val uploadedToB2: Boolean = false,
    val b2SyncWarning: String? = null,
    val isLegacyTruncatedPipeline: Boolean = false
)

/**
 * Backend PDF-to-EPUB 3.0 conversion and EPUB ingestion engine.
 * Streams every page (e.g., 309+ pages) cleanly with sequential 1..N numbering and
 * constant memory usage so no pages are dropped on full textbooks.
 */
class PdfToEpubConverter(private val context: Context) {

    suspend fun createCurriculumEpub(book: Textbook): Result<ConvertedEpubResult> =
        withContext(Dispatchers.IO) {
            try {
                val bookId = "curriculum_${book.id}"
                val epubDir = File(context.filesDir, "epubs").apply { mkdirs() }
                val epubFile = File(epubDir, "$bookId.epub")
                val chapters = book.chapters.map { ch ->
                    EbookChapterContent(
                        title = "Chapter ${ch.number}: ${ch.title}",
                        body = buildString {
                            appendLine(ch.textbookProse)
                            appendLine()
                            appendLine("Key Concept: ${ch.complexConceptTitle}")
                            if (ch.keyEquation.isNotBlank()) {
                                appendLine("Equation: ${ch.keyEquation}")
                            }
                            appendLine()
                            appendLine("Guided Study Narration:")
                            append(ch.warmNarration)
                        },
                        imagePath = null
                    )
                }
                packageValidEpub3(
                    epubFile = epubFile,
                    bookId = bookId,
                    title = book.title,
                    chapters = chapters,
                    pageImageFiles = emptyList(),
                    imageMimeType = "image/jpeg",
                    imageExt = "jpg"
                )
                Result.success(
                    ConvertedEpubResult(
                        id = bookId,
                        title = book.title,
                        sourceFileName = "${book.id}.epub",
                        epubPath = epubFile.absolutePath,
                        chapters = chapters
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun copyEpubToUri(epubPath: String, targetUri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val source = File(epubPath)
                if (!source.exists()) {
                    return@withContext Result.failure(IllegalStateException("Offline EPUB file not found."))
                }
                context.contentResolver.openOutputStream(targetUri)?.use { out ->
                    source.inputStream().use { input -> input.copyTo(out) }
                } ?: return@withContext Result.failure(IllegalStateException("Unable to write to chosen location."))
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun convertPdfFileToEpub(
        pdfFile: File,
        originalFileName: String,
        onProgress: (currentPage: Int, totalPages: Int) -> Unit = { _, _ -> }
    ): Result<ConvertedEpubResult> = withContext(Dispatchers.IO) {
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        try {
            val cleanName = originalFileName.substringAfterLast("/")
                .ifBlank { "Textbook_${System.currentTimeMillis()}.pdf" }
            val bookTitle = cleanName.substringBeforeLast(".")
                .replace('_', ' ')
                .replace('-', ' ')
                .replace(Regex("\\s+"), " ")
                .trim()
                .ifBlank { "Cloud STEM Textbook" }

            pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)

            val pageCount = renderer.pageCount.coerceAtLeast(1)
            val bookId = UUID.randomUUID().toString()
            val epubDir = File(context.filesDir, "epubs").apply { mkdirs() }
            val assetsDir = File(context.filesDir, "epub_pages/$bookId").apply { mkdirs() }
            val epubFile = File(epubDir, "$bookId.epub")

            val chapters = ArrayList<EbookChapterContent>(pageCount)
            val pageImageFiles = ArrayList<File>(pageCount)

            for (i in 0 until pageCount) {
                val pageNum = i + 1
                if (pageNum == 1 || pageNum == pageCount || pageNum % 10 == 0) {
                    onProgress(pageNum, pageCount)
                }

                val pageImgFile = File(assetsDir, "page_${pageNum}.jpg")
                var renderedSuccessfully = false
                var pageNote: String? = null

                try {
                    renderer.openPage(i).use { page ->
                        val aspect = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                        val primaryWidth = 800
                        val primaryHeight = (aspect * primaryWidth).toInt().coerceIn(400, 2200)
                        var bitmap: Bitmap? = null
                        try {
                            bitmap = Bitmap.createBitmap(primaryWidth, primaryHeight, Bitmap.Config.ARGB_8888)
                            val canvas = Canvas(bitmap)
                            canvas.drawColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            FileOutputStream(pageImgFile).use { out ->
                                bitmap.compress(Bitmap.CompressFormat.JPEG, 76, out)
                            }
                            renderedSuccessfully = true
                        } catch (_: OutOfMemoryError) {
                            bitmap?.recycle()
                            bitmap = null
                            System.gc()
                            val fallbackWidth = 540
                            val fallbackHeight = (aspect * fallbackWidth).toInt().coerceIn(300, 1500)
                            val smallBmp = Bitmap.createBitmap(fallbackWidth, fallbackHeight, Bitmap.Config.ARGB_8888)
                            try {
                                Canvas(smallBmp).drawColor(Color.WHITE)
                                page.render(smallBmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                FileOutputStream(pageImgFile).use { out ->
                                    smallBmp.compress(Bitmap.CompressFormat.JPEG, 72, out)
                                }
                                renderedSuccessfully = true
                            } finally {
                                smallBmp.recycle()
                            }
                        } finally {
                            bitmap?.recycle()
                        }
                    }
                } catch (pageErr: Exception) {
                    pageNote = "Page $pageNum of $pageCount • $bookTitle (render fallback: ${pageErr.message ?: "unavailable"})"
                }

                if (!renderedSuccessfully) {
                    val blank = Bitmap.createBitmap(600, 800, Bitmap.Config.RGB_565)
                    try {
                        Canvas(blank).drawColor(Color.WHITE)
                        FileOutputStream(pageImgFile).use { out ->
                            blank.compress(Bitmap.CompressFormat.JPEG, 60, out)
                        }
                    } finally {
                        blank.recycle()
                    }
                }

                pageImageFiles.add(pageImgFile)
                chapters.add(
                    EbookChapterContent(
                        title = "Page $pageNum",
                        body = pageNote ?: "Page $pageNum of $pageCount • $bookTitle",
                        imagePath = pageImgFile.absolutePath
                    )
                )
            }

            onProgress(pageCount, pageCount)
            packageValidEpub3(
                epubFile = epubFile,
                bookId = bookId,
                title = bookTitle,
                chapters = chapters,
                pageImageFiles = pageImageFiles,
                imageMimeType = "image/jpeg",
                imageExt = "jpg"
            )

            Result.success(
                ConvertedEpubResult(
                    id = bookId,
                    title = bookTitle,
                    sourceFileName = cleanName,
                    epubPath = epubFile.absolutePath,
                    chapters = chapters
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            renderer?.close()
            pfd?.close()
        }
    }

    suspend fun importEpubFile(
        epubFile: File,
        sourceFileName: String
    ): Result<ConvertedEpubResult> = withContext(Dispatchers.IO) {
        try {
            val cleanName = sourceFileName.substringAfterLast("/")
            val fallbackTitle = cleanName.substringBeforeLast(".")
                .replace('_', ' ')
                .replace('-', ' ')
                .replace(Regex("\\s+"), " ")
                .trim()
                .ifBlank { "Cloud EPUB Book" }

            val bookId = UUID.randomUUID().toString()
            val epubDir = File(context.filesDir, "epubs").apply { mkdirs() }
            val assetsDir = File(context.filesDir, "epub_pages/$bookId").apply { mkdirs() }
            val storedEpub = File(epubDir, "$bookId.epub")
            epubFile.copyTo(storedEpub, overwrite = true)

            var parsedTitle: String? = null
            var parsedCreator: String? = null
            var opfText: String? = null
            var opfDir = ""
            val xhtmlEntries = linkedMapOf<String, String>()
            val imagePathsByZipPath = linkedMapOf<String, String>()
            val imagePathsByName = linkedMapOf<String, String>()
            var imgCounter = 0

            ZipInputStream(FileInputStream(storedEpub)).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val normalizedName = normalizeZipPath(entry.name)
                        val lower = normalizedName.lowercase()
                        when {
                            lower.endsWith(".opf") -> {
                                opfText = zip.readBytes().toString(Charsets.UTF_8)
                                opfDir = if (normalizedName.contains("/")) {
                                    normalizedName.substringBeforeLast("/") + "/"
                                } else {
                                    ""
                                }
                                parsedTitle = Regex(
                                    "<(?:[a-zA-Z0-9_]+:)?title[^>]*>(.*?)</(?:[a-zA-Z0-9_]+:)?title>",
                                    RegexOption.DOT_MATCHES_ALL
                                ).find(opfText!!)?.groupValues?.get(1)?.let(::unescapeHtml)?.trim()
                                parsedCreator = Regex(
                                    "<(?:[a-zA-Z0-9_]+:)?creator[^>]*>(.*?)</(?:[a-zA-Z0-9_]+:)?creator>",
                                    RegexOption.DOT_MATCHES_ALL
                                ).find(opfText!!)?.groupValues?.get(1)?.let(::unescapeHtml)?.trim()
                            }
                            lower.endsWith(".xhtml") || lower.endsWith(".html") || lower.endsWith(".htm") -> {
                                xhtmlEntries[normalizedName] = zip.readBytes().toString(Charsets.UTF_8)
                            }
                            lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") ||
                                lower.endsWith(".webp") || lower.endsWith(".gif") -> {
                                val rawImgName = normalizedName.substringAfterLast("/")
                                val safeDiskName = "${++imgCounter}_$rawImgName"
                                val outImg = File(assetsDir, safeDiskName)
                                FileOutputStream(outImg).use { out -> zip.copyTo(out) }
                                imagePathsByZipPath[normalizedName] = outImg.absolutePath
                                imagePathsByZipPath[normalizedName.lowercase()] = outImg.absolutePath
                                imagePathsByName.putIfAbsent(rawImgName, outImg.absolutePath)
                                imagePathsByName.putIfAbsent(rawImgName.lowercase(), outImg.absolutePath)
                            }
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }

            // Exclude explicit nav document (properties="nav" or nav.xhtml) unless it's the only file
            val navPath = detectNavPath(opfText, opfDir)
            val contentKeys = xhtmlEntries.keys.filterNot { key ->
                val lower = key.lowercase()
                (navPath != null && key.equals(navPath, ignoreCase = true)) ||
                    lower.endsWith("/nav.xhtml") || lower == "nav.xhtml"
            }.ifEmpty { xhtmlEntries.keys.toList() }

            val orderedKeys = resolveSpineOrder(opfText, opfDir, contentKeys.toSet())

            val chapters = mutableListOf<EbookChapterContent>()
            orderedKeys.forEachIndexed { idx, entryKey ->
                val html = xhtmlEntries[entryKey].orEmpty()
                val pageNum = idx + 1
                val entryDir = if (entryKey.contains("/")) entryKey.substringBeforeLast("/") + "/" else ""

                val chTitle = Regex("<h[12][^>]*>(.*?)</h[12]>", RegexOption.DOT_MATCHES_ALL)
                    .find(html)?.groupValues?.get(1)
                    ?.replace(Regex("<[^>]+>"), "")
                    ?.let(::unescapeHtml)
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?: "Page $pageNum"

                val bodySource = Regex("<body[^>]*>(.*?)</body>", RegexOption.DOT_MATCHES_ALL)
                    .find(html)?.groupValues?.get(1) ?: html

                val plainText = bodySource
                    .replace(Regex("<h[12][^>]*>.*?</h[12]>", RegexOption.DOT_MATCHES_ALL), "")
                    .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
                    .replace(Regex("</(p|div|li|h[1-6]|tr)>", RegexOption.IGNORE_CASE), "\n")
                    .replace(Regex("<[^>]+>"), "")
                    .let(::unescapeHtml)
                    .lines()
                    .map { it.trimEnd() }
                    .joinToString("\n")
                    .replace(Regex("\n{3,}"), "\n\n")
                    .trim()
                    .ifBlank { "Page $pageNum of ${orderedKeys.size}" }

                // Collect both <img src="..."> and SVG <image xlink:href="..."> / <image href="...">
                val imgRefs = extractImageSources(html)
                val resolvedImages = imgRefs.mapNotNull { rawSrc ->
                    val cleanSrc = decodeUrlSafe(rawSrc).substringBefore("#").substringBefore("?")
                    val resolvedPath = normalizeZipPath(entryDir + cleanSrc)
                    val fileNameOnly = cleanSrc.substringAfterLast("/")
                    imagePathsByZipPath[resolvedPath]
                        ?: imagePathsByZipPath[resolvedPath.lowercase()]
                        ?: imagePathsByName[fileNameOnly]
                        ?: imagePathsByName[fileNameOnly.lowercase()]
                }.distinct()

                if (resolvedImages.isEmpty()) {
                    val fallbackImg = imagePathsByName["page_$pageNum.jpg"]
                        ?: imagePathsByName["page_$pageNum.png"]
                    chapters.add(
                        EbookChapterContent(
                            title = chTitle,
                            body = plainText,
                            imagePath = fallbackImg
                        )
                    )
                } else if (resolvedImages.size == 1) {
                    chapters.add(
                        EbookChapterContent(
                            title = chTitle,
                            body = plainText,
                            imagePath = resolvedImages.first()
                        )
                    )
                } else {
                    resolvedImages.forEachIndexed { imgIdx, imgPath ->
                        chapters.add(
                            EbookChapterContent(
                                title = if (imgIdx == 0) chTitle else "$chTitle (${imgIdx + 1})",
                                body = if (imgIdx == 0) plainText else "",
                                imagePath = imgPath
                            )
                        )
                    }
                }
            }

            val finalChapters = chapters.ifEmpty {
                listOf(
                    EbookChapterContent(
                        title = "Page 1",
                        body = "Downloaded EPUB archive '$cleanName' from Backblaze B2 Cloud.",
                        imagePath = imagePathsByZipPath.values.firstOrNull()
                    )
                )
            }

            val isLegacy32Cap = (parsedCreator?.contains("BeaconLearn", ignoreCase = true) == true ||
                parsedCreator?.contains("Cognito", ignoreCase = true) == true) &&
                finalChapters.size == 32

            Result.success(
                ConvertedEpubResult(
                    id = bookId,
                    title = parsedTitle?.ifBlank { fallbackTitle } ?: fallbackTitle,
                    sourceFileName = cleanName,
                    epubPath = storedEpub.absolutePath,
                    chapters = finalChapters,
                    isLegacyTruncatedPipeline = isLegacy32Cap
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun serializeChaptersForStorage(bookId: String, chapters: List<EbookChapterContent>): String {
        val json = chaptersToJson(chapters)
        // Avoid Android SQLite CursorWindow (2 MB) overflow on large textbooks
        return if (json.length > 400_000) {
            val manifestDir = File(context.filesDir, "epub_manifests").apply { mkdirs() }
            val manifestFile = File(manifestDir, "$bookId.json")
            manifestFile.writeText(json, Charsets.UTF_8)
            "@file:${manifestFile.absolutePath}"
        } else {
            json
        }
    }

    fun cleanupBookFiles(bookId: String, epubPath: String? = null) {
        runCatching {
            if (!epubPath.isNullOrBlank()) {
                File(epubPath).delete()
            }
            File(context.filesDir, "epubs/$bookId.epub").delete()
            File(context.filesDir, "epub_manifests/$bookId.json").delete()
            File(context.filesDir, "epub_pages/$bookId").deleteRecursively()
        }
    }

    private fun detectNavPath(opfText: String?, opfDir: String): String? {
        if (opfText == null) return null
        val match = Regex(
            """<(?:[a-zA-Z0-9_]+:)?item\b([^>]*\bproperties=["'][^"']*\bnav\b[^"']*["'][^>]*)/?>""",
            RegexOption.DOT_MATCHES_ALL
        ).find(opfText) ?: return null
        val href = Regex("""\bhref=["']([^"']+)["']""").find(match.groupValues[1])?.groupValues?.get(1)
            ?: return null
        return normalizeZipPath(opfDir + decodeUrlSafe(href.substringBefore("#")))
    }

    private fun resolveSpineOrder(
        opfText: String?,
        opfDir: String,
        availableKeys: Set<String>
    ): List<String> {
        val availableLowerMap = availableKeys.associateBy { it.lowercase() }
        if (opfText != null) {
            val idToHref = mutableMapOf<String, String>()
            Regex("""<(?:[a-zA-Z0-9_]+:)?item\b([^>]+)/?>""", RegexOption.DOT_MATCHES_ALL)
                .findAll(opfText).forEach { m ->
                    val attrs = m.groupValues[1]
                    val id = Regex("""\bid=["']([^"']+)["']""").find(attrs)?.groupValues?.get(1)
                    val href = Regex("""\bhref=["']([^"']+)["']""").find(attrs)?.groupValues?.get(1)
                    if (id != null && href != null) {
                        idToHref[id] = href
                    }
                }
            val spineOrder = linkedSetOf<String>()
            var totalItemRefs = 0
            Regex("""<(?:[a-zA-Z0-9_]+:)?itemref\b[^>]*\bidref=["']([^"']+)["']""")
                .findAll(opfText).forEach { m ->
                    totalItemRefs++
                    val idref = m.groupValues[1]
                    val rawHref = idToHref[idref] ?: return@forEach
                    val cleanHref = decodeUrlSafe(rawHref.substringBefore("#"))
                    val normalizedFull = normalizeZipPath(opfDir + cleanHref)
                    val normalizedRel = normalizeZipPath(cleanHref)
                    val match = when {
                        normalizedFull in availableKeys -> normalizedFull
                        normalizedFull.lowercase() in availableLowerMap -> availableLowerMap[normalizedFull.lowercase()]
                        normalizedRel in availableKeys -> normalizedRel
                        normalizedRel.lowercase() in availableLowerMap -> availableLowerMap[normalizedRel.lowercase()]
                        else -> availableKeys.find {
                            it.equals(cleanHref, ignoreCase = true) ||
                                it.endsWith("/$cleanHref", ignoreCase = true)
                        }
                    }
                    if (match != null) {
                        spineOrder.add(match)
                    }
                }
            if (spineOrder.isNotEmpty()) {
                // If some spine refs couldn't be matched, append remaining chapters in natural numeric order so nothing is lost
                if (spineOrder.size < totalItemRefs && spineOrder.size < availableKeys.size) {
                    val remaining = naturalSortKeys(availableKeys - spineOrder)
                    return spineOrder.toList() + remaining
                }
                return spineOrder.toList()
            }
        }
        return naturalSortKeys(availableKeys)
    }

    private fun naturalSortKeys(keys: Set<String>): List<String> {
        val numRegex = Regex("(\\d+)")
        return keys.sortedWith(
            compareBy<String>(
                { numRegex.find(it.substringAfterLast("/"))?.groupValues?.get(1)?.toIntOrNull() ?: Int.MAX_VALUE },
                { it }
            )
        )
    }

    private fun extractImageSources(html: String): List<String> {
        val sources = mutableListOf<String>()
        Regex("""<img\b[^>]*\bsrc=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .findAll(html).forEach { sources.add(it.groupValues[1]) }
        Regex("""<image\b[^>]*\b(?:xlink:)?href=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .findAll(html).forEach { sources.add(it.groupValues[1]) }
        return sources
    }

    private fun decodeUrlSafe(value: String): String {
        return try {
            URLDecoder.decode(value.replace("+", "%2B"), "UTF-8")
        } catch (_: Exception) {
            value
        }
    }

    private fun normalizeZipPath(rawPath: String): String {
        val segments = mutableListOf<String>()
        rawPath.replace("\\", "/").split("/").forEach { part ->
            when {
                part.isEmpty() || part == "." -> Unit
                part == ".." -> if (segments.isNotEmpty()) segments.removeAt(segments.lastIndex)
                else -> segments.add(part)
            }
        }
        return segments.joinToString("/")
    }

    private fun packageValidEpub3(
        epubFile: File,
        bookId: String,
        title: String,
        chapters: List<EbookChapterContent>,
        pageImageFiles: List<File>,
        imageMimeType: String,
        imageExt: String
    ) {
        ZipOutputStream(FileOutputStream(epubFile)).use { zip ->
            val mimeBytes = "application/epub+zip".toByteArray(Charsets.US_ASCII)
            val crc = CRC32().apply { update(mimeBytes) }
            val mimeEntry = ZipEntry("mimetype").apply {
                method = ZipEntry.STORED
                size = mimeBytes.size.toLong()
                compressedSize = mimeBytes.size.toLong()
                this.crc = crc.value
            }
            zip.putNextEntry(mimeEntry)
            zip.write(mimeBytes)
            zip.closeEntry()

            writeZipText(
                zip,
                "META-INF/container.xml",
                """
                <?xml version="1.0" encoding="UTF-8"?>
                <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                  <rootfiles>
                    <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
                  </rootfiles>
                </container>
                """.trimIndent()
            )

            val manifestItems = StringBuilder()
            val spineItems = StringBuilder()
            val navItems = StringBuilder()

            chapters.forEachIndexed { idx, chapter ->
                val num = idx + 1
                val xhtmlName = "chapter_$num.xhtml"
                val imgFile = pageImageFiles.getOrNull(idx)
                val hasImg = imgFile != null && imgFile.exists()
                val imgName = "images/page_$num.$imageExt"
                manifestItems.appendLine("""    <item id="ch$num" href="$xhtmlName" media-type="application/xhtml+xml"/>""")
                if (hasImg) {
                    manifestItems.appendLine("""    <item id="img$num" href="$imgName" media-type="$imageMimeType"/>""")
                }
                spineItems.appendLine("""    <itemref idref="ch$num"/>""")
                navItems.appendLine("""        <li><a href="$xhtmlName">${escapeXml(chapter.title)}</a></li>""")

                if (hasImg && imgFile != null) {
                    zip.putNextEntry(ZipEntry("OEBPS/$imgName"))
                    FileInputStream(imgFile).use { input -> input.copyTo(zip) }
                    zip.closeEntry()
                }

                val imgTag = if (hasImg) """<img src="$imgName" alt="${escapeXml(chapter.title)}"/>""" else ""
                val xhtml = """
                    <?xml version="1.0" encoding="utf-8"?>
                    <!DOCTYPE html>
                    <html xmlns="http://www.w3.org/1999/xhtml">
                    <head>
                      <title>${escapeXml(chapter.title)}</title>
                      <style>
                        body { font-family: Georgia, serif; line-height: 1.65; margin: 1.2em; color: #1a1c1b; }
                        h1 { font-size: 1.3em; color: #0f6b63; }
                        img { max-width: 100%; height: auto; border: 1px solid #ddd; margin: 0.8em 0; }
                      </style>
                    </head>
                    <body>
                      <h1>${escapeXml(chapter.title)}</h1>
                      <p>${escapeXml(chapter.body).replace("\n", "<br/>")}</p>
                      $imgTag
                    </body>
                    </html>
                """.trimIndent()
                writeZipText(zip, "OEBPS/$xhtmlName", xhtml)
            }

            val navXhtml = """
                <?xml version="1.0" encoding="utf-8"?>
                <!DOCTYPE html>
                <html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops">
                <head><title>${escapeXml(title)}</title></head>
                <body>
                  <nav epub:type="toc" id="toc">
                    <h1>Table of Contents</h1>
                    <ol>
                $navItems
                    </ol>
                  </nav>
                </body>
                </html>
            """.trimIndent()
            writeZipText(zip, "OEBPS/nav.xhtml", navXhtml)

            val opf = """
                <?xml version="1.0" encoding="utf-8"?>
                <package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="uid">
                  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                    <dc:identifier id="uid">urn:uuid:$bookId</dc:identifier>
                    <dc:title>${escapeXml(title)}</dc:title>
                    <dc:language>en</dc:language>
                    <dc:creator>Cognito Backend EPUB Pipeline v2</dc:creator>
                  </metadata>
                  <manifest>
                    <item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>
                $manifestItems
                  </manifest>
                  <spine>
                $spineItems
                  </spine>
                </package>
            """.trimIndent()
            writeZipText(zip, "OEBPS/content.opf", opf)
        }
    }

    private fun writeZipText(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun escapeXml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    private fun unescapeHtml(input: String): String = input
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&nbsp;", " ")

    companion object {
        fun chaptersToJson(chapters: List<EbookChapterContent>): String {
            val arr = JSONArray()
            chapters.forEach { ch ->
                arr.put(
                    JSONObject().apply {
                        put("title", ch.title)
                        put("body", ch.body)
                        put("imagePath", ch.imagePath ?: "")
                    }
                )
            }
            return arr.toString()
        }

        fun loadChapters(chaptersJsonOrRef: String): List<EbookChapterContent> {
            val rawJson = if (chaptersJsonOrRef.startsWith("@file:")) {
                val path = chaptersJsonOrRef.removePrefix("@file:")
                runCatching { File(path).readText(Charsets.UTF_8) }.getOrDefault("[]")
            } else {
                chaptersJsonOrRef
            }
            return jsonToChapters(rawJson)
        }

        fun loadFirstImagePath(chaptersJsonOrRef: String): String? {
            return try {
                val rawJson = if (chaptersJsonOrRef.startsWith("@file:")) {
                    val path = chaptersJsonOrRef.removePrefix("@file:")
                    File(path).readText(Charsets.UTF_8)
                } else {
                    chaptersJsonOrRef
                }
                val arr = JSONArray(rawJson)
                for (i in 0 until minOf(arr.length(), 3)) {
                    val path = arr.optJSONObject(i)?.optString("imagePath", "").orEmpty()
                    if (path.isNotBlank() && File(path).exists()) return path
                }
                null
            } catch (_: Exception) {
                null
            }
        }

        fun jsonToChapters(json: String): List<EbookChapterContent> {
            return try {
                val arr = JSONArray(json)
                (0 until arr.length()).map { i ->
                    val obj = arr.getJSONObject(i)
                    EbookChapterContent(
                        title = obj.optString("title", "Page ${i + 1}"),
                        body = obj.optString("body", ""),
                        imagePath = obj.optString("imagePath", "").ifBlank { null }
                    )
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
