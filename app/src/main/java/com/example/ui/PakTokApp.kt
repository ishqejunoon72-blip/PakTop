package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOutUser
import com.example.data.FeedVideo
import com.example.data.PakTokRepository
import com.example.ui.theme.DeepNight
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoseElectric
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SubtleBorder
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun PakTokApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            val viewModel: PakTokViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        PakTokViewModel(
                            repository = PakTokRepository(db),
                            currentUserId = user.uid,
                            authDisplayName = user.displayName,
                            authEmail = user.email,
                            authPhotoUrl = user.photoUrl?.toString()
                        )
                    }
                }
            )
            MainPakTokShell(
                viewModel = viewModel,
                fallbackDisplayName = user.displayName.orEmpty(),
                fallbackPhotoUrl = user.photoUrl?.toString()
            )
        }
    }
}

@Composable
private fun MainPakTokShell(
    viewModel: PakTokViewModel,
    fallbackDisplayName: String,
    fallbackPhotoUrl: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedDestination by viewModel.selectedDestination.collectAsStateWithLifecycle()
    val feedTab by viewModel.feedTab.collectAsStateWithLifecycle()
    val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()
    val feedVideosState by viewModel.feedVideosState.collectAsStateWithLifecycle()
    val activeCommentVideo by viewModel.activeCommentVideo.collectAsStateWithLifecycle()
    val activeCommentsState by viewModel.activeCommentsState.collectAsStateWithLifecycle()
    val isUploadSheetOpen by viewModel.isUploadSheetOpen.collectAsStateWithLifecycle()
    val isPublishing by viewModel.isPublishing.collectAsStateWithLifecycle()
    val isPostingComment by viewModel.isPostingComment.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val myVideos by viewModel.myVideos.collectAsStateWithLifecycle()
    val followedCreators by viewModel.followedCreators.collectAsStateWithLifecycle()
    val likedVideoIds by viewModel.likedVideoIds.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Back handler returns from secondary tabs (Following/Profile) to Home feed
    BackHandler(enabled = selectedDestination != AppDestination.HOME) {
        viewModel.selectDestination(AppDestination.HOME)
    }

    val allFeedVideos = (feedVideosState as? UiState.Success)?.data.orEmpty()
    val displayedVideos = remember(allFeedVideos, feedTab) {
        if (feedTab == FeedTab.FOLLOWING) {
            allFeedVideos.filter { it.followedByMe }
        } else {
            allFeedVideos
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        val useSideRail = maxWidth >= 700.dp
        val bottomBarHeight = if (useSideRail) 0.dp else 64.dp

        if (useSideRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                PakTokSideRail(
                    selectedDestination = selectedDestination,
                    onSelectDestination = viewModel::selectDestination,
                    onOpenUpload = viewModel::openUploadSheet
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    DestinationContent(
                        selectedDestination = selectedDestination,
                        feedVideosState = feedVideosState,
                        displayedVideos = displayedVideos,
                        currentUserId = viewModel.currentUserId,
                        feedTab = feedTab,
                        isMuted = isMuted,
                        bottomBarHeight = 0.dp,
                        userProfile = userProfile,
                        fallbackDisplayName = fallbackDisplayName,
                        fallbackPhotoUrl = fallbackPhotoUrl,
                        myVideos = myVideos,
                        followedCreators = followedCreators,
                        likedCount = likedVideoIds.size,
                        viewModel = viewModel,
                        onSignOut = {
                            signOutUser(credentialManager, scope)
                        }
                    )
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                DestinationContent(
                    selectedDestination = selectedDestination,
                    feedVideosState = feedVideosState,
                    displayedVideos = displayedVideos,
                    currentUserId = viewModel.currentUserId,
                    feedTab = feedTab,
                    isMuted = isMuted,
                    bottomBarHeight = bottomBarHeight,
                    userProfile = userProfile,
                    fallbackDisplayName = fallbackDisplayName,
                    fallbackPhotoUrl = fallbackPhotoUrl,
                    myVideos = myVideos,
                    followedCreators = followedCreators,
                    likedCount = likedVideoIds.size,
                    viewModel = viewModel,
                    onSignOut = {
                        signOutUser(credentialManager, scope)
                    }
                )

                PakTokBottomBar(
                    selectedDestination = selectedDestination,
                    onSelectDestination = viewModel::selectDestination,
                    onOpenUpload = viewModel::openUploadSheet,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 60.dp, start = 20.dp, end = 20.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = SlateSurface,
                contentColor = InkPrimary,
                shape = RoundedCornerShape(14.dp)
            )
        }
    }

    activeCommentVideo?.let { video ->
        CommentsSheet(
            video = video,
            commentsState = activeCommentsState,
            currentUserId = viewModel.currentUserId,
            isPosting = isPostingComment,
            onPostComment = viewModel::onPostComment,
            onDeleteComment = viewModel::onDeleteComment,
            onDismiss = viewModel::closeComments
        )
    }

    if (isUploadSheetOpen) {
        UploadSheet(
            isPublishing = isPublishing,
            onPublish = { caption, soundTitle, locationTag, mediaType, mediaRef, visibility ->
                viewModel.onPublishVideo(
                    caption = caption,
                    soundTitle = soundTitle,
                    locationTag = locationTag,
                    mediaType = mediaType,
                    mediaRef = mediaRef,
                    visibility = visibility,
                    onSuccess = {}
                )
            },
            onDismiss = viewModel::closeUploadSheet
        )
    }
}

@Composable
private fun DestinationContent(
    selectedDestination: AppDestination,
    feedVideosState: UiState<List<FeedVideo>>,
    displayedVideos: List<FeedVideo>,
    currentUserId: String,
    feedTab: FeedTab,
    isMuted: Boolean,
    bottomBarHeight: androidx.compose.ui.unit.Dp,
    userProfile: com.example.data.UserProfile?,
    fallbackDisplayName: String,
    fallbackPhotoUrl: String?,
    myVideos: List<com.example.data.VideoPost>,
    followedCreators: Map<String, com.example.data.UserFollow>,
    likedCount: Int,
    viewModel: PakTokViewModel,
    onSignOut: () -> Unit
) {
    when (selectedDestination) {
        AppDestination.HOME, AppDestination.FOLLOWING -> {
            when (feedVideosState) {
                UiState.Loading -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ObsidianBlack)
                    ) {
                        CircularProgressIndicator(color = EmeraldPulse)
                    }
                }
                is UiState.Error -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ObsidianBlack)
                            .padding(24.dp)
                    ) {
                        Text(
                            text = feedVideosState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = RoseElectric
                        )
                    }
                }
                is UiState.Success -> {
                    VideoFeedScreen(
                        videos = displayedVideos,
                        currentUserId = currentUserId,
                        activeTab = feedTab,
                        isMuted = isMuted,
                        bottomBarHeightPadding = bottomBarHeight,
                        onSelectTab = viewModel::selectFeedTab,
                        onToggleMute = viewModel::toggleMute,
                        onToggleLike = viewModel::onToggleLike,
                        onToggleFollow = viewModel::onToggleFollow,
                        onOpenComments = viewModel::openComments,
                        onShareVideo = viewModel::onShareVideo
                    )
                }
            }
        }
        AppDestination.PROFILE -> {
            ProfileScreen(
                userProfile = userProfile,
                fallbackName = fallbackDisplayName,
                fallbackPhotoUrl = fallbackPhotoUrl,
                myVideos = myVideos,
                followedCreators = followedCreators,
                likedCount = likedCount,
                bottomBarHeightPadding = bottomBarHeight,
                onOpenUpload = viewModel::openUploadSheet,
                onDeleteVideo = viewModel::onDeleteVideo,
                onUnfollowCreator = viewModel::onUnfollowCreator,
                onUpdateProfile = viewModel::onUpdateProfile,
                onSignOut = onSignOut
            )
        }
    }
}

