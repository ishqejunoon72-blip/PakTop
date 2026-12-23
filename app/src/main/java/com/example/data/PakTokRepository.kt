package com.example.data

import android.content.Context
import com.example.R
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

class PakTokRepository(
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

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observePublicVideos(activeUid: String): Flow<List<VideoPost>> = flow {
        val path = "videos"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", Visibility.PUBLIC.wireValue)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VideoPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == activeUid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyVideos(userId: String): Flow<List<VideoPost>> = flow {
        val path = "videos"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VideoPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLikedVideoIds(userId: String): Flow<Set<String>> = flow {
        val path = "users/$userId/likes"
        emitAll(
            db.collection("users").document(userId).collection("likes")
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFollowedCreators(userId: String): Flow<Map<String, UserFollow>> = flow {
        val path = "users/$userId/follows"
        emitAll(
            db.collection("users").document(userId).collection("follows")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserFollow::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).associateBy { it.creatorKey.ifBlank { it.id } }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllPublicComments(activeUid: String): Flow<List<VideoComment>> = flow {
        val path = "comments"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", Visibility.PUBLIC.wireValue)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VideoComment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == activeUid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCommentsForVideo(videoId: String, activeUid: String): Flow<List<VideoComment>> = flow {
        val path = "comments"
        emitAll(
            db.collection(path)
                .whereEqualTo("videoId", videoId)
                .whereEqualTo("visibility", Visibility.PUBLIC.wireValue)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VideoComment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == activeUid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String?,
        email: String?,
        photoUrl: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayName?.trim()?.take(60).orEmpty().ifBlank { "PakTok Creator" }
                val baseHandle = email?.substringBefore("@") ?: safeName.replace(" ", "_")
                val safeHandle = sanitizeHandle(baseHandle)
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "handle" to safeHandle,
                    "bio" to "Creating moments on PakTok",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val safeAvatar = photoUrl?.trim()?.take(500).orEmpty()
                if (safeAvatar.isNotEmpty()) {
                    payload["avatarUrl"] = safeAvatar
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        handle: String,
        bio: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(60)
            val cleanHandle = sanitizeHandle(handle)
            val cleanBio = bio.trim().take(160)
            require(cleanName.isNotEmpty()) { "Display name cannot be empty." }
            require(cleanHandle.length in 2..40) { "Handle must be between 2 and 40 characters." }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "handle" to cleanHandle,
                    "bio" to cleanBio,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createVideoPost(
        creatorName: String,
        creatorHandle: String,
        creatorAvatarKey: String?,
        caption: String,
        soundTitle: String,
        locationTag: String?,
        mediaType: MediaType,
        mediaRef: String,
        visibility: Visibility
    ): Result<String> {
        var docPath = "videos"
        return try {
            val uid = requireUserId()
            val cleanName = creatorName.trim().take(60).ifBlank { "PakTok Creator" }
            val cleanHandle = sanitizeHandle(creatorHandle)
            val cleanCaption = caption.trim().take(300)
            val cleanSound = soundTitle.trim().take(100).ifBlank { "Original sound · $cleanName" }
            val cleanMediaRef = mediaRef.trim().take(1000)
            require(cleanCaption.isNotEmpty()) { "Please add a caption before publishing." }
            require(cleanMediaRef.isNotEmpty()) { "Please choose a video or visual backdrop." }

            val docRef = db.collection("videos").document()
            docPath = docRef.path
            val payload = mapOf<String, Any?>(
                "ownerId" to uid,
                "creatorName" to cleanName,
                "creatorHandle" to cleanHandle,
                "creatorAvatarKey" to creatorAvatarKey?.trim()?.take(500)?.ifBlank { null },
                "caption" to cleanCaption,
                "soundTitle" to cleanSound,
                "locationTag" to locationTag?.trim()?.take(60)?.ifBlank { null },
                "mediaType" to mediaType.wireValue,
                "mediaRef" to cleanMediaRef,
                "visibility" to visibility.wireValue,
                "likeCount" to 0L,
                "commentCount" to 0L,
                "shareCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteVideoPost(videoId: String): Result<Unit> {
        val docPath = "videos/$videoId"
        return try {
            requireUserId()
            require(videoId.isNotBlank()) { "Video ID must not be blank." }
            db.collection("videos").document(videoId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(video: FeedVideo, currentlyLiked: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/likes/${video.id}"
        return try {
            val uid = requireUserId()
            val safeVideoId = sanitizeFirestoreId(video.id)
            val likeRef = db.collection("users").document(uid).collection("likes").document(safeVideoId)
            docPath = likeRef.path

            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(likeRef)
                if (!video.isShowcase && video.visibility == Visibility.PUBLIC && video.likeCount > 0L) {
                    val videoRef = db.collection("videos").document(video.id)
                    batch.update(
                        videoRef,
                        mapOf(
                            "likeCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "userId" to uid,
                        "videoId" to safeVideoId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                if (!video.isShowcase && video.visibility == Visibility.PUBLIC) {
                    val videoRef = db.collection("videos").document(video.id)
                    batch.update(
                        videoRef,
                        mapOf(
                            "likeCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleFollow(
        creatorKeyRaw: String,
        creatorName: String,
        currentlyFollowing: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/follows/$creatorKeyRaw"
        return try {
            val uid = requireUserId()
            val safeKey = sanitizeFirestoreId(creatorKeyRaw)
            val safeName = creatorName.trim().take(60).ifBlank { "Creator" }
            val followRef = db.collection("users").document(uid).collection("follows").document(safeKey)
            docPath = followRef.path

            if (currentlyFollowing) {
                followRef.delete().await()
            } else {
                followRef.set(
                    mapOf(
                        "userId" to uid,
                        "creatorKey" to safeKey,
                        "creatorName" to safeName,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addComment(
        video: FeedVideo,
        authorName: String,
        authorHandle: String,
        text: String
    ): Result<Unit> {
        var docPath = "comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(300)
            require(cleanText.isNotEmpty()) { "Comment cannot be empty." }
            val safeVideoId = sanitizeFirestoreId(video.id)
            val cleanAuthorName = authorName.trim().take(60).ifBlank { "PakTok User" }
            val cleanAuthorHandle = sanitizeHandle(authorHandle)

            val commentRef = db.collection("comments").document()
            docPath = commentRef.path
            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "videoId" to safeVideoId,
                    "ownerId" to uid,
                    "authorName" to cleanAuthorName,
                    "authorHandle" to cleanAuthorHandle,
                    "text" to cleanText,
                    "visibility" to Visibility.PUBLIC.wireValue,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (!video.isShowcase && video.visibility == Visibility.PUBLIC) {
                val videoRef = db.collection("videos").document(video.id)
                batch.update(
                    videoRef,
                    mapOf(
                        "commentCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(video: FeedVideo, commentId: String): Result<Unit> {
        val docPath = "comments/$commentId"
        return try {
            requireUserId()
            require(commentId.isNotBlank()) { "Comment ID must not be blank." }
            val batch = db.batch()
            val commentRef = db.collection("comments").document(commentId)
            batch.delete(commentRef)
            if (!video.isShowcase && video.visibility == Visibility.PUBLIC && video.commentCount > 0L) {
                val videoRef = db.collection("videos").document(video.id)
                batch.update(
                    videoRef,
                    mapOf(
                        "commentCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun incrementShareCount(video: FeedVideo): Result<Unit> {
        if (video.isShowcase || video.visibility != Visibility.PUBLIC) return Result.success(Unit)
        val docPath = "videos/${video.id}"
        return try {
            requireUserId()
            db.collection("videos").document(video.id)
                .update(
                    mapOf(
                        "shareCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
