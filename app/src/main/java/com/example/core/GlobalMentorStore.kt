package com.example.core

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.compositionLocalOf
import com.example.data.MentorConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Single centralized in-process Global Mentor State + offline cache shared across all
 * screens, ViewModels, AI prompt builders, and voice output controllers.
 */
object GlobalMentorStore {
    private const val PREFS_NAME = "ai_block_mentor_prefs"

    private val _activeConfig = MutableStateFlow(MentorConfig())
    val activeConfig: StateFlow<MentorConfig> = _activeConfig.asStateFlow()

    private val memoryCache = java.util.concurrent.ConcurrentHashMap<String, MentorConfig>()
    private val pendingSyncCache = java.util.concurrent.ConcurrentHashMap<String, Boolean>()

    @Volatile
    private var pendingLocalSyncUserId: String? = null

    private fun prefs(context: Context?): SharedPreferences? =
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun peekCached(userId: String): MentorConfig? {
        if (userId.isBlank()) return null
        return memoryCache[userId]
    }

    fun loadCached(context: Context?, userId: String): MentorConfig? {
        if (userId.isBlank()) return null
        memoryCache[userId]?.let { cached ->
            _activeConfig.value = cached
            return cached
        }
        val p = prefs(context) ?: return null
        val keyPrefix = "mentor_${userId}_"
        val pending = p.getBoolean("${keyPrefix}pendingSync", false)
        pendingSyncCache[userId] = pending
        if (pending) pendingLocalSyncUserId = userId
        val avatarId = p.getString("${keyPrefix}avatarId", null) ?: return null
        val loaded = MentorConfig(
            userId = userId,
            mentorName = p.getString("${keyPrefix}mentorName", "Kael") ?: "Kael",
            avatarId = avatarId,
            category = p.getString("${keyPrefix}category", "Anime-Inspired") ?: "Anime-Inspired",
            visualMode = p.getString("${keyPrefix}visualMode", "Holographic Aura") ?: "Holographic Aura",
            outfitTheme = p.getString("${keyPrefix}outfitTheme", "Electric Indigo") ?: "Electric Indigo",
            personality = p.getString("${keyPrefix}personality", "Analytical Teacher") ?: "Analytical Teacher",
            voiceStyle = p.getString("${keyPrefix}voiceStyle", "Calm & Clear") ?: "Calm & Clear",
            voiceSpeed = p.getFloat("${keyPrefix}voiceSpeed", 1.0f).toDouble(),
            voicePitch = p.getFloat("${keyPrefix}voicePitch", 1.0f).toDouble(),
            teachingDepth = p.getString("${keyPrefix}teachingDepth", "Intermediate") ?: "Intermediate",
            explanationLength = p.getString("${keyPrefix}explanationLength", "Balanced") ?: "Balanced",
            examOriented = p.getBoolean("${keyPrefix}examOriented", true),
            stepByStep = p.getBoolean("${keyPrefix}stepByStep", true),
            customGreeting = p.getString("${keyPrefix}customGreeting", null),
            languageCode = p.getString("${keyPrefix}languageCode", "en-IN"),
        )
        memoryCache[userId] = loaded
        _activeConfig.value = loaded
        return loaded
    }

