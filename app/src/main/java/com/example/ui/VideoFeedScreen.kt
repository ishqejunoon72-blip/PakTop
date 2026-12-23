package com.example.ui

import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwipeUp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.FeedVideo
import com.example.data.MediaType
import com.example.data.formatCompactCount
import com.example.data.resolveShowcaseDrawable
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.GlassChip
import com.example.ui.theme.GlassOverlay
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoseElectric
import com.example.ui.theme.ScrimBottom
import com.example.ui.theme.ScrimTop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun VideoFeedScreen(
    videos: List<FeedVideo>,
    currentUserId: String,
    activeTab: FeedTab,
    isMuted: Boolean,
    bottomBarHeightPadding: androidx.compose.ui.unit.Dp,
    onSelectTab: (FeedTab) -> Unit,
    onToggleMute: () -> Unit,
    onToggleLike: (FeedVideo, Boolean) -> Unit,
    onToggleFollow: (FeedVideo) -> Unit,
    onOpenComments: (FeedVideo) -> Unit,
    onShareVideo: (FeedVideo) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        if (videos.isEmpty()) {
            EmptyFollowingFeed(
                onSwitchToForYou = { onSelectTab(FeedTab.FOR_YOU) },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = bottomBarHeightPadding)
            )
        } else {
            val pagerState = rememberPagerState(pageCount = { videos.size })

            VerticalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                key = { index -> videos.getOrNull(index)?.id ?: index },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("vertical_video_pager")
            ) { page ->
                val video = videos[page]
                val isCurrentPage = pagerState.currentPage == page
                FeedVideoPage(
                    video = video,
                    isActivePage = isCurrentPage,
                    isOwnVideo = !video.isShowcase && video.ownerId == currentUserId,
                    isMuted = isMuted,
                    showSwipeHint = page == 0 && videos.size > 1,
                    bottomBarHeightPadding = bottomBarHeightPadding,
                    onToggleMute = onToggleMute,
                    onToggleLike = { forceLike -> onToggleLike(video, forceLike) },
                    onToggleFollow = { onToggleFollow(video) },
                    onOpenComments = { onOpenComments(video) },
                    onShare = {
                        onShareVideo(video)
                        val shareText = "${video.caption}\n— @${video.creatorHandle} on PakTok"
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            putExtra(Intent.EXTRA_TEXT, shareText)
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share PakTok"))
                    }
                )
            }
        }

        // Top overlay switcher (For You | Following) respecting notch/status bar insets
        FeedTopBar(
            activeTab = activeTab,
            isMuted = isMuted,
            onSelectTab = onSelectTab,
            onToggleMute = onToggleMute,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
        )
    }
}

@Composable
private fun FeedTopBar(
    activeTab: FeedTab,
    isMuted: Boolean,
    onSelectTab: (FeedTab) -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Brand wordmark
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(end = 6.dp)
        ) {
            Text(
                text = "Pak",
                style = MaterialTheme.typography.titleLarge.copy(
                    shadow = Shadow(Color.Black.copy(alpha = 0.7f), Offset(0f, 2f), 6f)
                ),
                color = InkPrimary
            )
            Text(
                text = "Tok",
                style = MaterialTheme.typography.titleLarge.copy(
                    shadow = Shadow(Color.Black.copy(alpha = 0.7f), Offset(0f, 2f), 6f)
                ),
                color = EmeraldPulse
            )
        }

        // Center Following | For You switcher
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .background(GlassOverlay, RoundedCornerShape(999.dp))
                .border(0.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
                .padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            FeedTabChip(
                label = stringResource(R.string.tab_following),
                selected = activeTab == FeedTab.FOLLOWING,
                testTag = "tab_following",
                onClick = { onSelectTab(FeedTab.FOLLOWING) }
            )
            FeedTabChip(
                label = stringResource(R.string.tab_for_you),
                selected = activeTab == FeedTab.FOR_YOU,
                testTag = "tab_for_you",
                onClick = { onSelectTab(FeedTab.FOR_YOU) }
            )
        }

        // Mute button (full 48dp touch target)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onToggleMute)
                .testTag("top_mute_button")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .background(GlassOverlay, CircleShape)
                    .border(0.5.dp, Color.White.copy(alpha = 0.18f), CircleShape)
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = stringResource(if (isMuted) R.string.action_unmute else R.string.action_mute),
                    tint = if (isMuted) RoseElectric else InkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun FeedTabChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) InkPrimary else InkSecondary.copy(alpha = 0.8f)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 20.dp else 0.dp)
                .height(2.5.dp)
                .background(EmeraldPulse, RoundedCornerShape(999.dp))
        )
    }
}

