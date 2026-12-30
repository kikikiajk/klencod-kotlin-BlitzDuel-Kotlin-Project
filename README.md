# ⚡ تحدي البرق — Blitz Duel (Kotlin + Jetpack Compose)

لعبة أركيد جماعية سريعة للاعبَين على **نفس الجهاز** (Split-Screen)، مبنية بالكامل بلغة **Kotlin** وواجهة **Jetpack Compose** حديثة بدون أي مكتبات أو ملفات صور خارجية.

## 🎮 الألعاب الموجودة داخل المشروع
1. **البطولة العشوائية (Party Medley)**: تتنقل تلقائياً بين الألعاب الثلاث بكل جولة.
2. **سباق البرق (Lightning Tap)**: اختبار سرعة البديهة! انتظر الإشارة الخضراء واضغط قبل منافسك — مع فلاشات **خدعة (Fake!)** وقياس زمن رد الفعل بالمللي ثانية (`ms`).
3. **قفز العقبات (Neon Jump)**: سباق قفز وتخطي عقبات متماثل لكلا اللاعبَين (النصف العلوي مقلوب 180° للعب وجهاً لوجه). يدعم **القفز المزدوج (Double Jump)** وجمع النجوم.
4. **صائد النجوم (Star Rush)**: تحدي لمس سريع لمدة 15 ثانية! اجمع النجوم (`+1`) والجواهر (`+3`) وتجنّب القنابل (`-2`)، وعند التعادل تشتعل جولة **النقطة الحاسمة (Sudden Death)**.

## ✨ المميزات التقنية
- لغة **Kotlin 2.0.21** + **Jetpack Compose (Material 3)** + **Gradle Kotlin DSL**.
- أصوات أركيد مولّدة برمجياً (PCM `AudioTrack`) بدون الحاجة لملفات mp3/wav خارجية.
- اهتزاز تفاعلي (Haptics) ومؤثرات جزيئات (Particles) واهتزاز الشاشة (Screen Shake) واحتفالية كونفيتي للفائز.
- دعم كامل للغة **العربية (RTL)** و **الإنجليزية (LTR)** مع التبديل الفوري من الإعدادات.
- حفظ أسماء اللاعبَين، الإعدادات، وعدد الانتصارات عبر `SharedPreferences`.
- فصل منطق الألعاب (`game/`) عن الواجهة (`ui/`) مع اختبارات وحدة (**JUnit**).

## 🧱 هيكل المشروع
```text
BlitzDuel/
├── app/
│   ├── src/main/java/com/blitzduel/game/
│   │   ├── MainActivity.kt
│   │   ├── BlitzDuelApp.kt
│   │   ├── data/GamePreferences.kt
│   │   ├── audio/
│   │   │   ├── SoundEffects.kt
│   │   │   └── HapticsHelper.kt
│   │   ├── game/
│   │   │   ├── Models.kt
│   │   │   ├── Strings.kt
│   │   │   ├── LightningEngine.kt
│   │   │   ├── RunnerEngine.kt
│   │   │   └── StarRushEngine.kt
│   │   └── ui/
│   │       ├── theme/
│   │       ├── components/
│   │       └── screens/
│   └── src/test/java/com/blitzduel/game/
│       ├── LightningEngineTest.kt
│       ├── RunnerEngineTest.kt
│       └── StarRushEngineTest.kt
├── gradle/libs.versions.toml
└── build.gradle.kts
```

## 🚀 طريقة التشغيل في Android Studio
1. فك الضغط عن الملف `BlitzDuel-Kotlin-Project.zip`.
2. افتح **Android Studio** واختر **Open** ثم حدد مجلد `BlitzDuel`.
3. انتظر حتى ينتهي **Gradle Sync** (يتطلب **JDK 17** أو أعلى و **Android SDK 35**).
4. اضغط **Run ▶** للتشغيل على هاتف أندرويد أو المحاكي.

## 📦 بناء ملف APK من الطرفية (CLI)
> ملاحظة: عند فتح المشروع في **Android Studio** سيتم مزامنة Gradle تلقائياً باستخدام `gradle/wrapper/gradle-wrapper.properties` (الإصدار `8.8`). إذا أردت البناء من الطرفية، ولّد ملفات الـ wrapper أولاً:
```bash
gradle wrapper --gradle-version 8.8
./gradlew assembleDebug
```
سيظهر ملف APK الجاهز للتثبيت في المسار:
```text
app/build/outputs/apk/debug/app-debug.apk
```

## 🧪 تشغيل اختبارات الوحدة (Unit Tests)
```bash
./gradlew testDebugUnitTest
```