    fun saveCached(context: Context?, userId: String, config: MentorConfig, pendingSync: Boolean = false) {
        if (userId.isBlank()) return
        val clean = config.copy(userId = userId)
        memoryCache[userId] = clean
        pendingSyncCache[userId] = pendingSync
        _activeConfig.value = clean
        if (pendingSync) {
            pendingLocalSyncUserId = userId
        }
        val p = prefs(context) ?: return
        val keyPrefix = "mentor_${userId}_"
        p.edit()
            .putString("${keyPrefix}mentorName", clean.mentorName)
            .putString("${keyPrefix}avatarId", clean.avatarId)
            .putString("${keyPrefix}category", clean.category)
            .putString("${keyPrefix}visualMode", clean.visualMode)
            .putString("${keyPrefix}outfitTheme", clean.outfitTheme)
            .putString("${keyPrefix}personality", clean.personality)
            .putString("${keyPrefix}voiceStyle", clean.voiceStyle)
            .putFloat("${keyPrefix}voiceSpeed", clean.voiceSpeed.toFloat())
            .putFloat("${keyPrefix}voicePitch", clean.voicePitch.toFloat())
            .putString("${keyPrefix}teachingDepth", clean.teachingDepth)
            .putString("${keyPrefix}explanationLength", clean.explanationLength)
            .putBoolean("${keyPrefix}examOriented", clean.examOriented)
            .putBoolean("${keyPrefix}stepByStep", clean.stepByStep)
            .putString("${keyPrefix}customGreeting", clean.customGreeting)
            .putString("${keyPrefix}languageCode", clean.languageCode)
            .putBoolean("${keyPrefix}pendingSync", pendingSync)
            .apply()
    }

    fun markCloudSynced(context: Context?, userId: String) {
        if (pendingLocalSyncUserId == userId) {
            pendingLocalSyncUserId = null
        }
        pendingSyncCache[userId] = false
        prefs(context)?.edit()?.putBoolean("mentor_${userId}_pendingSync", false)?.apply()
    }

    fun hasPendingLocalSync(context: Context?, userId: String): Boolean {
        if (pendingLocalSyncUserId == userId) return true
        pendingSyncCache[userId]?.let { return it }
        val pending = prefs(context)?.getBoolean("mentor_${userId}_pendingSync", false) == true
        pendingSyncCache[userId] = pending
        return pending
    }

    fun setActive(config: MentorConfig) {
        if (config.userId.isNotBlank()) {
            memoryCache[config.userId] = config
        }
        _activeConfig.value = config
    }
}

val LocalMentorConfig = compositionLocalOf { MentorConfig() }

object MentorPromptBuilder {
    fun buildSystemInstruction(
        mentorConfig: MentorConfig,
        roleContext: String = "ARISEN Educational Mentor",
    ): String {
        val lang = mentorConfig.languageCode?.takeIf { it.isNotBlank() } ?: "en-IN"
        return """
            You are ${mentorConfig.mentorName}, acting as $roleContext.
            Avatar Persona Category: ${mentorConfig.category}.
            Personality Style: ${mentorConfig.personality} (strictly adopt this communication tone, warmth, humor/discipline, and style in every answer).
            Teaching Depth: ${mentorConfig.teachingDepth}.
            Explanation Length: ${mentorConfig.explanationLength}.
            Preferred Language / Locale Code: $lang (if non-English regional code like te-IN, hi-IN, ta-IN, etc., explain clearly in that language or clear bilingual terms matching the student's preference).
            Exam-Oriented Marking Focus: ${mentorConfig.examOriented}.
            Step-by-Step Explanations: ${mentorConfig.stepByStep}.
            Voice Tone Profile: ${mentorConfig.voiceStyle}.
            Maintain ${mentorConfig.mentorName}'s consistent voice and teaching personality while keeping every scientific fact, formula, derivation, and syllabus reference 100% accurate.
        """.trimIndent()
    }
}

fun MentorConfig.sameContentAs(other: MentorConfig): Boolean =
    userId == other.userId &&
        mentorName == other.mentorName &&
        avatarId == other.avatarId &&
        category == other.category &&
        visualMode == other.visualMode &&
        outfitTheme == other.outfitTheme &&
        personality == other.personality &&
        voiceStyle == other.voiceStyle &&
        voiceSpeed == other.voiceSpeed &&
        voicePitch == other.voicePitch &&
        teachingDepth == other.teachingDepth &&
        explanationLength == other.explanationLength &&
        examOriented == other.examOriented &&
        stepByStep == other.stepByStep &&
        (customGreeting ?: "") == (other.customGreeting ?: "") &&
        (languageCode ?: "en-IN") == (other.languageCode ?: "en-IN")