@Composable
private fun FeedVideoPage(
    video: FeedVideo,
    isActivePage: Boolean,
    isOwnVideo: Boolean,
    isMuted: Boolean,
    showSwipeHint: Boolean,
    bottomBarHeightPadding: androidx.compose.ui.unit.Dp,
    onToggleMute: () -> Unit,
    onToggleLike: (Boolean) -> Unit,
    onToggleFollow: () -> Unit,
    onOpenComments: () -> Unit,
    onShare: () -> Unit
) {
    var isPaused by remember(video.id) { mutableStateOf(false) }
    var showHeartBurst by remember(video.id) { mutableStateOf(false) }
    var reelProgress by remember(video.id) { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()

    val likeScale by animateFloatAsState(
        targetValue = if (video.likedByMe) 1.18f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "like_scale"
    )

    // Progress bar for bundled cinematic reels
    LaunchedEffect(isActivePage, isPaused, video.mediaType) {
        if (video.mediaType == MediaType.BUNDLED_REEL && isActivePage && !isPaused) {
            while (true) {
                delay(50L)
                reelProgress = (reelProgress + 0.0055f) % 1f
            }
        }
    }

    // Reset pause when swiped back in
    LaunchedEffect(isActivePage) {
        if (isActivePage) isPaused = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .pointerInput(video.id, video.likedByMe) {
                detectTapGestures(
                    onTap = {
                        isPaused = !isPaused
                    },
                    onDoubleTap = {
                        onToggleLike(true)
                        showHeartBurst = true
                        scope.launch {
                            delay(650L)
                            showHeartBurst = false
                        }
                    }
                )
            }
    ) {
        // 1. Video playback surface or animated showcase reel
        when (video.mediaType) {
            MediaType.LOCAL_VIDEO, MediaType.REMOTE_VIDEO -> {
                ExoPlayerVideoSurface(
                    mediaUri = video.mediaRef,
                    playWhenReady = isActivePage && !isPaused,
                    isMuted = isMuted,
                    onProgress = { progress -> reelProgress = progress },
                    modifier = Modifier.fillMaxSize()
                )
            }
            MediaType.BUNDLED_REEL -> {
                ShowcaseReelSurface(
                    mediaRef = video.mediaRef,
                    isPlaying = isActivePage && !isPaused,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // 2. Cinematic gradient scrims for crisp white typography readability
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(listOf(ScrimTop, Color.Transparent))
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0x88090B10), ScrimBottom)
                    )
                )
        )

        // 3. Center pause indicator
        AnimatedVisibility(
            visible = isPaused,
            enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.7f),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.85f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(76.dp)
                    .background(Color.Black.copy(alpha = 0.48f), CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Paused",
                    tint = Color.White,
                    modifier = Modifier.size(44.dp)
                )
            }
        }

        // 4. Double-tap heart burst animation
        AnimatedVisibility(
            visible = showHeartBurst,
            enter = scaleIn(
                initialScale = 0.25f,
                animationSpec = spring(dampingRatio = 0.45f, stiffness = 360f)
            ) + fadeIn(tween(100)),
            exit = scaleOut(targetScale = 1.45f, animationSpec = tween(250)) + fadeOut(tween(250)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = RoseElectric,
                modifier = Modifier
                    .size(112.dp)
                    .graphicsLayer { rotationZ = -12f }
            )
        }

        // 5. Right-side TikTok action rail
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 10.dp, bottom = bottomBarHeightPadding + 14.dp)
        ) {
            // Creator avatar with overlapping Follow badge
            CreatorAvatarFollowButton(
                video = video,
                isOwnVideo = isOwnVideo,
                onToggleFollow = onToggleFollow
            )

            Spacer(modifier = Modifier.height(2.dp))

            // Like
            ActionRailButton(
                icon = Icons.Rounded.Favorite,
                tint = if (video.likedByMe) RoseElectric else InkPrimary,
                count = formatCompactCount(video.likeCount),
                contentDescription = stringResource(R.string.action_like),
                iconModifier = Modifier.scale(likeScale),
                testTag = "like_button_${video.id}",
                onClick = { onToggleLike(false) }
            )

            // Comment
            ActionRailButton(
                icon = Icons.Rounded.ChatBubble,
                tint = InkPrimary,
                count = formatCompactCount(video.commentCount),
                contentDescription = stringResource(R.string.action_comment),
                testTag = "comment_button_${video.id}",
                onClick = onOpenComments
            )

            // Share
            ActionRailButton(
                icon = Icons.Rounded.Share,
                tint = InkPrimary,
                count = formatCompactCount(video.shareCount),
                contentDescription = stringResource(R.string.action_share),
                testTag = "share_button_${video.id}",
                onClick = onShare
            )

            // Sound disc
            SpinningSoundDisc(
                avatarKey = video.creatorAvatarKey.ifBlank { video.mediaRef },
                isSpinning = isActivePage && !isPaused,
                onClick = onToggleMute
            )
        }

        // 6. Bottom-left creator metadata overlay
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 88.dp, bottom = bottomBarHeightPadding + 18.dp)
                .widthIn(max = 460.dp)
        ) {
            if (showSwipeHint) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .padding(bottom = 10.dp)
                        .background(GlassChip, RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwipeUp,
                        contentDescription = null,
                        tint = EmeraldPulse,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Swipe up for next video",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkPrimary.copy(alpha = 0.9f)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "@${video.creatorHandle}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        shadow = Shadow(Color.Black.copy(alpha = 0.8f), Offset(0f, 2f), 6f)
                    ),
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (video.isShowcase) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = "Verified creator",
                        tint = EmeraldPulse,
                        modifier = Modifier.size(16.dp)
                    )
                }
                if (!isOwnVideo) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onToggleFollow)
                            .testTag("follow_pill_${video.id}")
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (video.followedByMe) GlassChip else RoseElectric,
                            border = if (video.followedByMe) BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)) else null
                        ) {
                            Text(
                                text = stringResource(
                                    if (video.followedByMe) R.string.action_following else R.string.action_follow
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = InkPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = video.caption,
                style = MaterialTheme.typography.bodyMedium.copy(
                    shadow = Shadow(Color.Black.copy(alpha = 0.8f), Offset(0f, 1f), 4f)
                ),
                color = InkPrimary.copy(alpha = 0.95f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            if (video.locationTag.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .background(GlassChip, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = EmeraldPulse,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = video.locationTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = EmeraldPulse,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = video.soundTitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        shadow = Shadow(Color.Black.copy(alpha = 0.8f), Offset(0f, 1f), 4f)
                    ),
                    color = InkPrimary,
                    maxLines = 1,
                    modifier = Modifier
                        .widthIn(max = 220.dp)
                        .basicMarquee()
                )
            }
        }

        // 7. Thin playback progress bar right above bottom nav
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = bottomBarHeightPadding)
                .height(2.5.dp)
                .background(Color.White.copy(alpha = 0.16f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(reelProgress.coerceIn(0f, 1f))
                    .height(2.5.dp)
                    .background(
                        Brush.horizontalGradient(listOf(EmeraldPulse, RoseElectric))
                    )
            )
        }
    }
}

