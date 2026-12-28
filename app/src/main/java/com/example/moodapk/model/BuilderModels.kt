package com.example.moodapk.model

import java.util.UUID

enum class ProjectLanguage(
    val code: String,
    val labelAr: String,
    val badge: String,
    val estTimeAr: String,
    val hintAr: String
) {
    WEB_HTML(
        code = "web_html",
        labelAr = "ويب (HTML/CSS/JS/Vite)",
        badge = "WEB",
        estTimeAr = "2–4 دقائق",
        hintAr = "يُغلّف تلقائياً داخل تطبيق Android WebView أصلي سريع يدعم JS والتخزين والعودة."
    ),
    PYTHON_KIVY(
        code = "python_kivy",
        labelAr = "بايثون (Kivy / KivyMD)",
        badge = "PY",
        estTimeAr = "10–18 دقيقة",
        hintAr = "يولّد buildozer.spec تلقائياً ويبني APK عبر Buildozer مع ذاكرة تخزين مؤقت."
    ),
    PYTHON_FLET(
        code = "python_flet",
        labelAr = "بايثون (Flet)",
        badge = "FLET",
        estTimeAr = "7–12 دقيقة",
        hintAr = "يستخدم Flutter وflet build apk لتحويل واجهة Python إلى APK أصلي."
    ),
    FLUTTER(
        code = "flutter",
        labelAr = "Flutter (Dart)",
        badge = "FLTR",
        estTimeAr = "5–9 دقائق",
        hintAr = "يبني Flutter APK بدعم المعماريتين arm64-v8a وarmeabi-v7a."
    ),
    REACT_NATIVE(
        code = "react_native",
        labelAr = "React Native / Expo",
        badge = "RN",
        estTimeAr = "6–12 دقيقة",
        hintAr = "يدعم Expo (prebuild تلقائي) وReact Native العادي عبر Gradle."
    ),
    ANDROID_NATIVE(
        code = "android_native",
        labelAr = "أندرويد (Kotlin/Java)",
        badge = "KT",
        estTimeAr = "3–6 دقائق",
        hintAr = "يبني مشروع Gradle مباشرة ويعطيك APK جاهزاً للتثبيت."
    );

    companion object {
        fun fromCode(code: String): ProjectLanguage =
            entries.firstOrNull { it.code == code } ?: WEB_HTML
    }
}

enum class AndroidPermOption(
    val shortName: String,
    val manifestName: String,
    val labelAr: String
) {
    INTERNET("INTERNET", "android.permission.INTERNET", "الإنترنت"),
    ACCESS_NETWORK_STATE("ACCESS_NETWORK_STATE", "android.permission.ACCESS_NETWORK_STATE", "حالة الشبكة"),
    CAMERA("CAMERA", "android.permission.CAMERA", "الكاميرا"),
    RECORD_AUDIO("RECORD_AUDIO", "android.permission.RECORD_AUDIO", "الميكروفون"),
    LOCATION("ACCESS_FINE_LOCATION", "android.permission.ACCESS_FINE_LOCATION", "الموقع"),
    NOTIFICATIONS("POST_NOTIFICATIONS", "android.permission.POST_NOTIFICATIONS", "الإشعارات"),
    VIBRATE("VIBRATE", "android.permission.VIBRATE", "الاهتزاز")
}

data class ProjectFileEntry(
    val path: String,
    val bytes: ByteArray,
    val isBinary: Boolean = false
)

data class ProjectInspectionResult(
    val sourceLabel: String,
    val detectedLanguage: ProjectLanguage,
    val files: List<ProjectFileEntry>,
    val totalBytes: Long,
    val skippedCount: Int,
    val warningsAr: List<String>,
    val webEntrySubdir: String = "",
    val isExpo: Boolean = false,
    val hasBuildScript: Boolean = false,
    val detectedRequirements: List<String> = emptyList()
)

data class GitHubUserInfo(
    val login: String,
    val name: String,
    val avatarUrl: String,
    val scopes: List<String>
)

data class GitHubRepoItem(
    val name: String,
    val fullName: String,
    val htmlUrl: String,
    val defaultBranch: String,
    val isPrivate: Boolean,
    val description: String,
    val updatedAt: String
)

data class WorkflowStepInfo(
    val name: String,
    val status: String,
    val conclusion: String
)

data class WorkflowRunInfo(
    val id: Long,
    val status: String, // queued, in_progress, completed
    val conclusion: String, // success, failure, cancelled, ""
    val htmlUrl: String,
    val createdAt: String,
    val jobs: List<WorkflowStepInfo> = emptyList(),
    val primaryJobId: Long = 0L
)

data class ArtifactInfo(
    val id: Long,
    val name: String,
    val sizeBytes: Long,
    val archiveDownloadUrl: String
)

data class BuildRecord(
    val id: String = UUID.randomUUID().toString().take(10),
    val appName: String,
    val packageName: String,
    val versionName: String = "1.0.0",
    val language: ProjectLanguage,
    val repoOwner: String,
    val repoName: String,
    val repoUrl: String,
    val branch: String = "main",
    val isPrivate: Boolean = true,
    val runId: Long = 0L,
    val runUrl: String = "",
    val status: String = "queued", // uploading, queued, in_progress, completed, error
    val conclusion: String = "", // success, failure, cancelled, ""
    val apkLocalPath: String = "",
    val apkFileName: String = "",
    val apkSizeBytes: Long = 0L,
    val errorSummaryAr: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
) {
    val repoFullName: String get() = "$repoOwner/$repoName"
}

enum class StarterTemplate(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val language: ProjectLanguage,
    val defaultAppName: String,
    val defaultPackage: String
) {
    WEB_APP(
        id = "starter_web",
        titleAr = "تطبيق ويب جاهز (HTML/CSS/JS)",
        subtitleAr = "أسرع اختبار (2–4 دقائق) • واجهة عربية تفاعلية كاملة",
        language = ProjectLanguage.WEB_HTML,
        defaultAppName = "تطبيقي الأول",
        defaultPackage = "com.mood.webapp"
    ),
    PYTHON_KIVY(
        id = "starter_kivy",
        titleAr = "تطبيق بايثون جاهز (Kivy)",
        subtitleAr = "يبني APK حقيقي ببايثون عبر Buildozer",
        language = ProjectLanguage.PYTHON_KIVY,
        defaultAppName = "تطبيق بايثون",
        defaultPackage = "com.mood.pyapp"
    )
}
