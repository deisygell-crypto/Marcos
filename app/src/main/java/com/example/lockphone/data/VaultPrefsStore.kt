package com.example.lockphone.data

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.lockphone.crypto.AesVaultEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.lockPhoneDataStore by preferencesDataStore(name = "lock_phone_prefs")

class VaultPrefsStore(private val context: Context) {

    private object Keys {
        val SALT = stringPreferencesKey("salt_b64")
        val VERIFIER = stringPreferencesKey("verifier_b64")
        val ITERATIONS = intPreferencesKey("pbkdf2_iterations")
        val AUTO_LOCK = booleanPreferencesKey("auto_lock_bg")
        val HIDE_NAMES = booleanPreferencesKey("hide_file_names")
        val FAILED_ATTEMPTS = intPreferencesKey("failed_attempts")
        val LOCKOUT_UNTIL = longPreferencesKey("lockout_until_ms")
        val FOLDERS_JSON = stringPreferencesKey("folders_json")
        val LOGS_JSON = stringPreferencesKey("logs_json")
    }

    val settingsFlow: Flow<VaultSettings> = context.lockPhoneDataStore.data.map { prefs ->
        val salt = prefs[Keys.SALT].orEmpty()
        val verifier = prefs[Keys.VERIFIER].orEmpty()
        VaultSettings(
            isPasswordSet = salt.isNotBlank() && verifier.isNotBlank(),
            saltBase64 = salt,
            verifierBase64 = verifier,
            iterations = prefs[Keys.ITERATIONS] ?: AesVaultEngine.DEFAULT_PBKDF2_ITERATIONS,
            autoLockOnBackground = prefs[Keys.AUTO_LOCK] ?: true,
            hideFileNames = prefs[Keys.HIDE_NAMES] ?: true,
            failedAttempts = prefs[Keys.FAILED_ATTEMPTS] ?: 0,
            lockoutUntilMs = prefs[Keys.LOCKOUT_UNTIL] ?: 0L,
            folders = parseFolders(prefs[Keys.FOLDERS_JSON].orEmpty()),
            logs = parseLogs(prefs[Keys.LOGS_JSON].orEmpty())
        )
    }

    suspend fun savePasswordCredential(salt: ByteArray, verifier: ByteArray, iterations: Int) {
        context.lockPhoneDataStore.edit { prefs ->
            prefs[Keys.SALT] = Base64.encodeToString(salt, Base64.NO_WRAP)
            prefs[Keys.VERIFIER] = Base64.encodeToString(verifier, Base64.NO_WRAP)
            prefs[Keys.ITERATIONS] = iterations
            prefs[Keys.FAILED_ATTEMPTS] = 0
            prefs[Keys.LOCKOUT_UNTIL] = 0L
        }
    }

    suspend fun recordFailedAttempt(attempts: Int, lockoutUntilMs: Long) {
        context.lockPhoneDataStore.edit { prefs ->
            prefs[Keys.FAILED_ATTEMPTS] = attempts
            prefs[Keys.LOCKOUT_UNTIL] = lockoutUntilMs
        }
    }

    suspend fun resetFailedAttempts() {
        context.lockPhoneDataStore.edit { prefs ->
            prefs[Keys.FAILED_ATTEMPTS] = 0
            prefs[Keys.LOCKOUT_UNTIL] = 0L
        }
    }

    suspend fun setAutoLock(enabled: Boolean) {
        context.lockPhoneDataStore.edit { prefs ->
            prefs[Keys.AUTO_LOCK] = enabled
        }
    }

    suspend fun setHideFileNames(enabled: Boolean) {
        context.lockPhoneDataStore.edit { prefs ->
            prefs[Keys.HIDE_NAMES] = enabled
        }
    }

    suspend fun saveFolders(folders: List<ProtectedFolder>) {
        val arr = JSONArray()
        folders.forEach { f ->
            arr.put(
                JSONObject()
                    .put("uri", f.uriString)
                    .put("name", f.displayName)
                    .put("addedAtMs", f.addedAtMs)
            )
        }
        context.lockPhoneDataStore.edit { prefs ->
            prefs[Keys.FOLDERS_JSON] = arr.toString()
        }
    }

    suspend fun saveLogs(logs: List<VaultLogEntry>) {
        val arr = JSONArray()
        logs.take(40).forEach { l ->
            arr.put(
                JSONObject()
                    .put("id", l.id)
                    .put("ts", l.timestampMs)
                    .put("enc", l.isEncryptAction)
                    .put("title", l.titleAr)
                    .put("ok", l.successCount)
                    .put("skip", l.skippedCount)
                    .put("fail", l.failedCount)
                    .put("bytes", l.processedBytes)
                    .put("dur", l.durationMs)
                    .put("note", l.noteAr)
            )
        }
        context.lockPhoneDataStore.edit { prefs ->
            prefs[Keys.LOGS_JSON] = arr.toString()
        }
    }

    private fun parseFolders(raw: String): List<ProtectedFolder> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val uri = o.optString("uri")
                    if (uri.isBlank()) continue
                    add(
                        ProtectedFolder(
                            uriString = uri,
                            displayName = o.optString("name").ifBlank { "مجلد محمي" },
                            addedAtMs = o.optLong("addedAtMs")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun parseLogs(raw: String): List<VaultLogEntry> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        VaultLogEntry(
                            id = o.optString("id"),
                            timestampMs = o.optLong("ts"),
                            isEncryptAction = o.optBoolean("enc", true),
                            titleAr = o.optString("title"),
                            successCount = o.optInt("ok"),
                            skippedCount = o.optInt("skip"),
                            failedCount = o.optInt("fail"),
                            processedBytes = o.optLong("bytes"),
                            durationMs = o.optLong("dur"),
                            noteAr = o.optString("note")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
