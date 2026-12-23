package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.alarm.AlarmScheduler
import com.example.data.DEFAULT_PRAYER_PRESETS
import com.example.data.PrayerAlarm
import com.example.data.PrayerPreset
import com.example.data.SoundType
import com.example.prayer.DailyPrayerTime
import com.example.prayer.PrayerTimesCalculator
import com.example.prayer.PrayerType
import com.example.ui.components.iconForPrayerLabel
import com.example.ui.theme.HeroScrimEnd
import com.example.ui.theme.HeroScrimStart
import com.example.ui.theme.TextWhite
import com.example.viewmodel.PrayerAlarmUiState
import kotlinx.coroutines.delay

@Composable
fun AlarmsScreen(
    uiState: PrayerAlarmUiState,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onRequestGps: () -> Unit,
    onOpenSettings: () -> Unit,
    onTogglePrayerAdhan: (PrayerType, Boolean) -> Unit,
    onToggleAlarm: (Int, Boolean) -> Unit,
    onEditAlarm: (PrayerAlarm) -> Unit,
    onDeleteAlarm: (Int) -> Unit,
    onAddAlarm: (PrayerPreset?) -> Unit
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var pendingDeleteAlarm by remember { mutableStateOf<PrayerAlarm?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    val nextPrayer = remember(uiState.latitude, uiState.longitude, uiState.calculationMethod, nowMillis) {
        PrayerTimesCalculator.findNextPrayer(
            latitude = uiState.latitude,
            longitude = uiState.longitude,
            method = uiState.calculationMethod,
            nowMillis = nowMillis
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = 4.dp,
                bottom = 84.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "hero") {
                CompactNextPrayerBanner(
                    nextPrayer = nextPrayer,
                    cityName = if (uiState.countryName.isNotBlank() && !uiState.cityName.contains("GPS")) {
                        "${uiState.cityName} • ${uiState.countryName}"
                    } else {
                        uiState.cityName
                    },
                    nowMillis = nowMillis,
                    onCityClick = onOpenSettings
                )
            }

            if (!hasNotificationPermission || !uiState.canScheduleExactAlarms) {
                item(key = "permissions") {
                    CompactPermissionNotice(
                        needsNotifications = !hasNotificationPermission,
                        needsExactAlarm = !uiState.canScheduleExactAlarms,
                        onRequestNotifications = onRequestNotificationPermission,
                        onOpenExactAlarmSettings = onOpenExactAlarmSettings
                    )
                }
            }

            // 5 Automatic Prayer Times Card
            item(key = "prayer_times") {
                CompactPrayerTimesCard(
                    prayers = uiState.todaySchedule.prayers,
                    nextPrayerType = nextPrayer.first.type,
                    autoAdhanEnabled = uiState.autoAdhanEnabled,
                    enabledMap = uiState.prayerAdhanEnabledMap,
                    prePrayerMinutes = uiState.prePrayerReminderMinutes,
                    onTogglePrayerAdhan = onTogglePrayerAdhan,
                    onRequestGps = onRequestGps,
                    onOpenSettings = onOpenSettings
                )
            }

            item(key = "quick_presets") {
                CompactPrayerPresetsRow(onPresetClick = { preset -> onAddAlarm(preset) })
            }

            item(key = "section_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, start = 2.dp, end = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "منبهات إضافية",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(
                        onClick = { onAddAlarm(null) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.testTag("inline_add_alarm_button")
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("إضافة", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (uiState.alarms.isEmpty()) {
                item(key = "empty_custom") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = "يمكنك إضافة منبهات مخصصة (مثل قيام الليل أو الضحى) عبر زر +",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            } else {
                items(items = uiState.alarms, key = { it.id }) { alarm ->
                    AnimatedVisibility(visible = true, enter = fadeIn(), exit = fadeOut()) {
                        CompactPrayerAlarmCard(
                            alarm = alarm,
                            onToggle = { enabled -> onToggleAlarm(alarm.id, enabled) },
                            onEdit = { onEditAlarm(alarm) },
                            onDelete = { pendingDeleteAlarm = alarm }
                        )
                    }
                }
            }
        }
    }

    pendingDeleteAlarm?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteAlarm = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("حذف المنبه؟", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = "سيتم حذف «${target.label}» الساعة ${target.formattedFullTime()}.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAlarm(target.id)
                        pendingDeleteAlarm = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("confirm_delete_alarm_button")
                ) { Text("حذف") }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteAlarm = null },
                    modifier = Modifier.testTag("cancel_delete_alarm_button")
                ) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun CompactNextPrayerBanner(
    nextPrayer: Pair<DailyPrayerTime, Long>,
    cityName: String,
    nowMillis: Long,
    onCityClick: () -> Unit
) {
    val (prayer, triggerMillis) = nextPrayer
    val accent = MaterialTheme.colorScheme.secondary

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp)
            .clickable(onClick = onCityClick)
            .testTag("next_alarm_hero_card"),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_violet_1798061276062),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(colors = listOf(HeroScrimStart, HeroScrimEnd))
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = cityName,
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                    }
                    Text(
                        text = "الصلاة القادمة: ${prayer.type.arabicName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                    Text(
                        text = AlarmScheduler.formatCountdownArabic(triggerMillis, nowMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextWhite.copy(alpha = 0.85f)
                    )
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = prayer.formattedHourMinute(),
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = prayer.periodArabic(),
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactPrayerTimesCard(
    prayers: List<DailyPrayerTime>,
    nextPrayerType: PrayerType,
    autoAdhanEnabled: Boolean,
    enabledMap: Map<PrayerType, Boolean>,
    prePrayerMinutes: Int,
    onTogglePrayerAdhan: (PrayerType, Boolean) -> Unit,
    onRequestGps: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_times_card"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "مواقيت الصلاة اليوم",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (autoAdhanEnabled && prePrayerMinutes > 0) {
                        Text(
                            text = "تنبيه قبل $prePrayerMinutes دقائق من الأذان",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = onRequestGps,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("home_gps_button")
                    ) {
                        Text("GPS", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenSettings,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("home_settings_shortcut")
                    ) {
                        Text("المدينة", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            prayers.forEach { prayer ->
                val isNext = prayer.type == nextPrayerType
                val isBellOn = autoAdhanEnabled && (enabledMap[prayer.type] ?: true)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isNext) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = if (isNext) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)) else null
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = iconForPrayerLabel(prayer.type.arabicName),
                                contentDescription = null,
                                tint = if (isNext) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = prayer.type.arabicName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                                color = if (isNext) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = prayer.formattedFull(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isNext) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(
                                onClick = { onTogglePrayerAdhan(prayer.type, !(enabledMap[prayer.type] ?: true)) },
                                modifier = Modifier.testTag("toggle_prayer_adhan_${prayer.type.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = if (isBellOn) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                    contentDescription = if (isBellOn) "إيقاف أذان ${prayer.type.arabicName}" else "تفعيل أذان ${prayer.type.arabicName}",
                                    tint = if (isBellOn) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactPermissionNotice(
    needsNotifications: Boolean,
    needsExactAlarm: Boolean,
    onRequestNotifications: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("permission_banner"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "فعّل الأذونات لرنين دقيق",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row {
                if (needsNotifications) {
                    TextButton(
                        onClick = onRequestNotifications,
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier.testTag("grant_notifications_button")
                    ) { Text("إشعارات", style = MaterialTheme.typography.labelMedium) }
                }
                if (needsExactAlarm) {
                    TextButton(
                        onClick = onOpenExactAlarmSettings,
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier.testTag("grant_exact_alarm_button")
                    ) { Text("دقيق", style = MaterialTheme.typography.labelMedium) }
                }
            }
        }
    }
}

@Composable
private fun CompactPrayerPresetsRow(
    onPresetClick: (PrayerPreset) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        DEFAULT_PRAYER_PRESETS.forEach { preset ->
            Surface(
                onClick = { onPresetClick(preset) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("preset_${preset.name}"),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = iconForPrayerLabel(preset.name),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactPrayerAlarmCard(
    alarm: PrayerAlarm,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onEdit)
            .testTag("alarm_card_${alarm.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (alarm.isEnabled) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(
            width = if (alarm.isEnabled) 1.dp else 0.7.dp,
            color = if (alarm.isEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = alarm.formattedHourMinute(),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (alarm.isEnabled) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = alarm.periodArabic(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = alarm.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = alarm.isEnabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier
                        .scale(0.8f)
                        .testTag("alarm_switch_${alarm.id}"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = alarm.repeatSummary(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (alarm.soundType != SoundType.DEFAULT) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    if (alarm.vibrate) {
                        Icon(
                            imageVector = Icons.Rounded.Vibration,
                            contentDescription = "الاهتزاز مفعل",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_alarm_${alarm.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "تعديل",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_alarm_${alarm.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "حذف",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}
