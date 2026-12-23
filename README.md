# أفق AI (Ofuq AI)

تطبيق ذكاء اصطناعي متكامل لنظام Android مبني بـ **Kotlin** و **Jetpack Compose** و **Firebase AI Logic** (دون محاكاة أو بيانات وهمية).

## المميزات الحقيقية
- **المحادثة الحرة**: دردشة مباشرة بالبث الفوري عبر `gemini-4-hydrogen` مع تحويل تلقائي إلى `gemini-3.5-flash-lite` عند الضغط، وإرفاق وتحليل الصور.
- **استوديو البرمجة**: توليد، إصلاح، تطوير وشرح الأكواد بعدة لغات مع **معاينة حية** لتطبيقات HTML/CSS/JS وحفظ الأكواد محلياً.
- **استوديو الصور**: توليد وتعديل الصور عبر `gemini-nano-banana-2.1` مع حفظ في المعرض ومشاركة فورية (يتطلب خطة Blaze في Firebase لتوليد الصور).
- **التخصيص**: تعديل شخصية الذكاء (System Instructions)، سرعة وعمق التفكير، مستوى الإبداع، والمظهر (داكن/فاتح/تلقائي).

## تحميل ملف APK من GitHub
بعد مزامنة المشروع مع GitHub وانتهاء سير العمل **Build Android APK** بنجاح:
- **الطريقة الأسهل (مباشرة)**: افتح قسم **Releases** في الصفحة الرئيسية للمستودع وحمّل ملف **`OfuqAI-debug.apk`** مباشرةً.
- **طريقة بديلة**: افتح تبويب **Actions** ← آخر تشغيل ناجح ← قسم **Artifacts** ← اضغط **`OfuqAI-debug-apk`**.

## ما تم إصلاحه في البناء عبر GitHub Actions
- استعادة `debug.keystore` تلقائياً من `debug.keystore.base64` (لأن `debug.keystore` مستبعد في `.gitignore`).
- تثبيت حزمة **`platforms;android-37.0`** مع ربط رمزي (`symlink`) لـ `android-37` لتجنب خطأ `Failed to find target android-37` على خوادم GitHub.
- استخدام إصدار **Gradle Wrapper (`9.3.1`)** المثبّت في المشروع بدلاً من `9.9.4` مع `--no-configuration-cache` لاستقرار البناء.
- ترقية جميع إجراءات GitHub إلى أحدث إصدارات متوافقة مع Node.js 24 (`checkout@v7`، `setup-java@v6`، `setup-gradle@v6`، `upload-artifact@v7`).
- نشر ملف **`OfuqAI-debug.apk`** تلقائياً في **Releases** بالإضافة إلى **Artifacts**.
