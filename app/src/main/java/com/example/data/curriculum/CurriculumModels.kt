package com.example.data.curriculum

import com.example.data.local.CommunityPostEntity

data class TextbookChapter(
    val id: String,
    val number: Int,
    val title: String,
    val readingMinutes: Int,
    val textbookProse: String,
    val warmNarration: String,
    val complexConceptTitle: String,
    val visualizationPrompt: String,
    val diagramType: String,
    val keyEquation: String,
    val keyLabels: List<String>
)

data class Textbook(
    val id: String,
    val subject: String,
    val title: String,
    val gradeLevel: String,
    val summary: String,
    val chapters: List<TextbookChapter>,
    val isGirlsStemSpotlight: Boolean = false
)

data class QuizQuestion(
    val id: String,
    val subject: String,
    val topic: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class StudyCircle(
    val name: String,
    val focus: String,
    val memberCount: Int,
    val mentorName: String,
    val isGirlsInStem: Boolean = false
)

data class EbookChapterContent(
    val title: String,
    val body: String,
    val imagePath: String? = null
)

object CurriculumSamples {
    fun initialCommunityPosts(now: Long): List<CommunityPostEntity> = listOf(
        CommunityPostEntity(
            id = "seed-post-1",
            circleName = "Girls in STEM Circle",
            authorName = "Amina K.",
            authorRole = "Peer Mentor",
            title = "How I mastered Acid-Base Titration without a school lab",
            body = "Using the Virtual 3D Titration Bench, try adding NaOH slowly around 20 mL and watch the pH curve jump steeply at the equivalence point. Remember M1*V1 = M2*V2 when stoichiometry is 1:1!",
            subjectTag = "Chemistry",
            upvotes = 24,
            createdEpoch = now - 7_200_000L,
            syncedToSupabase = true
        ),
        CommunityPostEntity(
            id = "seed-post-2",
            circleName = "Teacher Mentorship Hub",
            authorName = "Mr. Ochieng",
            authorRole = "Science Teacher",
            title = "Zero-loss revision guide for Secondary Optics & Snell's Law",
            body = "When teaching large classes, ask students to sketch the normal line perpendicular to the prism face first. Every angle in n1*sin(theta1) = n2*sin(theta2) is measured from that normal, never from the glass surface.",
            subjectTag = "Physics",
            upvotes = 31,
            createdEpoch = now - 18_000_000L,
            syncedToSupabase = true
        ),
        CommunityPostEntity(
            id = "seed-post-3",
            circleName = "Offline Exam Prep",
            authorName = "Daniel M.",
            authorRole = "Student",
            title = "Converted our PDF Biology notes into EPUB + Audiobook",
            body = "Converted a 12-page handout into EPUB in the Library tab and listened to the ATP cellular respiration narration with TTS while walking home. Zero data needed once saved!",
            subjectTag = "Biology",
            upvotes = 19,
            createdEpoch = now - 43_200_000L,
            syncedToSupabase = true
        )
    )
}
