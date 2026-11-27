package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AssessmentAttemptEntity
import com.example.data.local.CourseProgressEntity
import com.example.data.local.UserSession
import com.example.ui.components.AtlasPageHeader
import com.example.ui.components.CircularMasteryDial
import com.example.ui.components.FolioCard
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LucideIcons
import com.example.ui.components.SubjectMonogramStamp
import com.example.ui.components.ThemeModeSelectorRow
import com.example.ui.components.subjectAccentColor
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.FolioShape
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoEyebrowStyle
import com.example.ui.theme.SuccessEmerald

@Composable
fun HubScreen(
    session: UserSession,
    progressList: List<CourseProgressEntity>,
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
    onNavigateTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAccountDialog by remember { mutableStateOf(false) }

    val totalMinutes = progressList.sumOf { it.minutesStudied }
    val avgMastery = if (progressList.isEmpty()) 0 else progressList.sumOf { it.masteryPercent } / progressList.size
    val totalQuizAvg = if (attempts.isEmpty()) 0 else {
        (attempts.sumOf { (it.score.toFloat() / it.totalQuestions.coerceAtLeast(1) * 100).toInt() }) / attempts.size
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                AtlasPageHeader(
                    eyebrow = "EDUAI FIELD ATLAS • ${session.role.uppercase()}",
                    title = "Welcome, ${session.fullName}",
                    subtitle = "${session.streakDays}-day study streak • Zero-barrier offline learning sanctuary",
                    trailing = {
                        IconButton(
                            onClick = onSyncClick,
                            modifier = Modifier.testTag("sync_supabase_button")
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = "Sync with Supabase",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(
                            onClick = { showAccountDialog = true },
                            modifier = Modifier.testTag("account_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = "Account and Supabase Profile",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ThemeModeSelectorRow(
                        currentMode = session.themeMode,
                        onSelectMode = onSelectThemeMode,
                        modifier = Modifier.testTag("theme_mode_selector")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistChip(
                            onClick = onSyncClick,
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isOnline && isSupabaseConfigured) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = if (isOnline && isSupabaseConfigured) SuccessEmerald else GoldAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = when {
                                        session.isSupabaseAuthenticated && isOnline -> "SUPABASE SYNCED"
                                        isSupabaseConfigured -> "OFFLINE CACHE"
                                        else -> "LOCAL ROOM DB"
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                        AssistChip(
                            onClick = { onNavigateTab(2) },
                            leadingIcon = {
                                Icon(
                                    imageVector = LucideIcons.Astroid,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = if (isQwenConfigured) "SAGE READY" else "SET QWEN3 KEY",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }
            }

            if (syncMessage != null) {
                item {
                    FolioCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = syncMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onDismissSyncMessage) {
                                Text("OK")
                            }
                        }
                    }
                }
            }

            item {
                // Editorial Folio Hero Frame
                Surface(
                    shape = FolioShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.height(192.dp).fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_sanctuary),
                            contentDescription = "Community Learning Sanctuary",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0x220B2B27),
                                            Color(0xEE082E2A)
                                        )
                                    )
                                )
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.secondary,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "EDITION 01 // STEM & LITERACY",
                                style = MonoEyebrowStyle,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "Open Knowledge, Anywhere",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Offline textbooks, EPUB audiobooks with concept diagrams, 3D labs & Qwen3 tutoring.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFE7EFEA)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LiquidGlassButton(
                                    text = "Library",
                                    icon = LucideIcons.LibraryBig,
                                    tintColor = MaterialTheme.colorScheme.primary,
                                    onClick = { onNavigateTab(1) },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                )
                                LiquidGlassButton(
                                    text = "Lab",
                                    icon = LucideIcons.FlaskConical,
                                    tintColor = MaterialTheme.colorScheme.secondary,
                                    onClick = { onNavigateTab(4) },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                // Pillar 4: Academic Progress Atlas Folio
                FolioCard(spineColor = MaterialTheme.colorScheme.primary) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "PILLAR 04 // ACADEMIC PROGRESS",
                            style = MonoEyebrowStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Personalized Learning Telemetry",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularMasteryDial(percent = avgMastery, label = "MASTERY")
                            MetricIndexBox(
                                code = "TIME",
                                value = "${totalMinutes}m",
                                caption = "STUDIED"
                            )
                            MetricIndexBox(
                                code = "QUIZ",
                                value = if (attempts.isEmpty()) "—" else "$totalQuizAvg%",
                                caption = "VERIFIED"
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        val dailyProgress = (totalMinutes.toFloat() / session.dailyMinutesGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "DAILY TARGET (${session.dailyMinutesGoal} MIN)",
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                text = "${(dailyProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { dailyProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }

            item {
                // Girls-in-STEM & Teacher Support Spotlight
                FolioCard(
                    spineColor = MaterialTheme.colorScheme.secondary,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    onClick = { onNavigateTab(3) },
                    modifier = Modifier.testTag("girls_stem_spotlight_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.secondary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = "Girls in STEM and Teacher Mentorship",
                                tint = MaterialTheme.colorScheme.onSecondary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "COMMUNITY SPOTLIGHT",
                                style = MonoEyebrowStyle,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Girls-in-STEM & Teacher Mentorship",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Closing enrollment gaps & supporting overcrowded classrooms with peer study circles.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "INDEX // SEVEN PILLARS",
                    style = MonoEyebrowStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillarFolioTile(
                            index = "01",
                            icon = LucideIcons.LibraryBig,
                            title = "Digital Library",
                            subtitle = "Offline texts",
                            onClick = { onNavigateTab(1) },
                            modifier = Modifier.weight(1f).testTag("pillar_library")
                        )
                        PillarFolioTile(
                            index = "06",
                            icon = Icons.Rounded.PictureAsPdf,
                            title = "PDF → EPUB",
                            subtitle = "Reflow reader",
                            onClick = { onNavigateTab(1) },
                            modifier = Modifier.weight(1f).testTag("pillar_pdf_epub")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillarFolioTile(
                            index = "03",
                            icon = LucideIcons.FlaskConical,
                            title = "Virtual 3D Lab",
                            subtitle = "Optics & pH",
                            onClick = { onNavigateTab(4) },
                            modifier = Modifier.weight(1f).testTag("pillar_3d_lab")
                        )
                        PillarFolioTile(
                            index = "06",
                            icon = Icons.Rounded.GraphicEq,
                            title = "Audiobooks",
                            subtitle = "TTS + diagrams",
                            onClick = { onNavigateTab(1) },
                            modifier = Modifier.weight(1f).testTag("pillar_audiobooks")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillarFolioTile(
                            index = "02",
                            icon = LucideIcons.Astroid,
                            title = "Sage AI Tutor",
                            subtitle = "Voice & chat",
                            onClick = { onNavigateTab(2) },
                            modifier = Modifier.weight(1f).testTag("pillar_ai_tutor")
                        )
                        PillarFolioTile(
                            index = "05",
                            icon = Icons.Rounded.Quiz,
                            title = "Assessments",
                            subtitle = "Verify mastery",
                            onClick = { onNavigateTab(2) },
                            modifier = Modifier.weight(1f).testTag("pillar_assessments")
                        )
                    }
                    PillarFolioTile(
                        index = "07",
                        icon = LucideIcons.ShoppingCart,
                        title = "Bookstore & Study Circles",
                        subtitle = "Free offline STEM kits, peer notes & Supabase sync",
                        onClick = { onNavigateTab(3) },
                        modifier = Modifier.fillMaxWidth().testTag("pillar_community")
                    )
                }
            }

            item {
                Text(
                    text = "CURRICULUM MASTERY LEDGER",
                    style = MonoEyebrowStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(progressList.size) { idx ->
                val item = progressList[idx]
                val subjColor = subjectAccentColor(item.subject)
                FolioCard(
                    spineColor = subjColor,
                    onClick = { onNavigateTab(1) }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SubjectMonogramStamp(subject = item.subject)
                            Text(
                                text = "${item.masteryPercent}%",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                                color = subjColor
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = item.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (item.masteryPercent / 100f).coerceIn(0f, 1f) },
                            color = subjColor,
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${item.completedChapters}/${item.totalChapters} CHAPTERS • ${item.minutesStudied} MIN",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showAccountDialog) {
        SupabaseAccountDialog(
            session = session,
            isSupabaseConfigured = isSupabaseConfigured,
            authLoading = authLoading,
            authError = authError,
            onDismiss = { showAccountDialog = false },
            onUpdateLocalProfile = onUpdateLocalProfile,
            onSignIn = onSignIn,
            onSignUp = onSignUp,
            onSignOut = onSignOut
        )
    }
}

@Composable
private fun MetricIndexBox(code: String, value: String, caption: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = code, style = MonoEyebrowStyle, color = MaterialTheme.colorScheme.secondary)
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(text = caption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PillarFolioTile(
    index: String,
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FolioCard(modifier = modifier, onClick = onClick) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = "P$index",
                    style = MonoEyebrowStyle,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SupabaseAccountDialog(
    session: UserSession,
    isSupabaseConfigured: Boolean,
    authLoading: Boolean,
    authError: String?,
    onDismiss: () -> Unit,
    onUpdateLocalProfile: (String, String, Int) -> Unit,
    onSignIn: (String, String, () -> Unit) -> Unit,
    onSignUp: (String, String, String, String, () -> Unit) -> Unit,
    onSignOut: () -> Unit
) {
    var modeTab by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf(session.fullName) }
    var role by remember { mutableStateOf(session.role) }
    var email by remember { mutableStateOf(session.email) }
    var password by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (session.isSupabaseAuthenticated) "Supabase Cloud Profile" else "Scholar Profile & Supabase",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (session.isSupabaseAuthenticated) {
                    Text("Signed in as ${session.fullName} (${session.email})", style = MaterialTheme.typography.bodyMedium)
                    Text("Role: ${session.role}", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
                        Text("Sign Out of Supabase")
                    }
                } else {
                    TabRow(selectedTabIndex = modeTab) {
                        Tab(selected = modeTab == 0, onClick = { modeTab = 0 }, text = { Text("Offline Profile") })
                        Tab(selected = modeTab == 1, onClick = { modeTab = 1 }, text = { Text("Supabase Auth") })
                    }
                    if (modeTab == 0) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Display Name") },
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
                    onUpdateLocalProfile(name, role, session.dailyMinutesGoal)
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
