package com.example.moodapk.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.moodapk.model.BuildRecord
import com.example.moodapk.model.ProjectLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.moodApkDataStore by preferencesDataStore(name = "mood_apk_prefs")

data class BuilderSettings(
    val githubToken: String = "",
    val githubUsername: String = "",
    val githubDisplayName: String = "",
    val githubScopes: List<String> = emptyList(),
    val defaultPrivateRepos: Boolean = true,
    val defaultMinSdk: Int = 24,
    val universalAbis: Boolean = true,
    val buildHistory: List<BuildRecord> = emptyList()
)

class ApkBuilderPrefsStore(private val context: Context) {
    private object Keys {
        val GH_TOKEN = stringPreferencesKey("github_token")
        val GH_USER = stringPreferencesKey("github_username")
        val GH_NAME = stringPreferencesKey("github_display_name")
        val GH_SCOPES = stringPreferencesKey("github_scopes")
        val DEFAULT_PRIVATE = booleanPreferencesKey("default_private_repos")
        val DEFAULT_MIN_SDK = intPreferencesKey("default_min_sdk")
        val UNIVERSAL_ABIS = booleanPreferencesKey("universal_abis")
        val BUILD_HISTORY = stringPreferencesKey("build_history_json")
    }

    val settingsFlow: Flow<BuilderSettings> = context.moodApkDataStore.data.map { p ->
        BuilderSettings(
            githubToken = p[Keys.GH_TOKEN].orEmpty(),
            githubUsername = p[Keys.GH_USER].orEmpty(),
            githubDisplayName = p[Keys.GH_NAME].orEmpty(),
            githubScopes = p[Keys.GH_SCOPES].orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() },
            defaultPrivateRepos = p[Keys.DEFAULT_PRIVATE] ?: true,
            defaultMinSdk = p[Keys.DEFAULT_MIN_SDK] ?: 24,
            universalAbis = p[Keys.UNIVERSAL_ABIS] ?: true,
            buildHistory = decodeHistory(p[Keys.BUILD_HISTORY].orEmpty())
        )
    }

    suspend fun getSnapshot(): BuilderSettings = settingsFlow.first()

    suspend fun saveGitHubAccount(token: String, username: String, displayName: String, scopes: List<String>) {
        context.moodApkDataStore.edit { p ->
            p[Keys.GH_TOKEN] = token.trim()
            p[Keys.GH_USER] = username
            p[Keys.GH_NAME] = displayName
            p[Keys.GH_SCOPES] = scopes.joinToString(",")
        }
    }

    suspend fun clearGitHubAccount() {
        context.moodApkDataStore.edit { p ->
            p[Keys.GH_TOKEN] = ""
            p[Keys.GH_USER] = ""
            p[Keys.GH_NAME] = ""
            p[Keys.GH_SCOPES] = ""
        }
    }

    suspend fun saveDefaults(isPrivate: Boolean, minSdk: Int, universalAbis: Boolean) {
        context.moodApkDataStore.edit { p ->
            p[Keys.DEFAULT_PRIVATE] = isPrivate
            p[Keys.DEFAULT_MIN_SDK] = minSdk.coerceIn(21, 31)
            p[Keys.UNIVERSAL_ABIS] = universalAbis
        }
    }

    suspend fun upsertBuildRecord(record: BuildRecord) {
        context.moodApkDataStore.edit { p ->
            val current = decodeHistory(p[Keys.BUILD_HISTORY].orEmpty()).filterNot { it.id == record.id }
            p[Keys.BUILD_HISTORY] = encodeHistory((listOf(record) + current).take(50))
        }
    }

    suspend fun deleteBuildRecord(recordId: String) {
        context.moodApkDataStore.edit { p ->
            val current = decodeHistory(p[Keys.BUILD_HISTORY].orEmpty()).filterNot { it.id == recordId }
            p[Keys.BUILD_HISTORY] = encodeHistory(current)
        }
    }

    private fun encodeHistory(list: List<BuildRecord>): String = JSONArray().apply {
        list.forEach { r ->
            put(JSONObject().apply {
                put("id", r.id)
                put("appName", r.appName)
                put("packageName", r.packageName)
                put("versionName", r.versionName)
                put("lang", r.language.code)
                put("owner", r.repoOwner)
                put("repo", r.repoName)
                put("repoUrl", r.repoUrl)
                put("branch", r.branch)
                put("isPrivate", r.isPrivate)
                put("runId", r.runId)
                put("runUrl", r.runUrl)
                put("status", r.status)
                put("conclusion", r.conclusion)
                put("apkPath", r.apkLocalPath)
                put("apkName", r.apkFileName)
                put("apkSize", r.apkSizeBytes)
                put("err", r.errorSummaryAr)
                put("createdAt", r.createdAtMs)
            })
        }
    }.toString()

    private fun decodeHistory(raw: String): List<BuildRecord> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        BuildRecord(
                            id = o.optString("id"),
                            appName = o.optString("appName"),
                            packageName = o.optString("packageName"),
                            versionName = o.optString("versionName", "1.0.0"),
                            language = ProjectLanguage.fromCode(o.optString("lang")),
                            repoOwner = o.optString("owner"),
                            repoName = o.optString("repo"),
                            repoUrl = o.optString("repoUrl"),
                            branch = o.optString("branch", "main"),
                            isPrivate = o.optBoolean("isPrivate", true),
                            runId = o.optLong("runId", 0L),
                            runUrl = o.optString("runUrl"),
                            status = o.optString("status", "queued"),
                            conclusion = o.optString("conclusion"),
                            apkLocalPath = o.optString("apkPath"),
                            apkFileName = o.optString("apkName"),
                            apkSizeBytes = o.optLong("apkSize", 0L),
                            errorSummaryAr = o.optString("err"),
                            createdAtMs = o.optLong("createdAt", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
