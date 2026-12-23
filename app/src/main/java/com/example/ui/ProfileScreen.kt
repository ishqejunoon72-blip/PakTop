package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.UserFollow
import com.example.data.UserProfile
import com.example.data.VideoPost
import com.example.data.Visibility
import com.example.data.formatCompactCount
import com.example.data.resolveShowcaseDrawable
import com.example.ui.theme.DeepNight
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoseElectric
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SubtleBorder

@Composable
fun ProfileScreen(
    userProfile: UserProfile?,
    fallbackName: String,
    fallbackPhotoUrl: String?,
    myVideos: List<VideoPost>,
    followedCreators: Map<String, UserFollow>,
    likedCount: Int,
    bottomBarHeightPadding: Dp,
    onOpenUpload: () -> Unit,
    onDeleteVideo: (String) -> Unit,
    onUnfollowCreator: (String, String) -> Unit,
    onUpdateProfile: (String, String, String, () -> Unit) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditDialog by remember { mutableStateOf(false) }

    val displayName = userProfile?.displayName?.ifBlank { null } ?: fallbackName.ifBlank { "PakTok Creator" }
    val handle = userProfile?.handle?.ifBlank { null } ?: "creator_pk"
    val bio = userProfile?.bio?.ifBlank { null } ?: "Creating moments on PakTok"
    val avatarUrl = userProfile?.avatarUrl?.ifBlank { null } ?: fallbackPhotoUrl
    val totalLikesReceived = myVideos.sumOf { it.likeCount }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = bottomBarHeightPadding + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Text(
                        text = "@$handle",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary
                    )
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = stringResource(R.string.action_sign_out),
                            tint = InkSecondary
                        )
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(92.dp)
                            .border(
                                width = 2.5.dp,
                                brush = Brush.linearGradient(listOf(EmeraldPulse, RoseElectric)),
                                shape = CircleShape
                            )
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(SlateSurface)
                    ) {
                        if (!avatarUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = avatarUrl,
                                contentDescription = displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "P",
                                style = MaterialTheme.typography.displaySmall,
                                color = EmeraldPulse
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = InkPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = DeepNight,
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp)
                        ) {
                            StatColumn("Following", formatCompactCount(followedCreators.size.toLong()))
                            StatColumn("Videos", formatCompactCount(myVideos.size.toLong()))
                            StatColumn("Liked", formatCompactCount(likedCount.toLong()))
                            StatColumn("Likes", formatCompactCount(totalLikesReceived))
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { showEditDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SubtleBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("edit_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = InkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit Profile", color = InkPrimary)
                        }

                        Button(
                            onClick = onOpenUpload,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPulse,
                                contentColor = ObsidianBlack
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("profile_upload_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Upload", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (followedCreators.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp, bottom = 4.dp)
                    ) {
                        Text(
                            text = "Following Creators",
                            style = MaterialTheme.typography.titleSmall,
                            color = InkSecondary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            followedCreators.values.forEach { follow ->
                                val key = follow.creatorKey.ifBlank { follow.id }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = SlateSurface,
                                    border = BorderStroke(1.dp, SubtleBorder)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                                    ) {
                                        Text(
                                            text = follow.creatorName.ifBlank { key },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = InkPrimary
                                        )
                                        IconButton(
                                            onClick = { onUnfollowCreator(key, follow.creatorName) },
                                            modifier = Modifier.testTag("unfollow_$key")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Unfollow ${follow.creatorName}",
                                                tint = InkTertiary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = "Your Videos",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary,
                    modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)
                )
            }

            if (myVideos.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = DeepNight,
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 36.dp, horizontal = 24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VideoLibrary,
                                contentDescription = null,
                                tint = EmeraldPulse,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.empty_uploads_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.empty_uploads_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = InkTertiary
                            )
                        }
                    }
                }
            } else {
                items(myVideos, key = { it.id }) { post ->
                    ProfileVideoCard(
                        post = post,
                        onDelete = { onDeleteVideo(post.id) }
                    )
                }
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            initialName = displayName,
            initialHandle = handle,
            initialBio = bio,
            onDismiss = { showEditDialog = false },
            onSave = { name, nextHandle, nextBio ->
                onUpdateProfile(name, nextHandle, nextBio) {
                    showEditDialog = false
                }
            }
        )
    }
}

@Composable
private fun StatColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = InkPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = InkTertiary
        )
    }
}

@Composable
private fun ProfileVideoCard(
    post: VideoPost,
    onDelete: () -> Unit
) {
    Box(
        modifier = Modifier
            .aspectRatio(9f / 14f)
            .clip(RoundedCornerShape(14.dp))
            .background(SlateSurface)
            .border(0.5.dp, SubtleBorder, RoundedCornerShape(14.dp))
    ) {
        Image(
            painter = painterResource(
                id = resolveShowcaseDrawable(
                    if (post.mediaType == "bundled_reel") post.mediaRef else "hunza"
                )
            ),
            contentDescription = post.caption,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent, Color.Black.copy(alpha = 0.78f))
                    )
                )
        )

        if (post.visibility == Visibility.PRIVATE.wireValue) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "Private video",
                tint = InkPrimary,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .size(16.dp)
            )
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .testTag("delete_video_${post.id}")
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete video",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
        ) {
            Text(
                text = post.caption,
                style = MaterialTheme.typography.labelSmall,
                color = InkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = RoseElectric,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = formatCompactCount(post.likeCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = InkPrimary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = EmeraldPulse,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun EditProfileDialog(
    initialName: String,
    initialHandle: String,
    initialBio: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var handle by remember { mutableStateOf(initialHandle) }
    var bio by remember { mutableStateOf(initialBio) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepNight,
        titleContentColor = InkPrimary,
        textContentColor = InkSecondary,
        title = {
            Text(
                text = "Edit Profile",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 60) name = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPulse,
                        unfocusedBorderColor = SubtleBorder,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary
                    ),
                    modifier = Modifier.testTag("edit_name_input")
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { if (it.length <= 40) handle = it },
                    label = { Text("Handle") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPulse,
                        unfocusedBorderColor = SubtleBorder,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary
                    ),
                    modifier = Modifier.testTag("edit_handle_input")
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 160) bio = it },
                    label = { Text("Bio") },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPulse,
                        unfocusedBorderColor = SubtleBorder,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary
                    ),
                    modifier = Modifier.testTag("edit_bio_input")
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = InkSecondary)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), handle.trim(), bio.trim()) },
                enabled = name.trim().isNotEmpty() && handle.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPulse,
                    contentColor = ObsidianBlack
                ),
                modifier = Modifier.testTag("save_profile_button")
            ) {
                Text(stringResource(R.string.action_save_profile))
            }
        }
    )
}
