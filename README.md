# سند · Sanad

مساعد شخصي على أندرويد، عربي أولًا، مفتوح المصدر، وبيشتغل على تليفونك.

Sanad is an Arabic-first personal assistant for Android. It remembers your
dates, reminds you out loud, listens when you talk, and can hold a conversation
with a free AI model **you** connect with **your own** key. Everything that can
stay on the phone stays on the phone.

| الرئيسية | التذكيرات | الإعدادات |
| --- | --- | --- |
| ![home](docs/home-ar.png) | ![reminders](docs/reminders-ar.png) | ![settings](docs/settings-ar.png) |

---

## بالعربي

### بيعمل إيه
- **تذكيرات**: "فكرني بكرة الساعة ٥" أو "بعد ساعتين". التطبيق يفهم العربي والإنجليزي، والأرقام العربي (٥)، ويحط منبه في النظام وينبهك في ميعاده.
- **بيرد بصوت**: كل رد بيتقرا بصوت التليفون نفسه. مجاني وبدون إنترنت.
- **بيسمعك**: زرار الميكروفون بيحوّل كلامك لنص، وتقدر تعدله قبل ما تبعته.
- **محادثة حرة**: لو حطيت مفتاح لموديل مجاني، بيقدر يتكلم معاك. من غير مفتاح، بيقولك بصراحة إنه بيعرف يعمل تذكيرات بس.
- **عربي وإنجليزي**: كل الشاشات في الاتجاهين، والواجهة بتتقلب لوحدها.

### بيعمل إيه ومش بيعمل إيه
مش زي مساعد بيشتغل على حساباتك (إيميل، تقويم، حجوزات، فلوس). التطبيق ملوش وصول
لأي حساب، ومش بيقرا رسايلك ولا تقويمك ولا بيحجز ولا بيدفع. اللي بيعمله: يفتكر،
يفكّرك، يسمعك، ويتكلم معاك. أي حاجة تانية خارج نطاقه، وده مقصود.

### الخصوصية: إيه اللي بيخرج من التليفون
- من غير مفتاح: **مفيش أي حاجة بتخرج**. نسخة `offline` مش فيها إذن إنترنت أصلًا، فالتطبيق مش قادر يتصل بأي حاجة.
- بمفتاح: اللي بتكتبه في المحادثة بس هو اللي بيتبعت للموديل اللي انت اخترته، ومعاه مواعيد تذكيراتك كسياق. مفيش تحليلات، مفيش SDK تبع طرف تالت، ومفيش تسجيل للمحادثات.
- المفاتيح متخزنة مشفّرة على التليفون بمفتاح جوّه Android Keystore. مش بتتكتب في أي log، ومش بتتبعت لأي مكان غير المزود بتاعها.
- التذكيرات كلها في قاعدة بيانات محلية على التليفون.

### المجاني، وبس
كل المزودين في الإعدادات ليهم استخدام مجاني. التطبيق بيحسب كل طلب على التليفون،
وبيوقف المزود لما يوصل لحدّه اليومي، وبيحوّل للتالي، ولما الكل يخلص بيرجع
للتذكيرات وبقولك كده بصراحة. **التطبيق مش بيدفع فلوس ولا بيقدر**، حتى لو مزود
غيّر خطته المجانية.

### البناء
محتاج JDK 17 و Android SDK 34:

```bash
export ANDROID_HOME=/path/to/android-sdk
./gradlew assembleOfflineDebug   # نسخة من غير إنترنت
./gradlew assembleOnlineDebug    # نسخة فيها الموديل
```

الملفات في `app/build/outputs/apk/`. النسخ موقّعة بمفتاح debug، فتقدر تنزلها على
تليفونك على طول من غير حساب مطوّر.

---

## In English

### What it does
- **Reminders** from plain Arabic or English: "فكرني بكرة الساعة ٥", "after 30 minutes", "thursday at 7pm". Arabic-Indic digits included. A real system alarm and a notification at the right time.
- **Spoken replies** with the phone's own text-to-speech. Free and offline.
- **Voice input**: the mic turns speech into text you can check before sending.
- **Free conversation** when you add a key for a free model. Without a key the app says plainly that it can only set and read reminders.
- **Arabic and English** throughout, with automatic right-to-left layout.

### What it does not do
It is not a hosted assistant wired into your accounts. It has no access to your
mail, calendar, bookings or money. It does not read your inbox, book anything or
pay for anything. It remembers, reminds, listens and talks. That is the whole
scope, on purpose.

### Privacy: exactly what leaves the phone
- With no key: **nothing**. The `offline` build has no INTERNET permission at all, so it cannot make a request even if the code tried.
- With a key: only the text you type in the conversation, plus your upcoming reminder times as context, go to the model you configured. No analytics, no third-party SDKs, no conversation logs.
- Keys are encrypted on the phone with a key held in the Android Keystore. They are never logged and never sent anywhere except their own provider.
- Reminders live in a local database on the phone.

### Free, and unable to spend
Every provider in settings has a free tier. The app counts requests on the
device, stops a provider when its daily cap is reached, moves to the next one,
and falls back to reminders-only when all of them are done, saying so plainly.
It has no billing path: there is nothing in the app that can pay.

### Build
Requires JDK 17 and Android SDK 34:

```bash
export ANDROID_HOME=/path/to/android-sdk
./gradlew assembleOfflineDebug   # no network permission
./gradlew assembleOnlineDebug    # with the model
```

APKs land in `app/build/outputs/apk/`. They are signed with the standard debug
key, so they can be sideloaded without a developer account.

### Screenshot tests
The screens render to PNG on the JVM with Paparazzi, no emulator needed:

```bash
./gradlew :app:testOnlineDebugUnitTest --tests "app.sanad.ui.ScreenRenderTest"
```

### Project layout
```
app/src/main/java/app/sanad/
  MainActivity.kt          entry point
  assistant/               engines: local reminders, OpenAI-compatible providers,
                           the provider router with daily caps, the speaker
  reminders/               SQLite store, alarms, notification, time parser
  ui/                      home, chat, reminders, settings, theme
app/src/main/res/values/   English strings
app/src/main/res/values-ar/ Arabic strings
app/src/online/            manifest overlay that adds INTERNET, and only there
```

### Licence
Apache License 2.0. See [LICENSE](LICENSE).
