package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.curriculum.CurriculumRepository
import com.example.data.local.CommunityPostEntity
import com.example.ui.components.AtlasPageHeader
import com.example.ui.components.FolioCard
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LucideIcons
import com.example.ui.components.SubjectMonogramStamp
import com.example.ui.components.subjectAccentColor
import com.example.ui.theme.FolioShape
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoEyebrowStyle
import com.example.ui.theme.SuccessEmerald

private data class BookstorePack(
    val id: String,
    val title: String,
    val subject: String,
    val contents: String,
    val sizeLabel: String,
    val sponsorTag: String
)

private val openAccessPacks = listOf(
    BookstorePack(
        id = "pack-chem",
        title = "Secondary Chemistry & Titration Folio",
        subject = "Chemistry",
        contents = "Acid-Base Equilibria textbook, stoichiometry drills & 3D lab manual",
        sizeLabel = "4.2 MB",
        sponsorTag = "FREE • COMMUNITY SPONSORED"
    ),
    BookstorePack(
        id = "pack-phys",
        title = "Practical Physics Without a Lab Pack",
        subject = "Physics",
        contents = "Wave Optics, Snell's Law diagrams & DC circuit problem workbook",
        sizeLabel = "3.8 MB",
        sponsorTag = "FREE • OFFLINE READY"
    ),
    BookstorePack(
        id = "pack-bio",
        title = "Cellular Biology & Public Health Kit",
        subject = "Biology",
        contents = "ATP synthesis, microbiology notes & camp sanitation guide",
        sizeLabel = "3.1 MB",
        sponsorTag = "FREE • OPEN ACCESS"
    ),
    BookstorePack(
        id = "pack-math",
        title = "Girls-in-STEM Exam Prep Bundle",
        subject = "Math",
        contents = "Secondary algebra, scholarship practice tests & study planner",
        sizeLabel = "2.6 MB",
        sponsorTag = "FREE • SCHOLARSHIP KIT"
    )
)

