package com.example.moodapk.data

import com.example.moodapk.model.ArtifactInfo
import com.example.moodapk.model.GitHubRepoItem
import com.example.moodapk.model.GitHubUserInfo
import com.example.moodapk.model.ProjectFileEntry
import com.example.moodapk.model.WorkflowRunInfo
import com.example.moodapk.model.WorkflowStepInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Base64
import java.util.zip.ZipInputStream

class GitHubApiClient(private val httpClient: OkHttpClient) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val apiBase = "https://api.github.com"

    private fun authBuilder(url: String, token: String): Request.Builder = Request.Builder()
        .url(url)
        .header("Accept", "application/vnd.github+json")
        .header("X-GitHub-Api-Version", "2022-11-28")
        .header("Authorization", "Bearer ${token.trim()}")
        .header("User-Agent", "MoodAPK-Android/1.0")

    suspend fun verifyToken(token: String): Result<GitHubUserInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = token.trim()
            if (clean.isEmpty()) error("أدخل GitHub Token أولاً")
            val req = authBuilder("$apiBase/user", clean).get().build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = runCatching { JSONObject(body).optString("message") }.getOrNull()
                    error(
                        if (resp.code == 401) "التوكن غير صالح أو منتهي الصلاحية (HTTP 401)"
                        else msg?.takeIf { it.isNotBlank() } ?: "خطأ من GitHub (HTTP ${resp.code})"
                    )
                }
                val json = JSONObject(body)
                val scopes = resp.header("X-OAuth-Scopes")
                    .orEmpty()
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                GitHubUserInfo(
                    login = json.optString("login"),
                    name = json.optString("name").ifBlank { json.optString("login") },
                    avatarUrl = json.optString("avatar_url"),
                    scopes = scopes
                )
            }
        }
    }

    suspend fun listUserRepos(token: String): Result<List<GitHubRepoItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = authBuilder("$apiBase/user/repos?sort=updated&per_page=30&affiliation=owner", token).get().build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(parseGitHubError(body, resp.code))
                val arr = JSONArray(body)
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(
                            GitHubRepoItem(
                                name = o.optString("name"),
                                fullName = o.optString("full_name"),
                                htmlUrl = o.optString("html_url"),
                                defaultBranch = o.optString("default_branch").ifBlank { "main" },
                                isPrivate = o.optBoolean("private", true),
                                description = o.optString("description"),
                                updatedAt = o.optString("updated_at").take(10)
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun createRepository(
        token: String,
        repoName: String,
        description: String,
        isPrivate: Boolean
    ): Result<GitHubRepoItem> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("name", repoName)
                put("description", description)
                put("private", isPrivate)
                put("auto_init", true)
            }
            val req = authBuilder("$apiBase/user/repos", token)
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    if (resp.code == 422 && body.contains("already exists", ignoreCase = true)) {
                        error("اسم المستودع مستخدم بالفعل في حسابك — اختر اسماً آخر.")
                    }
                    error(parseGitHubError(body, resp.code))
                }
                val o = JSONObject(body)
                GitHubRepoItem(
                    name = o.optString("name"),
                    fullName = o.optString("full_name"),
                    htmlUrl = o.optString("html_url"),
                    defaultBranch = o.optString("default_branch").ifBlank { "main" },
                    isPrivate = o.optBoolean("private", isPrivate),
                    description = o.optString("description"),
                    updatedAt = o.optString("updated_at").take(10)
                )
            }
        }
    }

    /**
     * Uploads an entire project in one atomic Git commit using GitHub Git Data API.
     */
    suspend fun pushFilesCommit(
        token: String,
        owner: String,
        repo: String,
        branch: String,
        files: List<ProjectFileEntry>,
        commitMessage: String,
        onProgress: (uploaded: Int, total: Int) -> Unit = { _, _ -> }
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            // 1. Fetch latest branch ref & base tree SHA
            val refReq = authBuilder("$apiBase/repos/$owner/$repo/git/ref/heads/$branch", token).get().build()
            val headSha = httpClient.newCall(refReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("تعذر قراءة الفرع الأساسي: ${parseGitHubError(body, resp.code)}")
                JSONObject(body).getJSONObject("object").getString("sha")
            }

            val commitInfoReq = authBuilder("$apiBase/repos/$owner/$repo/git/commits/$headSha", token).get().build()
            val baseTreeSha = httpClient.newCall(commitInfoReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("تعذر قراءة Commit الأساسي: ${parseGitHubError(body, resp.code)}")
                JSONObject(body).getJSONObject("tree").getString("sha")
            }

            // 2. Upload blobs (supports both text and binary safely via Base64)
            val treeArray = JSONArray()
            val total = files.size
            files.forEachIndexed { idx, file ->
                val b64 = Base64.getEncoder().encodeToString(file.bytes)
                val blobPayload = JSONObject().apply {
                    put("content", b64)
                    put("encoding", "base64")
                }
                val blobReq = authBuilder("$apiBase/repos/$owner/$repo/git/blobs", token)
                    .post(blobPayload.toString().toRequestBody(jsonMedia))
                    .build()
                val blobSha = httpClient.newCall(blobReq).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error("فشل رفع الملف ${file.path}: ${parseGitHubError(body, resp.code)}")
                    JSONObject(body).getString("sha")
                }
                val mode = if (file.path.endsWith("gradlew") || file.path.endsWith(".sh")) "100755" else "100644"
                treeArray.put(
                    JSONObject().apply {
                        put("path", file.path)
                        put("mode", mode)
                        put("type", "blob")
                        put("sha", blobSha)
                    }
                )
                onProgress(idx + 1, total)
            }

            // 3. Create new tree
            val treePayload = JSONObject().apply {
                put("base_tree", baseTreeSha)
                put("tree", treeArray)
            }
            val treeReq = authBuilder("$apiBase/repos/$owner/$repo/git/trees", token)
                .post(treePayload.toString().toRequestBody(jsonMedia))
                .build()
            val newTreeSha = httpClient.newCall(treeReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("فشل إنشاء شجرة الملفات: ${parseGitHubError(body, resp.code)}")
                JSONObject(body).getString("sha")
            }

            // 4. Create commit
            val newCommitPayload = JSONObject().apply {
                put("message", commitMessage)
                put("tree", newTreeSha)
                put("parents", JSONArray().put(headSha))
            }
            val createCommitReq = authBuilder("$apiBase/repos/$owner/$repo/git/commits", token)
                .post(newCommitPayload.toString().toRequestBody(jsonMedia))
                .build()
            val newCommitSha = httpClient.newCall(createCommitReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("فشل إنشاء الـ Commit: ${parseGitHubError(body, resp.code)}")
                JSONObject(body).getString("sha")
            }

            // 5. Update branch reference
            val patchRefPayload = JSONObject().apply {
                put("sha", newCommitSha)
                put("force", false)
            }
            val patchRefReq = authBuilder("$apiBase/repos/$owner/$repo/git/refs/heads/$branch", token)
                .patch(patchRefPayload.toString().toRequestBody(jsonMedia))
                .build()
            httpClient.newCall(patchRefReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("فشل تحديث الفرع: ${parseGitHubError(body, resp.code)}")
            }
            newCommitSha
        }
    }

    suspend fun triggerWorkflowDispatch(
        token: String,
        owner: String,
        repo: String,
        workflowFile: String = "build-apk.yml",
        branch: String = "main"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().put("ref", branch)
            val req = authBuilder("$apiBase/repos/$owner/$repo/actions/workflows/$workflowFile/dispatches", token)
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 204) {
                    val body = resp.body?.string().orEmpty()
                    error(parseGitHubError(body, resp.code))
                }
            }
        }
    }

    suspend fun listWorkflowRuns(
        token: String,
        owner: String,
        repo: String
    ): Result<List<WorkflowRunInfo>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = authBuilder("$apiBase/repos/$owner/$repo/actions/runs?per_page=5", token).get().build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(parseGitHubError(body, resp.code))
                val arr = JSONObject(body).optJSONArray("workflow_runs") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(
                            WorkflowRunInfo(
                                id = o.optLong("id"),
                                status = o.optString("status"),
                                conclusion = o.optString("conclusion").takeIf { it != "null" }.orEmpty(),
                                htmlUrl = o.optString("html_url"),
                                createdAt = o.optString("created_at")
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun fetchRunSteps(
        token: String,
        owner: String,
        repo: String,
        runId: Long
    ): Result<Pair<Long, List<WorkflowStepInfo>>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = authBuilder("$apiBase/repos/$owner/$repo/actions/runs/$runId/jobs", token).get().build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(parseGitHubError(body, resp.code))
                val jobs = JSONObject(body).optJSONArray("jobs") ?: JSONArray()
                if (jobs.length() == 0) return@runCatching 0L to emptyList()
                val firstJob = jobs.getJSONObject(0)
                val jobId = firstJob.optLong("id")
                val stepsArr = firstJob.optJSONArray("steps") ?: JSONArray()
                val steps = buildList {
                    for (i in 0 until stepsArr.length()) {
                        val s = stepsArr.getJSONObject(i)
                        add(
                            WorkflowStepInfo(
                                name = s.optString("name"),
                                status = s.optString("status"),
                                conclusion = s.optString("conclusion").takeIf { it != "null" }.orEmpty()
                            )
                        )
                    }
                }
                jobId to steps
            }
        }
    }

    suspend fun downloadJobLog(
        token: String,
        owner: String,
        repo: String,
        jobId: Long
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val req = authBuilder("$apiBase/repos/$owner/$repo/actions/jobs/$jobId/logs", token).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("تعذر جلب السجل (HTTP ${resp.code})")
                val text = resp.body?.string().orEmpty()
                // Keep last 180 lines so UI stays snappy and shows actual error tail
                text.lines().takeLast(180).joinToString("\n")
            }
        }
    }

    suspend fun listArtifacts(
        token: String,
        owner: String,
        repo: String,
        runId: Long
    ): Result<List<ArtifactInfo>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = authBuilder("$apiBase/repos/$owner/$repo/actions/runs/$runId/artifacts", token).get().build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error(parseGitHubError(body, resp.code))
                val arr = JSONObject(body).optJSONArray("artifacts") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(
                            ArtifactInfo(
                                id = o.optLong("id"),
                                name = o.optString("name"),
                                sizeBytes = o.optLong("size_in_bytes"),
                                archiveDownloadUrl = o.optString("archive_download_url")
                            )
                        )
                    }
                }
            }
        }
    }

    /**
     * Downloads a GitHub Actions Artifact ZIP and safely extracts the .apk file
     * with strict Zip Slip canonical-path confinement.
     */
    suspend fun downloadAndExtractApk(
        token: String,
        archiveDownloadUrl: String,
        destDir: File,
        desiredBaseName: String
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            destDir.mkdirs()
            val req = authBuilder(archiveDownloadUrl, token).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("تعذر تحميل ملف APK من GitHub (HTTP ${resp.code})")
                val stream = resp.body?.byteStream() ?: error("ملف التحميل فارغ")
                val safeBase = desiredBaseName.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "mood_app" }
                val canonicalDest = destDir.canonicalPath + File.separator
                var extractedFile: File? = null

                ZipInputStream(stream).use { zis ->
                    while (true) {
                        val entry = zis.nextEntry ?: break
                        if (!entry.isDirectory && entry.name.lowercase().endsWith(".apk")) {
                            val outName = "${safeBase}_${System.currentTimeMillis() % 100000}.apk"
                            val outFile = File(destDir, outName)
                            if (!outFile.canonicalPath.startsWith(canonicalDest)) {
                                error("مسار ملف APK غير آمن داخل الأرشيف")
                            }
                            outFile.outputStream().use { out ->
                                val buf = ByteArray(16 * 1024)
                                var total = 0L
                                val maxApkBytes = 250L * 1024L * 1024L
                                while (true) {
                                    val r = zis.read(buf)
                                    if (r <= 0) break
                                    total += r
                                    if (total > maxApkBytes) error("حجم APK كبير جداً (أكثر من 250MB)")
                                    out.write(buf, 0, r)
                                }
                            }
                            extractedFile = outFile
                            zis.closeEntry()
                            break
                        }
                        zis.closeEntry()
                    }
                }
                extractedFile ?: error("لم يُعثر على ملف .apk داخل الـ Artifact الناتج من GitHub")
            }
        }
    }

    private fun parseGitHubError(body: String, code: Int): String {
        val msg = runCatching { JSONObject(body).optString("message") }.getOrNull()
        return if (!msg.isNullOrBlank()) "$msg (HTTP $code)" else "HTTP $code"
    }
}
