package com.example.moodapk.engine

import com.example.moodapk.model.AndroidPermOption
import com.example.moodapk.model.ProjectFileEntry
import com.example.moodapk.model.ProjectInspectionResult
import com.example.moodapk.model.ProjectLanguage

data class BuildConfigParams(
    val appName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Int,
    val minSdk: Int,
    val universalAbis: Boolean,
    val permissions: Set<AndroidPermOption>,
    val language: ProjectLanguage,
    val customIconPng: ByteArray? = null
)

/**
 * Generates real, production-ready GitHub Actions workflows (.github/workflows/build-apk.yml)
 * and wrapper project files for every supported language.
 */
object WorkflowGenerator {
    fun buildProjectBundle(
        inspection: ProjectInspectionResult,
        cfg: BuildConfigParams
    ): List<ProjectFileEntry> {
        val result = mutableListOf<ProjectFileEntry>()
        when (cfg.language) {
            ProjectLanguage.WEB_HTML -> result.addAll(buildWebWrapperBundle(inspection, cfg))
            ProjectLanguage.PYTHON_KIVY -> result.addAll(buildPythonKivyBundle(inspection, cfg))
            ProjectLanguage.PYTHON_FLET -> result.addAll(buildPythonFletBundle(inspection, cfg))
            ProjectLanguage.FLUTTER -> result.addAll(buildFlutterBundle(inspection, cfg))
            ProjectLanguage.REACT_NATIVE -> result.addAll(buildReactNativeBundle(inspection, cfg))
            ProjectLanguage.ANDROID_NATIVE -> result.addAll(buildAndroidNativeBundle(inspection, cfg))
        }
        return result.distinctBy { it.path }
    }

