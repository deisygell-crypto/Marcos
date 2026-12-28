package com.example

import android.app.Application
import com.example.moodapk.data.ApkBuilderPrefsStore
import com.example.moodapk.data.GitHubApiClient
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class MoodApkApp : Application() {
    val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    val prefsStore: ApkBuilderPrefsStore by lazy {
        ApkBuilderPrefsStore(this)
    }

    val githubClient: GitHubApiClient by lazy {
        GitHubApiClient(httpClient)
    }
}
