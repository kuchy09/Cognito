package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.curriculum.CurriculumRepository
import com.example.data.local.AssessmentAttemptEntity
import com.example.data.local.ConvertedBookEntity
import com.example.data.local.CourseProgressEntity
import com.example.data.local.UserSession
import com.example.ui.components.CognitoBrandMark
import com.example.ui.components.LucideIcons
import com.example.ui.components.ThemeModeSelectorRow
import com.example.ui.components.subjectAccentColor
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LoraSerifFontFamily
import com.example.ui.theme.MonoEyebrowStyle
import com.example.ui.theme.SuccessEmerald
import java.util.Calendar

private data class AtelierSlide(
    val eyebrow: String,
    val title: String,
    val actionLabel: String,
    val actionIcon: ImageVector,
    val imageRes: Int,
    val targetTab: Int
)

private data class ContinueShelfItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val badgeText: String,
    val subject: String,
    val progressFraction: Float
)

@Composable
fun HubScreen(
    session: UserSession,
    progressList: List<CourseProgressEntity>,
    convertedBooks: List<ConvertedBookEntity>,
    attempts: List<AssessmentAttemptEntity>,
    isOnline: Boolean,
    isSupabaseConfigured: Boolean,
    isQwenConfigured: Boolean,
    isSyncing: Boolean,
    syncMessage: String?,
    authLoading: Boolean,
    authError: String?,
    onSyncClick: () -> Unit,
    onDismissSyncMessage: () -> Unit,
    onSignIn: (String, String, () -> Unit) -> Unit,
    onSignUp: (String, String, String, String, () -> Unit) -> Unit,
    onSignOut: () -> Unit,
    onUpdateLocalProfile: (String, String, Int) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onQuickLogMinutes: (Int) -> Unit,
    onNavigateTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAccountDialog by remember { mutableStateOf(false) }

    val totalMinutes = progressList.sumOf { it.minutesStudied }
    val completedModules = progressList.sumOf { it.completedChapters }
    val totalModules = progressList.sumOf { it.totalChapters }.coerceAtLeast(1)
    val moduleFraction = (completedModules.toFloat() / totalModules).coerceIn(0f, 1f)
    val remainingModules = (totalModules - completedModules).coerceAtLeast(0)

    val activeBook = progressList.firstOrNull()
    val activeSubject = activeBook?.subject ?: "Chemistry"
    val activeReadingTitle = convertedBooks.firstOrNull()?.title
        ?: activeBook?.title
        ?: "KLB Chemistry Book 1"

    val greetingPrefix = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    val continueItems = remember(convertedBooks, progressList) {
        buildList {
            convertedBooks.forEach { epub ->
                add(
                    ContinueShelfItem(
                        id = "epub_${epub.id}",
                        title = epub.title,
                        subtitle = "Offline EPUB • ${epub.chapterCount} pages",
                        badgeText = "${epub.chapterCount}p",
                        subject = inferSubjectFromTitle(epub.title),
                        progressFraction = 1f
                    )
                )
            }
            progressList.forEach { item ->
                add(
                    ContinueShelfItem(
                        id = "prog_${item.bookId}",
                        title = item.title,
                        subtitle = "${item.subject} • ${item.completedChapters}/${item.totalChapters} ch",
                        badgeText = "${item.masteryPercent}%",
                        subject = item.subject,
                        progressFraction = (item.masteryPercent / 100f).coerceIn(0f, 1f)
                    )
                )
            }
        }
    }

    val atelierSlides = remember {
        listOf(
            AtelierSlide(
                eyebrow = "STUDY ATELIER",
                title = "Optics, Cartography & Open Folios",
                actionLabel = "Cognito Lab",
                actionIcon = LucideIcons.FlaskConical,
                imageRes = R.drawable.img_hero_sanctuary,
                targetTab = 4
            ),
            AtelierSlide(
                eyebrow = "VIRTUAL EXPERIMENTS",
                title = "Acid-Base Titration & Snell's Law Bench",
                actionLabel = "Open Lab",
                actionIcon = LucideIcons.FlaskConical,
                imageRes = R.drawable.img_lab_banner,
                targetTab = 4
            ),
            AtelierSlide(
                eyebrow = "AUDIOBOOK MODE",
                title = "Warm Zero-Loss Narration & Concept Art",
                actionLabel = "Open Library",
                actionIcon = LucideIcons.LibraryBig,
                imageRes = R.drawable.img_audiobook_art,
                targetTab = 1
            ),
            AtelierSlide(
                eyebrow = "COMMUNITY COLLABORATIONS",
                title = "Peer-to-Peer, Teacher & Circle Discussions",
                actionLabel = "Community",
                actionIcon = LucideIcons.MessagesSquare,
                imageRes = R.drawable.img_community_circle,
                targetTab = 3
            )
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Clean Top Utility Bar
            item {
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
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                CognitoBrandMark(modifier = Modifier.size(24.dp))
                            }
                        }
                        Text(
                            text = "Subject: $activeSubject  •  ${session.role}  •  ${if (isOnline) "Synced" else "Offline"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Quick Theme Cycle Button (Light -> White-Brown -> Dark)
                        val nextTheme = when (session.themeMode) {
                            AppThemeMode.LIGHT -> AppThemeMode.WHITE_BROWN
                            AppThemeMode.WHITE_BROWN -> AppThemeMode.DARK
                            AppThemeMode.DARK -> AppThemeMode.LIGHT
                        }
                        val themeIcon = when (session.themeMode) {
                            AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                            AppThemeMode.WHITE_BROWN -> Icons.Rounded.AutoStories
                            AppThemeMode.DARK -> Icons.Rounded.DarkMode
                        }
                        CircleUtilityButton(
                            onClick = { onSelectThemeMode(nextTheme) },
                            modifier = Modifier.testTag("theme_cycle_button")
                        ) {
                            Icon(
                                imageVector = themeIcon,
                                contentDescription = "Switch theme (${session.themeMode.label})",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Cloud Sync Button
                        CircleUtilityButton(
                            onClick = onSyncClick,
                            modifier = Modifier.testTag("sync_supabase_button")
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    imageVector = if (isOnline && isSupabaseConfigured) Icons.Rounded.CloudDone else Icons.Rounded.Sync,
                                    contentDescription = "Sync with Supabase",
                                    tint = if (isOnline && isSupabaseConfigured) SuccessEmerald else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Scholar Avatar / Account Button
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { showAccountDialog = true }
                                .testTag("account_profile_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = session.fullName.trim().take(2).uppercase().ifBlank { "SC" },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }

            if (syncMessage != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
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
                                text = syncMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onDismissSyncMessage) { Text("OK") }
                        }
                    }
                }
            }

            // 2. Editorial Greeting & Weekly Progress Header (matches Screenshot 1)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primaryContainer,
                                                MaterialTheme.colorScheme.secondaryContainer
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = LucideIcons.LibraryBig,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$greetingPrefix, ${session.fullName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = buildAnnotatedString {
                                    append("Welcome to Cognito. ")
                                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                                        append("You've completed $completedModules modules.")
                                    }
                                },
                                fontFamily = LoraSerifFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 23.sp,
                                lineHeight = 29.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }

                    // Slim progress summary row
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$remainingModules remaining · Reading $activeReadingTitle",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${completedModules.toString().padStart(2, '0')}/${totalModules.toString().padStart(2, '0')}  •  ${(moduleFraction * 100).toInt()}%",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        LinearProgressIndicator(
                            progress = { moduleFraction },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(99.dp))
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))

                    // Streak + Quick Actions Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${session.streakDays}d streak",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            Text(
                                text = "|",
                                color = MaterialTheme.colorScheme.outline
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TrackChanges,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "$completedModules/$totalModules modules",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onNavigateTab(2) }
                                    .testTag("home_subject_check_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = SuccessEmerald,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Subject Check",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onNavigateTab(1) }
                                    .testTag("home_resume_reading_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayCircleOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Resume Reading",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Swipeable Study Atelier Visual Carousel (matches Screenshot 1)
            item {
                val pagerState = rememberPagerState(pageCount = { atelierSlides.size })
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.height(216.dp).fillMaxWidth()) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            val slide = atelierSlides[page]
                            Box(modifier = Modifier.fillMaxSize()) {
                                Image(
                                    painter = painterResource(id = slide.imageRes),
                                    contentDescription = slide.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    Color(0x280B1817),
                                                    Color(0x450B1817),
                                                    Color(0xEB0A1F1D)
                                                )
                                            )
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(end = 132.dp, start = 16.dp, bottom = 16.dp)
                                ) {
                                    Text(
                                        text = slide.eyebrow,
                                        style = MonoEyebrowStyle,
                                        color = Color(0xFFFACC15)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = slide.title,
                                        fontFamily = LoraSerifFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        maxLines = 2
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xCC1B2B2A),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(14.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onNavigateTab(slide.targetTab) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = slide.actionIcon,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = slide.actionLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        // Slide indicator bars top-left
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(atelierSlides.size) { index ->
                                val active = pagerState.currentPage == index
                                Box(
                                    modifier = Modifier
                                        .width(if (active) 24.dp else 16.dp)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(
                                            if (active) Color(0xFFFACC15) else Color.White.copy(alpha = 0.45f)
                                        )
                                )
                            }
                        }

                        // Counter pill top-right
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0x990F1716),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(14.dp)
                        ) {
                            Text(
                                text = "0${pagerState.currentPage + 1} / 0${atelierSlides.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // 4. The Cognito Learning Cycle Card (matches Screenshot 1)
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "THE COGNITO LEARNING CYCLE  •  5-STAGE MASTERY LOOP",
                            style = MonoEyebrowStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Learn, Understand, Experiment, Test, Improve",
                            fontFamily = LoraSerifFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Move smoothly from offline EPUB textbooks to Sage AI tutoring, interactive 3D practicals, and study circles.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Triple("01 Read", LucideIcons.LibraryBig, 1),
                                Triple("02 Sage AI", LucideIcons.Astroid, 2),
                                Triple("03 3D Lab", LucideIcons.FlaskConical, 4),
                                Triple("04 Quiz", Icons.Rounded.CheckCircle, 2),
                                Triple("05 Community", LucideIcons.MessagesSquare, 3)
                            ).forEach { (label, icon, tab) ->
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable { onNavigateTab(tab) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Daily Reading Goal Card (matches Screenshot 2)
            item {
                val dailyGoal = session.dailyMinutesGoal.coerceAtLeast(1)
                val dailyProgress = (totalMinutes.toFloat() / dailyGoal).coerceIn(0f, 1f)
                val dailyPercent = (dailyProgress * 100).toInt()
                val remainingMins = (dailyGoal - totalMinutes).coerceAtLeast(0)

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, SuccessEmerald.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SuccessEmerald),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WorkspacePremium,
                                        contentDescription = "Daily Reading Goal",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Daily Reading Goal",
                                        fontFamily = LoraSerifFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Time target  •  today",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = Color(0xFFFEF3C7),
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = GoldAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${session.streakDays}d Streak",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF78350F)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "$totalMinutes",
                                    fontFamily = LoraSerifFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 36.sp,
                                    lineHeight = 38.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "/ $dailyGoal mins",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SuccessEmerald.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = "$dailyPercent%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SuccessEmerald,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { dailyProgress },
                            color = SuccessEmerald,
                            trackColor = SuccessEmerald.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(99.dp))
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = SuccessEmerald,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (remainingMins == 0) {
                                    "Goal achieved today! Great dedication to your study routine."
                                } else {
                                    "$remainingMins mins left to hit today's study target."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = SuccessEmerald
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState()).weight(1f)
                            ) {
                                Text(
                                    text = "QUICK LOG:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                listOf(5, 15, 30).forEach { mins ->
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(99.dp))
                                            .clickable { onQuickLogMinutes(mins) }
                                            .testTag("quick_log_${mins}m")
                                    ) {
                                        Text(
                                            text = "+ ${mins}m",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("S", "S", "M", "T", "W", "T").forEach { day ->
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = day,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(SuccessEmerald),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Today logged",
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Continue Reading Horizontal Shelf (matches Screenshot 2)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Continue Reading",
                                fontFamily = LoraSerifFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${continueItems.size} active",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onNavigateTab(1) }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Library",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Open Library",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(continueItems, key = { it.id }) { item ->
                            val accent = subjectAccentColor(item.subject)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .width(166.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onNavigateTab(1) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(114.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(accent.copy(alpha = 0.85f), accent.copy(alpha = 0.55f))
                                                )
                                            )
                                            .padding(10.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xCC11181B),
                                            modifier = Modifier.align(Alignment.TopEnd)
                                        ) {
                                            Text(
                                                text = item.badgeText,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.align(Alignment.BottomStart)) {
                                            Icon(
                                                imageVector = Icons.Rounded.MenuBook,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.9f),
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = item.subject.uppercase(),
                                                style = MonoEyebrowStyle,
                                                color = Color.White.copy(alpha = 0.88f)
                                            )
                                        }
                                    }

                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        minLines = 2
                                    )
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Resume",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. Interactive Practicals & Lab Spotlight Banner (matches Screenshot 3)
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Image(
                            painter = painterResource(id = R.drawable.img_lab_banner),
                            contentDescription = "Interactive Practicals & Lab Simulations",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                        )
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "INTERACTIVE PRACTICALS  •  STUDY ROADMAP",
                                style = MonoEyebrowStyle,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Bridge textbook theory with live simulations and structured curriculum milestones",
                                fontFamily = LoraSerifFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Explore interactive Chemistry titration and Physics optics inside Cognito Lab, or ask Sage AI for guided problem breakdowns.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onNavigateTab(4) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.testTag("home_open_lab_button")
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.FlaskConical,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open Cognito Lab", style = MaterialTheme.typography.labelLarge)
                                }

                                OutlinedButton(
                                    onClick = { onNavigateTab(2) },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.testTag("home_open_sage_button")
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Astroid,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isQwenConfigured) "Ask Sage AI" else "Sage Study Hub",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 8. Recommended Readings Editorial Covers Shelf (matches Screenshot 3)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Recommended Readings",
                                fontFamily = LoraSerifFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Offline textbooks • Chemistry, Physics, Biology & Math",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onNavigateTab(1) }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Explore Library",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Explore Library",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(CurriculumRepository.textbooks, key = { it.id }) { book ->
                            val accent = subjectAccentColor(book.subject)
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .width(172.dp)
                                    .height(216.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onNavigateTab(1) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    accent,
                                                    accent.copy(alpha = 0.82f),
                                                    Color(0xFF152020)
                                                )
                                            )
                                        )
                                        .padding(14.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = "CURRICULUM",
                                            style = MonoEyebrowStyle,
                                            color = Color.White.copy(alpha = 0.78f)
                                        )
                                        Text(
                                            text = "• ${book.subject.uppercase()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFFDE68A)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .align(Alignment.Center)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.16f))
                                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (book.subject.contains("Chem", true) || book.subject.contains("Phys", true)) {
                                                LucideIcons.FlaskConical
                                            } else {
                                                LucideIcons.LibraryBig
                                            },
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.align(Alignment.BottomStart)) {
                                        Text(
                                            text = book.title,
                                            fontFamily = LoraSerifFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${book.gradeLevel}  •  ${book.chapters.size} chapters",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.82f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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

    if (showAccountDialog) {
        ScholarProfileDialog(
            session = session,
            isSupabaseConfigured = isSupabaseConfigured,
            authLoading = authLoading,
            authError = authError,
            onDismiss = { showAccountDialog = false },
            onSelectThemeMode = onSelectThemeMode,
            onUpdateLocalProfile = onUpdateLocalProfile,
            onSignIn = onSignIn,
            onSignUp = onSignUp,
            onSignOut = onSignOut
        )
    }
}

@Composable
private fun CircleUtilityButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

private fun inferSubjectFromTitle(title: String): String = when {
    title.contains("Chem", ignoreCase = true) -> "Chemistry"
    title.contains("Phys", ignoreCase = true) -> "Physics"
    title.contains("Bio", ignoreCase = true) -> "Biology"
    title.contains("Math", ignoreCase = true) -> "Mathematics"
    else -> "STEM"
}

@Composable
private fun ScholarProfileDialog(
    session: UserSession,
    isSupabaseConfigured: Boolean,
    authLoading: Boolean,
    authError: String?,
    onDismiss: () -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onUpdateLocalProfile: (String, String, Int) -> Unit,
    onSignIn: (String, String, () -> Unit) -> Unit,
    onSignUp: (String, String, String, String, () -> Unit) -> Unit,
    onSignOut: () -> Unit
) {
    var modeTab by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf(session.fullName) }
    var role by remember { mutableStateOf(session.role) }
    var goalText by remember { mutableStateOf(session.dailyMinutesGoal.toString()) }
    var email by remember { mutableStateOf(session.email) }
    var password by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (session.isSupabaseAuthenticated) "Scholar & Cloud Profile" else "Scholar Profile & Appearance",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("APPEARANCE THEME", style = MonoEyebrowStyle, color = MaterialTheme.colorScheme.secondary)
                ThemeModeSelectorRow(
                    currentMode = session.themeMode,
                    onSelectMode = onSelectThemeMode,
                    modifier = Modifier.testTag("theme_mode_selector")
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                if (session.isSupabaseAuthenticated) {
                    Text("Signed in as ${session.fullName} (${session.email})", style = MaterialTheme.typography.bodyMedium)
                    Text("Role: ${session.role}", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
                        Text("Sign Out of Supabase")
                    }
                } else {
                    TabRow(selectedTabIndex = modeTab) {
                        Tab(selected = modeTab == 0, onClick = { modeTab = 0 }, text = { Text("Profile") })
                        Tab(selected = modeTab == 1, onClick = { modeTab = 1 }, text = { Text("Supabase Sync") })
                    }
                    if (modeTab == 0) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Display Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = goalText,
                            onValueChange = { goalText = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("Daily Reading Goal (minutes)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Student", "Teacher", "Peer Mentor").forEach { option ->
                                AssistChip(
                                    onClick = { role = option },
                                    label = { Text(option, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        Text("Selected role: $role", style = MaterialTheme.typography.labelMedium)
                    } else {
                        if (!isSupabaseConfigured) {
                            Text(
                                text = "Configure SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets to enable cloud sign-in & sync. Offline Mode works anytime.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Full Name (for Sign Up)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (authError != null) {
                            Text(authError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onSignIn(email, password, onDismiss) },
                                enabled = !authLoading && isSupabaseConfigured,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Sign In")
                            }
                            FilledTonalButton(
                                onClick = { onSignUp(email, password, name, role, onDismiss) },
                                enabled = !authLoading && isSupabaseConfigured,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Sign Up")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (modeTab == 0 && !session.isSupabaseAuthenticated) {
                Button(onClick = {
                    val goal = goalText.toIntOrNull()?.coerceIn(10, 180) ?: session.dailyMinutesGoal
                    onUpdateLocalProfile(name, role, goal)
                    onDismiss()
                }) {
                    Text("Save")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
