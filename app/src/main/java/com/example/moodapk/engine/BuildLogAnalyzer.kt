package com.example.moodapk.engine

/**
 * Translates common real GitHub Actions / Gradle / Buildozer / Flutter / Expo build errors
 * into concise, actionable Arabic guidance.
 */
object BuildLogAnalyzer {
    fun analyzeFailure(rawLog: String): String {
        val log = rawLog.lowercase()
        return when {
            log.contains("bad credentials") || log.contains("401") ->
                "توكن GitHub غير صالح أو منتهي الصلاحية. حدّث التوكن في تبويب «الحساب»."
            log.contains("refusing to allow") && log.contains("workflow") ->
                "توكن GitHub يفتقد صلاحية (workflow). فعّل خانة workflow عند إنشاء التوكن."
            log.contains("no space left on device") ->
                "نفدت المساحة المؤقتة على سيرفر GitHub. جرّب تقليل المكتبات غير الضرورية."
            log.contains("could not find a version that satisfies") || log.contains("modulenotfounderror") ->
                "إحدى مكتبات Python غير موجودة أو اسمها غير صحيح داخل requirements.txt / buildozer.spec."
            log.contains("recipe") && log.contains("failed") ->
                "فشل بناء مكتبة بايثون تحتوي على كود C/C++ غير متوافق مع Android. استبدلها بمكتبة متوافقة مع Kivy/Android."
            log.contains("cython") ->
                "خطأ توافق مع إصدار Cython أثناء بناء Python. ثبّت إصدار Cython متوافق أو حدّث requirements."
            log.contains("unsupported class file major version") || log.contains("invalid source release") ->
                "تعارض إصدار Java (JDK) مع Gradle. المشروع يحتاج غالباً Java 17."
            log.contains("could not resolve") && log.contains("dependencies") ->
                "تعذر تحميل إحدى المكتبات في Gradle. تحقق من رقم الإصدار أو وجود المستودع (google/mavenCentral)."
            log.contains("manifest merger failed") ->
                "تعارض في ملف AndroidManifest.xml (مثل تكرار نشاط أو تعارض minSdk/صلاحيات)."
            log.contains("package") && log.contains("invalid") ->
                "اسم الحزمة (packageName) غير صالح. استخدم حروفاً إنجليزية صغيرة ونقاطاً فقط مثل: com.mood.myapp"
            log.contains("version solving failed") ->
                "تعارض إصدارات مكتبات Flutter داخل pubspec.yaml."
            log.contains("expo prebuild") && log.contains("error") ->
                "فشل تجهيز مشروع Expo عبر prebuild. تحقق من app.json واسم الحزمة وإصدار الحزم."
            log.contains("outofmemoryerror") ->
                "نفدت ذاكرة JVM أثناء البناء. أضف -Xmx4g في gradle.properties أو قلّل عدد المهام المتوازية."
            log.contains("syntaxerror") || log.contains("indentationerror") ->
                "يوجد خطأ كتابي (Syntax/Indentation) داخل أحد ملفات الكود."
            else ->
                "توقف البناء بسبب خطأ برمجي أو إعداد ناقص — افتح السجل المباشر بالأسفل لمراجعة آخر سطور الخطأ."
        }
    }
}