    private fun buildWebWrapperBundle(
        inspection: ProjectInspectionResult,
        cfg: BuildConfigParams
    ): List<ProjectFileEntry> {
        val files = mutableListOf<ProjectFileEntry>()
        val safeAppName = escapeXml(cfg.appName)
        val safePkg = sanitizePackageName(cfg.packageName)
        val abiBlock = if (cfg.universalAbis) {
            "ndk { abiFilters += listOf(\"arm64-v8a\", \"armeabi-v7a\") }"
        } else {
            "ndk { abiFilters += listOf(\"arm64-v8a\") }"
        }
        val permsXml = cfg.permissions.joinToString("\n    ") {
            "<uses-permission android:name=\"${it.manifestName}\" />"
        }

        val usesNpmBuild = inspection.hasBuildScript &&
            inspection.files.any { it.path.equals("package.json", ignoreCase = true) }

        if (usesNpmBuild) {
            // Put raw web source at root for npm run build, workflow copies dist/build into assets/www
            files.addAll(inspection.files)
        } else {
            val prefix = inspection.webEntrySubdir.trim('/').let { if (it.isNotEmpty()) "$it/" else "" }
            inspection.files.forEach { entry ->
                val rel = if (prefix.isNotEmpty() && entry.path.startsWith(prefix)) {
                    entry.path.removePrefix(prefix)
                } else entry.path
                files.add(entry.copy(path = "app/src/main/assets/www/$rel"))
            }
        }

        cfg.customIconPng?.let { iconBytes ->
            files.add(ProjectFileEntry("app/src/main/res/drawable/ic_custom_logo.png", iconBytes, isBinary = true))
        }
        val iconAttr = if (cfg.customIconPng != null) {
            """android:icon="@drawable/ic_custom_logo""""
        } else {
            """android:icon="@android:drawable/sym_def_app_icon""""
        }

        files.add(
            ProjectFileEntry(
                path = "settings.gradle.kts",
                bytes = """
pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "MoodWebApp"
include(":app")
""".trimIndent().toByteArray()
            )
        )
        files.add(
            ProjectFileEntry(
                path = "build.gradle.kts",
                bytes = """
plugins {
    id("com.android.application") version "8.5.2" apply false
    id("org.jetbrains.kotlin.android") version "1.9.24" apply false
}
""".trimIndent().toByteArray()
            )
        )
        files.add(
            ProjectFileEntry(
                path = "gradle.properties",
                bytes = "org.gradle.jvmargs=-Xmx2048m\nandroid.useAndroidX=true\nkotlin.code.style=official\n".toByteArray()
            )
        )
        files.add(
            ProjectFileEntry(
                path = "app/build.gradle.kts",
                bytes = """
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "$safePkg"
    compileSdk = 34
    defaultConfig {
        applicationId = "$safePkg"
        minSdk = ${cfg.minSdk}
        targetSdk = 34
        versionCode = ${cfg.versionCode}
        versionName = "${cfg.versionName}"
        $abiBlock
    }
    buildTypes {
        release { isMinifyEnabled = false }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.activity:activity-ktx:1.9.1")
}
""".trimIndent().toByteArray()
            )
        )
        files.add(
            ProjectFileEntry(
                path = "app/src/main/res/values/strings.xml",
                bytes = """<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">$safeAppName</string>
</resources>
""".toByteArray()
            )
        )
        files.add(
            ProjectFileEntry(
                path = "app/src/main/AndroidManifest.xml",
                bytes = """<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    $permsXml
    <application
        android:allowBackup="true"
        $iconAttr
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:usesCleartextTraffic="true"
        android:theme="@style/Theme.AppCompat.DayNight.NoActionBar">
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:configChanges="orientation|screenSize|keyboardHidden">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
""".toByteArray()
            )
        )
        files.add(
            ProjectFileEntry(
                path = "app/src/main/java/${safePkg.replace('.', '/')}/MainActivity.kt",
                bytes = """
package $safePkg

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Bundle
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var webView: WebView
    private var fileCallback: ValueCallback<Array<Uri>>? = null
    private val filePicker = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        fileCallback?.onReceiveValue(uris.toTypedArray())
        fileCallback = null
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        webView = WebView(this)
        setContentView(webView)
        with(webView.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            loadWithOverviewMode = true
            useWideViewPort = true
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            mediaPlaybackRequiresUserGesture = false
        }
        webView.webViewClient = WebViewClient()
        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                vw: WebView?,
                callback: ValueCallback<Array<Uri>>?,
                params: FileChooserParams?
            ): Boolean {
                fileCallback = callback
                filePicker.launch(arrayOf("*/*"))
                return true
            }
        }
        webView.loadUrl("file:///android_asset/www/index.html")
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) webView.goBack() else finish()
            }
        })
    }
}
""".trimIndent().toByteArray()
            )
        )

        val npmStep = if (usesNpmBuild) """
      - name: Build Web Assets (npm)
        run: |
          npm install
          npm run build
          mkdir -p app/src/main/assets/www
          if [ -d dist ]; then cp -r dist/* app/src/main/assets/www/;
          elif [ -d build ]; then cp -r build/* app/src/main/assets/www/;
          elif [ -d public ]; then cp -r public/* app/src/main/assets/www/; fi
""" else ""

        files.add(
            ProjectFileEntry(
                path = ".github/workflows/build-apk.yml",
                bytes = """
name: Build APK (Web)
on:
  push:
    branches: [ "main" ]
  workflow_dispatch:
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: 'temurin'
          java-version: '17'
      - uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.7'
$npmStep
      - name: Build Debug APK
        run: gradle assembleDebug --no-daemon --stacktrace
      - name: Upload APK Artifact
        uses: actions/upload-artifact@v4
        with:
          name: mood-apk-debug
          path: app/build/outputs/apk/debug/*.apk
""".trimIndent().toByteArray()
            )
        )
        return files
    }

