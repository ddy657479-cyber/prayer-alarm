package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ThemeMode
import com.example.ui.AdhkarScreen
import com.example.ui.AlarmEditorScreen
import com.example.ui.AlarmsScreen
import com.example.ui.QiblaScreen
import com.example.ui.SettingsScreen
import com.example.ui.theme.PrayerAlarmTheme
import com.example.viewmodel.PrayerAlarmViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: PrayerAlarmViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialTab = intent?.getIntExtra(EXTRA_OPEN_TAB, TAB_HOME) ?: TAB_HOME

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = uiState.themeMode != ThemeMode.LIGHT

            var selectedTab by remember { mutableIntStateOf(initialTab) }
            var hasNotificationPermission by remember {
                mutableStateOf(checkNotificationPermission())
            }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                hasNotificationPermission = granted
            }

            val locationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { result ->
                val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
                if (granted) {
                    viewModel.detectGpsLocation()
                }
            }

            fun requestGpsLocation() {
                if (hasLocationPermission()) {
                    viewModel.detectGpsLocation()
                } else {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        )
                    )
                }
            }

            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(uiState.statusMessage) {
                val message = uiState.statusMessage ?: return@LaunchedEffect
                snackbarHostState.showSnackbar(message)
                viewModel.clearStatusMessage()
            }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            PrayerAlarmTheme(
                darkTheme = darkTheme,
                palette = uiState.themePalette,
                forceRtl = true
            ) {
                Crossfade(
                    targetState = uiState.editingDraft != null,
                    animationSpec = tween(durationMillis = 200),
                    label = "editor_crossfade"
                ) { isEditing ->
                    val draft = uiState.editingDraft
                    if (isEditing && draft != null) {
                        AlarmEditorScreen(
                            draft = draft,
                            isPreviewPlaying = uiState.isPreviewPlaying,
                            isSavingAudio = uiState.isSavingAudio,
                            snackbarHostState = snackbarHostState,
                            onUpdateDraft = viewModel::updateDraft,
                            onAudioFilePicked = viewModel::selectCustomAudioFile,
                            onSystemRingtonePicked = viewModel::selectSystemRingtone,
                            onShowMessage = viewModel::showMessage,
                            onTogglePreview = viewModel::toggleSoundPreview,
                            onStopPreview = viewModel::stopSoundPreview,
                            onTestRing = viewModel::triggerDraftTestRing,
                            onSave = viewModel::saveDraft,
                            onDelete = draft.existingId?.let { id -> { viewModel.deleteAlarm(id) } },
                            onBack = viewModel::closeEditor
                        )
                    } else {
                        if (selectedTab != TAB_HOME) {
                            BackHandler { selectedTab = TAB_HOME }
                        }

                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                            topBar = {
                                val title = when (selectedTab) {
                                    TAB_QIBLA -> "اتجاه القبلة"
                                    TAB_ADHKAR -> "الأذكار"
                                    TAB_SETTINGS -> "الإعدادات"
                                    else -> "منبه الصلاة"
                                }
                                TopAppBar(
                                    title = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .shadow(
                                                        6.dp,
                                                        CircleShape,
                                                        ambientColor = MaterialTheme.colorScheme.secondary,
                                                        spotColor = MaterialTheme.colorScheme.secondary
                                                    )
                                                    .background(MaterialTheme.colorScheme.secondary, CircleShape)
                                            )
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.headlineMedium
                                            )
                                        }
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.background,
                                        titleContentColor = MaterialTheme.colorScheme.onBackground
                                    ),
                                    actions = {
                                        IconButton(
                                            onClick = { shareApp() },
                                            modifier = Modifier.testTag("top_share_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Share,
                                                contentDescription = "مشاركة التطبيق",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.triggerTestRing() },
                                            modifier = Modifier.testTag("test_ring_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.NotificationsActive,
                                                contentDescription = "معاينة الرنين",
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = viewModel::cycleThemeMode,
                                            modifier = Modifier.testTag("theme_toggle_button")
                                        ) {
                                            Icon(
                                                imageVector = if (darkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                                contentDescription = "تبديل الوضع الليلي/الفاتح",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                )
                            },
                            floatingActionButton = {
                                if (selectedTab == TAB_HOME) {
                                    FloatingActionButton(
                                        onClick = { viewModel.openNewAlarmEditor(null) },
                                        modifier = Modifier
                                            .shadow(
                                                12.dp,
                                                RoundedCornerShape(16.dp),
                                                ambientColor = MaterialTheme.colorScheme.primary,
                                                spotColor = MaterialTheme.colorScheme.secondary
                                            )
                                            .testTag("add_alarm_fab"),
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White,
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "إضافة منبه"
                                        )
                                    }
                                }
                            },
                            bottomBar = {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    windowInsets = WindowInsets.navigationBars,
                                    tonalElevation = 0.dp
                                ) {
                                    val navColors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.secondary,
                                        selectedTextColor = MaterialTheme.colorScheme.secondary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == TAB_HOME,
                                        onClick = { selectedTab = TAB_HOME },
                                        icon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                                        label = { Text("الرئيسية") },
                                        colors = navColors,
                                        modifier = Modifier.testTag("nav_home")
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == TAB_QIBLA,
                                        onClick = { selectedTab = TAB_QIBLA },
                                        icon = { Icon(Icons.Rounded.Explore, contentDescription = null) },
                                        label = { Text("القبلة") },
                                        colors = navColors,
                                        modifier = Modifier.testTag("nav_qibla")
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == TAB_ADHKAR,
                                        onClick = { selectedTab = TAB_ADHKAR },
                                        icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                                        label = { Text("الأذكار") },
                                        colors = navColors,
                                        modifier = Modifier.testTag("nav_adhkar")
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == TAB_SETTINGS,
                                        onClick = { selectedTab = TAB_SETTINGS },
                                        icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                                        label = { Text("الإعدادات") },
                                        colors = navColors,
                                        modifier = Modifier.testTag("nav_settings")
                                    )
                                }
                            }
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                Crossfade(
                                    targetState = selectedTab,
                                    animationSpec = tween(180),
                                    label = "tab_crossfade"
                                ) { tab ->
                                    when (tab) {
                                        TAB_HOME -> AlarmsScreen(
                                            uiState = uiState,
                                            hasNotificationPermission = hasNotificationPermission,
                                            onRequestNotificationPermission = {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                }
                                            },
                                            onOpenExactAlarmSettings = { openExactAlarmSettings() },
                                            onRequestGps = { requestGpsLocation() },
                                            onOpenSettings = { selectedTab = TAB_SETTINGS },
                                            onTogglePrayerAdhan = viewModel::togglePrayerAdhan,
                                            onToggleAlarm = viewModel::toggleAlarm,
                                            onEditAlarm = viewModel::openEditAlarmEditor,
                                            onDeleteAlarm = viewModel::deleteAlarm,
                                            onAddAlarm = viewModel::openNewAlarmEditor
                                        )
                                        TAB_QIBLA -> QiblaScreen(
                                            uiState = uiState,
                                            onRequestGps = { requestGpsLocation() }
                                        )
                                        TAB_ADHKAR -> AdhkarScreen()
                                        TAB_SETTINGS -> SettingsScreen(
                                            uiState = uiState,
                                            onSelectPalette = viewModel::setThemePalette,
                                            onSetDarkTheme = viewModel::setDarkTheme,
                                            onSelectCity = viewModel::selectCity,
                                            onRequestGps = { requestGpsLocation() },
                                            onSelectMethod = viewModel::setCalculationMethod,
                                            onSetAutoAdhan = viewModel::setAutoAdhanEnabled,
                                            onSetPrePrayerMinutes = viewModel::setPrePrayerReminderMinutes,
                                            onSetAutoSilent = viewModel::setAutoSilentEnabled,
                                            onSetAdhkarReminder = viewModel::setAdhkarReminderEnabled,
                                            onAdhanAudioPicked = viewModel::selectGlobalAdhanAudio,
                                            onAdhanRingtonePicked = viewModel::selectGlobalAdhanRingtone,
                                            onShowMessage = viewModel::showMessage,
                                            onTogglePreview = viewModel::toggleSoundPreview
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissionsAndData()
    }

    private fun checkNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    private fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
    }

    private fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:$packageName")
            }
            runCatching { startActivity(intent) }.onFailure {
                val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(fallback)
            }
        }
    }

    private fun shareApp() {
        val shareText = "جرّب تطبيق منبه الصلاة لمواقيت الصلاة والأذان التلقائي واتجاه القبلة وأذكار ما بعد الصلاة:\nhttps://github.com"
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "تطبيق منبه الصلاة")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        startActivity(Intent.createChooser(shareIntent, "مشاركة التطبيق"))
    }

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
        const val TAB_HOME = 0
        const val TAB_QIBLA = 1
        const val TAB_ADHKAR = 2
        const val TAB_SETTINGS = 3
    }
}
