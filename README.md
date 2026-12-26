# سند · Sanad

An open-source personal assistant for Android. Kotlin, Jetpack Compose, and a
quiet interface in the spirit of iOS: one calm screen, generous type, a
restrained palette, and a single primary action.

**Status: 0.1.0, early scaffold.** The screens, theme, navigation, and Arabic /
English localization are real and the app builds and runs. The assistant itself
is not connected to any engine yet: `OfflineEngine` answers with a placeholder
line so the conversation screen works end to end, fully offline.

| Arabic | English |
| --- | --- |
| ![Home screen, Arabic](docs/home-ar.png) | ![Home screen, English](docs/home-en.png) |

## What works today

- Home screen: time-based greeting, date, one primary action, two prompt
  suggestions that open the conversation with that text, and a quiet "Today" card.
- Conversation screen: message list, input field, send action, auto-scroll.
- Full RTL layout and Arabic strings; English strings as the default locale.
- Light and dark colour schemes.
- No network permission, no analytics, no third-party SDKs.

## Build

Requirements:

- JDK 17
- Android SDK with `platforms;android-34` and `build-tools;34.0.0`

```bash
export ANDROID_HOME=/path/to/android-sdk   # or write sdk.dir in local.properties
./gradlew assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/app-debug.apk`. It is signed with
the standard debug key, so it can be sideloaded without a developer account:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

or copy the file to the phone and open it, allowing installs from that source
when Android asks.

A release build needs your own signing key; nothing else changes.

## Screenshot tests

The screens are rendered to PNG on the JVM with
[Paparazzi](https://github.com/cashapp/paparazzi), so no emulator is needed:

```bash
./gradlew :app:testDebugUnitTest --tests "app.sanad.ui.ScreenRenderTest"
```

Images land in `app/build/reports/paparazzi/debug/images/`.

## Project layout

```
app/src/main/java/app/sanad/
  MainActivity.kt              entry point, edge-to-edge, theme
  assistant/AssistantEngine.kt the engine contract + the offline placeholder
  ui/SanadApp.kt               two routes: home and chat
  ui/HomeScreen.kt             greeting, primary action, suggestions, today card
  ui/ChatScreen.kt             conversation list and composer
  ui/SanadMark.kt              the speech-bubble mark, drawn with Canvas
  ui/theme/Theme.kt            colour schemes and type scale
app/src/main/res/values/       English strings
app/src/main/res/values-ar/    Arabic strings
```

## Design notes

- **Palette:** paper `#FAF9F6`, ink `#16181A`, one calm green `#2F6B57`, warm
  hairline `#E7E3DB`. Dark mode keeps the same relationships at low luminance.
- **Type:** 34sp display, 22sp headline, 17sp body, 15sp secondary. Letter
  spacing is zero throughout, because tracking breaks the joined letters of
  Arabic script.
- **Shape:** 28dp hero card, 24dp cards, 18dp button, 22dp bubbles.
- **One primary action per screen.** Everything else is quiet by comparison.

## Adding a real assistant

`AssistantEngine` is the only seam:

```kotlin
interface AssistantEngine {
    suspend fun reply(prompt: String): String
}
```

Implement it (an on-device model, a server, a rule engine) and hand it to
`ChatScreen` where `OfflineEngine` is created today. Nothing else has to change.

## Localization

Strings live in `app/src/main/res/values/` (English) and
`app/src/main/res/values-ar/` (Arabic). Add a folder per language and the app
picks it up; the layout mirrors automatically through `supportsRtl`.

## Licence

Apache License 2.0. See [LICENSE](LICENSE).
