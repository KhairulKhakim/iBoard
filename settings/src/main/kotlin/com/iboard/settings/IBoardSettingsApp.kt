package com.iboard.settings

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.iboard.clipboard.ClipboardHistoryManager
import com.iboard.privacy.PrivacyPreferences
import com.iboard.suggestion.PersonalizedDictionary
import com.iboard.themes.KeyboardPreferences
import com.iboard.themes.KeyboardSettingsRepository
import com.iboard.themes.ThemeMode
import com.iboard.themes.ToolbarAction
import kotlin.math.roundToInt

private object Routes {
    const val HOME = "home"
    const val ONBOARDING = "onboarding"
    const val KEYBOARD_SETTINGS = "keyboard_settings"
    const val THEMES = "themes"
    const val LANGUAGES = "languages"
    const val PRIVACY = "privacy"
}

@Composable
fun IBoardSettingsApp(
    requestMicPermissionOnLaunch: Boolean = false
) {
    val context = LocalContext.current
    val settingsRepo = remember { KeyboardSettingsRepository(context) }
    val privacyPrefs = remember { PrivacyPreferences(context) }
    val personalizedDict = remember { PersonalizedDictionary(context) }
    val clipboardManager = remember { ClipboardHistoryManager(context, privacyPrefs) }

    val prefs by settingsRepo.preferences.collectAsState()
    val privacyState by privacyPrefs.state.collectAsState()
    val learnedWords by personalizedDict.words.collectAsState()
    val clipboardItems by clipboardManager.items.collectAsState()

    var imeStatus by remember { mutableStateOf(ImeStatusHelper.checkStatus(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                imeStatus = ImeStatusHelper.checkStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(requestMicPermissionOnLaunch) {
        if (requestMicPermissionOnLaunch) {
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val isDark = isSystemInDarkTheme()
    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = Color(0xFF0A84FF),
            background = Color(0xFF1C1C1E),
            surface = Color(0xFF2C2C2E)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF007AFF),
            background = Color(0xFFF2F2F7),
            surface = Color(0xFFFFFFFF)
        )
    }

    MaterialTheme(colorScheme = colorScheme) {
        val navController = rememberNavController()
        val startDest = if (!prefs.onboardingCompleted && (!imeStatus.isEnabled || !imeStatus.isSelected)) {
            Routes.ONBOARDING
        } else {
            Routes.HOME
        }

        NavHost(navController = navController, startDestination = startDest) {
            composable(Routes.ONBOARDING) {
                OnboardingScreen(
                    imeStatus = imeStatus,
                    onEnableClick = { ImeStatusHelper.openSystemImeSettings(context) },
                    onSelectClick = {
                        ImeStatusHelper.showInputMethodPicker(context)
                        imeStatus = ImeStatusHelper.checkStatus(context)
                    },
                    onContinue = {
                        settingsRepo.setOnboardingCompleted(true)
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.ONBOARDING) { inclusive = true }
                        }
                    }
                )
            }
            composable(Routes.HOME) {
                HomeScreen(
                    imeStatus = imeStatus,
                    prefs = prefs,
                    onRefreshStatus = { imeStatus = ImeStatusHelper.checkStatus(context) },
                    onEnableKeyboard = { ImeStatusHelper.openSystemImeSettings(context) },
                    onSelectKeyboard = {
                        ImeStatusHelper.showInputMethodPicker(context)
                        imeStatus = ImeStatusHelper.checkStatus(context)
                    },
                    onOpenOnboarding = { navController.navigate(Routes.ONBOARDING) },
                    onOpenKeyboardSettings = { navController.navigate(Routes.KEYBOARD_SETTINGS) },
                    onOpenThemes = { navController.navigate(Routes.THEMES) },
                    onOpenLanguages = { navController.navigate(Routes.LANGUAGES) },
                    onOpenPrivacy = { navController.navigate(Routes.PRIVACY) }
                )
            }
            composable(Routes.KEYBOARD_SETTINGS) {
                KeyboardSettingsScreen(
                    prefs = prefs,
                    repo = settingsRepo,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.THEMES) {
                ThemesScreen(
                    prefs = prefs,
                    repo = settingsRepo,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.LANGUAGES) {
                LanguagesScreen(
                    prefs = prefs,
                    repo = settingsRepo,
                    onRequestMic = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.PRIVACY) {
                PrivacySettingsScreen(
                    privacyState = privacyState,
                    privacyPrefs = privacyPrefs,
                    learnedWords = learnedWords,
                    clipboardCount = clipboardItems.size,
                    onAddWord = { personalizedDict.addCustomWord(it) },
                    onDeleteWord = { personalizedDict.removeWord(it) },
                    onClearLearned = { personalizedDict.clearAll() },
                    onClearClipboard = { clipboardManager.clearAll() },
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OnboardingScreen(
    imeStatus: ImeActivationStatus,
    onEnableClick: () -> Unit,
    onSelectClick: () -> Unit,
    onContinue: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Welcome to iBoard") })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "iOS Style Keyboard for Android",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Set up iBoard in 2 quick steps to type with an authentic iPhone keyboard design and smart Gboard-style features.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            StepCard(
                stepNumber = "1",
                title = "Enable iBoard in Android Settings",
                subtitle = if (imeStatus.isEnabled) "Enabled and ready" else "Toggle iBoard on in System Keyboard Settings",
                done = imeStatus.isEnabled,
                buttonText = if (imeStatus.isEnabled) "Enabled" else "Enable Keyboard",
                onClick = onEnableClick
            )

            StepCard(
                stepNumber = "2",
                title = "Select iBoard as Active Keyboard",
                subtitle = if (imeStatus.isSelected) "Currently active keyboard" else "Choose iBoard from the input method picker",
                done = imeStatus.isSelected,
                buttonText = if (imeStatus.isSelected) "Selected" else "Select Keyboard",
                onClick = onSelectClick
            )

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (imeStatus.isEnabled && imeStatus.isSelected) "Start Using iBoard" else "Continue to Settings")
            }
        }
    }
}

@Composable
private fun StepCard(
    stepNumber: String,
    title: String,
    subtitle: String,
    done: Boolean,
    buttonText: String,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(if (done) Color(0xFF34C759) else MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (done) "✓" else stepNumber,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, fontWeight = FontWeight.SemiBold)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            OutlinedButton(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(buttonText)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    imeStatus: ImeActivationStatus,
    prefs: KeyboardPreferences,
    onRefreshStatus: () -> Unit,
    onEnableKeyboard: () -> Unit,
    onSelectKeyboard: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onOpenKeyboardSettings: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenLanguages: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    var testText by remember { mutableStateOf("") }
    var testFieldMode by remember { mutableStateOf("Standard") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("iBoard", fontWeight = FontWeight.Bold)
                        Text(
                            "iOS Style Keyboard for Android",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    TextButton(onClick = onOpenOnboarding) {
                        Text("Setup Guide")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(Modifier.height(2.dp))

            // Activation Status Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val allReady = imeStatus.isEnabled && imeStatus.isSelected
                        Icon(
                            imageVector = if (allReady) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (allReady) Color(0xFF34C759) else Color(0xFFFF9500)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    allReady -> "iBoard is Active"
                                    imeStatus.isEnabled -> "iBoard Enabled — Tap Select Keyboard"
                                    else -> "iBoard Not Yet Enabled"
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Enabled: ${if (imeStatus.isEnabled) "Yes" else "No"} • Selected: ${if (imeStatus.isSelected) "Yes" else "No"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = onRefreshStatus) { Text("Refresh") }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onEnableKeyboard,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("1. Enable Keyboard", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onSelectKeyboard,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("2. Select Keyboard", maxLines = 1)
                        }
                    }
                }
            }

            // Main Settings Actions
            SectionCard("Customization & Features") {
                NavRow(
                    icon = Icons.Default.Settings,
                    title = "Keyboard Settings",
                    subtitle = "Autocorrect, swipe typing, haptics, height & toolbar",
                    onClick = onOpenKeyboardSettings
                )
                HorizontalDivider(Modifier.padding(start = 52.dp))
                NavRow(
                    icon = Icons.Default.Palette,
                    title = "Themes",
                    subtitle = "Current: ${prefs.themeMode.name.lowercase().replaceFirstChar { it.uppercase() }}",
                    onClick = onOpenThemes
                )
                HorizontalDivider(Modifier.padding(start = 52.dp))
                NavRow(
                    icon = Icons.Default.Language,
                    title = "Languages",
                    subtitle = "Active: ${if (prefs.activeLanguage == "id") "Indonesian" else "English"} • Multilingual ${if (prefs.multilingualEnabled) "On" else "Off"}",
                    onClick = onOpenLanguages
                )
                HorizontalDivider(Modifier.padding(start = 52.dp))
                NavRow(
                    icon = Icons.Default.Security,
                    title = "Privacy Settings",
                    subtitle = "Local-first prediction, clipboard & dictionary controls",
                    onClick = onOpenPrivacy
                )
            }

            // Interactive Live Test Playground
            SectionCard("Test iBoard Live") {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Standard", "Email", "Password", "Number").forEach { mode ->
                            FilterChip(
                                selected = testFieldMode == mode,
                                onClick = {
                                    testFieldMode = mode
                                    testText = ""
                                },
                                label = { Text(mode, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    val keyboardOptions = when (testFieldMode) {
                        "Email" -> KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)
                        "Password" -> KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done)
                        "Number" -> KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done)
                        else -> KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Send)
                    }

                    OutlinedTextField(
                        value = testText,
                        onValueChange = { testText = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Tap here to test ($testFieldMode)") },
                        placeholder = { Text("Type with iBoard…") },
                        keyboardOptions = keyboardOptions,
                        visualTransformation = if (testFieldMode == "Password") {
                            PasswordVisualTransformation()
                        } else {
                            VisualTransformation.None
                        },
                        singleLine = testFieldMode != "Standard"
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KeyboardSettingsScreen(
    prefs: KeyboardPreferences,
    repo: KeyboardSettingsRepository,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Keyboard Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionCard("Typing Preferences") {
                ToggleRow("Autocorrect", "Fix typos automatically on space", prefs.autocorrectEnabled) {
                    repo.setAutocorrectEnabled(it)
                }
                HorizontalDivider()
                ToggleRow("Suggestion Bar", "Show predictive word suggestions", prefs.suggestionBarEnabled) {
                    repo.setSuggestionBarEnabled(it)
                }
                HorizontalDivider()
                ToggleRow("Swipe Typing", "Glide across keys to type words", prefs.swipeTypingEnabled) {
                    repo.setSwipeTypingEnabled(it)
                }
                HorizontalDivider()
                ToggleRow("Auto-Capitalization", "Capitalize first letter of sentences", prefs.autoCapitalizationEnabled) {
                    repo.setAutoCapitalizationEnabled(it)
                }
                HorizontalDivider()
                ToggleRow("Double-Space Period", "Double-tap spacebar inserts \". \"", prefs.doubleSpacePeriodEnabled) {
                    repo.setDoubleSpacePeriodEnabled(it)
                }
                HorizontalDivider()
                ToggleRow("Smart Punctuation", "Trim spacing before punctuation", prefs.smartPunctuationEnabled) {
                    repo.setSmartPunctuationEnabled(it)
                }
                HorizontalDivider()
                ToggleRow("Haptic Feedback", "Subtle vibration on key press", prefs.hapticFeedbackEnabled) {
                    repo.setHapticFeedbackEnabled(it)
                }
                HorizontalDivider()
                ToggleRow("Sound Feedback", "iOS-style key click sounds", prefs.soundFeedbackEnabled) {
                    repo.setSoundFeedbackEnabled(it)
                }
            }

            SectionCard("Layout & Dimensions") {
                ToggleRow("Key Popup Preview", "Enlarged character above pressed key", prefs.showKeyPopup) {
                    repo.setShowKeyPopup(it)
                }
                HorizontalDivider()
                ToggleRow("Number Row", "Dedicated 1–0 row above QWERTY", prefs.showNumberRow) {
                    repo.setShowNumberRow(it)
                }
                HorizontalDivider()
                ToggleRow("Key Borders", "Subtle outline around keys", prefs.showKeyBorder) {
                    repo.setShowKeyBorder(it)
                }
                HorizontalDivider()
                SliderRow(
                    title = "Keyboard Height",
                    valueText = "${(prefs.heightScale * 100).roundToInt()}%",
                    value = prefs.heightScale,
                    range = 0.80f..1.30f,
                    onChange = { repo.setHeightScale(it) }
                )
                HorizontalDivider()
                SliderRow(
                    title = "Horizontal Key Spacing",
                    valueText = "${prefs.keyHorizontalSpacingDp.roundToInt()} dp",
                    value = prefs.keyHorizontalSpacingDp,
                    range = 2f..12f,
                    onChange = { repo.setKeyHorizontalSpacingDp(it) }
                )
                HorizontalDivider()
                SliderRow(
                    title = "Font Size",
                    valueText = "${prefs.fontSizeSp.roundToInt()} sp",
                    value = prefs.fontSizeSp,
                    range = 16f..28f,
                    onChange = { repo.setFontSizeSp(it) }
                )
                HorizontalDivider()
                SliderRow(
                    title = "Key Corner Radius",
                    valueText = "${prefs.keyCornerRadiusDp.roundToInt()} dp",
                    value = prefs.keyCornerRadiusDp,
                    range = 2f..14f,
                    onChange = { repo.setKeyCornerRadiusDp(it) }
                )
            }

            SectionCard("Keyboard Toolbar") {
                ToggleRow(
                    title = "Show Toolbar",
                    subtitle = "Hide for a cleaner classic iPhone appearance",
                    checked = prefs.showToolbar,
                    onCheckedChange = { repo.setShowToolbar(it) }
                )
                if (prefs.showToolbar) {
                    HorizontalDivider()
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Visible Toolbar Buttons",
                            style = MaterialTheme.typography.labelLarge
                        )
                        ToolbarAction.entries.forEach { action ->
                            val enabled = prefs.toolbarActions.contains(action)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(action.label, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = { checked ->
                                        val next = if (checked) {
                                            (prefs.toolbarActions + action).distinct()
                                        } else {
                                            prefs.toolbarActions.filterNot { it == action }
                                        }
                                        repo.setToolbarActions(next)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemesScreen(
    prefs: KeyboardPreferences,
    repo: KeyboardSettingsRepository,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Themes") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionCard("Theme Mode") {
                ThemeOptionRow("Follow System", "Automatically switch Light & Dark", prefs.themeMode == ThemeMode.SYSTEM) {
                    repo.setThemeMode(ThemeMode.SYSTEM)
                }
                HorizontalDivider()
                ThemeOptionRow("iOS Light", "#D1D5DB background • #FFFFFF keys", prefs.themeMode == ThemeMode.LIGHT) {
                    repo.setThemeMode(ThemeMode.LIGHT)
                }
                HorizontalDivider()
                ThemeOptionRow("iOS Dark", "#25262B background • #55565C keys", prefs.themeMode == ThemeMode.DARK) {
                    repo.setThemeMode(ThemeMode.DARK)
                }
                HorizontalDivider()
                ThemeOptionRow("Custom Palette", "Choose custom colors below", prefs.themeMode == ThemeMode.CUSTOM) {
                    repo.setThemeMode(ThemeMode.CUSTOM)
                }
            }

            SectionCard("Custom Color Presets") {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Tap a preset to customize:", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ColorPresetChip("Midnight", Color(0xFF161B26), Color(0xFF283144)) {
                            repo.applyCustomPalette(
                                bg = AndroidColor.parseColor("#161B26"),
                                key = AndroidColor.parseColor("#283144"),
                                special = AndroidColor.parseColor("#1E2534"),
                                text = AndroidColor.parseColor("#FFFFFF"),
                                accent = AndroidColor.parseColor("#3B82F6")
                            )
                        }
                        ColorPresetChip("Ivory", Color(0xFFE8E4DF), Color(0xFFFFFCF8)) {
                            repo.applyCustomPalette(
                                bg = AndroidColor.parseColor("#E8E4DF"),
                                key = AndroidColor.parseColor("#FFFCF8"),
                                special = AndroidColor.parseColor("#C9C2B8"),
                                text = AndroidColor.parseColor("#202124"),
                                accent = AndroidColor.parseColor("#007AFF")
                            )
                        }
                        ColorPresetChip("Forest", Color(0xFF1B2B24), Color(0xFF2D453A)) {
                            repo.applyCustomPalette(
                                bg = AndroidColor.parseColor("#1B2B24"),
                                key = AndroidColor.parseColor("#2D453A"),
                                special = AndroidColor.parseColor("#22362D"),
                                text = AndroidColor.parseColor("#F1F5F2"),
                                accent = AndroidColor.parseColor("#34C759")
                            )
                        }
                    }
                }
            }

            // Live Mini Keyboard Preview
            val previewBg = when (prefs.themeMode) {
                ThemeMode.LIGHT -> Color(0xFFD1D5DB)
                ThemeMode.DARK -> Color(0xFF25262B)
                ThemeMode.SYSTEM -> if (isSystemInDarkTheme()) Color(0xFF25262B) else Color(0xFFD1D5DB)
                ThemeMode.CUSTOM -> Color(prefs.customBackgroundColor)
            }
            val previewKey = when (prefs.themeMode) {
                ThemeMode.LIGHT -> Color(0xFFFFFFFF)
                ThemeMode.DARK -> Color(0xFF55565C)
                ThemeMode.SYSTEM -> if (isSystemInDarkTheme()) Color(0xFF55565C) else Color(0xFFFFFFFF)
                ThemeMode.CUSTOM -> Color(prefs.customKeyColor)
            }
            val previewSpecial = when (prefs.themeMode) {
                ThemeMode.LIGHT -> Color(0xFFADB5C0)
                ThemeMode.DARK -> Color(0xFF3A3B40)
                ThemeMode.SYSTEM -> if (isSystemInDarkTheme()) Color(0xFF3A3B40) else Color(0xFFADB5C0)
                ThemeMode.CUSTOM -> Color(prefs.customSpecialKeyColor)
            }
            val previewText = when (prefs.themeMode) {
                ThemeMode.LIGHT -> Color(0xFF202124)
                ThemeMode.DARK -> Color(0xFFFFFFFF)
                ThemeMode.SYSTEM -> if (isSystemInDarkTheme()) Color(0xFFFFFFFF) else Color(0xFF202124)
                ThemeMode.CUSTOM -> Color(prefs.customTextColor)
            }

            SectionCard("Live Preview") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(previewBg)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p").forEach { k ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(prefs.keyCornerRadiusDp.dp))
                                    .background(previewKey),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(k, color = previewText)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1.4f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(prefs.keyCornerRadiusDp.dp))
                                .background(previewSpecial),
                            contentAlignment = Alignment.Center
                        ) { Text("123", color = previewText, style = MaterialTheme.typography.labelSmall) }
                        Box(
                            modifier = Modifier
                                .weight(5f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(prefs.keyCornerRadiusDp.dp))
                                .background(previewKey),
                            contentAlignment = Alignment.Center
                        ) { Text("space", color = previewText, style = MaterialTheme.typography.labelSmall) }
                        Box(
                            modifier = Modifier
                                .weight(2f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(prefs.keyCornerRadiusDp.dp))
                                .background(Color(0xFF007AFF)),
                            contentAlignment = Alignment.Center
                        ) { Text("return", color = Color.White, style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguagesScreen(
    prefs: KeyboardPreferences,
    repo: KeyboardSettingsRepository,
    onRequestMic: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val hasMic = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Languages & Voice") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionCard("Active Keyboard Language") {
                ThemeOptionRow("English (US)", "EN dictionary & voice locale en-US", prefs.activeLanguage == "en") {
                    repo.setActiveLanguage("en")
                }
                HorizontalDivider()
                ThemeOptionRow("Bahasa Indonesia", "ID dictionary & voice locale id-ID", prefs.activeLanguage == "id") {
                    repo.setActiveLanguage("id")
                }
            }

            SectionCard("Multilingual Typing") {
                ToggleRow(
                    title = "Multilingual Suggestions",
                    subtitle = "Predict both Indonesian and English words simultaneously",
                    checked = prefs.multilingualEnabled,
                    onCheckedChange = { repo.setMultilingualEnabled(it) }
                )
            }

            SectionCard("Voice Typing Permission") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Microphone Access", fontWeight = FontWeight.Medium)
                        Text(
                            if (hasMic) "Granted for English & Indonesian voice typing" else "Required for Voice Typing button",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!hasMic) {
                        Button(onClick = onRequestMic) { Text("Grant") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PrivacySettingsScreen(
    privacyState: com.iboard.privacy.PrivacySettingsState,
    privacyPrefs: PrivacyPreferences,
    learnedWords: Map<String, Int>,
    clipboardCount: Int,
    onAddWord: (String) -> Unit,
    onDeleteWord: (String) -> Unit,
    onClearLearned: () -> Unit,
    onClearClipboard: () -> Unit,
    onBack: () -> Unit
) {
    var newWordText by remember { mutableStateOf("") }
    var showConfirmReset by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Privacy & Security") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Local-First Privacy Guarantee", fontWeight = FontWeight.SemiBold)
                    Text(
                        "iBoard works offline without analytics or keylogging. Password fields automatically disable learning, prediction, autocorrect, and clipboard capture.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            SectionCard("Privacy Controls") {
                ToggleRow(
                    title = "Private / Incognito Mode",
                    subtitle = "Pause word learning and clipboard recording",
                    checked = privacyState.incognitoMode,
                    onCheckedChange = { privacyPrefs.setIncognitoMode(it) }
                )
                HorizontalDivider()
                ToggleRow(
                    title = "Personalized Dictionary",
                    subtitle = "Learn frequently typed words locally",
                    checked = privacyState.personalizedDictionaryEnabled,
                    onCheckedChange = { privacyPrefs.setPersonalizedDictionaryEnabled(it) }
                )
                HorizontalDivider()
                ToggleRow(
                    title = "Clipboard History",
                    subtitle = "Keep copied clips locally ($clipboardCount saved)",
                    checked = privacyState.clipboardHistoryEnabled,
                    onCheckedChange = { privacyPrefs.setClipboardHistoryEnabled(it) }
                )
                HorizontalDivider()
                ToggleRow(
                    title = "Exclude Sensitive Clipboard",
                    subtitle = "Skip clips marked sensitive by Android or password managers",
                    checked = privacyState.excludeSensitiveClipboard,
                    onCheckedChange = { privacyPrefs.setExcludeSensitiveClipboard(it) }
                )
            }

            SectionCard("Local Dictionary (${learnedWords.size} words)") {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newWordText,
                            onValueChange = { newWordText = it },
                            modifier = Modifier.weight(1f),
                            label = { Text("Add custom word") },
                            singleLine = true
                        )
                        Button(
                            onClick = {
                                if (newWordText.isNotBlank()) {
                                    onAddWord(newWordText)
                                    newWordText = ""
                                }
                            }
                        ) { Text("Add") }
                    }

                    learnedWords.keys.sorted().take(25).forEach { word ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(word, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDeleteWord(word) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete word")
                            }
                        }
                    }
                }
            }

            SectionCard("Data Deletion") {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onClearLearned,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clear Learned Words")
                    }
                    OutlinedButton(
                        onClick = onClearClipboard,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clear Clipboard History")
                    }
                    Button(
                        onClick = { showConfirmReset = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF3B30))
                    ) {
                        Text("Delete All Local Data")
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }

    if (showConfirmReset) {
        AlertDialog(
            onDismissRequest = { showConfirmReset = false },
            title = { Text("Delete All Local Data?") },
            text = { Text("This clears your learned dictionary, clipboard history, and resets privacy preferences.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearLearned()
                        onClearClipboard()
                        privacyPrefs.resetAllPrivacyDefaults()
                        showConfirmReset = false
                    }
                ) { Text("Delete", color = Color(0xFFFF3B30)) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmReset = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp)
        )
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun NavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SliderRow(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(valueText, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

@Composable
private fun ThemeOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (selected) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun ColorPresetChip(
    label: String,
    bg: Color,
    key: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(bg)
                .border(1.dp, key, CircleShape)
        )
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}