@Composable
private fun ShowcaseReelSurface(
    mediaRef: String,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val drawableRes = remember(mediaRef) { resolveShowcaseDrawable(mediaRef) }
    val scaleAnim = remember(mediaRef) { Animatable(1.02f) }
    val panAnim = remember(mediaRef) { Animatable(0f) }

    LaunchedEffect(isPlaying, mediaRef) {
        if (isPlaying) {
            launch {
                scaleAnim.animateTo(
                    targetValue = 1.11f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 12000, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    )
                )
            }
            launch {
                panAnim.animateTo(
                    targetValue = 18f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 15000, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    )
                )
            }
        } else {
            scaleAnim.stop()
            panAnim.stop()
        }
    }

    Box(modifier = modifier) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                    translationY = panAnim.value
                }
        )

        // Subtle atmospheric film dust shimmer for lively reel feeling
        val transition = rememberInfiniteTransition(label = "reel_shimmer")
        val drift by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(9000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "reel_drift"
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val alpha = 0.10f
            drawCircle(
                color = EmeraldPulse.copy(alpha = alpha),
                radius = 90f,
                center = Offset(w * (0.2f + 0.12f * drift), h * (0.28f + 0.1f * (1f - drift)))
            )
            drawCircle(
                color = RoseElectric.copy(alpha = alpha * 0.8f),
                radius = 120f,
                center = Offset(w * (0.85f - 0.1f * drift), h * (0.55f + 0.08f * drift))
            )
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun ExoPlayerVideoSurface(
    mediaUri: String,
    playWhenReady: Boolean,
    isMuted: Boolean,
    onProgress: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val exoPlayer = remember(mediaUri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(mediaUri)))
            repeatMode = Player.REPEAT_MODE_ONE
            prepare()
        }
    }

    LaunchedEffect(playWhenReady, isMuted) {
        exoPlayer.playWhenReady = playWhenReady
        exoPlayer.volume = if (isMuted) 0f else 1f
    }

    LaunchedEffect(exoPlayer, playWhenReady) {
        while (playWhenReady) {
            val duration = exoPlayer.duration
            if (duration > 0L) {
                onProgress((exoPlayer.currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f))
            }
            delay(100L)
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> exoPlayer.pause()
                Lifecycle.Event.ON_RESUME -> if (playWhenReady) exoPlayer.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.release()
        }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                player = exoPlayer
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
        },
        update = { view ->
            if (view.player != exoPlayer) {
                view.player = exoPlayer
            }
        },
        modifier = modifier
    )
}

