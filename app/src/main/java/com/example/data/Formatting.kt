package com.example.data

import com.example.R
import com.google.firebase.Timestamp
import java.util.Locale
import kotlin.math.abs

fun formatCompactCount(count: Long): String {
    val safe = count.coerceAtLeast(0L)
    return when {
        safe >= 1_000_000L -> String.format(Locale.US, "%.1fM", safe / 1_000_000.0).replace(".0M", "M")
        safe >= 1_000L -> String.format(Locale.US, "%.1fK", safe / 1_000.0).replace(".0K", "K")
        else -> safe.toString()
    }
}

fun formatRelativeTime(timestamp: Timestamp?): String {
    val ts = timestamp ?: return "Just now"
    val diffMs = abs(System.currentTimeMillis() - ts.toDate().time)
    val seconds = diffMs / 1000L
    val minutes = seconds / 60L
    val hours = minutes / 60L
    val days = hours / 24L
    return when {
        seconds < 45L -> "Just now"
        minutes < 60L -> "${minutes}m"
        hours < 24L -> "${hours}h"
        days < 7L -> "${days}d"
        else -> "${days / 7L}w"
    }
}

fun sanitizeFirestoreId(raw: String): String {
    val cleaned = raw.trim()
        .lowercase(Locale.US)
        .replace(Regex("[^a-z0-9_\\-]"), "_")
        .replace(Regex("_+"), "_")
        .trim('_')
    return cleaned.take(64).ifBlank { "creator" }
}

fun sanitizeHandle(raw: String): String {
    val cleaned = raw.trim()
        .removePrefix("@")
        .lowercase(Locale.US)
        .replace(Regex("[^a-z0-9_.]"), "_")
        .replace(Regex("_+"), "_")
        .trim('_')
    val padded = if (cleaned.length < 2) "${cleaned}pk" else cleaned
    return padded.take(40)
}

fun resolveShowcaseDrawable(key: String): Int = when (key) {
    "hunza" -> R.drawable.img_feed_hunza_1798020423335
    "lahore" -> R.drawable.img_feed_lahore_1798020425952
    "karachi" -> R.drawable.img_feed_karachi_1798020424393
    "music" -> R.drawable.img_feed_music_1798020424393
    else -> R.drawable.img_feed_hunza_1798020423335
}
