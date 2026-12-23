package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FeedVideo
import com.example.data.MediaType
import com.example.data.PakTokRepository
import com.example.data.ShowcaseCatalog
import com.example.data.UserFollow
import com.example.data.UserProfile
import com.example.data.VideoComment
import com.example.data.VideoPost
import com.example.data.Visibility
import com.example.data.sanitizeFirestoreId
import com.example.data.sanitizeHandle
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class FeedTab { FOR_YOU, FOLLOWING }

enum class AppDestination { HOME, FOLLOWING, PROFILE }

class PakTokViewModel(
    private val repository: PakTokRepository,
    val currentUserId: String,
    private val authDisplayName: String?,
    private val authEmail: String?,
    private val authPhotoUrl: String?
) : ViewModel() {

    private val _selectedDestination = MutableStateFlow(AppDestination.HOME)
    val selectedDestination: StateFlow<AppDestination> = _selectedDestination.asStateFlow()

    private val _feedTab = MutableStateFlow(FeedTab.FOR_YOU)
    val feedTab: StateFlow<FeedTab> = _feedTab.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _activeCommentVideo = MutableStateFlow<FeedVideo?>(null)
    val activeCommentVideo: StateFlow<FeedVideo?> = _activeCommentVideo.asStateFlow()

    private val _isUploadSheetOpen = MutableStateFlow(false)
    val isUploadSheetOpen: StateFlow<Boolean> = _isUploadSheetOpen.asStateFlow()

    private val _isPublishing = MutableStateFlow(false)
    val isPublishing: StateFlow<Boolean> = _isPublishing.asStateFlow()

    private val _isPostingComment = MutableStateFlow(false)
    val isPostingComment: StateFlow<Boolean> = _isPostingComment.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(
                displayName = authDisplayName,
                email = authEmail,
                photoUrl = authPhotoUrl
            )
        }
    }

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            if (isPureCancellation(error)) throw error
            Log.w(TAG, "Error observing profile", unwrapFirestore(error))
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = null
        )

    private val publicVideos: StateFlow<List<VideoPost>> = repository.observePublicVideos(currentUserId)
        .catch { error ->
            if (isPureCancellation(error)) throw error
            Log.w(TAG, "Error observing public videos", unwrapFirestore(error))
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val myVideos: StateFlow<List<VideoPost>> = repository.observeMyVideos(currentUserId)
        .catch { error ->
            if (isPureCancellation(error)) throw error
            Log.w(TAG, "Error observing my videos", unwrapFirestore(error))
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val likedVideoIds: StateFlow<Set<String>> = repository.observeLikedVideoIds(currentUserId)
        .catch { error ->
            if (isPureCancellation(error)) throw error
            Log.w(TAG, "Error observing likes", unwrapFirestore(error))
            emit(emptySet())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptySet()
        )

    val followedCreators: StateFlow<Map<String, UserFollow>> =
        repository.observeFollowedCreators(currentUserId)
            .catch { error ->
                if (isPureCancellation(error)) throw error
                Log.w(TAG, "Error observing follows", unwrapFirestore(error))
                emit(emptyMap())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyMap()
            )

    private val allComments: StateFlow<List<VideoComment>> =
        repository.observeAllPublicComments(currentUserId)
            .catch { error ->
                if (isPureCancellation(error)) throw error
                Log.w(TAG, "Error observing comment counts", unwrapFirestore(error))
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val feedVideosState: StateFlow<UiState<List<FeedVideo>>> = combine(
        publicVideos,
        likedVideoIds,
        followedCreators,
        allComments
    ) { remotePosts, likes, follows, comments ->
        val commentCountsByVideo = comments.groupingBy { it.videoId }.eachCount()

        val uploadedFeedItems = remotePosts.map { post ->
            val creatorKey = sanitizeFirestoreId(post.creatorHandle)
            val safeId = sanitizeFirestoreId(post.id)
            val isLiked = likes.contains(safeId)
            val liveCommentCount = maxOf(
                post.commentCount,
                (commentCountsByVideo[safeId] ?: 0).toLong()
            )
            FeedVideo(
                id = post.id,
                ownerId = post.ownerId,
                creatorName = post.creatorName.ifBlank { "PakTok Creator" },
                creatorHandle = post.creatorHandle.ifBlank { "creator" },
                creatorKey = creatorKey,
                creatorAvatarKey = post.creatorAvatarKey,
                caption = post.caption,
                soundTitle = post.soundTitle,
                locationTag = post.locationTag,
                mediaType = MediaType.fromWire(post.mediaType),
                mediaRef = post.mediaRef,
                visibility = Visibility.fromWire(post.visibility),
                likeCount = post.likeCount.coerceAtLeast(0L),
                commentCount = liveCommentCount,
                shareCount = post.shareCount.coerceAtLeast(0L),
                isShowcase = false,
                createdAt = post.createdAt,
                likedByMe = isLiked,
                followedByMe = follows.containsKey(creatorKey)
            )
        }

        val showcaseFeedItems = ShowcaseCatalog.featuredReels.map { reel ->
            val isLiked = likes.contains(reel.id)
            val adjustedLikes = reel.likeCount + if (isLiked) 1L else 0L
            val commentCount = (commentCountsByVideo[reel.id] ?: 0).toLong()
            reel.copy(
                likeCount = adjustedLikes,
                commentCount = commentCount,
                likedByMe = isLiked,
                followedByMe = follows.containsKey(reel.creatorKey)
            )
        }

        UiState.Success(uploadedFeedItems + showcaseFeedItems) as UiState<List<FeedVideo>>
    }
        .catch { error ->
            if (isPureCancellation(error)) throw error
            val rootError = unwrapFirestore(error)
            Log.w(TAG, "Feed combine error", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load PakTok feed"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeCommentsState: StateFlow<UiState<List<VideoComment>>> = activeCommentVideo
        .flatMapLatest { video ->
            if (video == null) {
                flowOf<UiState<List<VideoComment>>>(UiState.Success(emptyList()))
            } else {
                val safeVideoId = sanitizeFirestoreId(video.id)
                repository.observeCommentsForVideo(safeVideoId, currentUserId)
                    .map<List<VideoComment>, UiState<List<VideoComment>>> { UiState.Success(it) }
                    .catch { error ->
                        if (isPureCancellation(error)) throw error
                        val rootError = unwrapFirestore(error)
                        Log.w(TAG, "Error observing comments for $safeVideoId", rootError)
                        emit(UiState.Error(rootError.message ?: "Could not load comments"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Success(emptyList())
        )

    fun selectDestination(destination: AppDestination) {
        _selectedDestination.value = destination
        when (destination) {
            AppDestination.HOME -> _feedTab.value = FeedTab.FOR_YOU
            AppDestination.FOLLOWING -> _feedTab.value = FeedTab.FOLLOWING
            AppDestination.PROFILE -> Unit
        }
    }

    fun selectFeedTab(tab: FeedTab) {
        _feedTab.value = tab
        _selectedDestination.value = if (tab == FeedTab.FOLLOWING) {
            AppDestination.FOLLOWING
        } else {
            AppDestination.HOME
        }
    }

    fun toggleMute() {
        _isMuted.value = !_isMuted.value
    }

    fun openComments(video: FeedVideo) {
        _activeCommentVideo.value = video
    }

    fun closeComments() {
        _activeCommentVideo.value = null
    }

    fun openUploadSheet() {
        _isUploadSheetOpen.value = true
    }

    fun closeUploadSheet() {
        _isUploadSheetOpen.value = false
    }

    fun onToggleLike(video: FeedVideo, forceLike: Boolean = false) {
        if (forceLike && video.likedByMe) return
        viewModelScope.launch {
            val result = repository.toggleLike(video, video.likedByMe)
            if (result.isFailure) {
                _toastMessage.tryEmit("Couldn't update like. Please retry.")
            }
        }
    }

    fun onToggleFollow(video: FeedVideo) {
        if (video.ownerId == currentUserId && !video.isShowcase) return
        viewModelScope.launch {
            val nextLabel = if (video.followedByMe) "Unfollowed @${video.creatorHandle}" else "Following @${video.creatorHandle}"
            val result = repository.toggleFollow(
                creatorKeyRaw = video.creatorKey,
                creatorName = video.creatorName,
                currentlyFollowing = video.followedByMe
            )
            if (result.isSuccess) {
                _toastMessage.tryEmit(nextLabel)
            } else {
                _toastMessage.tryEmit("Couldn't update follow status.")
            }
        }
    }

    fun onUnfollowCreator(creatorKey: String, creatorName: String) {
        viewModelScope.launch {
            val result = repository.toggleFollow(creatorKey, creatorName, currentlyFollowing = true)
            if (result.isSuccess) {
                _toastMessage.tryEmit("Unfollowed $creatorName")
            } else {
                _toastMessage.tryEmit("Couldn't unfollow right now.")
            }
        }
    }

    fun onPostComment(text: String) {
        val targetVideo = _activeCommentVideo.value ?: return
        val cleanText = text.trim()
        if (cleanText.isEmpty() || _isPostingComment.value) return
        val profile = userProfile.value
        val authorName = profile?.displayName?.ifBlank { null } ?: authDisplayName?.ifBlank { null } ?: "PakTok Creator"
        val authorHandle = profile?.handle?.ifBlank { null } ?: sanitizeHandle(authEmail?.substringBefore("@") ?: authorName)

        viewModelScope.launch {
            _isPostingComment.value = true
            val result = repository.addComment(targetVideo, authorName, authorHandle, cleanText)
            _isPostingComment.value = false
            if (result.isFailure) {
                _toastMessage.tryEmit("Failed to post comment.")
            }
        }
    }

    fun onDeleteComment(commentId: String) {
        val targetVideo = _activeCommentVideo.value ?: return
        viewModelScope.launch {
            val result = repository.deleteComment(targetVideo, commentId)
            if (result.isFailure) {
                _toastMessage.tryEmit("Could not delete comment.")
            }
        }
    }

    fun onShareVideo(video: FeedVideo) {
        viewModelScope.launch {
            repository.incrementShareCount(video)
        }
    }

    fun onPublishVideo(
        caption: String,
        soundTitle: String,
        locationTag: String,
        mediaType: MediaType,
        mediaRef: String,
        visibility: Visibility,
        onSuccess: () -> Unit
    ) {
        if (_isPublishing.value) return
        val profile = userProfile.value
        val creatorName = profile?.displayName?.ifBlank { null } ?: authDisplayName?.ifBlank { null } ?: "PakTok Creator"
        val creatorHandle = profile?.handle?.ifBlank { null } ?: sanitizeHandle(authEmail?.substringBefore("@") ?: creatorName)
        val avatarKey = profile?.avatarUrl?.ifBlank { null } ?: authPhotoUrl

        viewModelScope.launch {
            _isPublishing.value = true
            val result = repository.createVideoPost(
                creatorName = creatorName,
                creatorHandle = creatorHandle,
                creatorAvatarKey = avatarKey,
                caption = caption,
                soundTitle = soundTitle,
                locationTag = locationTag,
                mediaType = mediaType,
                mediaRef = mediaRef,
                visibility = visibility
            )
            _isPublishing.value = false
            if (result.isSuccess) {
                _isUploadSheetOpen.value = false
                _selectedDestination.value = AppDestination.HOME
                _feedTab.value = FeedTab.FOR_YOU
                _toastMessage.tryEmit(
                    if (visibility == Visibility.PUBLIC) "Published to PakTok feed!" else "Saved to your private videos."
                )
                onSuccess()
            } else {
                val msg = result.exceptionOrNull()?.localizedMessage ?: "Upload failed. Check fields and retry."
                _toastMessage.tryEmit(msg)
            }
        }
    }

    fun onDeleteVideo(videoId: String) {
        viewModelScope.launch {
            val result = repository.deleteVideoPost(videoId)
            if (result.isSuccess) {
                _toastMessage.tryEmit("Video deleted.")
            } else {
                _toastMessage.tryEmit("Couldn't delete video.")
            }
        }
    }

    fun onUpdateProfile(displayName: String, handle: String, bio: String, onDone: () -> Unit) {
        viewModelScope.launch {
            val result = repository.updateUserProfile(displayName, handle, bio)
            if (result.isSuccess) {
                _toastMessage.tryEmit("Profile updated.")
                onDone()
            } else {
                _toastMessage.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Profile update failed.")
            }
        }
    }

    private fun unwrapFirestore(error: Throwable): Throwable =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull() ?: error

    private fun isPureCancellation(error: Throwable): Boolean {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return firestoreError == null && error is CancellationException
    }

    private companion object {
        const val TAG = "PakTokVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
