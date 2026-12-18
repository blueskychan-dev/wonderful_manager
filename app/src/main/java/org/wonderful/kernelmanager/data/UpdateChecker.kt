package org.wonderful.kernelmanager.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.wonderful.kernelmanager.BuildConfig
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class AppReleaseInfo(
    val tagName: String,
    val title: String,
    val publishedAt: String,
    val notes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val isPrerelease: Boolean,
    val isNewerThanInstalled: Boolean,
)

data class KernelManifestInfo(
    val manifestUrl: String,
    val version: String,
    val channel: String,
    val device: String,
    val changelog: String,
    val downloadUrl: String,
    val expectedSha256: String?,
)

object UpdateChecker {
    private const val MANAGER_RELEASES_API =
        "https://api.github.com/repos/wonderful-mobile/wonderful_manager/releases?per_page=5"

    suspend fun checkManagerUpdates(): Result<AppReleaseInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(MANAGER_RELEASES_API).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "WonderfulKernelManager/${BuildConfig.VERSION_NAME}")
            }
            val body = try {
                val code = conn.responseCode
                require(code in 200..299) { "GitHub API returned HTTP $code" }
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
            val arr = JSONArray(body)
            if (arr.length() == 0) return@runCatching null
            val latest = arr.getJSONObject(0)
            val tag = latest.optString("tag_name", "").trim()
            val name = latest.optString("name", tag).ifBlank { tag }
            val published = latest.optString("published_at", "").substringBefore('T')
            val notes = latest.optString("body", "").trim()
            val htmlUrl = latest.optString("html_url", "https://github.com/wonderful-mobile/wonderful_manager/releases")
            val prerelease = latest.optBoolean("prerelease", false)
            var apkUrl: String? = null
            latest.optJSONArray("assets")?.let { assets ->
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    val aname = a.optString("name", "")
                    if (aname.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = a.optString("browser_download_url", "").takeIf { it.startsWith("https://") }
                        break
                    }
                }
            }
            val cleanTag = tag.removePrefix("v").removePrefix("V")
            val cleanCur = BuildConfig.VERSION_NAME.removePrefix("v").removePrefix("V")
            val newer = cleanTag.isNotEmpty() && cleanTag != cleanCur
            AppReleaseInfo(
                tagName = tag,
                title = name,
                publishedAt = published,
                notes = notes,
                htmlUrl = htmlUrl,
                apkDownloadUrl = apkUrl,
                isPrerelease = prerelease,
                isNewerThanInstalled = newer,
            )
        }
    }

    /**
     * Fetches a JSON kernel manifest from an HTTPS URL (GitHub blob URLs are auto-normalized to raw).
     * Expected fields: `version`, `download_url`, optional `channel`, `device`, `changelog`, `sha256`.
     */
    suspend fun fetchKernelManifest(rawUrl: String): Result<KernelManifestInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val (normalizedUrl, text) = ScriptAuditor.fetchRemoteText(rawUrl, maxBytes = 128 * 1024).getOrThrow()
            val root = JSONObject(text)
            val version = root.optString("version", "").trim()
            val downloadUrl = root.optString("download_url", root.optString("url", "")).trim()
            require(version.isNotEmpty()) { "Manifest missing 'version' field" }
            require(downloadUrl.startsWith("https://")) { "Manifest 'download_url' must be HTTPS" }
            KernelManifestInfo(
                manifestUrl = normalizedUrl,
                version = version,
                channel = root.optString("channel", "release").trim(),
                device = root.optString("device", "").trim(),
                changelog = root.optString("changelog", "").trim(),
                downloadUrl = downloadUrl,
                expectedSha256 = root.optString("sha256", "").trim().lowercase().takeIf { it.length == 64 },
            )
        }
    }

    /**
     * Downloads an AnyKernel3 zip over HTTPS, verifies SHA-256 when provided in the manifest,
     * and returns a `file://` URI ready for `KernelFlasher.inspectZip`.
     */
    suspend fun downloadKernelZip(
        context: Context,
        manifest: KernelManifestInfo,
        onProgress: (Float) -> Unit,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            require(manifest.downloadUrl.startsWith("https://")) { "Only HTTPS downloads are allowed" }
            val outFile = File(context.applicationContext.cacheDir, "wonderful_kernel_update.zip")
            if (outFile.exists()) outFile.delete()

            val conn = (URL(manifest.downloadUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "WonderfulKernelManager/${BuildConfig.VERSION_NAME}")
            }
            val shaHex = try {
                val code = conn.responseCode
                require(code in 200..299) { "Download failed (HTTP $code)" }
                val totalBytes = conn.contentLengthLong.coerceAtLeast(0L)
                val md = MessageDigest.getInstance("SHA-256")
                var readTotal = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(outFile).use { output ->
                        val buf = ByteArray(32 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            output.write(buf, 0, n)
                            md.update(buf, 0, n)
                            readTotal += n
                            if (totalBytes > 0L) {
                                onProgress((readTotal.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
                require(readTotal > 1024L) { "Downloaded file is unexpectedly small ($readTotal bytes)" }
                md.digest().joinToString("") { "%02x".format(it) }
            } finally {
                conn.disconnect()
            }

            if (manifest.expectedSha256 != null && shaHex != manifest.expectedSha256) {
                outFile.delete()
                error("SHA-256 mismatch! Expected ${manifest.expectedSha256.take(16)}..., got ${shaHex.take(16)}...")
            }
            onProgress(1f)
            Uri.fromFile(outFile)
        }
    }
}
