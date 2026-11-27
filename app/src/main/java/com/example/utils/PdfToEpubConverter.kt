package com.example.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.Base64
import com.example.data.curriculum.EbookChapterContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ConvertedEpubResult(
    val id: String,
    val title: String,
    val sourceFileName: String,
    val epubPath: String,
    val chapters: List<EbookChapterContent>
)

class PdfToEpubConverter(private val context: Context) {

    suspend fun createSampleStemPdfUri(): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val pdfDir = File(context.filesDir, "sample_pdfs").apply { mkdirs() }
            val pdfFile = File(pdfDir, "Secondary_Physics_Optics_Handout.pdf")
            val doc = PdfDocument()

            val pages = listOf(
                "Chapter 1: Wave Refraction & Snell's Law" to listOf(
                    "When light travels from air (n1 = 1.00) into glass (n2 = 1.52),",
                    "its wave speed decreases according to v = c / n.",
                    "Crucially, wave frequency f remains invariant across the boundary,",
                    "while wavelength shortens: lambda_2 = lambda_1 / n.",
                    "",
                    "Snell's Law Formula: n1 * sin(theta1) = n2 * sin(theta2)",
                    "All angles are measured from the perpendicular surface normal."
                ),
                "Chapter 2: Chromatic Dispersion in Prisms" to listOf(
                    "Glass exhibits normal dispersion: refractive index varies gently",
                    "with wavelength. Shorter violet light (400 nm) experiences a higher",
                    "refractive index (~1.532) than longer red light (700 nm, ~1.513).",
                    "",
                    "As white sunlight passes through two non-parallel prism faces,",
                    "violet bends more sharply toward the base than red, separating",
                    "white light into a continuous visible rainbow spectrum."
                ),
                "Chapter 3: Ohm's Law & Power in DC Circuits" to listOf(
                    "In an ohmic resistor at constant temperature, potential difference V",
                    "is proportional to electric current I: V = I * R.",
                    "Electrical power dissipated as heat or useful work is:",
                    "P = V * I = I^2 * R = V^2 / R (measured in Watts, J/s).",
                    "",
                    "Use the Virtual 3D Lab tab to test Snell's Law and Ohm's Law!"
                )
            )

            val titlePaint = Paint().apply {
                color = Color.rgb(15, 107, 99)
                textSize = 20f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = Color.rgb(30, 34, 34)
                textSize = 13f
                isAntiAlias = true
            }
            val footerPaint = Paint().apply {
                color = Color.GRAY
                textSize = 10f
                isAntiAlias = true
            }