@Composable
private fun PakTokBottomBar(
    selectedDestination: AppDestination,
    onSelectDestination: (AppDestination) -> Unit,
    onOpenUpload: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(ObsidianBlack.copy(alpha = 0.94f))
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(SubtleBorder.copy(alpha = 0.7f))
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 8.dp)
        ) {
            BottomNavItem(
                label = stringResource(R.string.nav_home),
                icon = if (selectedDestination == AppDestination.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                selected = selectedDestination == AppDestination.HOME,
                testTag = "nav_home",
                onClick = { onSelectDestination(AppDestination.HOME) }
            )

            BottomNavItem(
                label = stringResource(R.string.nav_following),
                icon = if (selectedDestination == AppDestination.FOLLOWING) Icons.Rounded.People else Icons.Outlined.PeopleOutline,
                selected = selectedDestination == AppDestination.FOLLOWING,
                testTag = "nav_following",
                onClick = { onSelectDestination(AppDestination.FOLLOWING) }
            )

            PakTokUploadButton(
                onClick = onOpenUpload,
                testTag = "upload_button"
            )

            BottomNavItem(
                label = stringResource(R.string.nav_profile),
                icon = if (selectedDestination == AppDestination.PROFILE) Icons.Rounded.Person else Icons.Outlined.PersonOutline,
                selected = selectedDestination == AppDestination.PROFILE,
                testTag = "nav_profile",
                onClick = { onSelectDestination(AppDestination.PROFILE) }
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .width(72.dp)
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) EmeraldPulse else InkTertiary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) InkPrimary else InkTertiary,
            maxLines = 1
        )
    }
}

