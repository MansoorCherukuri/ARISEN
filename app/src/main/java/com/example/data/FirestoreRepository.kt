package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun handleStreamError(error: Throwable, op: OperationType, path: String, uid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    fun observeProfile(userId: String): Flow<StudentProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            StudentProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else {
                        null
                    }
                }
                .catch { error -> handleStreamError(error, OperationType.GET, path, userId) }
        )
    }

    suspend fun ensureDefaultProfile(userId: String, displayName: String, email: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val initial = StudentProfile(
                    userId = uid,
                    displayName = displayName.ifBlank { "ARISEN Scholar" }.take(80),
                    email = email.take(120),
                )
                docRef.set(initial.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProfile(profile: StudentProfile): Result<Unit> {
        val path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            check(uid == profile.userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
            val exists = docRef.get().await().exists()
            if (!exists) {
                docRef.set(profile.copy(userId = uid).toCreateMap()).await()
            } else {
                val updates = mapOf<String, Any?>(
                    "displayName" to profile.displayName.take(80).ifBlank { "Student" },
                    "email" to profile.email.take(120),
                    "mobileNumber" to profile.mobileNumber?.take(20)?.takeIf { it.isNotBlank() },
                    "ageOrDob" to profile.ageOrDob?.take(30)?.takeIf { it.isNotBlank() },
                    "gender" to profile.gender?.take(30)?.takeIf { it.isNotBlank() },
                    "educationalLevel" to profile.educationalLevel.take(60).ifBlank { "Higher Secondary" },
                    "boardOrUniversity" to profile.boardOrUniversity.take(100).ifBlank { "CBSE" },
                    "classOrCourse" to profile.classOrCourse.take(80).ifBlank { "Class 12" },
                    "subjectCombination" to profile.subjectCombination?.take(200)?.takeIf { it.isNotBlank() },
                    "institution" to profile.institution?.take(150)?.takeIf { it.isNotBlank() },
                    "stateName" to profile.stateName?.take(60)?.takeIf { it.isNotBlank() },
                    "district" to profile.district?.take(60)?.takeIf { it.isNotBlank() },
                    "city" to profile.city?.take(60)?.takeIf { it.isNotBlank() },
                    "preferredLanguage" to profile.preferredLanguage.take(40).ifBlank { "English" },
                    "learningPreference" to profile.learningPreference?.take(80)?.takeIf { it.isNotBlank() },
                    "academicInterests" to profile.academicInterests?.take(300)?.takeIf { it.isNotBlank() },
                    "careerInterests" to profile.careerInterests?.take(300)?.takeIf { it.isNotBlank() },
                    "onboardingDone" to profile.onboardingDone,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                @Suppress("UNCHECKED_CAST")
                docRef.update(updates as Map<String, Any>).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun awardXp(userId: String, xpDelta: Long): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            if (xpDelta <= 0L) return Result.success(Unit)
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "xpPoints" to FieldValue.increment(xpDelta),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeMentorConfig(userId: String): Flow<MentorConfig?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/mentorConfig/active"
        emitAll(
            db.collection("users").document(userId)
                .collection("mentorConfig").document("active")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            MentorConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else {
                        null
                    }
                }
                .catch { error -> handleStreamError(error, OperationType.GET, path, userId) }
        )
    }

    suspend fun saveMentorConfig(config: MentorConfig): Result<Unit> {
        val path = "users/${config.userId}/mentorConfig/active"
        return try {
            val uid = requireUserId()
            check(uid == config.userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
                .collection("mentorConfig").document("active")
            val exists = docRef.get().await().exists()
            if (!exists) {
                docRef.set(config.copy(userId = uid).toCreateMap()).await()
            } else {
                val updates = mapOf<String, Any?>(
                    "mentorName" to config.mentorName.take(40).ifBlank { "Kael" },
                    "avatarId" to config.avatarId.take(50).ifBlank { "anime_tactician" },
                    "category" to config.category.take(40).ifBlank { "Anime-Inspired" },
                    "visualMode" to config.visualMode.take(40).ifBlank { "Holographic" },
                    "outfitTheme" to config.outfitTheme.take(40).ifBlank { "Electric Indigo" },
                    "personality" to config.personality.take(60).ifBlank { "Analytical Teacher" },
                    "voiceStyle" to config.voiceStyle.take(40).ifBlank { "Calm & Clear" },
                    "voiceSpeed" to config.voiceSpeed.coerceIn(0.5, 2.0),
                    "voicePitch" to config.voicePitch.coerceIn(0.5, 2.0),
                    "teachingDepth" to config.teachingDepth.take(40).ifBlank { "Intermediate" },
                    "explanationLength" to config.explanationLength.take(40).ifBlank { "Balanced" },
                    "examOriented" to config.examOriented,
                    "stepByStep" to config.stepByStep,
                    "customGreeting" to config.customGreeting?.take(200)?.takeIf { it.isNotBlank() },
                    "languageCode" to config.languageCode?.take(20)?.takeIf { it.isNotBlank() },
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                @Suppress("UNCHECKED_CAST")
                docRef.update(updates as Map<String, Any>).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeTasks(userId: String): Flow<List<StudyTask>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/tasks"
        emitAll(
            db.collection("users").document(userId).collection("tasks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudyTask::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedBy { it.completed }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    suspend fun addTask(task: StudyTask): Result<Unit> {
        val path = "users/${task.userId}/tasks"
        return try {
            val uid = requireUserId()
            check(uid == task.userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid).collection("tasks").document()
            docRef.set(task.copy(userId = uid).toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTaskCompleted(userId: String, task: StudyTask): Result<Unit> {
        val path = "users/$userId/tasks/${task.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(task.id.isNotBlank()) { "Task ID must not be blank" }
            val nextCompleted = !task.completed
            db.collection("users").document(uid)
                .collection("tasks").document(task.id)
                .update(
                    mapOf(
                        "completed" to nextCompleted,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            if (nextCompleted && task.xpReward > 0L) {
                awardXp(uid, task.xpReward)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(userId: String, taskId: String): Result<Unit> {
        val path = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(taskId.isNotBlank()) { "Task ID must not be blank" }
            db.collection("users").document(uid).collection("tasks").document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeSavedArtifacts(userId: String): Flow<List<SavedArtifact>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/savedArtifacts"
        emitAll(
            db.collection("users").document(userId).collection("savedArtifacts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedArtifact::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    suspend fun saveArtifact(artifact: SavedArtifact): Result<Unit> {
        val path = "users/${artifact.userId}/savedArtifacts"
        return try {
            val uid = requireUserId()
            check(uid == artifact.userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid).collection("savedArtifacts").document()
            docRef.set(artifact.copy(userId = uid).toCreateMap()).await()
            awardXp(uid, 20L)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteArtifact(userId: String, artifactId: String): Result<Unit> {
        val path = "users/$userId/savedArtifacts/$artifactId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(artifactId.isNotBlank()) { "Artifact ID must not be blank" }
            db.collection("users").document(uid).collection("savedArtifacts").document(artifactId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeSyllabusProgress(userId: String): Flow<List<TopicProgress>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/syllabusProgress"
        emitAll(
            db.collection("users").document(userId).collection("syllabusProgress")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TopicProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    suspend fun upsertTopicProgress(
        topicDocId: String,
        progress: TopicProgress,
    ): Result<Unit> {
        val safeDocId = topicDocId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        val path = "users/${progress.userId}/syllabusProgress/$safeDocId"
        return try {
            val uid = requireUserId()
            check(uid == progress.userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
                .collection("syllabusProgress").document(safeDocId)
            val exists = docRef.get().await().exists()
            if (!exists) {
                docRef.set(progress.copy(userId = uid).toCreateMap()).await()
            } else {
                docRef.update(
                    mapOf(
                        "completed" to progress.completed,
                        "masteryScore" to progress.masteryScore.coerceIn(0L, 100L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            if (progress.completed) {
                awardXp(uid, 15L)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeEmploymentNotices(userId: String): Flow<List<TrackedJobNotice>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/employmentNotices"
        emitAll(
            db.collection("users").document(userId).collection("employmentNotices")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TrackedJobNotice::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    suspend fun saveEmploymentNotice(notice: TrackedJobNotice): Result<Unit> {
        val path = "users/${notice.userId}/employmentNotices"
        return try {
            val uid = requireUserId()
            check(uid == notice.userId) { "Signed-in user mismatch" }
            val col = db.collection("users").document(uid).collection("employmentNotices")
            if (notice.id.isBlank()) {
                col.document().set(notice.copy(userId = uid).toCreateMap()).await()
            } else {
                val docRef = col.document(notice.id)
                val exists = docRef.get().await().exists()
                if (!exists) {
                    docRef.set(notice.copy(userId = uid).toCreateMap()).await()
                } else {
                    val updates = notice.copy(userId = uid).toCreateMap().toMutableMap().apply {
                        remove("userId")
                        remove("createdAt")
                    }
                    docRef.update(updates).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateEmploymentNoticeStage(userId: String, noticeId: String, stage: String): Result<Unit> {
        val path = "users/$userId/employmentNotices/$noticeId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(noticeId.isNotBlank()) { "Notice ID must not be blank" }
            db.collection("users").document(uid).collection("employmentNotices").document(noticeId)
                .update(
                    mapOf(
                        "stage" to stage,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleNoticeBookmark(userId: String, notice: TrackedJobNotice): Result<Unit> {
        val path = "users/$userId/employmentNotices/${notice.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(notice.id.isNotBlank()) { "Notice ID must not be blank" }
            db.collection("users").document(uid).collection("employmentNotices").document(notice.id)
                .update(
                    mapOf(
                        "bookmarked" to !notice.bookmarked,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteEmploymentNotice(userId: String, noticeId: String): Result<Unit> {
        val path = "users/$userId/employmentNotices/$noticeId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(noticeId.isNotBlank()) { "Notice ID must not be blank" }
            db.collection("users").document(uid).collection("employmentNotices").document(noticeId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeEmploymentPrefs(userId: String): Flow<EmploymentAlertConfig?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/employmentPrefs/active"
        emitAll(
            db.collection("users").document(userId).collection("employmentPrefs").document("active")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            EmploymentAlertConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else {
                        null
                    }
                }
                .catch { error -> handleStreamError(error, OperationType.GET, path, userId) }
        )
    }

    suspend fun saveEmploymentPrefs(config: EmploymentAlertConfig): Result<Unit> {
        val path = "users/${config.userId}/employmentPrefs/active"
        return try {
            val uid = requireUserId()
            check(uid == config.userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid).collection("employmentPrefs").document("active")
            val exists = docRef.get().await().exists()
            if (!exists) {
                docRef.set(config.copy(userId = uid).toCreateMap()).await()
            } else {
                val updates = mapOf<String, Any?>(
                    "educationTier" to config.educationTier.take(60).ifBlank { "UG" },
                    "experienceLevel" to config.experienceLevel.take(60).ifBlank { "Freshers" },
                    "skills" to config.skills?.take(400)?.takeIf { it.isNotBlank() },
                    "preferredSectors" to config.preferredSectors?.take(300)?.takeIf { it.isNotBlank() },
                    "preferredLocations" to config.preferredLocations?.take(200)?.takeIf { it.isNotBlank() },
                    "workModes" to config.workModes?.take(150)?.takeIf { it.isNotBlank() },
                    "careerGoal" to config.careerGoal?.take(250)?.takeIf { it.isNotBlank() },
                    "preferredLanguage" to config.preferredLanguage.take(40).ifBlank { "English" },
                    "inclusionFocus" to config.inclusionFocus?.take(150)?.takeIf { it.isNotBlank() },
                    "dailyAlertsEnabled" to config.dailyAlertsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                @Suppress("UNCHECKED_CAST")
                docRef.update(updates as Map<String, Any>).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