    private fun buildPythonKivyBundle(
        inspection: ProjectInspectionResult,
        cfg: BuildConfigParams
    ): List<ProjectFileEntry> {
        val files = inspection.files.toMutableList()
        val safePkg = sanitizePackageName(cfg.packageName)
        val pkgDomain = safePkg.substringBeforeLast('.', "com.mood")
        val pkgName = safePkg.substringAfterLast('.', "moodapp")
        val archs = if (cfg.universalAbis) "arm64-v8a, armeabi-v7a" else "arm64-v8a"
        val reqs = (listOf("python3", "kivy") + inspection.detectedRequirements)
            .map { it.lowercase() }
            .distinct()
            .joinToString(",")
        val perms = cfg.permissions.joinToString(",") { it.shortName }

        val hasCustomIcon = cfg.customIconPng != null
        if (hasCustomIcon) {
            files.add(ProjectFileEntry("app_icon.png", cfg.customIconPng, isBinary = true))
        }

        val hasBuildozerSpec = files.any { it.path.equals("buildozer.spec", ignoreCase = true) }
        if (!hasBuildozerSpec) {
            val iconLine = if (hasCustomIcon) "icon.filename = %(source.dir)s/app_icon.png" else "# icon.filename ="
            files.add(
                ProjectFileEntry(
                    path = "buildozer.spec",
                    bytes = """
[app]
title = ${cfg.appName}
package.name = $pkgName
package.domain = $pkgDomain
source.dir = .
source.include_exts = py,png,jpg,kv,atlas,json,ttf,txt
version = ${cfg.versionName}
requirements = $reqs
orientation = portrait
fullscreen = 0
android.permissions = $perms
android.api = 34
android.minapi = ${cfg.minSdk.coerceAtLeast(21)}
android.archs = $archs
android.accept_sdk_license = True
$iconLine

[buildozer]
log_level = 2
warn_on_root = 0
""".trimIndent().toByteArray()
                )
            )
        }

        files.add(
            ProjectFileEntry(
                path = ".github/workflows/build-apk.yml",
                bytes = """
name: Build APK (Python Kivy)
on:
  push:
    branches: [ "main" ]
  workflow_dispatch:
jobs:
  build:
    runs-on: ubuntu-22.04
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-python@v5
        with:
          python-version: '3.11'
      - name: Install system dependencies
        run: |
          sudo apt-get update
          sudo apt-get install -y build-essential git zip unzip openjdk-17-jdk python3-pip \
            autoconf libtool pkg-config zlib1g-dev libncurses5-dev libncursesw5-dev libtinfo5 \
            cmake libffi-dev libssl-dev
      - name: Cache Buildozer
        uses: actions/cache@v4
        with:
          path: |
            .buildozer
            ~/.buildozer
          key: buildozer-${'$'}{{ runner.os }}-${'$'}{{ hashFiles('buildozer.spec', 'requirements.txt') }}
      - name: Install Buildozer
        run: pip install --upgrade buildozer cython==0.29.36
      - name: Build Debug APK
        run: yes | buildozer android debug
      - name: Upload APK Artifact
        uses: actions/upload-artifact@v4
        with:
          name: mood-apk-python
          path: bin/*.apk
""".trimIndent().toByteArray()
            )
        )
        return files
    }

    private fun buildPythonFletBundle(
        inspection: ProjectInspectionResult,
        cfg: BuildConfigParams
    ): List<ProjectFileEntry> {
        val files = inspection.files.toMutableList()
        val safePkg = sanitizePackageName(cfg.packageName)
        val org = safePkg.substringBeforeLast('.', "com.mood")
        val projName = safePkg.substringAfterLast('.', "moodflet")
        files.add(
            ProjectFileEntry(
                path = ".github/workflows/build-apk.yml",
                bytes = """
name: Build APK (Python Flet)
on:
  push:
    branches: [ "main" ]
  workflow_dispatch:
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-python@v5
        with:
          python-version: '3.11'
      - uses: actions/setup-java@v4
        with:
          distribution: 'temurin'
          java-version: '17'
      - uses: subosito/flutter-action@v2
        with:
          channel: 'stable'
      - name: Install Flet
        run: pip install --upgrade flet
      - name: Build APK
        run: flet build apk --project "$projName" --org "$org" --build-version "${cfg.versionName}" --yes
      - name: Upload APK Artifact
        uses: actions/upload-artifact@v4
        with:
          name: mood-apk-flet
          path: build/apk/*.apk
""".trimIndent().toByteArray()
            )
        )
        return files
    }

