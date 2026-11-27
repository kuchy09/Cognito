package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.curriculum.CurriculumRepository
import com.example.data.curriculum.Textbook
import com.example.data.curriculum.TextbookChapter
import com.example.data.local.ConvertedBookEntity
import com.example.data.remote.MultimodalLessonDesign
import com.example.ui.components.AtlasPageHeader
import com.example.ui.components.ConceptVisualizationCard
import com.example.ui.components.FolioCard
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.SubjectMonogramStamp
import com.example.ui.components.subjectAccentColor
import com.example.ui.theme.LoraSerifFontFamily
import com.example.ui.theme.MonoEyebrowStyle
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.utils.PdfToEpubConverter

@Composable
fun LibraryScreen(
    convertedBooks: List<ConvertedBookEntity>,
    isConvertingPdf: Boolean,
    pdfStatus: String?,
    serifReaderEnabled: Boolean,
    isSpeaking: Boolean,
    speechRate: Float,
    qwenAudiobooks: Map<String, MultimodalLessonDesign>,
    isDesigningAudiobook: Boolean,
    audiobookError: String?,
    isQwenConfigured: Boolean,
    onToggleSerif: (Boolean) -> Unit,
    onPickPdfUri: (android.net.Uri) -> Unit,
    onGenerateSamplePdfToEpub: () -> Unit,
    onDeleteConvertedBook: (String) -> Unit,
    onClearPdfStatus: () -> Unit,
    onChapterStudied: (String, Int) -> Unit,
    onGenerateQwenAudiobook: (String, String, String, String) -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onSetSpeechRate: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var subTab by remember { mutableIntStateOf(0) }
    var selectedBook by remember { mutableStateOf<Textbook?>(null) }
    var selectedChapter by remember { mutableStateOf<TextbookChapter?>(null) }
    var openedEpub by remember { mutableStateOf<ConvertedBookEntity?>(null) }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { onPickPdfUri(it) }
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

    if (openedEpub != null) {
        BackHandler {
            onStopSpeaking()
            openedEpub = null
        }
        EpubReaderView(
            book = openedEpub!!,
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
            modifier = modifier
        )
        return
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
        ) {
            AtlasPageHeader(
                eyebrow = "PILLAR 01 & 06 // FOLIO ARCHIVE",
                title = "Digital Library & Audio",
                subtitle = "Offline textbooks, zero-loss audiobooks with blueprints & PDF-to-EPUB studio",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )

            TabRow(
                selectedTabIndex = subTab,
                containerColor = Color.Transparent
            ) {
                Tab(
                    selected = subTab == 0,
                    onClick = { subTab = 0 },
                    text = { Text("Textbooks & Audio") },
                    modifier = Modifier.testTag("tab_textbooks")
                )
                Tab(
                    selected = subTab == 1,
                    onClick = { subTab = 1 },
                    text = { Text("PDF → EPUB (${convertedBooks.size})") },
                    modifier = Modifier.testTag("tab_pdf_epub")
                )
            }

            if (subTab == 0) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        FolioCard(spineColor = MaterialTheme.colorScheme.secondary) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_audiobook_art),
                                    contentDescription = "Multimodal Audiobooks",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "MULTIMODAL AUDIOBOOK MODE",
                                        style = MonoEyebrowStyle,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "Zero-Loss Tutor Narration",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Open any chapter for conversational narration, TTS playback & concept blueprints.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    items(CurriculumRepository.textbooks) { book ->
                        val subjColor = subjectAccentColor(book.subject)
                        FolioCard(spineColor = subjColor) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SubjectMonogramStamp(subject = book.subject)
                                    Text(
                                        text = book.gradeLevel.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(text = book.title, style = MaterialTheme.typography.titleLarge)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = book.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                book.chapters.forEach { ch ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                            .clickable {
                                                selectedBook = book
                                                selectedChapter = ch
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
                                                    tint = subjColor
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
                                                text = "READ",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = subjColor,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        FolioCard(spineColor = MaterialTheme.colorScheme.secondary) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PictureAsPdf,
                                        contentDescription = "PDF to EPUB",
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Column {
                                        Text("EPUB 3.0 PACKAGING", style = MonoEyebrowStyle, color = MaterialTheme.colorScheme.secondary)
                                        Text("Offline PDF → EPUB Converter", style = MaterialTheme.typography.titleMedium)
                                    }
                                }
                                Text(
                                    text = "Transform heavy PDFs into lightweight, reflowable EPUB editions stored locally.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LiquidGlassButton(
                                        text = "Pick Device PDF",
                                        icon = Icons.Rounded.PictureAsPdf,
                                        onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                                        enabled = !isConvertingPdf,
                                        modifier = Modifier.weight(1f).testTag("pick_pdf_button")
                                    )
                                    LiquidGlassPill(
                                        text = "Demo STEM PDF",
                                        selected = false,
                                        accentColor = MaterialTheme.colorScheme.secondary,
                                        onClick = { if (!isConvertingPdf) onGenerateSamplePdfToEpub() },
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("sample_pdf_epub_button")
                                    )
                                }
                                if (isConvertingPdf) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                        Text(pdfStatus ?: "Converting...", style = MaterialTheme.typography.bodySmall)
                                    }
                                } else if (pdfStatus != null) {
                                    FolioCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = pdfStatus,
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(onClick = onClearPdfStatus) { Text("OK") }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (convertedBooks.isEmpty()) {
                        item {
                            FolioCard {
                                Column(
                                    modifier = Modifier.padding(24.dp).fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("No EPUB Folios Yet", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Tap 'Pick Device PDF' or 'Demo STEM PDF' to package your first offline EPUB.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(convertedBooks, key = { it.id }) { epub ->
                            FolioCard(
                                spineColor = MaterialTheme.colorScheme.primary,
                                onClick = { openedEpub = epub }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = epub.title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${epub.chapterCount} EPUB SECTIONS • ${epub.sourceFileName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        TextButton(onClick = { openedEpub = epub }) { Text("READ") }
                                        IconButton(onClick = { onDeleteConvertedBook(epub.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = "Delete EPUB",
                                                tint = MaterialTheme.colorScheme.error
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
    modifier: Modifier = Modifier
) {
    val chapters = remember(book.id, book.chaptersJson) {
        PdfToEpubConverter.jsonToChapters(book.chaptersJson)
    }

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
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Column {
                            Text("EPUB 3.0 READER", style = MonoEyebrowStyle, color = MaterialTheme.colorScheme.primary)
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassPill(
                        text = if (isSpeaking) "Stop TTS" else "Read Aloud (${speechRate}×)",
                        icon = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        selected = isSpeaking,
                        onClick = {
                            if (isSpeaking) onStopSpeaking()
                            else onSpeakText(chapters.joinToString(". ") { "${it.title}. ${it.body}" })
                        }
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

            items(chapters) { ch ->
                FolioCard(spineColor = MaterialTheme.colorScheme.primary) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(text = ch.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = ch.body,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = if (serifEnabled) LoraSerifFontFamily else PlusJakartaFontFamily
                            )
                        )
                        val bmp = remember(ch.imagePath) {
                            ch.imagePath?.let { path -> BitmapFactory.decodeFile(path) }
                        }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = ch.title,
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White)
                            )
                        }
                    }
                }
            }
        }
    }
}
