package com.example.data

import android.content.Context
import com.example.R
import com.example.model.Announcement
import com.example.model.AnnouncementKind
import com.example.model.CollabEvent
import com.example.model.CreatorProfile
import com.example.model.GameConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<CreatorProfile?> = flow {
        val path = "profiles/$userId"
        emitAll(
            db.collection("profiles").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        CreatorProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun getOrCreateProfile(userId: String, preferredName: String): Result<CreatorProfile> {
        val path = "profiles/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("profiles").document(userId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(
                    CreatorProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existing != null) return Result.success(existing)
            }
            val cleanName = preferredName
                .replace(Regex("[^a-zA-Z0-9 _-]"), "")
                .trim()
                .ifBlank { "Creator_${userId.take(4)}" }
                .take(24)
            val initial = CreatorProfile(
                userId = uid,
                creatorName = cleanName,
                dailyKey = GameConfig.utcDayKey()
            )
            docRef.set(initial.toCreateMap(uid)).await()
            val createdSnap = docRef.get().await()
            val created = createdSnap.toObject(
                CreatorProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: initial
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProfile(profile: CreatorProfile): Result<Unit> {
        var path = "profiles/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            path = "profiles/$uid"
            db.collection("profiles").document(uid)
                .update(profile.toOwnerUpdateMap())
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeTopSubscribers(): Flow<List<CreatorProfile>> = flow {
        val path = "profiles"
        emitAll(
            db.collection("profiles")
                .orderBy("subscribers", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CreatorProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser != null) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTopCash(): Flow<List<CreatorProfile>> = flow {
        val path = "profiles"
        emitAll(
            db.collection("profiles")
                .orderBy("cash", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CreatorProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser != null) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAnnouncements(): Flow<List<Announcement>> = flow {
        val path = "announcements"
        emitAll(
            db.collection("announcements")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        Announcement::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser != null) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyCollabs(userId: String): Flow<List<CollabEvent>> = flow {
        val path = "collabs"
        emitAll(
            db.collection("collabs")
                .whereEqualTo("guestUserId", userId)
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CollabEvent::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun hasLikedStudio(targetUserId: String): Result<Boolean> {
        var path = "profiles/$targetUserId/likes"
        return try {
            val uid = requireUserId()
            if (uid == targetUserId) return Result.success(false)
            path = "profiles/$targetUserId/likes/$uid"
            val snap = db.collection("profiles").document(targetUserId)
                .collection("likes").document(uid)
                .get().await()
            Result.success(snap.exists())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically creates /profiles/{targetUserId}/likes/{likerUid} AND increments
     * likesReceived by +1 on /profiles/{targetUserId} to satisfy firestore.rules existsAfter().
     */
    suspend fun likeStudioAtomically(targetUserId: String): Result<Unit> {
        var path = "profiles/$targetUserId"
        return try {
            val uid = requireUserId()
            require(targetUserId.isNotBlank() && targetUserId != uid) {
                "Cannot like your own studio"
            }
            val targetRef = db.collection("profiles").document(targetUserId)
            val likeRef = targetRef.collection("likes").document(uid)
            path = likeRef.path
            val batch = db.batch()
            batch.set(
                likeRef,
                mapOf(
                    "likerUserId" to uid,
                    "targetUserId" to targetUserId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                targetRef,
                mapOf(
                    "likesReceived" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordCollab(
        guestName: String,
        hostUserId: String,
        hostName: String,
        viewsBonus: Long
    ): Result<Unit> {
        var path = "collabs"
        return try {
            val uid = requireUserId()
            require(hostUserId.isNotBlank() && hostUserId != uid) {
                "Cannot collab with your own studio"
            }
            val docRef = db.collection("collabs").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "guestUserId" to uid,
                    "guestName" to guestName.trim().ifBlank { "Creator" }.take(30),
                    "hostUserId" to hostUserId,
                    "hostName" to hostName.trim().ifBlank { "Creator" }.take(30),
                    "viewsBonus" to viewsBonus.coerceIn(0L, 100_000_000_000L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishAnnouncement(
        creatorName: String,
        kind: AnnouncementKind,
        subscribers: Long
    ): Result<Unit> {
        var path = "announcements"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("announcements").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "creatorName" to creatorName.trim().ifBlank { "Creator" }.take(30),
                    "kind" to kind.name,
                    "subscribers" to subscribers.coerceIn(0L, 100_000_000_000L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