    private fun buildFlutterBundle(
        inspection: ProjectInspectionResult,
        cfg: BuildConfigParams
    ): List<ProjectFileEntry> {
        val files = inspection.files.toMutableList()
        val targets = if (cfg.universalAbis) "android-arm,android-arm64" else "android-arm64"
        files.add(
            ProjectFileEntry(
                path = ".github/workflows/build-apk.yml",
                bytes = """
name: Build APK (Flutter)
on:
  push:
    branches: [ "main" ]
  workflow_dispatch:
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: 'temurin'
          java-version: '17'
      - uses: subosito/flutter-action@v2
        with:
          channel: 'stable'
          cache: true
      - name: Install packages
        run: flutter pub get
      - name: Build Debug APK
        run: flutter build apk --debug --target-platform $targets
      - name: Upload APK Artifact
        uses: actions/upload-artifact@v4
        with:
          name: mood-apk-flutter
          path: build/app/outputs/flutter-apk/*.apk
""".trimIndent().toByteArray()
            )
        )
        return files
    }

    private fun buildReactNativeBundle(
        inspection: ProjectInspectionResult,
        cfg: BuildConfigParams
    ): List<ProjectFileEntry> {
        val files = inspection.files.toMutableList()
        val prebuildStep = if (inspection.isExpo) """
      - name: Expo Prebuild Android
        run: npx expo prebuild --platform android --non-interactive
""" else ""
        files.add(
            ProjectFileEntry(
                path = ".github/workflows/build-apk.yml",
                bytes = """
name: Build APK (React Native)
on:
  push:
    branches: [ "main" ]
  workflow_dispatch:
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-node@v4
        with:
          node-version: '20'
      - uses: actions/setup-java@v4
        with:
          distribution: 'temurin'
          java-version: '17'
      - name: Install dependencies
        run: npm install
$prebuildStep
      - name: Build Debug APK
        working-directory: android
        run: |
          chmod +x gradlew || true
          ./gradlew assembleDebug --no-daemon --stacktrace
      - name: Upload APK Artifact
        uses: actions/upload-artifact@v4
        with:
          name: mood-apk-rn
          path: android/app/build/outputs/apk/debug/*.apk
""".trimIndent().toByteArray()
            )
        )
        return files
    }

    private fun buildAndroidNativeBundle(
        inspection: ProjectInspectionResult,
        cfg: BuildConfigParams
    ): List<ProjectFileEntry> {
        val files = inspection.files.toMutableList()
        files.add(
            ProjectFileEntry(
                path = ".github/workflows/build-apk.yml",
                bytes = """
name: Build APK (Android Native)
on:
  push:
    branches: [ "main" ]
  workflow_dispatch:
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: 'temurin'
          java-version: '17'
      - uses: gradle/actions/setup-gradle@v4
      - name: Build Debug APK
        run: |
          if [ -f gradlew ]; then
            chmod +x gradlew
            ./gradlew assembleDebug --no-daemon --stacktrace
          else
            gradle assembleDebug --no-daemon --stacktrace
          fi
      - name: Upload APK Artifact
        uses: actions/upload-artifact@v4
        with:
          name: mood-apk-native
          path: "**/build/outputs/apk/**/*.apk"
""".trimIndent().toByteArray()
            )
        )
        return files
    }

    fun sanitizePackageName(raw: String): String {
        val cleaned = raw.trim().lowercase().replace(Regex("[^a-z0-9.]"), "")
        val parts = cleaned.split(".").filter { it.isNotEmpty() && it.first().isLetter() }
        return if (parts.size >= 2) parts.joinToString(".") else "com.mood.myapp"
    }

    private fun escapeXml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "\\'")
}
