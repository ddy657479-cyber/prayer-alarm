package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.ui.graphics.vector.ImageVector

fun iconForPrayerLabel(label: String): ImageVector {
    val trimmed = label.trim()
    return when {
        trimmed.contains("فجر") -> Icons.Rounded.WbTwilight
        trimmed.contains("ظهر") -> Icons.Rounded.WbSunny
        trimmed.contains("عصر") -> Icons.Rounded.LightMode
        trimmed.contains("مغرب") -> Icons.Rounded.WbTwilight
        trimmed.contains("عشاء") -> Icons.Rounded.Bedtime
        else -> Icons.Rounded.Alarm
    }
}