@Composable
fun CommunityScreen(
    posts: List<CommunityPostEntity>,
    isSyncing: Boolean,
    onSyncSupabase: () -> Unit,
    onPublishPost: (String, String, String, String) -> Unit,
    onUpvotePost: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onOpenLibrary: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var activeSubTab by remember { mutableIntStateOf(0) }
    var selectedCircle by remember { mutableStateOf("All") }
    var showNewPostDialog by remember { mutableStateOf(false) }

    var cartPackIds by remember { mutableStateOf(setOf<String>()) }
    var claimedPackIds by remember { mutableStateOf(setOf("pack-chem")) }
    var checkoutNotice by remember { mutableStateOf<String?>(null) }

    val filteredPosts = remember(posts, selectedCircle) {
        when (selectedCircle) {
            "All" -> posts
            "Peer-to-Peer" -> posts.filter {
                it.circleName == "Peer-to-Peer" ||
                    it.circleName == "Girls in STEM Circle" ||
                    it.circleName == "Offline Exam Prep" ||
                    it.authorRole.contains("Student", ignoreCase = true) ||
                    it.authorRole.contains("Peer", ignoreCase = true)
            }
            "Teacher → Peers" -> posts.filter {
                it.circleName == "Teacher → Peers" ||
                    it.authorRole.contains("Teacher", ignoreCase = true) ||
                    it.authorRole.contains("Mentor", ignoreCase = true)
            }
            "Teacher ↔ Teacher" -> posts.filter {
                it.circleName == "Teacher ↔ Teacher" ||
                    it.circleName == "Teacher Mentorship Hub" ||
                    it.authorRole.contains("Teacher", ignoreCase = true)
            }
            else -> posts.filter { it.circleName == selectedCircle }
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
        ) {
            AtlasPageHeader(
                eyebrow = "PILLAR 01 & 07 // SOCIAL COLLABORATIONS",
                title = "Community & Circles",
                subtitle = "Peer-to-peer study chats, teacher-to-student mentoring & teacher hubs",
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = LucideIcons.MessagesSquare,
                            contentDescription = "Community collaborations",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 6.dp).size(20.dp)
                        )
                        IconButton(onClick = onSyncSupabase, enabled = !isSyncing) {
                            Icon(Icons.Rounded.Sync, contentDescription = "Sync community messages")
                        }
                    }
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )

            TabRow(
                selectedTabIndex = activeSubTab,
                containerColor = Color.Transparent
            ) {
                Tab(
                    selected = activeSubTab == 0,
                    onClick = { activeSubTab = 0 },
                    text = { Text("Social Circles (${posts.size})") },
                    modifier = Modifier.testTag("tab_study_circles")
                )
                Tab(
                    selected = activeSubTab == 1,
                    onClick = { activeSubTab = 1 },
                    text = { Text("STEM Packs (${cartPackIds.size})") },
                    modifier = Modifier.testTag("tab_bookstore_catalog")
                )
            }

            if (activeSubTab == 1) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        FolioCard(
                            spineColor = MaterialTheme.colorScheme.secondary,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = LucideIcons.ShoppingCart,
                                            contentDescription = "Bookstore Bag",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column {
                                            Text(
                                                text = "ZERO-COST BOOKSTORE BAG",
                                                style = MonoEyebrowStyle,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "${cartPackIds.size} queued • ${claimedPackIds.size} offline packs owned",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                        }
                                    }
                                    Text(
                                        text = "$0.00",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SuccessEmerald
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LiquidGlassButton(
                                        text = if (cartPackIds.isEmpty()) "Select Packs Below" else "Claim ${cartPackIds.size} Free Pack(s)",
                                        icon = LucideIcons.ShoppingCart,
                                        enabled = cartPackIds.isNotEmpty(),
                                        onClick = {
                                            val count = cartPackIds.size
                                            claimedPackIds = claimedPackIds + cartPackIds
                                            cartPackIds = emptySet()
                                            checkoutNotice = "Added $count open-access STEM bundle(s) to your offline Library."
                                        },
                                        modifier = Modifier.weight(1f).testTag("claim_bookstore_bag_button")
                                    )
                                    LiquidGlassPill(
                                        text = "Library",
                                        icon = LucideIcons.LibraryBig,
                                        onClick = onOpenLibrary
                                    )
                                }
                                if (checkoutNotice != null) {
                                    Text(
                                        text = checkoutNotice!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SuccessEmerald,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    items(openAccessPacks, key = { it.id }) { pack ->
                        val subjColor = subjectAccentColor(pack.subject)
                        val inCart = pack.id in cartPackIds
                        val isClaimed = pack.id in claimedPackIds
                        FolioCard(spineColor = subjColor) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SubjectMonogramStamp(subject = pack.subject)
                                    Text(
                                        text = "${pack.sizeLabel} • ${pack.sponsorTag}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(text = pack.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = pack.contents,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    if (isClaimed) {
                                        LiquidGlassPill(
                                            text = "In Offline Library",
                                            icon = Icons.Rounded.CheckCircle,
                                            selected = true,
                                            accentColor = SuccessEmerald,
                                            onClick = onOpenLibrary
                                        )
                                    } else {
                                        LiquidGlassPill(
                                            text = if (inCart) "Added to Bag" else "Add Free Pack",
                                            icon = LucideIcons.ShoppingCart,
                                            selected = inCart,
                                            accentColor = subjColor,
                                            onClick = {
                                                cartPackIds = if (inCart) cartPackIds - pack.id else cartPackIds + pack.id
                                            },
                                            modifier = Modifier.testTag("add_pack_${pack.id}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Surface(
                            shape = FolioShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth().height(132.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_community_circle),
                                    contentDescription = "Community study table illustration",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, Color(0xCC0D2320))
                                            )
                                        )
                                        .padding(12.dp),
                                    contentAlignment = Alignment.BottomStart
                                ) {
                                    Text(
                                        text = "PEER COLLABORATION • GIRLS-IN-STEM & TEACHER HUB",
                                        style = MonoEyebrowStyle,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CurriculumRepository.studyCircles.forEach { circle ->
                                FolioCard(
                                    spineColor = if (circle.isGirlsInStem) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                    containerColor = if (circle.isGirlsInStem) {
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    modifier = Modifier.width(248.dp)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Text(circle.name, style = MaterialTheme.typography.titleSmall)
                                        }
                                        Text(circle.focus, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            text = "${circle.memberCount} LEARNERS • MENTOR ${circle.mentorName.uppercase()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "All",
                                "Peer-to-Peer",
                                "Teacher → Peers",
                                "Teacher ↔ Teacher",
                                "Girls in STEM Circle",
                                "Teacher Mentorship Hub",
                                "Offline Exam Prep"
                            ).forEach { circle ->
                                FilterChip(
                                    selected = selectedCircle == circle,
                                    onClick = { selectedCircle = circle },
                                    label = { Text(circle, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }

                    items(filteredPosts, key = { it.id }) { post ->
                        val subjColor = subjectAccentColor(post.subjectTag)
                        FolioCard(spineColor = subjColor) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SubjectMonogramStamp(subject = post.subjectTag)
                                    Text(
                                        text = "${post.authorName} • ${post.authorRole}".uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = post.circleName.uppercase(),
                                    style = MonoEyebrowStyle,
                                    color = subjColor
                                )
                                Text(text = post.title, style = MaterialTheme.typography.titleMedium)
                                Text(text = post.body, style = MaterialTheme.typography.bodyMedium)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(onClick = { onUpvotePost(post.id) }) {
                                        Icon(Icons.Rounded.ThumbUp, contentDescription = "Upvote", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("${post.upvotes} Helpful", fontWeight = FontWeight.SemiBold)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (post.syncedToSupabase) "SYNCED" else "QUEUED OFFLINE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        IconButton(onClick = { onToggleBookmark(post.id) }) {
                                            Icon(
                                                imageVector = if (post.isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                                contentDescription = "Bookmark study note"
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

        if (activeSubTab == 0) {
            LiquidGlassButton(
                text = "Start Discussion",
                icon = LucideIcons.MessagesSquare,
                tintColor = MaterialTheme.colorScheme.secondary,
                onClick = { showNewPostDialog = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp)
                    .testTag("new_community_post_fab")
            )
        }
    }

    if (showNewPostDialog) {
        NewCommunityPostDialog(
            onDismiss = { showNewPostDialog = false },
            onPublish = { circle, title, body, subject ->
                onPublishPost(circle, title, body, subject)
                showNewPostDialog = false
            }
        )
    }
}

@Composable
private fun NewCommunityPostDialog(
    onDismiss: () -> Unit,
    onPublish: (String, String, String, String) -> Unit
) {
    var circle by remember { mutableStateOf("Peer-to-Peer") }
    var subject by remember { mutableStateOf("Chemistry") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start Social Discussion") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "Peer-to-Peer",
                        "Teacher → Peers",
                        "Teacher ↔ Teacher",
                        "Girls in STEM Circle",
                        "Teacher Mentorship Hub",
                        "Offline Exam Prep"
                    ).forEach { c ->
                        FilterChip(
                            selected = circle == c,
                            onClick = { circle = c },
                            label = { Text(c, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Chemistry", "Physics", "Biology", "Math").forEach { s ->
                        FilterChip(
                            selected = subject == s,
                            onClick = { subject = s },
                            label = { Text(s, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Explanation, study tip, or question") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onPublish(circle, title, body, subject) },
                enabled = title.isNotBlank() && body.isNotBlank()
            ) {
                Text("Post")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
