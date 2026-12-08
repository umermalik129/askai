# AskAI

A small Android helper that gets selected text or part of your screen to an
AI in a couple of taps. Two ways to send, your choice:

- **Open an app**: hand the text or screenshot to the Claude, ChatGPT,
  Gemini, Perplexity, Grok or Copilot app. No keys, no accounts.
- **Use an API**: ask the Claude API or any OpenAI-compatible endpoint with
  your own key. The answer streams into a popup you can copy from.

<p align="center">
  <img src="docs/screenshots/selection-menu.png" width="250" alt="AskAI in the text selection menu">
  <img src="docs/screenshots/crop.png" width="250" alt="Crop box over a captured screen">
  <img src="docs/screenshots/answer-popup.png" width="250" alt="Streamed answer in the popup">
</p>

## What it does

### Prompts
Save as many prompts as you like, each with a short name such as *Summarize*
or *Translate*, and drag the handle to put the ones you use most at the top.
When you send something, a picker shows the names in that order; with a
single prompt there is nothing to pick and it is used straight away.

### Selectable text
Select text in any app and pick **AskAI** from the selection menu (tap the
`⋮` overflow if it is hidden). Choose a prompt. In open-app mode the text
opens in your AI app with the prompt appended; in API mode the answer
appears in a popup.

| 1. Select text, tap **AskAI** | 2. Pick a prompt | 3. Read the answer (API mode) |
|:---:|:---:|:---:|
| <img src="docs/screenshots/selection-menu.png" width="240" alt="Selection menu with AskAI and WhatsApp entries"> | <img src="docs/screenshots/prompt-picker.png" width="240" alt="Prompt picker over the host app"> | <img src="docs/screenshots/answer-popup.png" width="240" alt="Answer popup with a Copy button"> |

### WhatsApp a selected number
A second selection-menu entry, **WhatsApp**, opens a chat with the selected
phone number without saving it as a contact. Local numbers get your SIM's
country code. Android can't show a selection entry only for phone numbers,
so it appears for every selection; turn it off in settings if you don't
want it.

### Save to Lead Tracker (1.1)
When Technatix's Lead Tracker app is installed, the prompt list has one more
choice at the end: **Save to Lead Tracker**. It hands the selected text, or the
cropped part of the screen, to Lead Tracker, which reads the name, job,
company and place on the phone and opens its Add lead form, filled in.
Nothing goes to an AI or anywhere else. The choice is left out for text that
Lead Tracker itself sent to AskAI (its Ask Claude button).

### Text you can't select
Some apps (LinkedIn, images, PDFs) don't let you select text. For those:

1. Pull down Quick Settings and tap the **AskAI capture** tile.
2. Allow screen capture.
3. A screenshot appears with a box that already spans most of the screen.
   Drag any edge to adjust it, or drag inside the box to move it.
4. Tap **Send** and choose a prompt.

The status bar, navigation bar and display cutout are cropped out, so the
image only contains app content.

| 2. Allow screen capture | 3. Fit the box, tap **Send** | What the AI app receives |
|:---:|:---:|:---:|
| <img src="docs/screenshots/capture-consent.png" width="240" alt="Android screen capture consent dialog"> | <img src="docs/screenshots/crop.png" width="240" alt="Crop box with handles on every edge"> | <img src="docs/screenshots/captioned-image.png" width="240" alt="Cropped image with the prompt written underneath"> |

The last image is what gets shared in open-app mode with **Write prompt into
screenshots** on: the crop with the chosen prompt drawn underneath.

### API mode
Pick **Use an API** in settings, choose **Claude** or **OpenAI-compatible**,
and enter a key. The model and, for OpenAI-compatible providers, the base URL
can be changed, so Gemini, OpenRouter, Groq or a local server all work. The
answer streams into a bottom popup. **Copy** puts it on the clipboard and
closes the popup. Screenshots are sent as images, so the model must support
vision. Keys are stored with `EncryptedSharedPreferences`.

### Open-app mode and screenshots
AI apps ignore text that is shared together with an image, so in open-app
mode the app has two ways to deliver the prompt with a screenshot:

- **Write prompt into screenshots** (default): the prompt is drawn as a
  caption under the image and the AI reads it from there.
- Off: the prompt is copied to the clipboard; long-press the chat box in the
  AI app and tap **Paste**.

## Setup

1. Build and install AskAI (see below).
2. Open AskAI and pick how to send: install an AI app, or enter an API key.
3. Tap **Add tile to Quick Settings**. On Android 12 and older, open Quick
   Settings, tap the edit (pencil) button and drag the tile in.
4. Grant the notification permission when asked. It is only used for the
   short-lived "Capturing screen" notification Android requires during
   capture.

| Open-app mode | API mode | Selection menu and tile |
|:---:|:---:|:---:|
| <img src="docs/screenshots/settings-open-app.png" width="240" alt="Settings in open-app mode"> | <img src="docs/screenshots/settings-api.png" width="240" alt="Settings in API mode"> | <img src="docs/screenshots/settings-capture.png" width="240" alt="Selection menu switches and Quick Settings tile button"> |

*Screenshots are from the Android emulator, with API mode pointed at a local
OpenAI-compatible test server.*

## Building

Requirements: Android Studio (or a JDK 17–21 and the Android SDK), minimum
Android 8.0 (API 26), target API 34.

```
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Gradle 8.7 does not run on JDK 25, so if Android Studio's bundled JDK is that
new, point `JAVA_HOME` at a JDK 17 or 21.

## How it works

| Piece | Role |
|---|---|
| `ProcessTextActivity` | Handles `ACTION_PROCESS_TEXT` from the selection menu, shows the prompt picker, forwards the text. |
| `WhatsAppActivity` | Second `ACTION_PROCESS_TEXT` entry; turns a selected phone number into a `wa.me` link. |
| `PromptPicker` | The prompt chooser shared by both paths; skipped when there is at most one prompt. |
| `AnswerActivity` / `LlmClient` | API mode: streams from the Claude Messages API or an OpenAI-compatible `/chat/completions` endpoint over raw HTTP and shows the result. |
| `CaptureTileService` | The Quick Settings tile; launches `CaptureActivity`. |
| `CaptureActivity` | Invisible; asks for `MediaProjection` consent and measures the system bars. |
| `CaptureService` | Foreground service that grabs one frame through a `VirtualDisplay`, strips the bars and saves a PNG. |
| `CropView` / `CropActivity` | The movable, resizable box over the screenshot. |
| `Caption` | Draws the message under the cropped image. |
| `AiApp` | The supported AI apps; sends text or an image to the chosen one, or opens the Play Store if it is missing. |
| `LeadTracker` | "Save to Lead Tracker": sends the text or the cropped image to `com.technatix.leadtracker` with `ACTION_SEND`. |
| `Settings` | Send mode, chosen AI app, API provider and keys, prompts, burn-in toggle. Encrypted. |

Android asks for screen-capture consent on every capture. That is a platform
rule and the app can't skip it. On Android 14+ the dialog is limited to the
entire screen so the single-app picker never appears.

## Notes

- Adding another AI app means one line in the `AiApp` enum and one
  `<package>` entry in the manifest `<queries>` block.
- Screenshots are written to the app's private cache and overwritten on the
  next capture.

## License

MIT
