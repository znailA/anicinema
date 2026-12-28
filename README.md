# سينما أنمي — AniCinema

تطبيق Android لتصفّح الأنمي والبحث عنه وتشغيل الحلقات المترجمة، مبني بدون مكتبات خارجية
(Java + XML فقط)، مع بناء تلقائي عبر **GitHub Actions** ينتج APK جاهزًا للتثبيت.

![minSdk](https://img.shields.io/badge/minSdk-24-brightgreen)
![targetSdk](https://img.shields.io/badge/targetSdk-35-blue)

## المميزات

- 🏠 قائمة الأنمي الرائج (Trending) مباشرة من AniList
- 🔍 بحث بالاسم العربي أو الإنجليزي
- 📄 صفحة تفاصيل: الوصف، التقييم، الحلقات، التصنيفات، روابط بث رسمية
- ▶️ مشغّل حلقات:
  - تشغيل بث HLS (`.m3u8`) عبر `hls.js` مدمج داخل التطبيق
  - فتح صفحات البث مباشرة في WebView (تدعم المواقع بنظام JavaScript/challenge)
  - فتح أي رابط في المتصفح الخارجي عند الحاجة
- ⚙️ إعدادات: تغيير موقع البث الاحتياطي من داخل التطبيق
- الواجهة كاملة بالعربية (RTL) بنمط داكن

## الـ APIs المستخدمة

| المصدر | الاستخدام | الوثائق |
|---|---|---|
| [AniList GraphQL](https://graphql.anilist.co) | الكتالوج، البحث، التفاصيل، روابط البث الرسمية | [docs.anilist.co](https://docs.anilist.co) |
| [hls.js](https://github.com/video-dev/hls.js) | تشغيل بث HLS في WebView (مرخّص MIT، مضمّن في `assets/`) | [hls.js docs](https://github.com/video-dev/hls.js) |
| مواقع البث الخارجية | حلقات الأنمي المترجمة عبر WebView (قابلة للتغيير من الإعدادات) | — |

> **تنصل:** التطبيق لا يستضيف أي ملفات فيديو ولا يمتلك أي محتوى. القوائم والبيانات من
> AniList، والتشغيل يتم من الروابط/المواقع الخارجية نفسها. استخدمه للمحتوى المتاح
> قانونيًا في منطقتك.

## البناء محليًا (على الهاتف)

يتطلب أداة `android_sdk_install` (OpenJDK + aapt2 + d8 + apksigner + android.jar API 35):

```sh
cd anime-app
MIN_SDK=24 TARGET_SDK=35 sh build-apk.sh
# الناتج: anime-app/build/com.anicinema.app.apk
```

## البناء عبر GitHub Actions

عند أي `push` إلى `main` (أو يدويًا عبر **Actions → build-apk → Run workflow**):

1. يُثبَّت JDK 17 + Android SDK (platform 35 + build-tools) على runner.
2. يُبنى الـ APK بنفس سكربت `build-apk.sh`.
3. يُرفع الـ APK كـ **Artifact** باسم `anicinema-apk`.
4. من صفحة الـ run: **Artifacts → anicinema-apk → Download** ثم ثبّت الـ APK على هاتفك.

## هيكل المشروع

```
anime-app/
├── AndroidManifest.xml
├── build-apk.sh                  # سكربت البناء (aapt2 + javac + d8 + apksigner)
├── .github/workflows/build.yml   # GitHub Actions
├── assets/
│   ├── player.html               # صفحة المشغّل
│   └── hls.min.js                # hls.js (MIT)
├── res/                          # تخطيطات وألوان وموارد عربية
└── src/com/anicinema/app/
    ├── MainActivity.java         # الرائج + البحث
    ├── DetailsActivity.java      # التفاصيل + تشغيل الحلقات
    ├── PlayerActivity.java       # المشغّل (HLS / WebView)
    ├── AniList.java              # عميل AniList GraphQL
    ├── Images.java               # محمّل بوسترات مع كاش
    └── Util.java                 # HTTP + أدوات عامة
```

## الترخيص

MIT — انظر [LICENSE](LICENSE).
