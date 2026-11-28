package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.CurriculumRepository
import com.example.data.curriculum.Textbook
import com.example.data.curriculum.TextbookChapter
import com.example.data.local.ConvertedBookEntity
import com.example.data.remote.CloudLibraryBook
import com.example.data.remote.MultimodalLessonDesign
import com.example.ui.components.ConceptVisualizationCard
import com.example.ui.components.FolioCard
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LucideIcons
import com.example.ui.components.SubjectMonogramStamp
import com.example.ui.components.subjectAccentColor
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalAppThemeMode
import com.example.ui.theme.LoraSerifFontFamily
import com.example.ui.theme.MonoEyebrowStyle
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.SuccessEmerald
import com.example.utils.PdfToEpubConverter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private sealed interface LibraryShelfEntry {
    val key: String
    val title: String
    val subject: String

    data class OfflineEpubEntry(
        val epub: ConvertedBookEntity,
        val matchingCloudBook: CloudLibraryBook?,
        val isRefreshing: Boolean
    ) : LibraryShelfEntry {
        override val key: String get() = "offline_${epub.id}"
        override val title: String get() = epub.title
        override val subject: String get() = guessSubject(epub.title)
    }

    data class CloudBookEntry(
        val cloudBook: CloudLibraryBook,
        val isDownloading: Boolean
    ) : LibraryShelfEntry {
        override val key: String get() = "cloud_${cloudBook.stemKey}"
        override val title: String get() = cloudBook.title
        override val subject: String get() = guessSubject(cloudBook.title)
    }

    data class CurriculumBookEntry(
        val textbook: Textbook,
        val savedOfflineEpub: ConvertedBookEntity?,
        val isPackaging: Boolean
    ) : LibraryShelfEntry {
        override val key: String get() = "curr_${textbook.id}"
        override val title: String get() = textbook.title
        override val subject: String get() = textbook.subject
    }
}

