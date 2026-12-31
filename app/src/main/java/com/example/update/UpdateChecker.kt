package com.example.update

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val versionName: String,
    val apkDownloadUrl: String
)

sealed interface UpdateCheckResult {
    data object Disabled : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult
    data object Error : UpdateCheckResult
}

/**
 * Checks GitHub Releases for a newer version using `java.net.HttpURLConnection` off the main thread.
 * No third-party networking libraries are used.
 */
object UpdateChecker {
    private const val TIMEOUT_MS = 10_000
    const val AUTO_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L

    val repo: String
        get() = BuildConfig.GITHUB_REPO.trim()

    val isEnabled: Boolean
        get() = repo.isNotEmpty() && repo.contains("/")

    val sourceCodeUrl: String
        get() = "https://github.com/$repo"

    val sourceCodeDisplay: String
        get() = "github.com/$repo"

    suspend fun checkForUpdates(
        currentVersionName: String = BuildConfig.VERSION_NAME
    ): UpdateCheckResult {
        if (!isEnabled) return UpdateCheckResult.Disabled
        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("https://api.github.com/repos/$repo/releases/latest")
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "Compass-Android/$currentVersionName")
                }

                if (connection.responseCode !in 200..299) {
                    return@withContext UpdateCheckResult.Error
                }

                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val tagName = json.optString("tag_name", "").trim()
                val remoteVersion = tagName.removePrefix("v").removePrefix("V")
                if (remoteVersion.isEmpty()) {
                    return@withContext UpdateCheckResult.Error
                }

                val apkUrl = findFirstApkUrl(json) ?: return@withContext UpdateCheckResult.UpToDate
                if (!isValidHttpsUrl(apkUrl)) {
                    return@withContext UpdateCheckResult.Error
                }

                if (isVersionNewer(remote = remoteVersion, current = currentVersionName)) {
                    UpdateCheckResult.UpdateAvailable(
                        ReleaseInfo(
                            versionName = remoteVersion,
                            apkDownloadUrl = apkUrl
                        )
                    )
                } else {
                    UpdateCheckResult.UpToDate
                }
            } catch (_: Throwable) {
                UpdateCheckResult.Error
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun findFirstApkUrl(releaseJson: JSONObject): String? {
        val assets = releaseJson.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "")
            val downloadUrl = asset.optString("browser_download_url", "").trim()
            if (name.endsWith(".apk", ignoreCase = true) && downloadUrl.isNotEmpty()) {
                return downloadUrl
            }
        }
        return null
    }

    fun isValidHttpsUrl(url: String): Boolean {
        return url.startsWith("https://", ignoreCase = true) &&
            runCatching { URL(url).host.isNotBlank() }.getOrDefault(false)
    }

    /**
     * Compares semver `major.minor.patch` strings (with optional leading `v`).
     * Returns true strictly when [remote] is newer than [current].
     */
    fun isVersionNewer(remote: String, current: String): Boolean {
        val r = parseSemver(remote) ?: return false
        val c = parseSemver(current) ?: return false
        for (i in 0..2) {
            if (r[i] != c[i]) return r[i] > c[i]
        }
        return false
    }

    private fun parseSemver(raw: String): IntArray? {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        val parts = cleaned.split(".")
        if (parts.isEmpty() || parts.size > 3) return null
        val nums = IntArray(3)
        for (i in parts.indices) {
            val value = parts[i].toIntOrNull() ?: return null
            if (value < 0) return null
            nums[i] = value
        }
        return nums
    }
}
