# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

AskAI is a small Android app (Kotlin, XML views, no Compose) that sends selected text or a cropped
screenshot either to a third-party AI app via `ACTION_SEND` (open-app mode) or straight to the
Claude Messages API / an OpenAI-compatible endpoint over raw OkHttp (API mode) and shows the
streamed answer in a popup. Package: `com.technatix.askai`. minSdk 26, target/compile SDK 34.

## Building and running

There are no `gradlew` wrapper scripts checked in, only `gradle/wrapper/gradle-wrapper.properties`
(Gradle 8.7). Use Android Studio, or a cached Gradle distribution directly:

```
# Gradle 8.7 does not run on JDK 25 (Android Studio's bundled JBR). Use a JDK 17–21.
export JAVA_HOME="C:/Users/admin/.jdks/jbr-21.0.11"
G=$(ls -d ~/.gradle/wrapper/dists/gradle-8.7-bin/*/gradle-8.7/bin/gradle.bat | head -1)

"$G" :app:compileDebugKotlin -q     # fast compile check
"$G" :app:assembleDebug -q          # APK at app/build/outputs/apk/debug/app-debug.apk
"$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe" install -r app/build/outputs/apk/debug/app-debug.apk
```

Python is not installed on this machine; use sed or the Write/Edit tools for file edits.
There are no unit or instrumented tests.

### Manual testing over adb

- Text path: `adb shell am start -a android.intent.action.PROCESS_TEXT -t text/plain --es android.intent.extra.PROCESS_TEXT Word -n com.technatix.askai/.ProcessTextActivity`
  (the extra must be a single word; the shell splits on spaces). The chosen AI app should come to the front.
- Capture path cannot be driven from adb: `CaptureActivity` is not exported and the MediaProjection
  consent dialog needs a real tap. `adb shell cmd statusbar add-tile com.technatix.askai/.CaptureTileService` registers the tile.
- Logs: `adb logcat -s AskAI.Capture AndroidRuntime:E`.
- Do not fire share intents at the user's AI apps for testing without telling them first; it opens
  those apps on their phone.

## Architecture

Two entry points (text selection, screen capture) each end in the same fork: `pickPrompt` (in
`PromptPicker.kt`, skipped when ≤1 prompt) then `Settings.mode` decides between `AiApp.sendText` /
`sendImage` (open-app mode) and `AnswerActivity` (API mode). `Settings` is an
`EncryptedSharedPreferences` store holding mode, chosen `AiApp`, `ApiProvider` + keys/models/base
URL, the `Prompt(label, text)` list (JSON), and the burn-in flag.

**Text path**: `ProcessTextActivity` (`Theme.AskAI.Invisible`, `ACTION_PROCESS_TEXT`, label "AskAI"
is what the selection menu shows). It is an `AppCompatActivity` so the Material prompt dialog can
be shown over the host app; `MainActivity` toggles it on/off via
`PackageManager.setComponentEnabledSetting`. `WhatsAppActivity` is a second, independent
`PROCESS_TEXT` entry ("WhatsApp", own switch) that opens `https://wa.me/<digits>`. Selection-menu
entries cannot depend on the selected text, so it shows for every selection and toasts "Not a
phone number" otherwise; local numbers get the SIM's country code via `PhoneNumberUtils.formatNumberToE164`.

**API path**: `AnswerActivity` (`Theme.AskAI.Popup`, bottom 75 % of the screen) runs `LlmClient.stream`
on `Dispatchers.IO` and appends deltas to a selectable TextView. Copy closes the popup. `LlmClient`
is raw HTTP: Claude uses `/v1/messages` with SSE `content_block_delta` events, images as base64
JPEG content blocks (longest side ≤1568 px), and `fallbacks: "default"` + the
`server-side-fallback-2026-07-01` beta header on models that support it; OpenAI-compatible uses
`/chat/completions` with `image_url` data URIs. Both providers are intentionally raw HTTP rather
than the official SDKs so one small client covers both.

**Capture path** (four steps, each a separate component because of platform rules):
1. `CaptureTileService` (Quick Settings tile) launches `CaptureActivity` with a `PendingIntent` on API 34+.
   The tile is the only trigger. A digital-assistant route (VoiceInteractionService + assist
   screenshot) was built and removed at the user's request in Oct 2026 because vivo's navigation
   gestures never reach the assistant; it is in git history (commit 4167123) if ever wanted again.
2. `CaptureActivity` (invisible) requests MediaProjection consent, restricted to the entire screen on
   API 34+, measures system-bar insets from its own window, then starts `CaptureService` after a
   400 ms delay so the consent dialog has faded. It stays alive to receive the result because a
   service cannot start activities from the background.
3. `CaptureService` is a foreground service of type `mediaProjection` (required on API 34+ before
   `getMediaProjection`). It grabs one `ImageReader` frame from a `VirtualDisplay`, strips the bars,
   writes `cache/captures/screen.png`, and reports back through the static `CaptureService.listener`.
4. `CropActivity` shows the frame in `CropView` (box defaults to full width minus a 4 dp margin and
   55 % height so it usually needs one nudge; every edge drags, inside drags move), optionally draws the message
   under the crop via `Caption`, then `AiApp.sendImage` with a `FileProvider` URI.

Both capture activities use `taskAffinity="com.technatix.askai.capture"` so launching from the tile
never brings the settings screen up underneath the translucent capture window.

**Prompt rules** (shared by both paths): zero prompts → send alone; one → use it; several → picker
showing labels. In open-app mode AI apps ignore `EXTRA_TEXT` when an image is attached, which is
why `Settings.burnIn` (default on) draws the prompt into the screenshot via `Caption`; when off,
the prompt is copied to the clipboard instead. API mode needs neither.

**Save to Lead Tracker** (1.1, Dec 2026): `LeadTracker.kt`. When `com.technatix.leadtracker` is installed (it is in the
manifest `<queries>`), `pickPrompt` gets `onSave` and adds "Save to Lead Tracker" as the last choice (so the picker shows
even with one prompt; with none it offers "Ask without a prompt"). Text goes as `ACTION_SEND` text/plain; the capture path
sends the cropped bitmap without the caption, as image/png through the FileProvider. It needs no API key. It is left out
when `Activity.referrer` is Lead Tracker (Lead Tracker's Ask Claude sends `EXTRA_REFERRER`). Lead Tracker reads the text or
image on the phone (ML Kit) and opens its form. Tested on the emulator with both paths.

**Adding an AI app**: one entry in the `AiApp` enum and a matching `<package>` in the manifest
`<queries>` block, or `isInstalled` will always report false on Android 11+.

## Repo notes

- The settings screen (`MainActivity`) applies `DynamicColors` and `enableEdgeToEdge()`; keep new
  screens consistent with that and with Material 3 widgets.
- `.gitattributes` normalises to LF. Git identity is set per-repo; commits are pushed to
  `origin/main` only when the user asks.