@Composable
private fun CreatorAvatarFollowButton(
    video: FeedVideo,
    isOwnVideo: Boolean,
    onToggleFollow: () -> Unit
) {
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier.height(64.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(listOf(EmeraldPulse, RoseElectric)),
                    shape = CircleShape
                )
                .padding(2.dp)
                .clip(CircleShape)
                .background(ObsidianBlack)
        ) {
            if (video.creatorAvatarKey.startsWith("http")) {
                AsyncImage(
                    model = video.creatorAvatarKey,
                    contentDescription = video.creatorName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(
                        id = resolveShowcaseDrawable(video.creatorAvatarKey.ifBlank { video.mediaRef })
                    ),
                    contentDescription = video.creatorName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (!isOwnVideo) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .offset(y = 10.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleFollow)
                    .testTag("follow_button_${video.id}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(24.dp)
                        .background(
                            color = if (video.followedByMe) EmeraldPulse else RoseElectric,
                            shape = CircleShape
                        )
                        .border(1.5.dp, ObsidianBlack, CircleShape)
                ) {
                    Icon(
                        imageVector = if (video.followedByMe) Icons.Rounded.Check else Icons.Rounded.Add,
                        contentDescription = stringResource(
                            if (video.followedByMe) R.string.action_following else R.string.action_follow
                        ),
                        tint = if (video.followedByMe) ObsidianBlack else Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionRailButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    count: String,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
    iconModifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .widthIn(min = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = iconModifier
                .size(31.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = count,
            style = MaterialTheme.typography.labelMedium.copy(
                shadow = Shadow(Color.Black.copy(alpha = 0.85f), Offset(0f, 1f), 4f)
            ),
            color = InkPrimary
        )
    }
}

@Composable
private fun SpinningSoundDisc(
    avatarKey: String,
    isSpinning: Boolean,
    onClick: () -> Unit
) {
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(isSpinning) {
        if (isSpinning) {
            rotation.animateTo(
                targetValue = rotation.value + 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 6000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                )
            )
        } else {
            rotation.stop()
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .rotate(rotation.value)
            .testTag("sound_disc_button")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(42.dp)
                .background(Color(0xFF141720), CircleShape)
                .border(1.5.dp, Color.White.copy(alpha = 0.25f), CircleShape)
        ) {
            Image(
                painter = painterResource(id = resolveShowcaseDrawable(avatarKey)),
                contentDescription = "Sound track",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun EmptyFollowingFeed(
    onSwitchToForYou: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(ObsidianBlack)
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(76.dp)
                .background(EmeraldPulse.copy(alpha = 0.14f), CircleShape)
        ) {
            Icon(
                imageVector = Icons.Rounded.Explore,
                contentDescription = null,
                tint = EmeraldPulse,
                modifier = Modifier.size(38.dp)
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.empty_following_title),
            style = MaterialTheme.typography.titleLarge,
            color = InkPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.empty_following_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = InkSecondary
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onSwitchToForYou,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldPulse,
                contentColor = ObsidianBlack
            ),
            modifier = Modifier
                .height(48.dp)
                .testTag("empty_following_explore_button")
        ) {
            Text(
                text = "Explore For You",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}
