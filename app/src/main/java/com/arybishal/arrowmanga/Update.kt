package com.arybishal.arrowmanga

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * In-app update from GitHub Releases (arybishal/ArrowManga).
 * Same package + same signing key every release, so updates install over
 * the old app with no uninstall and no data loss. Android still asks the
 * user to confirm the install.
 */
data class UpdateInfo(
    val versionName: String,
    val tagName: String,
    val apkUrl: String,
    val features: List<String>
)

fun parseVersion(tag: String): List<Int> =
    tag.trim().removePrefix("v").removePrefix("V")
        .split(".").map { it.takeWhile { ch -> ch.isDigit() }.toIntOrNull() ?: 0 }
        .ifEmpty { listOf(0) }

fun isNewerVersion(remoteTag: String, current: String): Boolean {
    val r = parseVersion(remoteTag); val c = parseVersion(current)
    for (i in 0 until maxOf(r.size, c.size)) {
        val rv = r.getOrElse(i) { 0 }; val cv = c.getOrElse(i) { 0 }
        if (rv != cv) return rv > cv
    }
    return false
}

fun releaseFeatureList(body: String): List<String> = body.lines().mapNotNull { raw ->
    var line = raw.trim()
    if (line.isEmpty() || line.startsWith("#")) return@mapNotNull null
    line = line.removePrefix("- ").removePrefix("* ").removePrefix("• ").trim()
    line = line.replace(Regex("^\\d+[.)]\\s*"), "").replace("**", "").replace("`", "").trim()
    line.ifEmpty { null }
}

fun parseGitHubRelease(json: String): UpdateInfo? = try {
    val o = JSONObject(json)
    val tag = o.optString("tag_name").trim()
    val assets = o.optJSONArray("assets")
    var apkUrl = ""
    if (assets != null) for (i in 0 until assets.length()) {
        val a = assets.getJSONObject(i)
        if (a.optString("name").endsWith(".apk", true)) {
            apkUrl = a.optString("browser_download_url"); break
        }
    }
    if (tag.isBlank() || apkUrl.isBlank()) null
    else UpdateInfo(tag.removePrefix("v"), tag, apkUrl, releaseFeatureList(o.optString("body")))
} catch (_: Exception) { null }

object Updater {
    const val REPO = "arybishal/ArrowManga"

    sealed interface CheckResult {
        data class Available(val info: UpdateInfo) : CheckResult
        data object UpToDate : CheckResult
        data class Failed(val message: String) : CheckResult
    }

    suspend fun check(): CheckResult = withContext(Dispatchers.IO) {
        try {
            val conn = URL("https://api.github.com/repos/$REPO/releases/latest")
                .openConnection() as HttpURLConnection
            try {
                conn.connectTimeout = 15_000; conn.readTimeout = 15_000
                conn.setRequestProperty("Accept", "application/vnd.github+json")
                conn.setRequestProperty("User-Agent", "ArrowManga-Android")
                when (val code = conn.responseCode) {
                    in 200..299 -> {
                        val info = parseGitHubRelease(conn.inputStream.bufferedReader().use { it.readText() })
                            ?: return@withContext CheckResult.Failed("Latest release has no APK attached yet.")
                        if (isNewerVersion(info.tagName, BuildConfig.VERSION_NAME))
                            CheckResult.Available(info) else CheckResult.UpToDate
                    }
                    404 -> CheckResult.Failed("No GitHub release found yet.")
                    403, 429 -> CheckResult.Failed("GitHub rate limit — try again later.")
                    else -> CheckResult.Failed("GitHub answered HTTP $code.")
                }
            } finally { conn.disconnect() }
        } catch (e: Exception) {
            CheckResult.Failed("Update check failed: ${e.message ?: "no connection"}")
        }
    }

    suspend fun download(context: Context, info: UpdateInfo, onProgress: (Int) -> Unit): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(context.cacheDir, "updates").apply { mkdirs() }
                val out = File(dir, "ArrowManga-${info.versionName}.apk")
                val conn = URL(info.apkUrl).openConnection() as HttpURLConnection
                try {
                    conn.connectTimeout = 30_000; conn.readTimeout = 60_000
                    conn.instanceFollowRedirects = true
                    conn.setRequestProperty("User-Agent", "ArrowManga-Android")
                    if (conn.responseCode !in 200..299)
                        return@withContext Result.failure(Exception("Download failed: HTTP ${conn.responseCode}"))
                    val total = conn.contentLengthLong; var done = 0L
                    conn.inputStream.use { input ->
                        out.outputStream().use { output ->
                            val buf = ByteArray(64 * 1024)
                            while (true) {
                                val n = input.read(buf); if (n < 0) break
                                output.write(buf, 0, n); done += n
                                if (total > 0) withContext(Dispatchers.Main) {
                                    onProgress(((done * 100) / total).toInt())
                                }
                            }
                        }
                    }
                } finally { conn.disconnect() }
                if (out.length() == 0L) Result.failure(Exception("Downloaded file is empty."))
                else Result.success(out)
            } catch (e: Exception) { Result.failure(e) }
        }

    fun canInstall(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun install(context: Context, apk: File): String? = try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        context.startActivity(Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }); null
    } catch (e: Exception) { "Could not open installer: ${e.message}" }
}