@Composable
fun LibraryScreen(
    convertedBooks: List<ConvertedBookEntity>,
    cloudCatalog: List<CloudLibraryBook>,
    downloadingBookKeys: Set<String>,
    isSyncingCloudBooks: Boolean,
    cloudBookSyncStatus: String?,
    isBackblazeConfigured: Boolean,
    serifReaderEnabled: Boolean,
    isSpeaking: Boolean,
    speechRate: Float,
    qwenAudiobooks: Map<String, MultimodalLessonDesign>,
    isDesigningAudiobook: Boolean,
    audiobookError: String?,
    isQwenConfigured: Boolean,
    onToggleSerif: (Boolean) -> Unit,
    onSyncCloudBooks: () -> Unit,
    onDownloadCloudBook: (CloudLibraryBook) -> Unit,
    onReconvertCloudBook: (CloudLibraryBook) -> Unit,
    onDownloadCurriculumBook: (Textbook) -> Unit,
    onExportEpub: (epubPath: String, title: String, targetUri: Uri) -> Unit,
    onDeleteConvertedBook: (String) -> Unit,
    onClearCloudBookStatus: () -> Unit,
    onChapterStudied: (String, Int) -> Unit,
    onGenerateQwenAudiobook: (String, String, String, String) -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onSetSpeechRate: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedBook by remember { mutableStateOf<Textbook?>(null) }
    var selectedChapter by remember { mutableStateOf<TextbookChapter?>(null) }
    var chapterPickerBook by remember { mutableStateOf<Textbook?>(null) }
    var openedEpub by remember { mutableStateOf<ConvertedBookEntity?>(null) }
    var pendingExportBook by remember { mutableStateOf<ConvertedBookEntity?>(null) }

    var activeTab by remember { mutableIntStateOf(0) } // 0 = All Books, 1 = Offline Books, 2 = Cloud B2
    var selectedSubject by remember { mutableStateOf("All") }
    var isGridView by remember { mutableStateOf(true) }

    val exportEpubLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/epub+zip")
    ) { uri ->
        val book = pendingExportBook
        if (uri != null && book != null) {
            onExportEpub(book.epubPath, book.title, uri)
        }
        pendingExportBook = null
    }

    if (selectedBook != null && selectedChapter != null) {
        BackHandler {
            onStopSpeaking()
            selectedChapter = null
        }
        ChapterAudiobookReaderView(
            book = selectedBook!!,
            chapter = selectedChapter!!,
            serifEnabled = serifReaderEnabled,
            isSpeaking = isSpeaking,
            speechRate = speechRate,
            qwenDesign = qwenAudiobooks[selectedChapter!!.id],
            isDesigningAudiobook = isDesigningAudiobook,
            audiobookError = audiobookError,
            isQwenConfigured = isQwenConfigured,
            onBack = {
                onStopSpeaking()
                selectedChapter = null
            },
            onToggleSerif = onToggleSerif,
            onMarkComplete = { onChapterStudied(selectedBook!!.id, selectedChapter!!.number) },
            onGenerateQwenAudiobook = {
                onGenerateQwenAudiobook(
                    selectedChapter!!.id,
                    selectedBook!!.subject,
                    selectedChapter!!.title,
                    selectedChapter!!.textbookProse
                )
            },
            onSpeakText = onSpeakText,
            onStopSpeaking = onStopSpeaking,
            onSetSpeechRate = onSetSpeechRate,
            modifier = modifier
        )
        return
    }

    val activeOpenedEpub = openedEpub?.let { cur ->
        convertedBooks.find { it.id == cur.id } ?: cur
    }
    if (activeOpenedEpub != null) {
        BackHandler {
            onStopSpeaking()
            openedEpub = null
        }
        EpubReaderView(
            book = activeOpenedEpub,
            serifEnabled = serifReaderEnabled,
            isSpeaking = isSpeaking,
            speechRate = speechRate,
            onBack = {
                onStopSpeaking()
                openedEpub = null
            },
            onToggleSerif = onToggleSerif,
            onSpeakText = onSpeakText,
            onStopSpeaking = onStopSpeaking,
            onSetSpeechRate = onSetSpeechRate,
            onExportEpubClick = {
                pendingExportBook = activeOpenedEpub
                val safeName = activeOpenedEpub.title.replace(Regex("[^A-Za-z0-9._-]"), "_")
                exportEpubLauncher.launch("$safeName.epub")
            },
            modifier = modifier
        )
        return
    }

    val downloadedStems = remember(convertedBooks) {
        convertedBooks.map { normalizeBookStem(it.sourceFileName) }.toSet()
    }
    val downloadableCloudBooks = remember(cloudCatalog, downloadedStems) {
        cloudCatalog.filter { it.stemKey !in downloadedStems }
    }

    val offlineEntries = remember(convertedBooks, cloudCatalog, downloadingBookKeys) {
        convertedBooks.map { epub ->
            val stem = normalizeBookStem(epub.sourceFileName)
            val matching = cloudCatalog.find { it.stemKey == stem }
            LibraryShelfEntry.OfflineEpubEntry(
                epub = epub,
                matchingCloudBook = matching,
                isRefreshing = matching != null && matching.stemKey in downloadingBookKeys
            )
        }
    }
    val cloudEntries = remember(downloadableCloudBooks, downloadingBookKeys) {
        downloadableCloudBooks.map { cloudBook ->
            LibraryShelfEntry.CloudBookEntry(
                cloudBook = cloudBook,
                isDownloading = cloudBook.stemKey in downloadingBookKeys
            )
        }
    }
    val curriculumEntries = remember(convertedBooks, downloadingBookKeys) {
        CurriculumRepository.textbooks.map { book ->
            LibraryShelfEntry.CurriculumBookEntry(
                textbook = book,
                savedOfflineEpub = convertedBooks.find { it.id == "curriculum_${book.id}" },
                isPackaging = book.id in downloadingBookKeys
            )
        }
    }

    val allCombinedEntries = remember(offlineEntries, cloudEntries, curriculumEntries) {
        offlineEntries + cloudEntries + curriculumEntries
    }

    val tabFilteredEntries = when (activeTab) {
        1 -> offlineEntries
        2 -> cloudEntries
        else -> allCombinedEntries
    }

    val displayedEntries = remember(tabFilteredEntries, selectedSubject) {
        if (selectedSubject == "All") {
            tabFilteredEntries
        } else {
            tabFilteredEntries.filter { it.subject.equals(selectedSubject, ignoreCase = true) }
        }
    }

    val themeMode = LocalAppThemeMode.current
    val indigoAccent = Color(0xFF4F46E5)

    BoxWithConstraints(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val columnCount = when {
            !isGridView -> 1
            maxWidth >= 680.dp -> 3
            else -> 2
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Clean Editorial Header (Screenshot 1)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Library",
                                fontFamily = LoraSerifFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 30.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = indigoAccent.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, indigoAccent.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = indigoAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "STEM • EPUB & B2",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = indigoAccent
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !isSyncingCloudBooks) { onSyncCloudBooks() }
                                .testTag("sync_b2_books_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isSyncingCloudBooks) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudSync,
                                        contentDescription = "Refresh Backblaze B2 catalog",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Showing offline EPUB editions, Backblaze B2 books, and narrated STEM textbooks (Chemistry, Physics, Biology, Mathematics).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 2. Clean Tab Bar + Grid/List Switcher (Screenshot 1)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            listOf(
                                Triple(0, "My Books (${allCombinedEntries.size})", null),
                                Triple(1, "Offline Books (${offlineEntries.size})", Icons.Rounded.DownloadDone),
                                Triple(2, "Cloud B2 (${cloudEntries.size})", Icons.Rounded.CloudDone)
                            ).forEach { (tabIdx, label, icon) ->
                                val selected = activeTab == tabIdx
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { activeTab = tabIdx }
                                        .padding(vertical = 4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (icon != null) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(if (selected) 76.dp else 0.dp)
                                            .height(2.5.dp)
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        }

                        // Grid / List View Switcher
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(modifier = Modifier.padding(3.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (isGridView) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                                        .clickable { isGridView = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GridView,
                                        contentDescription = "Grid view",
                                        tint = if (isGridView) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (!isGridView) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                                        .clickable { isGridView = false },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ViewList,
                                        contentDescription = "List view",
                                        tint = if (!isGridView) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                }
            }

            // Live B2 Status Banner (only shown during sync/download/status message or when B2 not configured)
            if (cloudBookSyncStatus != null || (!isBackblazeConfigured && cloudCatalog.isEmpty())) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = cloudBookSyncStatus
                                    ?: "Configure Backblaze B2 keys in AI Studio Secrets to browse and download cloud EPUBs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            if (cloudBookSyncStatus != null) {
                                TextButton(onClick = onClearCloudBookStatus) { Text("OK") }
                            }
                        }
                    }
                }
            }

            // 3. Curated Curriculum Spotlight Card (matches Screenshot 1 periwinkle glass card)
            if (activeTab == 0 && selectedSubject == "All") {
                item {
                    val panelGradient = when (themeMode) {
                        AppThemeMode.DARK -> Brush.linearGradient(
                            listOf(Color(0xFF1A2438), Color(0xFF1A2930))
                        )
                        AppThemeMode.WHITE_BROWN -> Brush.linearGradient(
                            listOf(Color(0xFFF3EFE8), Color(0xFFECE7DF))
                        )
                        AppThemeMode.LIGHT -> Brush.linearGradient(
                            listOf(Color(0xFFEEF2FF), Color(0xFFF3F6FF))
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, indigoAccent.copy(alpha = 0.20f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .background(panelGradient)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(indigoAccent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Recommended For Your Curriculum",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Quick-launch offline EPUBs & narrated STEM guides",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                TextButton(onClick = onSyncCloudBooks) {
                                    Text(
                                        text = if (isSyncingCloudBooks) "Syncing..." else "Sync B2 →",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = indigoAccent
                                    )
                                }
                            }

                            val spotlightItems = allCombinedEntries.take(4)
                            spotlightItems.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { entry ->
                                        SpotlightMiniCard(
                                            entry = entry,
                                            indigoAccent = indigoAccent,
                                            onClick = {
                                                when (entry) {
                                                    is LibraryShelfEntry.OfflineEpubEntry -> openedEpub = entry.epub
                                                    is LibraryShelfEntry.CloudBookEntry -> {
                                                        if (!entry.isDownloading) onDownloadCloudBook(entry.cloudBook)
                                                    }
                                                    is LibraryShelfEntry.CurriculumBookEntry -> {
                                                        chapterPickerBook = entry.textbook
                                                    }
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Subject Filter Pill Bar (Screenshot 1 & 2)
            item {
                val subjects = listOf("All", "Chemistry", "Physics", "Biology", "Mathematics")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    subjects.forEach { subj ->
                        val active = selectedSubject == subj
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .clickable { selectedSubject = subj }
                        ) {
                            Text(
                                text = subj,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            // Empty state for filtered tab
            if (displayedEntries.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = LucideIcons.LibraryBig,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "No books in this view yet",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (activeTab == 1) {
                                    "Download any Backblaze B2 book or core textbook as an EPUB for zero-signal offline reading."
                                } else {
                                    "Tap Sync B2 at the top right or switch subject filter to All."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                // 5. Tall Editorial Book Cover Grid / Clean List (Screenshots 2 & 3)
                val rows = displayedEntries.chunked(columnCount)
                rows.forEach { rowItems ->
                    item(key = rowItems.joinToString("_") { it.key }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { entry ->
                                if (isGridView) {
                                    LibraryBookGridCard(
                                        entry = entry,
                                        onOpenEpub = { openedEpub = it },
                                        onExportEpub = { epub ->
                                            pendingExportBook = epub
                                            val safeName = epub.title.replace(Regex("[^A-Za-z0-9._-]"), "_")
                                            exportEpubLauncher.launch("$safeName.epub")
                                        },
                                        onReconvertCloud = onReconvertCloudBook,
                                        onDeleteEpub = onDeleteConvertedBook,
                                        onDownloadCloud = onDownloadCloudBook,
                                        onOpenCurriculumChapters = { chapterPickerBook = it },
                                        onDownloadCurriculum = onDownloadCurriculumBook,
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    LibraryBookListCard(
                                        entry = entry,
                                        onOpenEpub = { openedEpub = it },
                                        onExportEpub = { epub ->
                                            pendingExportBook = epub
                                            val safeName = epub.title.replace(Regex("[^A-Za-z0-9._-]"), "_")
                                            exportEpubLauncher.launch("$safeName.epub")
                                        },
                                        onReconvertCloud = onReconvertCloudBook,
                                        onDeleteEpub = onDeleteConvertedBook,
                                        onDownloadCloud = onDownloadCloudBook,
                                        onOpenCurriculumChapters = { chapterPickerBook = it },
                                        onDownloadCurriculum = onDownloadCurriculumBook,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            if (isGridView && rowItems.size < columnCount) {
                                repeat(columnCount - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Chapter Picker Dialog when tapping a Core Curriculum Textbook card ("Listen" / open)
    val pickerBook = chapterPickerBook
    if (pickerBook != null) {
        AlertDialog(
            onDismissRequest = { chapterPickerBook = null },
            title = {
                Column {
                    SubjectMonogramStamp(subject = pickerBook.subject)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = pickerBook.title,
                        fontFamily = LoraSerifFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = pickerBook.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    pickerBook.chapters.forEach { ch ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedBook = pickerBook
                                    selectedChapter = ch
                                    chapterPickerBook = null
                                }
                                .testTag("open_chapter_${ch.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Headphones,
                                        contentDescription = "Open chapter audiobook",
                                        tint = subjectAccentColor(pickerBook.subject),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Ch 0${ch.number} // ${ch.title}",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "${ch.readingMinutes} MIN • ${ch.complexConceptTitle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = "LISTEN",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                val savedOffline = convertedBooks.find { it.id == "curriculum_${pickerBook.id}" }
                if (savedOffline != null) {
                    TextButton(onClick = {
                        openedEpub = savedOffline
                        chapterPickerBook = null
                    }) {
                        Text("Open Offline EPUB")
                    }
                } else {
                    TextButton(onClick = {
                        onDownloadCurriculumBook(pickerBook)
                    }) {
                        Text("Save Offline EPUB")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { chapterPickerBook = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SpotlightMiniCard(
    entry: LibraryShelfEntry,
    indigoAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = subjectAccentColor(entry.subject)
    val badge = when (entry) {
        is LibraryShelfEntry.OfflineEpubEntry -> "Offline • ${entry.epub.chapterCount}p"
        is LibraryShelfEntry.CloudBookEntry -> "Cloud B2 • ${entry.subject}"
        is LibraryShelfEntry.CurriculumBookEntry -> "Core • ${entry.subject}"
    }
    val subtitle = when (entry) {
        is LibraryShelfEntry.OfflineEpubEntry -> "EPUB 3.0 Ready"
        is LibraryShelfEntry.CloudBookEntry -> formatSize(entry.cloudBook.sizeBytes)
        is LibraryShelfEntry.CurriculumBookEntry -> entry.textbook.gradeLevel
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BookCoverThumbnail(
                entry = entry,
                accent = accent,
                modifier = Modifier
                    .width(46.dp)
                    .height(62.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = indigoAccent.copy(alpha = 0.10f)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = indigoAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LibraryBookGridCard(
    entry: LibraryShelfEntry,
    onOpenEpub: (ConvertedBookEntity) -> Unit,
    onExportEpub: (ConvertedBookEntity) -> Unit,
    onReconvertCloud: (CloudLibraryBook) -> Unit,
    onDeleteEpub: (String) -> Unit,
    onDownloadCloud: (CloudLibraryBook) -> Unit,
    onOpenCurriculumChapters: (Textbook) -> Unit,
    onDownloadCurriculum: (Textbook) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = subjectAccentColor(entry.subject)
    val indigoAccent = Color(0xFF4F46E5)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable {
                when (entry) {
                    is LibraryShelfEntry.OfflineEpubEntry -> onOpenEpub(entry.epub)
                    is LibraryShelfEntry.CloudBookEntry -> if (!entry.isDownloading) onDownloadCloud(entry.cloudBook)
                    is LibraryShelfEntry.CurriculumBookEntry -> onOpenCurriculumChapters(entry.textbook)
                }
            }
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Tall Editorial Cover Area (Screenshots 2 & 3)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                BookCoverThumbnail(
                    entry = entry,
                    accent = accent,
                    modifier = Modifier.fillMaxSize()
                )

                val topBadgeText = when (entry) {
                    is LibraryShelfEntry.OfflineEpubEntry -> "OFFLINE • ${entry.epub.chapterCount}P"
                    is LibraryShelfEntry.CloudBookEntry -> "B2 CLOUD"
                    is LibraryShelfEntry.CurriculumBookEntry -> "${entry.textbook.chapters.size} MODULES"
                }
                val topBadgeColor = when (entry) {
                    is LibraryShelfEntry.OfflineEpubEntry -> SuccessEmerald
                    is LibraryShelfEntry.CloudBookEntry -> Color(0xCC11181B)
                    is LibraryShelfEntry.CurriculumBookEntry -> Color(0xCC11181B)
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = topBadgeColor,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = topBadgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }

                if (entry is LibraryShelfEntry.OfflineEpubEntry) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xAA11181B),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable { onDeleteEpub(entry.epub.id) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Remove offline EPUB",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )

            val subtitle = when (entry) {
                is LibraryShelfEntry.OfflineEpubEntry -> "Offline EPUB • ${entry.epub.chapterCount} pages"
                is LibraryShelfEntry.CloudBookEntry -> "${formatSize(entry.cloudBook.sizeBytes)} • Backblaze B2"
                is LibraryShelfEntry.CurriculumBookEntry -> "${entry.textbook.gradeLevel} • ${entry.textbook.subject}"
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Compact Action Footer Row (Screenshot 2 & 3 style)
            when (entry) {
                is LibraryShelfEntry.OfflineEpubEntry -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SuccessEmerald.copy(alpha = 0.12f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenEpub(entry.epub) }
                                .testTag("read_epub_${entry.epub.id}")
                        ) {
                            Text(
                                text = "Read EPUB",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = SuccessEmerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(
                                onClick = { onExportEpub(entry.epub) },
                                modifier = Modifier.size(32.dp).testTag("export_epub_${entry.epub.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Save .epub",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            if (entry.matchingCloudBook?.pdfFileName != null) {
                                IconButton(
                                    onClick = {
                                        if (!entry.isRefreshing) onReconvertCloud(entry.matchingCloudBook)
                                    },
                                    modifier = Modifier.size(32.dp).testTag("resync_epub_${entry.epub.id}")
                                ) {
                                    if (entry.isRefreshing) {
                                        CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudSync,
                                            contentDescription = "Full Re-sync from PDF",
                                            tint = indigoAccent,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                is LibraryShelfEntry.CloudBookEntry -> {
                    if (entry.isDownloading) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Syncing EPUB...", style = MaterialTheme.typography.labelSmall)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onDownloadCloud(entry.cloudBook) }
                                    .testTag("download_b2_${entry.cloudBook.stemKey}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Download",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            if (entry.cloudBook.isAlreadyEpubInB2 && entry.cloudBook.pdfFileName != null) {
                                IconButton(
                                    onClick = { onReconvertCloud(entry.cloudBook) },
                                    modifier = Modifier.size(32.dp).testTag("reconvert_b2_${entry.cloudBook.stemKey}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudSync,
                                        contentDescription = "Re-convert PDF",
                                        tint = indigoAccent,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                is LibraryShelfEntry.CurriculumBookEntry -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (entry.savedOfflineEpub != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SuccessEmerald.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenEpub(entry.savedOfflineEpub) }
                                    .testTag("open_curriculum_epub_${entry.textbook.id}")
                            ) {
                                Text(
                                    text = "EPUB",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SuccessEmerald,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        } else if (entry.isPackaging) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = indigoAccent.copy(alpha = 0.10f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onDownloadCurriculum(entry.textbook) }
                                    .testTag("download_curriculum_epub_${entry.textbook.id}")
                            ) {
                                Text(
                                    text = "Save EPUB",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = indigoAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenCurriculumChapters(entry.textbook) }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Headphones,
                                contentDescription = "Listen",
                                tint = indigoAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Listen",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = indigoAccent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryBookListCard(
    entry: LibraryShelfEntry,
    onOpenEpub: (ConvertedBookEntity) -> Unit,
    onExportEpub: (ConvertedBookEntity) -> Unit,
    onReconvertCloud: (CloudLibraryBook) -> Unit,
    onDeleteEpub: (String) -> Unit,
    onDownloadCloud: (CloudLibraryBook) -> Unit,
    onOpenCurriculumChapters: (Textbook) -> Unit,
    onDownloadCurriculum: (Textbook) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = subjectAccentColor(entry.subject)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                when (entry) {
                    is LibraryShelfEntry.OfflineEpubEntry -> onOpenEpub(entry.epub)
                    is LibraryShelfEntry.CloudBookEntry -> if (!entry.isDownloading) onDownloadCloud(entry.cloudBook)
                    is LibraryShelfEntry.CurriculumBookEntry -> onOpenCurriculumChapters(entry.textbook)
                }
            }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BookCoverThumbnail(
                entry = entry,
                accent = accent,
                modifier = Modifier
                    .width(64.dp)
                    .height(88.dp)
                    .clip(RoundedCornerShape(10.dp))
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = when (entry) {
                    is LibraryShelfEntry.OfflineEpubEntry -> "OFFLINE EPUB • ${entry.epub.chapterCount} PAGES"
                    is LibraryShelfEntry.CloudBookEntry -> "BACKBLAZE B2 • ${formatSize(entry.cloudBook.sizeBytes)}"
                    is LibraryShelfEntry.CurriculumBookEntry -> "${entry.textbook.gradeLevel} • ${entry.textbook.chapters.size} MODULES"
                }
                Text(
                    text = subtitle,
                    style = MonoEyebrowStyle,
                    color = accent
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (entry) {
                        is LibraryShelfEntry.OfflineEpubEntry -> {
                            LiquidGlassPill(
                                text = "Read EPUB",
                                icon = LucideIcons.LibraryBig,
                                selected = true,
                                accentColor = MaterialTheme.colorScheme.primary,
                                onClick = { onOpenEpub(entry.epub) },
                                modifier = Modifier.testTag("read_epub_${entry.epub.id}")
                            )
                            LiquidGlassPill(
                                text = "Save .epub",
                                icon = Icons.Rounded.Download,
                                onClick = { onExportEpub(entry.epub) },
                                modifier = Modifier.testTag("export_epub_${entry.epub.id}")
                            )
                            if (entry.matchingCloudBook?.pdfFileName != null) {
                                LiquidGlassPill(
                                    text = if (entry.isRefreshing) "Re-syncing..." else "Full Re-sync",
                                    icon = Icons.Rounded.CloudSync,
                                    onClick = { if (!entry.isRefreshing) onReconvertCloud(entry.matchingCloudBook) },
                                    modifier = Modifier.testTag("resync_epub_${entry.epub.id}")
                                )
                            }
                            IconButton(onClick = { onDeleteEpub(entry.epub.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Remove offline EPUB",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        is LibraryShelfEntry.CloudBookEntry -> {
                            if (entry.isDownloading) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text("Converting to EPUB...", style = MaterialTheme.typography.labelSmall)
                            } else {
                                LiquidGlassPill(
                                    text = "Download EPUB",
                                    icon = Icons.Rounded.Download,
                                    selected = true,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    onClick = { onDownloadCloud(entry.cloudBook) },
                                    modifier = Modifier.testTag("download_b2_${entry.cloudBook.stemKey}")
                                )
                                if (entry.cloudBook.isAlreadyEpubInB2 && entry.cloudBook.pdfFileName != null) {
                                    LiquidGlassPill(
                                        text = "Re-convert PDF",
                                        icon = Icons.Rounded.CloudSync,
                                        onClick = { onReconvertCloud(entry.cloudBook) },
                                        modifier = Modifier.testTag("reconvert_b2_${entry.cloudBook.stemKey}")
                                    )
                                }
                            }
                        }

                        is LibraryShelfEntry.CurriculumBookEntry -> {
                            LiquidGlassPill(
                                text = "Listen",
                                icon = Icons.Rounded.Headphones,
                                selected = true,
                                accentColor = accent,
                                onClick = { onOpenCurriculumChapters(entry.textbook) }
                            )
                            if (entry.savedOfflineEpub != null) {
                                LiquidGlassPill(
                                    text = "Open EPUB",
                                    icon = Icons.Rounded.DownloadDone,
                                    accentColor = SuccessEmerald,
                                    onClick = { onOpenEpub(entry.savedOfflineEpub) },
                                    modifier = Modifier.testTag("open_curriculum_epub_${entry.textbook.id}")
                                )
                            } else {
                                LiquidGlassPill(
                                    text = if (entry.isPackaging) "Saving..." else "Download EPUB",
                                    icon = Icons.Rounded.Download,
                                    onClick = { if (!entry.isPackaging) onDownloadCurriculum(entry.textbook) },
                                    modifier = Modifier.testTag("download_curriculum_epub_${entry.textbook.id}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookCoverThumbnail(
    entry: LibraryShelfEntry,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val offlineEpub = (entry as? LibraryShelfEntry.OfflineEpubEntry)?.epub

    val coverBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = offlineEpub?.id,
        key2 = offlineEpub?.chaptersJson
    ) {
        if (offlineEpub != null) {
            value = withContext(Dispatchers.IO) {
                val quickPage1 = File(context.filesDir, "epub_pages/${offlineEpub.id}/page_1.jpg")
                val path = if (quickPage1.exists()) {
                    quickPage1.absolutePath
                } else {
                    PdfToEpubConverter.loadFirstImagePath(offlineEpub.chaptersJson)
                }
                path?.let {
                    val opts = BitmapFactory.Options().apply {
                        inPreferredConfig = Bitmap.Config.RGB_565
                        inSampleSize = 2
                    }
                    BitmapFactory.decodeFile(it, opts)?.asImageBitmap()
                }
            }
        }
    }

    if (coverBitmap != null) {
        Image(
            bitmap = coverBitmap!!,
            contentDescription = entry.title,
            contentScale = ContentScale.Crop,
            modifier = modifier.background(Color.White)
        )
    } else {
        Box(
            modifier = modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accent,
                            accent.copy(alpha = 0.85f),
                            Color(0xFF172022)
                        )
                    )
                )
                .padding(10.dp)
        ) {
            Column(modifier = Modifier.align(Alignment.TopStart)) {
                Text(
                    text = "STEM FOLIO",
                    style = MonoEyebrowStyle,
                    fontSize = 8.sp,
                    color = Color.White.copy(alpha = 0.75f)
                )
                Text(
                    text = "• ${entry.subject.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFDE68A)
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MenuBook,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = entry.title,
                fontFamily = LoraSerifFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.BottomStart)
            )
        }
    }
}

private fun guessSubject(title: String): String = when {
    title.contains("Chem", ignoreCase = true) -> "Chemistry"
    title.contains("Phys", ignoreCase = true) -> "Physics"
    title.contains("Bio", ignoreCase = true) -> "Biology"
    title.contains("Math", ignoreCase = true) -> "Mathematics"
    else -> "Chemistry"
}

private fun normalizeBookStem(fileName: String): String {
    return fileName.substringAfterLast("/")
        .substringBeforeLast(".")
        .replace('_', ' ')
        .replace('-', ' ')
        .replace(Regex("\\s+"), " ")
        .trim()
        .lowercase()
}

private fun formatSize(bytes: Long): String {
    if (bytes <= 0L) return "EPUB"
    val kb = bytes / 1024.0
    return if (kb >= 1024.0) {
        String.format("%.1f MB", kb / 1024.0)
    } else {
        "${kb.toInt().coerceAtLeast(1)} KB"
    }
}

@Composable
private fun ChapterAudiobookReaderView(
    book: Textbook,
    chapter: TextbookChapter,
    serifEnabled: Boolean,
    isSpeaking: Boolean,
    speechRate: Float,
    qwenDesign: MultimodalLessonDesign?,
    isDesigningAudiobook: Boolean,
    audiobookError: String?,
    isQwenConfigured: Boolean,
    onBack: () -> Unit,
    onToggleSerif: (Boolean) -> Unit,
    onMarkComplete: () -> Unit,
    onGenerateQwenAudiobook: () -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onSetSpeechRate: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var showTextbookProse by remember { mutableStateOf(false) }

    val activeNarration = qwenDesign?.conversationalNarration ?: chapter.warmNarration
    val activeConceptTitle = qwenDesign?.complexConceptTitle ?: chapter.complexConceptTitle
    val activeVisualPrompt = qwenDesign?.visualizationPrompt ?: chapter.visualizationPrompt
    val activeDiagramType = qwenDesign?.diagramType ?: chapter.diagramType
    val activeEquation = qwenDesign?.keyEquation ?: chapter.keyEquation
    val activeLabels = qwenDesign?.keyLabels ?: chapter.keyLabels
    val subjColor = subjectAccentColor(book.subject)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("reader_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to library")
                        }
                        Column {
                            SubjectMonogramStamp(subject = book.subject)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Ch ${chapter.number}: ${chapter.title}", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("SERIF", style = MaterialTheme.typography.labelSmall)
                        Spacer(modifier = Modifier.width(4.dp))
                        Switch(checked = serifEnabled, onCheckedChange = onToggleSerif)
                    }
                }
            }

            item {
                FolioCard(
                    spineColor = subjColor,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text(
                                    text = "AUDIOBOOK TTS DECK",
                                    style = MonoEyebrowStyle,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(0.85f to "0.85×", 1.0f to "1×", 1.25f to "1.25×").forEach { (rate, label) ->
                                    FilterChip(
                                        selected = speechRate == rate,
                                        onClick = { onSetSpeechRate(rate) },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassButton(
                                text = if (isSpeaking) "Stop Audio" else "Listen Warm Narration",
                                icon = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                tintColor = subjColor,
                                onClick = {
                                    if (isSpeaking) onStopSpeaking() else onSpeakText(activeNarration)
                                },
                                modifier = Modifier.weight(1f).testTag("audiobook_tts_play_button")
                            )
                            LiquidGlassPill(
                                text = if (isDesigningAudiobook) "Designing..." else "Qwen3 Redesign",
                                icon = Icons.Rounded.AutoAwesome,
                                selected = qwenDesign != null,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                onClick = {
                                    if (!isDesigningAudiobook && isQwenConfigured) onGenerateQwenAudiobook()
                                },
                                modifier = Modifier.testTag("qwen_audiobook_enhance_button")
                            )
                        }

                        if (audiobookError != null) {
                            Text(audiobookError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            item {
                ConceptVisualizationCard(
                    conceptTitle = activeConceptTitle,
                    visualizationPrompt = activeVisualPrompt,
                    diagramType = activeDiagramType,
                    keyEquation = activeEquation,
                    keyLabels = activeLabels
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !showTextbookProse,
                        onClick = { showTextbookProse = false },
                        label = { Text("Warm Tutor Narration") }
                    )
                    FilterChip(
                        selected = showTextbookProse,
                        onClick = { showTextbookProse = true },
                        label = { Text("Original Textbook Prose") }
                    )
                }
            }

            item {
                FolioCard(spineColor = subjColor) {
                    Text(
                        text = if (showTextbookProse) chapter.textbookProse else activeNarration,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = if (serifEnabled) LoraSerifFontFamily else PlusJakartaFontFamily
                        ),
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }

            item {
                LiquidGlassButton(
                    text = "Mark Chapter Complete & Log Mastery",
                    icon = Icons.Rounded.CheckCircle,
                    tintColor = subjColor,
                    onClick = {
                        onMarkComplete()
                        onBack()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("mark_chapter_complete_button")
                )
            }
        }
    }
}

@Composable
private fun EpubReaderView(
    book: ConvertedBookEntity,
    serifEnabled: Boolean,
    isSpeaking: Boolean,
    speechRate: Float,
    onBack: () -> Unit,
    onToggleSerif: (Boolean) -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onSetSpeechRate: (Float) -> Unit,
    onExportEpubClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chapters by produceState(
        initialValue = emptyList(),
        key1 = book.id,
        key2 = book.chaptersJson
    ) {
        value = withContext(Dispatchers.IO) {
            PdfToEpubConverter.loadChapters(book.chaptersJson)
        }
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var pageInput by remember { mutableStateOf("") }

    val headerOffset = if (chapters.size > 1) 3 else 2
    val currentPageNumber by remember(chapters.size) {
        derivedStateOf {
            (listState.firstVisibleItemIndex - headerOffset + 1).coerceIn(1, chapters.size.coerceAtLeast(1))
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Column {
                            Text(
                                text = "OFFLINE EPUB 3.0 • ${chapters.size} PAGES",
                                style = MonoEyebrowStyle,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(book.title, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("SERIF", style = MaterialTheme.typography.labelSmall)
                        Spacer(modifier = Modifier.width(4.dp))
                        Switch(checked = serifEnabled, onCheckedChange = onToggleSerif)
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassPill(
                        text = if (isSpeaking) "Stop TTS" else "Read Aloud (${speechRate}×)",
                        icon = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        selected = isSpeaking,
                        onClick = {
                            if (isSpeaking) onStopSpeaking()
                            else {
                                val currentIdx = (currentPageNumber - 1).coerceIn(0, (chapters.size - 1).coerceAtLeast(0))
                                val speechBatch = chapters.drop(currentIdx).take(5)
                                    .joinToString(". ") { "${it.title}. ${it.body}" }
                                onSpeakText(speechBatch)
                            }
                        }
                    )
                    LiquidGlassPill(
                        text = "Save .epub",
                        icon = Icons.Rounded.Download,
                        onClick = onExportEpubClick
                    )
                    listOf(0.85f, 1.0f, 1.25f).forEach { rate ->
                        FilterChip(
                            selected = speechRate == rate,
                            onClick = { onSetSpeechRate(rate) },
                            label = { Text("${rate}×") }
                        )
                    }
                }
            }

            if (chapters.size > 1) {
                item {
                    FolioCard(
                        spineColor = MaterialTheme.colorScheme.secondary,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    val prev = (currentPageNumber - 2).coerceAtLeast(0)
                                    scope.launch { listState.animateScrollToItem(prev + headerOffset) }
                                },
                                enabled = currentPageNumber > 1
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous page")
                            }
                            Text(
                                text = "Page $currentPageNumber / ${chapters.size}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(
                                onClick = {
                                    val next = currentPageNumber.coerceAtMost(chapters.size - 1)
                                    scope.launch { listState.animateScrollToItem(next + headerOffset) }
                                },
                                enabled = currentPageNumber < chapters.size
                            ) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next page")
                            }
                            OutlinedTextField(
                                value = pageInput,
                                onValueChange = { txt -> pageInput = txt.filter { it.isDigit() }.take(4) },
                                placeholder = { Text("Page #", style = MaterialTheme.typography.labelSmall) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            LiquidGlassPill(
                                text = "Go",
                                onClick = {
                                    val target = pageInput.toIntOrNull()?.coerceIn(1, chapters.size)
                                    if (target != null) {
                                        scope.launch { listState.scrollToItem((target - 1) + headerOffset) }
                                    }
                                }
                            )
                        }
                    }
                }
            }

            itemsIndexed(chapters, key = { idx, _ -> "${book.id}_p_${idx + 1}" }) { idx, ch ->
                val pageNum = idx + 1
                FolioCard(spineColor = MaterialTheme.colorScheme.primary) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ch.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "PAGE $pageNum OF ${chapters.size}",
                                style = MonoEyebrowStyle,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (ch.body.isNotBlank() && !ch.body.startsWith("Page $pageNum of")) {
                            Text(
                                text = ch.body,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = if (serifEnabled) LoraSerifFontFamily else PlusJakartaFontFamily
                                )
                            )
                        }
                        val bmp by produceState<ImageBitmap?>(initialValue = null, key1 = ch.imagePath) {
                            value = withContext(Dispatchers.IO) {
                                ch.imagePath?.let { path ->
                                    val opts = BitmapFactory.Options().apply {
                                        inPreferredConfig = Bitmap.Config.RGB_565
                                    }
                                    BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
                                }
                            }
                        }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp!!,
                                contentDescription = "Page $pageNum of ${book.title}",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White)
                            )
                        } else if (ch.imagePath != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                    Text(
                                        text = "Rendering Page $pageNum...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
