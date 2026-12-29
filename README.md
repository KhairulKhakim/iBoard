# iBoard — iOS Style Keyboard for Android

**iBoard** is an independent, modular Android Input Method Editor (IME) built with Kotlin, Android's official Input Method Framework (`InputMethodService` + `InputConnection`), low-latency Canvas rendering for the keyboard surface, and Jetpack Compose for the settings and onboarding application.

---

## Architecture (11 Gradle Modules)

```
iBoard/
├── app/                # Application entry, AndroidManifest.xml, IME registration, FileProvider
├── keyboard/           # IBoardInputMethodService, FeedbackController, VoiceInputController
├── keyboard-ui/        # Low-latency Canvas iOS keyboard, KeyPopupOverlay, Toolbar, Panels
├── keyboard-engine/    # Layouts (QWERTY, Symbols, Email, URL, Numeric, Phone), Shift/AutoCap state machine
├── suggestion-engine/  # Offline-first EN & ID dictionaries, bigrams, proximity autocorrect, QuickTranslator
├── gesture-engine/     # Continuous swipe typing path decoder + trail tracking
├── emoji/              # Searchable Unicode EmojiCatalog, recent/frequent tracker, local PNG Stickers & GIF cards
├── clipboard/          # ClipboardHistoryManager with pinning, search, TTL auto-clear, sensitive-clip filter
├── settings/           # Jetpack Compose onboarding, customization, themes, languages, privacy, live test field
├── themes/             # Exact iOS Light/Dark/System/Custom palettes & KeyboardSettingsRepository
└── privacy/            # InputSecurityClassifier (password/PIN/incognito enforcement) & PrivacyPreferences
```

---

## Key Features Implemented

### 1. Authentic iOS-Inspired Keyboard UI
- **Light Mode**: `#D1D5DB` background, `#FFFFFF` keys, `#202124` text, `#ADB5C0` special keys, `#888E96` bottom bevel shadow.
- **Dark Mode**: `#25262B` background, `#55565C` keys, `#FFFFFF` text, `#3A3B40` special keys, `#141518` bottom bevel shadow.
- Automatic theme switching based on Android system Dark/Light mode, plus custom color palettes.
- Authentic iPhone row proportions (`10` / `9` centered / `Shift + 7 + Backspace` / Bottom row), rounded corners, key preview popups (`PopupWindow` extending cleanly above the top row), and horizontal long-press accented character popups.
- Context-aware layouts for Standard, Email (`@`, `.`, `.com`), URL (`.`, `/`, `.com`), Search, Numeric, and Phone fields, plus adaptive Enter action (`return`, `search`, `go`, `send`, `next`, `done`).

### 2. Gboard-Inspired Smart Features
- **Smart Typing**: Offline-first English & Indonesian word suggestions, bigram next-word prediction, QWERTY-proximity weighted autocorrect, local personalized dictionary, auto-capitalization, double-space period, smart punctuation, and multilingual mode.
- **Gesture Typing**: Continuous swipe typing with smooth fading trail, spacebar trackpad cursor movement (long-press or horizontal slide), and swipe-left from Backspace to delete words.
- **Emoji, Stickers & GIFs**: Categorized emoji picker with EN+ID keyword search, recent/frequent tracking, local PNG sticker rendering via `InputConnectionCompat.commitContent()` (with text fallback), and reaction cards.
- **Clipboard**: History tracking, pin/unpin, search filter, delete/clear, TTL auto-cleanup, and Android `EXTRA_IS_SENSITIVE` clip exclusion.
- **Voice Typing**: System `SpeechRecognizer` integration for `en-US` and `id-ID` with explicit `RECORD_AUDIO` permission handling.
- **Customizable Toolbar**: Emoji, Clipboard, Translate (offline EN↔ID quick translator), Voice, Theme switcher, Text Edit D-pad/Copy/Cut/Paste shortcuts, and Settings — or hide the toolbar completely for a pure iPhone keyboard look.

### 3. Privacy & Security
- Zero `INTERNET` permission in `AndroidManifest.xml` — all typing, predictions, clipboard history, and dictionary learning stay strictly on-device.
- Password, PIN, and `IME_FLAG_NO_PERSONALIZED_LEARNING` fields automatically pause predictions, autocorrect, personalized word learning, and clipboard capture.

---

## External Dependencies & Fallbacks
- **Voice Typing (`SpeechRecognizer`)**: Uses Android's built-in `RecognitionService` (`en-US` / `id-ID`). If unavailable or microphone permission is denied, iBoard clearly notifies the user and routes to the permission request flow without crashing.
- **GIF & Sticker Content Providers**: Ships with a self-contained offline sticker PNG generator and GIF expression cards (`LocalMediaCatalog`) plus an `ExternalGifProvider` interface for optional user-configured providers in future builds.
- **Translation**: Ships with an offline EN↔ID phrase and word dictionary (`QuickTranslator`) so translation works without internet access.

---

## Build & Installation Instructions

### Prerequisites
- Android Studio Ladybug / Koala+ (or JDK 17/21 + Android SDK Platform 35)
- Android device or emulator running **Android 10 (API 29) or newer**

### Build Debug APK
```bash
cd iBoard
./gradlew :app:assembleDebug
```
Output APK:
`app/build/outputs/apk/debug/app-debug.apk`

### Run Unit Tests
```bash
./gradlew testDebugUnitTest
```

### Install & Activate on Device
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
1. Open the **iBoard** app.
2. Tap **1. Enable Keyboard** and toggle **iBoard (iOS Style)** ON in Android System Settings.
3. Return to iBoard, tap **2. Select Keyboard**, and choose **iBoard (iOS Style)**.
4. Test immediately in the built-in **Test iBoard Live** playground or any app!

---

## Testing Checklist

Verify each scenario across target apps:
- [ ] **WhatsApp / Telegram**: Rapid typing, autocorrect, Shift/Caps Lock, Emoji insertion, Sticker `commitContent()`, swipe typing, Send action key.
- [ ] **Chrome**: URL bar layout (`.`, `/`, `.com`, `Go` action key), search queries, orientation change (portrait ↔ landscape).
- [ ] **Gmail**: Email field layout (`@`, `.`, `Next` action key), multiline compose body, double-space period, spacebar cursor trackpad.
- [ ] **Notes**: Long-press accented letters (`à á é ñ`), clipboard pin/paste/delete, text editing shortcuts (`Select All`, `Copy`, `Cut`, `Paste`), swipe-left from Backspace to delete words.
- [ ] **Password Fields**: Confirm suggestion bar displays privacy lock notice, predictions/autocorrect/learning are disabled, and clipboard skips sensitive clips.
- [ ] **Search Fields**: Confirm `search` blue action button triggers search submission.
- [ ] **Themes & Languages**: Switch Light / Dark / System / Custom themes and toggle `EN` / `ID` / Multilingual suggestions; verify live update without restarting IME.
