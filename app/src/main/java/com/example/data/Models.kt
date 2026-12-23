package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MediaType(val wireValue: String) {
    BUNDLED_REEL("bundled_reel"),
    LOCAL_VIDEO("local_video"),
    REMOTE_VIDEO("remote_video");

    companion object {
        fun fromWire(raw: String?): MediaType =
            entries.firstOrNull { it.wireValue == raw } ?: BUNDLED_REEL
    }
}

enum class Visibility(val wireValue: String) {
    PUBLIC("public"),
    PRIVATE("private");

    companion object {
        fun fromWire(raw: String?): Visibility =
            entries.firstOrNull { it.wireValue == raw } ?: PUBLIC
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val bio: String = "",
    val avatarUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoPost(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val creatorName: String = "",
    val creatorHandle: String = "",
    val creatorAvatarKey: String = "",
    val caption: String = "",
    val soundTitle: String = "",
    val locationTag: String = "",
    val mediaType: String = MediaType.BUNDLED_REEL.wireValue,
    val mediaRef: String = "hunza",
    val visibility: String = Visibility.PUBLIC.wireValue,
    val likeCount: Long = 0L,
    val commentCount: Long = 0L,
    val shareCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoComment(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val ownerId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val text: String = "",
    val visibility: String = Visibility.PUBLIC.wireValue,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserLike(
    @DocumentId val id: String = "",
    val userId: String = "",
    val videoId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserFollow(
    @DocumentId val id: String = "",
    val userId: String = "",
    val creatorKey: String = "",
    val creatorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

/**
 * Unified UI model combining user-uploaded Firestore videos with curated PakTok showcase reels.
 */
data class FeedVideo(
    val id: String,
    val ownerId: String,
    val creatorName: String,
    val creatorHandle: String,
    val creatorKey: String,
    val creatorAvatarKey: String,
    val caption: String,
    val soundTitle: String,
    val locationTag: String,
    val mediaType: MediaType,
    val mediaRef: String,
    val visibility: Visibility,
    val likeCount: Long,
    val commentCount: Long,
    val shareCount: Long,
    val isShowcase: Boolean,
    val createdAt: Timestamp? = null,
    val likedByMe: Boolean = false,
    val followedByMe: Boolean = false
)

object ShowcaseCatalog {
    val featuredReels: List<FeedVideo> = listOf(
        FeedVideo(
            id = "reel_hunza",
            ownerId = "paktok_official",
            creatorName = "Zainab Tariq",
            creatorHandle = "hunza_lens",
            creatorKey = "hunza_lens",
            creatorAvatarKey = "hunza",
            caption = "Golden hour hitting Rakaposhi peak above the winding Hunza pass. Nothing feels quite like northern Pakistan. #Hunza #TravelPakistan #GoldenHour",
            soundTitle = "Original sound · Mountain Breeze Acoustic",
            locationTag = "Hunza Valley, GB",
            mediaType = MediaType.BUNDLED_REEL,
            mediaRef = "hunza",
            visibility = Visibility.PUBLIC,
            likeCount = 48_200L,
            commentCount = 0L,
            shareCount = 3_410L,
            isShowcase = true
        ),
        FeedVideo(
            id = "reel_lahore",
            ownerId = "paktok_official",
            creatorName = "Hamza Qureshi",
            creatorHandle = "lahore_bites",
            creatorKey = "lahore_bites",
            creatorAvatarKey = "lahore",
            caption = "Midnight seekh kebabs under glowing lanterns with Badshahi Mosque watching over the street. Rate this view out of 10! #Lahore #FoodStreet #DesiFood",
            soundTitle = "Dhol & Night Market Groove · Hamza Qureshi",
            locationTag = "Fort Road, Lahore",
            mediaType = MediaType.BUNDLED_REEL,
            mediaRef = "lahore",
            visibility = Visibility.PUBLIC,
            likeCount = 91_750L,
            commentCount = 0L,
            shareCount = 7_820L,
            isShowcase = true
        ),
        FeedVideo(
            id = "reel_karachi",
            ownerId = "paktok_official",
            creatorName = "Areeba Siddiqui",
            creatorHandle = "karachi_waves",
            creatorKey = "karachi_waves",
            creatorAvatarKey = "karachi",
            caption = "Electric pink skies over Clifton right after the sea breeze kicks in. Karachi sunsets never miss. #Karachi #CliftonBeach #TwilightVibes",
            soundTitle = "Coastal Lo-Fi Mix · Areeba Siddiqui",
            locationTag = "Clifton, Karachi",
            mediaType = MediaType.BUNDLED_REEL,
            mediaRef = "karachi",
            visibility = Visibility.PUBLIC,
            likeCount = 63_400L,
            commentCount = 0L,
            shareCount = 4_950L,
            isShowcase = true
        ),
        FeedVideo(
            id = "reel_music",
            ownerId = "paktok_official",
            creatorName = "Bilal Afridi",
            creatorHandle = "rubab_live",
            creatorKey = "rubab_live",
            creatorAvatarKey = "music",
            caption = "Late night unplugged rubab session in a packed basement room. Turn your volume up and feel every note. #Rubab #PakMusic #LiveSession",
            soundTitle = "Midnight Rubab Improv · Bilal Afridi",
            locationTag = "Peshawar, KP",
            mediaType = MediaType.BUNDLED_REEL,
            mediaRef = "music",
            visibility = Visibility.PUBLIC,
            likeCount = 124_600L,
            commentCount = 0L,
            shareCount = 11_240L,
            isShowcase = true
        )
    )
}
