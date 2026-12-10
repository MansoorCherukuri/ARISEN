package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class StudentProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Student",
    val email: String = "",
    val mobileNumber: String? = null,
    val ageOrDob: String? = null,
    val gender: String? = null,
    val educationalLevel: String = "Higher Secondary",
    val boardOrUniversity: String = "CBSE",
    val classOrCourse: String = "Class 12 MPC",
    val subjectCombination: String? = "Physics, Chemistry, Mathematics, Computer Science",
    val institution: String? = null,
    val stateName: String? = "Telangana",
    val district: String? = null,
    val city: String? = null,
    val preferredLanguage: String = "English",
    val learningPreference: String? = "Step-by-step & Visual",
    val academicInterests: String? = "STEM, AI & Competitive Prep",
    val careerInterests: String? = "Software & AI Engineering",
    val xpPoints: Long = 100L,
    val streakDays: Long = 1L,
    val onboardingDone: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "userId" to userId,
            "displayName" to displayName.take(80).ifBlank { "Student" },
            "email" to email.take(120),
            "mobileNumber" to mobileNumber?.take(20)?.takeIf { it.isNotBlank() },
            "ageOrDob" to ageOrDob?.take(30)?.takeIf { it.isNotBlank() },
            "gender" to gender?.take(30)?.takeIf { it.isNotBlank() },
            "educationalLevel" to educationalLevel.take(60).ifBlank { "Higher Secondary" },
            "boardOrUniversity" to boardOrUniversity.take(100).ifBlank { "CBSE" },
            "classOrCourse" to classOrCourse.take(80).ifBlank { "Class 12" },
            "subjectCombination" to subjectCombination?.take(200)?.takeIf { it.isNotBlank() },
            "institution" to institution?.take(150)?.takeIf { it.isNotBlank() },
            "stateName" to stateName?.take(60)?.takeIf { it.isNotBlank() },
            "district" to district?.take(60)?.takeIf { it.isNotBlank() },
            "city" to city?.take(60)?.takeIf { it.isNotBlank() },
            "preferredLanguage" to preferredLanguage.take(40).ifBlank { "English" },
            "learningPreference" to learningPreference?.take(80)?.takeIf { it.isNotBlank() },
            "academicInterests" to academicInterests?.take(300)?.takeIf { it.isNotBlank() },
            "careerInterests" to careerInterests?.take(300)?.takeIf { it.isNotBlank() },
            "xpPoints" to xpPoints.coerceAtLeast(0L),
            "streakDays" to streakDays.coerceAtLeast(0L),
            "onboardingDone" to onboardingDone,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class MentorConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mentorName: String = "Kael",
    val avatarId: String = "anime_tactician",
    val category: String = "Anime-Inspired",
    val visualMode: String = "Holographic",
    val outfitTheme: String = "Electric Indigo",
    val personality: String = "Analytical Teacher",
    val voiceStyle: String = "Calm & Clear",
    val voiceSpeed: Double = 1.0,
    val voicePitch: Double = 1.0,
    val teachingDepth: String = "Intermediate",
    val explanationLength: String = "Balanced",
    val examOriented: Boolean = true,
    val stepByStep: Boolean = true,
    val customGreeting: String? = "Let's conquer today's concepts step by step.",
    val languageCode: String? = "en-IN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "userId" to userId,
            "mentorName" to mentorName.take(40).ifBlank { "Kael" },
            "avatarId" to avatarId.take(50).ifBlank { "anime_tactician" },
            "category" to category.take(40).ifBlank { "Anime-Inspired" },
            "visualMode" to visualMode.take(40).ifBlank { "Holographic" },
            "outfitTheme" to outfitTheme.take(40).ifBlank { "Electric Indigo" },
            "personality" to personality.take(60).ifBlank { "Analytical Teacher" },
            "voiceStyle" to voiceStyle.take(40).ifBlank { "Calm & Clear" },
            "voiceSpeed" to voiceSpeed.coerceIn(0.5, 2.0),
            "voicePitch" to voicePitch.coerceIn(0.5, 2.0),
            "teachingDepth" to teachingDepth.take(40).ifBlank { "Intermediate" },
            "explanationLength" to explanationLength.take(40).ifBlank { "Balanced" },
            "examOriented" to examOriented,
            "stepByStep" to stepByStep,
            "customGreeting" to customGreeting?.take(200)?.takeIf { it.isNotBlank() },
            "languageCode" to languageCode?.take(20)?.takeIf { it.isNotBlank() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class StudyTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "General",
    val category: String = "ACADEMIC",
    val priority: String = "MEDIUM",
    val difficulty: String = "MEDIUM",
    val completed: Boolean = false,
    val xpReward: Long = 25L,
    val reminderEnabled: Boolean = true,
    val dueLabel: String? = "Today",
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "userId" to userId,
            "title" to title.take(150).ifBlank { "Study Session" },
            "subject" to subject.take(80).ifBlank { "General" },
            "category" to category.take(40).ifBlank { "ACADEMIC" },
            "priority" to priority.take(20).ifBlank { "MEDIUM" },
            "difficulty" to difficulty.take(20).ifBlank { "MEDIUM" },
            "completed" to completed,
            "xpReward" to xpReward.coerceIn(0L, 500L),
            "reminderEnabled" to reminderEnabled,
            "dueLabel" to dueLabel?.take(60)?.takeIf { it.isNotBlank() },
            "notes" to notes?.take(500)?.takeIf { it.isNotBlank() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class SavedArtifact(
    @DocumentId val id: String = "",
    val userId: String = "",
    val artifactType: String = "NOTE",
    val title: String = "",
    val subject: String = "General",
    val summary: String = "",
    val content: String = "",
    val marksTag: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "artifactType" to artifactType.take(40).ifBlank { "NOTE" },
        "title" to title.take(160).ifBlank { "Saved Study Note" },
        "subject" to subject.take(80).ifBlank { "General" },
        "summary" to summary.take(500).ifBlank { "ARISEN Study Artifact" },
        "content" to content.take(30000).ifBlank { "Empty content" },
        "marksTag" to marksTag.take(30),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class TopicProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val board: String = "CBSE",
    val subject: String = "Physics",
    val chapter: String = "",
    val completed: Boolean = false,
    val masteryScore: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "board" to board.take(80).ifBlank { "CBSE" },
        "subject" to subject.take(80).ifBlank { "Physics" },
        "chapter" to chapter.take(120).ifBlank { "Chapter 1" },
        "completed" to completed,
        "masteryScore" to masteryScore.coerceIn(0L, 100L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class TrackedJobNotice(
    @DocumentId val id: String = "",
    val userId: String = "",
    val companyOrDept: String = "",
    val postName: String = "",
    val sector: String = "Central Government",
    val qualifications: String = "UG, Freshers",
    val ageLimit: String? = null,
    val salary: String? = null,
    val vacancies: String? = null,
    val location: String = "India",
    val workMode: String = "Full-Time",
    val applicationFee: String? = null,
    val startDate: String? = null,
    val lastDate: String? = null,
    val deadlineEpochMs: Long = 0L,
    val selectionProcess: String? = null,
    val officialLink: String? = null,
    val sourceName: String = "User-Submitted Notice",
    val publishedDate: String? = null,
    val verificationStatus: String = "UNVERIFIED_USER_INPUT",
    val stage: String = "SAVED",
    val bookmarked: Boolean = true,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun isExpiredAt(nowEpochMs: Long): Boolean =
        deadlineEpochMs > 0L && deadlineEpochMs < nowEpochMs

    fun toCreateMap(): Map<String, Any> {
        val normalizedStatus = if (verificationStatus == "OFFICIAL_PORTAL") {
            "OFFICIAL_PORTAL"
        } else {
            "UNVERIFIED_USER_INPUT"
        }
        val normalizedStage = if (stage in setOf("SAVED", "APPLIED", "SHORTLISTED", "INTERVIEW", "OFFER", "ARCHIVED")) {
            stage
        } else {
            "SAVED"
        }
        val raw = mapOf<String, Any?>(
            "userId" to userId,
            "companyOrDept" to companyOrDept.take(120).ifBlank { "Unspecified Organization" },
            "postName" to postName.take(120).ifBlank { "Job Role / Notice" },
            "sector" to sector.take(50).ifBlank { "Central Government" },
            "qualifications" to qualifications.take(200).ifBlank { "Refer official notice" },
            "ageLimit" to ageLimit?.take(80)?.takeIf { it.isNotBlank() },
            "salary" to salary?.take(100)?.takeIf { it.isNotBlank() },
            "vacancies" to vacancies?.take(80)?.takeIf { it.isNotBlank() },
            "location" to location.take(120).ifBlank { "India" },
            "workMode" to workMode.take(40).ifBlank { "Full-Time" },
            "applicationFee" to applicationFee?.take(80)?.takeIf { it.isNotBlank() },
            "startDate" to startDate?.take(40)?.takeIf { it.isNotBlank() },
            "lastDate" to lastDate?.take(40)?.takeIf { it.isNotBlank() },
            "deadlineEpochMs" to deadlineEpochMs.coerceIn(0L, 4102444800000L),
            "selectionProcess" to selectionProcess?.take(300)?.takeIf { it.isNotBlank() },
            "officialLink" to officialLink?.take(300)?.takeIf { it.isNotBlank() },
            "sourceName" to sourceName.take(120).ifBlank { "User-Submitted Notice" },
            "publishedDate" to publishedDate?.take(40)?.takeIf { it.isNotBlank() },
            "verificationStatus" to normalizedStatus,
            "stage" to normalizedStage,
            "bookmarked" to bookmarked,
            "notes" to notes?.take(1000)?.takeIf { it.isNotBlank() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class EmploymentAlertConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val educationTier: String = "UG",
    val experienceLevel: String = "Freshers",
    val skills: String? = "",
    val preferredSectors: String? = "Central Government, MNC, Startup",
    val preferredLocations: String? = "India / Remote",
    val workModes: String? = "Full-Time, Remote / WFH",
    val careerGoal: String? = "",
    val preferredLanguage: String = "English",
    val inclusionFocus: String? = "General",
    val dailyAlertsEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "userId" to userId,
            "educationTier" to educationTier.take(60).ifBlank { "UG" },
            "experienceLevel" to experienceLevel.take(60).ifBlank { "Freshers" },
            "skills" to skills?.take(400)?.takeIf { it.isNotBlank() },
            "preferredSectors" to preferredSectors?.take(300)?.takeIf { it.isNotBlank() },
            "preferredLocations" to preferredLocations?.take(200)?.takeIf { it.isNotBlank() },
            "workModes" to workModes?.take(150)?.takeIf { it.isNotBlank() },
            "careerGoal" to careerGoal?.take(250)?.takeIf { it.isNotBlank() },
            "preferredLanguage" to preferredLanguage.take(40).ifBlank { "English" },
            "inclusionFocus" to inclusionFocus?.take(150)?.takeIf { it.isNotBlank() },
            "dailyAlertsEnabled" to dailyAlertsEnabled,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