@Composable
private fun PakTokUploadButton(
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .width(68.dp)
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .width(50.dp)
                .height(34.dp)
                .offset(x = (-4).dp)
                .background(EmeraldPulse, RoundedCornerShape(11.dp))
        )
        Box(
            modifier = Modifier
                .width(50.dp)
                .height(34.dp)
                .offset(x = 4.dp)
                .background(RoseElectric, RoundedCornerShape(11.dp))
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(50.dp)
                .height(34.dp)
                .background(InkPrimary, RoundedCornerShape(11.dp))
                .border(0.5.dp, Color.Black.copy(alpha = 0.2f), RoundedCornerShape(11.dp))
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.nav_upload),
                tint = ObsidianBlack,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun PakTokSideRail(
    selectedDestination: AppDestination,
    onSelectDestination: (AppDestination) -> Unit,
    onOpenUpload: () -> Unit
) {
    NavigationRail(
        containerColor = DeepNight,
        contentColor = InkPrimary,
        header = {
            Spacer(modifier = Modifier.height(12.dp))
            PakTokUploadButton(
                onClick = onOpenUpload,
                testTag = "rail_upload_button"
            )
            Spacer(modifier = Modifier.height(12.dp))
        },
        modifier = Modifier.statusBarsPadding()
    ) {
        NavigationRailItem(
            selected = selectedDestination == AppDestination.HOME,
            onClick = { onSelectDestination(AppDestination.HOME) },
            icon = {
                Icon(
                    imageVector = if (selectedDestination == AppDestination.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                    contentDescription = stringResource(R.string.nav_home)
                )
            },
            label = { Text(stringResource(R.string.nav_home)) },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = ObsidianBlack,
                selectedTextColor = EmeraldPulse,
                indicatorColor = EmeraldPulse,
                unselectedIconColor = InkTertiary,
                unselectedTextColor = InkTertiary
            )
        )
        NavigationRailItem(
            selected = selectedDestination == AppDestination.FOLLOWING,
            onClick = { onSelectDestination(AppDestination.FOLLOWING) },
            icon = {
                Icon(
                    imageVector = if (selectedDestination == AppDestination.FOLLOWING) Icons.Rounded.People else Icons.Outlined.PeopleOutline,
                    contentDescription = stringResource(R.string.nav_following)
                )
            },
            label = { Text(stringResource(R.string.nav_following)) },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = ObsidianBlack,
                selectedTextColor = EmeraldPulse,
                indicatorColor = EmeraldPulse,
                unselectedIconColor = InkTertiary,
                unselectedTextColor = InkTertiary
            )
        )
        NavigationRailItem(
            selected = selectedDestination == AppDestination.PROFILE,
            onClick = { onSelectDestination(AppDestination.PROFILE) },
            icon = {
                Icon(
                    imageVector = if (selectedDestination == AppDestination.PROFILE) Icons.Rounded.Person else Icons.Outlined.PersonOutline,
                    contentDescription = stringResource(R.string.nav_profile)
                )
            },
            label = { Text(stringResource(R.string.nav_profile)) },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = ObsidianBlack,
                selectedTextColor = EmeraldPulse,
                indicatorColor = EmeraldPulse,
                unselectedIconColor = InkTertiary,
                unselectedTextColor = InkTertiary
            )
        )
    }
}
