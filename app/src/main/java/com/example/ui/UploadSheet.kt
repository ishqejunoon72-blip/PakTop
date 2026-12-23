package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MediaType
import com.example.data.Visibility
import com.example.data.copyPickedVideoToInternalStorage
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
import kotlinx.coroutines.launch

private val ReelTemplates = listOf(
    "hunza" to "Hunza",
    "lahore" to "Lahore",
    "karachi" to "Karachi",
    "music" to "Rubab Live"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadSheet(
    isPublishing: Boolean,
    onPublish: (
        caption: String,
        soundTitle: String,
        locationTag: String,
        mediaType: MediaType,
        mediaRef: String,
        visibility: Visibility
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedMediaType by remember { mutableStateOf(MediaType.BUNDLED_REEL) }
    var selectedMediaRef by remember { mutableStateOf("hunza") }
    var pickedVideoName by remember { mutableStateOf<String?>(null) }
    var isCopyingVideo by remember { mutableStateOf(false) }
    var copyError by remember { mutableStateOf<String?>(null) }

    var caption by remember { mutableStateOf("") }
    var soundTitle by remember { mutableStateOf("Original sound") }
    var locationTag by remember { mutableStateOf("") }
    var visibility by remember { mutableStateOf(Visibility.PUBLIC) }

    // Zero-permission Android Photo Picker (strictly compliant with Google Play policy)
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isCopyingVideo = true
            copyError = null
            scope.launch {
                val result = copyPickedVideoToInternalStorage(context, uri)
                isCopyingVideo = false
                result.onSuccess { localFileUri ->
                    selectedMediaType = MediaType.LOCAL_VIDEO
                    selectedMediaRef = localFileUri
                    pickedVideoName = uri.lastPathSegment?.substringAfterLast('/') ?: "Selected clip"
                }.onFailure { err ->
                    copyError = err.localizedMessage ?: "Couldn't load the selected video."
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepNight,
        contentColor = InkPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .background(SubtleBorder, RoundedCornerShape(999.dp))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.upload_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkPrimary
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_upload_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close upload sheet",
                        tint = InkSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Zero-permission Photo Picker CTA
            OutlinedButton(
                onClick = {
                    videoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                    )
                },
                enabled = !isCopyingVideo,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selectedMediaType == MediaType.LOCAL_VIDEO) EmeraldPulse else SubtleBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("pick_video_button")
            ) {
                if (isCopyingVideo) {
                    CircularProgressIndicator(
                        color = EmeraldPulse,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Preparing video...", color = InkPrimary)
                } else {
                    Icon(
                        imageVector = if (selectedMediaType == MediaType.LOCAL_VIDEO) Icons.Rounded.CheckCircle else Icons.Rounded.VideoCall,
                        contentDescription = null,
                        tint = EmeraldPulse,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedMediaType == MediaType.LOCAL_VIDEO) {
                            "Video ready: ${pickedVideoName ?: "Clip"}"
                        } else {
                            stringResource(R.string.action_pick_video)
                        },
                        color = InkPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            if (copyError != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = copyError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = RoseElectric
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Or pick a featured visual scene",
                style = MaterialTheme.typography.labelMedium,
                color = InkSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                ReelTemplates.forEach { (key, label) ->
                    val isSelected = selectedMediaType == MediaType.BUNDLED_REEL && selectedMediaRef == key
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(78.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                selectedMediaType = MediaType.BUNDLED_REEL
                                selectedMediaRef = key
                                pickedVideoName = null
                            }
                            .testTag("template_$key")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(9f / 14f)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) EmeraldPulse else SubtleBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                        ) {
                            Image(
                                painter = painterResource(id = resolveShowcaseDrawable(key)),
                                contentDescription = label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(EmeraldPulse.copy(alpha = 0.22f))
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) EmeraldPulse else InkSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = caption,
                onValueChange = { if (it.length <= 300) caption = it },
                label = { Text(stringResource(R.string.upload_caption_label)) },
                placeholder = { Text(stringResource(R.string.upload_caption_hint), color = InkTertiary) },
                supportingText = {
                    Text(
                        text = "${caption.length}/300",
                        color = InkTertiary
                    )
                },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SlateSurface,
                    unfocusedContainerColor = SlateSurface,
                    focusedBorderColor = EmeraldPulse,
                    unfocusedBorderColor = SubtleBorder,
                    focusedTextColor = InkPrimary,
                    unfocusedTextColor = InkPrimary,
                    focusedLabelColor = EmeraldPulse,
                    unfocusedLabelColor = InkSecondary,
                    cursorColor = EmeraldPulse
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("upload_caption_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = soundTitle,
                    onValueChange = { if (it.length <= 100) soundTitle = it },
                    label = { Text(stringResource(R.string.upload_sound_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SlateSurface,
                        unfocusedContainerColor = SlateSurface,
                        focusedBorderColor = EmeraldPulse,
                        unfocusedBorderColor = SubtleBorder,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary,
                        focusedLabelColor = EmeraldPulse,
                        unfocusedLabelColor = InkSecondary,
                        cursorColor = EmeraldPulse
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("upload_sound_input")
                )

                OutlinedTextField(
                    value = locationTag,
                    onValueChange = { if (it.length <= 60) locationTag = it },
                    label = { Text(stringResource(R.string.upload_location_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SlateSurface,
                        unfocusedContainerColor = SlateSurface,
                        focusedBorderColor = EmeraldPulse,
                        unfocusedBorderColor = SubtleBorder,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary,
                        focusedLabelColor = EmeraldPulse,
                        unfocusedLabelColor = InkSecondary,
                        cursorColor = EmeraldPulse
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("upload_location_input")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = visibility == Visibility.PUBLIC,
                    onClick = { visibility = Visibility.PUBLIC },
                    label = { Text("Public") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldPulse.copy(alpha = 0.18f),
                        selectedLabelColor = EmeraldPulse,
                        selectedLeadingIconColor = EmeraldPulse,
                        labelColor = InkSecondary,
                        iconColor = InkSecondary
                    ),
                    modifier = Modifier.testTag("visibility_public_chip")
                )

                FilterChip(
                    selected = visibility == Visibility.PRIVATE,
                    onClick = { visibility = Visibility.PRIVATE },
                    label = { Text("Private") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoseElectric.copy(alpha = 0.18f),
                        selectedLabelColor = RoseElectric,
                        selectedLeadingIconColor = RoseElectric,
                        labelColor = InkSecondary,
                        iconColor = InkSecondary
                    ),
                    modifier = Modifier.testTag("visibility_private_chip")
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    onPublish(
                        caption.trim(),
                        soundTitle.trim().ifBlank { "Original sound" },
                        locationTag.trim(),
                        selectedMediaType,
                        selectedMediaRef,
                        visibility
                    )
                },
                enabled = caption.trim().isNotEmpty() && !isPublishing && !isCopyingVideo,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPulse,
                    contentColor = ObsidianBlack,
                    disabledContainerColor = SlateSurface,
                    disabledContentColor = InkTertiary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("publish_video_button")
            ) {
                if (isPublishing) {
                    CircularProgressIndicator(
                        color = ObsidianBlack,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Publishing...", style = MaterialTheme.typography.titleMedium)
                } else {
                    Text(
                        text = stringResource(R.string.action_publish),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