            pages.forEachIndexed { idx, (heading, lines) ->
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, idx + 1).create()
                val page = doc.startPage(pageInfo)
                val canvas: Canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                canvas.drawText(heading, 48f, 80f, titlePaint)
                canvas.drawLine(48f, 94f, 547f, 94f, titlePaint)
                var y = 135f
                lines.forEach { line ->
                    canvas.drawText(line, 48f, y, bodyPaint)
                    y += 26f
                }
                canvas.drawText(
                    "BeaconLearn Open STEM Curriculum • Page ${idx + 1} of ${pages.size}",
                    48f,
                    795f,
                    footerPaint
                )
                doc.finishPage(page)
            }

            FileOutputStream(pdfFile).use { out -> doc.writeTo(out) }
            doc.close()
            Result.success(Uri.fromFile(pdfFile))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun convertPdfToEpub(uri: Uri): Result<ConvertedEpubResult> = withContext(Dispatchers.IO) {
        var tempPdf: File? = null
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        try {
            val fileName = resolveFileName(uri) ?: "Textbook_${System.currentTimeMillis()}.pdf"
            val bookTitle = fileName.substringBeforeLast(".").replace('_', ' ').replace('-', ' ')
                .ifBlank { "Converted Study Textbook" }

            tempPdf = File(context.cacheDir, "import_${UUID.randomUUID()}.pdf")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempPdf).use { output -> input.copyTo(output) }
            } ?: return@withContext Result.failure(IllegalStateException("Unable to open selected PDF."))

            val extractedChunks = extractReadablePdfText(tempPdf)
            pfd = ParcelFileDescriptor.open(tempPdf, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)

            val pageCount = renderer.pageCount.coerceAtLeast(1).coerceAtMost(24)
            val bookId = UUID.randomUUID().toString()
            val epubDir = File(context.filesDir, "epubs").apply { mkdirs() }
            val assetsDir = File(context.filesDir, "epub_pages/$bookId").apply { mkdirs() }
            val epubFile = File(epubDir, "${bookId}.epub")

            val chapters = mutableListOf<EbookChapterContent>()
            val renderedPngBytes = mutableListOf<ByteArray>()

            for (i in 0 until pageCount) {
                val page = renderer.openPage(i)
                val targetWidth = 900
                val targetHeight = ((page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)) * targetWidth)
                    .toInt().coerceAtLeast(600)
                val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                canvas.drawColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()

                val pageImgFile = File(assetsDir, "page_${i + 1}.png")
                val baos = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.PNG, 90, baos)
                val bytes = baos.toByteArray()
                FileOutputStream(pageImgFile).use { it.write(bytes) }
                renderedPngBytes.add(bytes)
                bitmap.recycle()

                val chunkText = extractedChunks.getOrNull(i)?.takeIf { it.isNotBlank() }
                    ?: "Page ${i + 1} of $bookTitle (High-contrast offline EPUB plate ready for reading and annotation)."

                chapters.add(
                    EbookChapterContent(
                        title = "Section ${i + 1}",
                        body = chunkText,
                        imagePath = pageImgFile.absolutePath
                    )
                )
            }

            packageValidEpub3(
                epubFile = epubFile,
                bookId = bookId,
                title = bookTitle,
                chapters = chapters,
                pagePngBytes = renderedPngBytes
            )

            Result.success(
                ConvertedEpubResult(
                    id = bookId,
                    title = bookTitle,
                    sourceFileName = fileName,
                    epubPath = epubFile.absolutePath,
                    chapters = chapters
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            renderer?.close()
            pfd?.close()
            tempPdf?.delete()
        }
    }

    private fun resolveFileName(uri: Uri): String? {
        if (uri.scheme == "file") return File(uri.path ?: "").name
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) return cursor.getString(idx)
        }
        return uri.lastPathSegment
    }

    private fun extractReadablePdfText(pdfFile: File): List<String> {
        return try {
            val raw = pdfFile.readBytes().toString(Charsets.ISO_8859_1)
            val textMatches = Regex("\\(([^()]{3,180})\\)\\s*Tj").findAll(raw)
                .map { match ->
                    match.groupValues[1]
                        .replace("\\(", "(")
                        .replace("\\)", ")")
                        .replace("\\\\", "\\")
                }
                .filter { line -> line.any { it.isLetterOrDigit() } }
                .toList()
            if (textMatches.isEmpty()) {
                emptyList()
            } else {
                textMatches.chunked(8).map { group -> group.joinToString("\n") }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun packageValidEpub3(
        epubFile: File,
        bookId: String,
        title: String,
        chapters: List<EbookChapterContent>,
        pagePngBytes: List<ByteArray>
    ) {
        ZipOutputStream(FileOutputStream(epubFile)).use { zip ->
            // 1. Uncompressed mimetype entry MUST be first per EPUB spec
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

            // 2. META-INF/container.xml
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

            // 3. Chapters XHTML + Images
            val manifestItems = StringBuilder()
            val spineItems = StringBuilder()
            val navItems = StringBuilder()

            chapters.forEachIndexed { idx, chapter ->
                val num = idx + 1
                val imgName = "images/page_$num.png"
                val xhtmlName = "chapter_$num.xhtml"
                manifestItems.appendLine("""    <item id="ch$num" href="$xhtmlName" media-type="application/xhtml+xml"/>""")
                manifestItems.appendLine("""    <item id="img$num" href="$imgName" media-type="image/png"/>""")
                spineItems.appendLine("""    <itemref idref="ch$num"/>""")
                navItems.appendLine("""        <li><a href="$xhtmlName">${escapeXml(chapter.title)}</a></li>""")

                zip.putNextEntry(ZipEntry("OEBPS/$imgName"))
                zip.write(pagePngBytes[idx])
                zip.closeEntry()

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
                      <img src="$imgName" alt="${escapeXml(chapter.title)}"/>
                    </body>
                    </html>
                """.trimIndent()
                writeZipText(zip, "OEBPS/$xhtmlName", xhtml)
            }

            // 4. nav.xhtml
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

            // 5. content.opf
            val opf = """
                <?xml version="1.0" encoding="utf-8"?>
                <package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="uid">
                  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                    <dc:identifier id="uid">urn:uuid:$bookId</dc:identifier>
                    <dc:title>${escapeXml(title)}</dc:title>
                    <dc:language>en</dc:language>
                    <dc:creator>BeaconLearn PDF-to-EPUB Converter</dc:creator>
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

        fun jsonToChapters(json: String): List<EbookChapterContent> {
            return try {
                val arr = JSONArray(json)
                (0 until arr.length()).map { i ->
                    val obj = arr.getJSONObject(i)
                    EbookChapterContent(
                        title = obj.optString("title", "Section ${i + 1}"),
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
