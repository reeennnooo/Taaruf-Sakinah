package id.sakinah.taaruf.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import id.sakinah.taaruf.BuildConfig
import id.sakinah.taaruf.data.remote.SupabaseClientProvider
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

@Serializable
data class AppUpdateInfo(
    @SerialName("version_code") val versionCode: Int = 0,
    @SerialName("version_name") val versionName: String = "",
    @SerialName("apk_url") val apkUrl: String = "",
    @SerialName("release_notes") val releaseNotes: String = "",
    @SerialName("mandatory") val mandatory: Boolean = false,
    @SerialName("published_at") val publishedAt: String = ""
)

@Serializable
internal data class GitHubReleaseAssetDto(
    @SerialName("name") val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = ""
)

@Serializable
internal data class GitHubLatestReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("body") val body: String = "",
    @SerialName("published_at") val publishedAt: String = "",
    @SerialName("assets") val assets: List<GitHubReleaseAssetDto> = emptyList()
)

sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object AppUpdateEvaluator {
    private val json = SupabaseClientProvider.json

    fun isNewerVersion(
        remoteVersionCode: Int,
        remoteVersionName: String,
        currentVersionCode: Int,
        currentVersionName: String
    ): Boolean {
        if (remoteVersionCode > 0 && currentVersionCode > 0) {
            return remoteVersionCode > currentVersionCode
        }
        return compareSemver(remoteVersionName, currentVersionName) > 0
    }

    fun compareSemver(a: String, b: String): Int {
        val partsA = normalizeVersionParts(a)
        val partsB = normalizeVersionParts(b)
        val maxLen = maxOf(partsA.size, partsB.size)
        for (i in 0 until maxLen) {
            val va = partsA.getOrElse(i) { 0 }
            val vb = partsB.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    private fun normalizeVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        return cleaned.split(".", "-", "_")
            .mapNotNull { segment -> segment.takeWhile { it.isDigit() }.toIntOrNull() }
    }

    fun parseManifest(rawJson: String): AppUpdateInfo? {
        return runCatching {
            val parsed = json.decodeFromString<AppUpdateInfo>(rawJson)
            if (parsed.apkUrl.isBlank() || parsed.versionName.isBlank()) null else parsed
        }.getOrNull()
    }

    fun parseGitHubRelease(rawJson: String): AppUpdateInfo? {
        return runCatching {
            val release = json.decodeFromString<GitHubLatestReleaseDto>(rawJson)
            val apkAsset = release.assets.firstOrNull { asset ->
                asset.name.endsWith(".apk", ignoreCase = true) &&
                    asset.browserDownloadUrl.isNotBlank()
            } ?: return null

            val cleanVersion = release.tagName.trim().removePrefix("v").removePrefix("V")
                .ifBlank { release.name.trim() }

            // Ekstrak versionCode dari nama file APK (mis. Sakinah-v1.1.4-vc14.apk) bila ada
            val extractedCode = Regex("vc(\\d+)", RegexOption.IGNORE_CASE)
                .find(apkAsset.name)
                ?.groupValues
                ?.getOrNull(1)
                ?.toIntOrNull()
                ?: 0

            AppUpdateInfo(
                versionCode = extractedCode,
                versionName = cleanVersion.ifBlank { "Terbaru" },
                apkUrl = apkAsset.browserDownloadUrl,
                releaseNotes = release.body.trim().ifBlank {
                    "Pembaruan terbaru Sakinah siap dipasang langsung tanpa menghapus aplikasi lama."
                },
                mandatory = false,
                publishedAt = release.publishedAt
            )
        }.getOrNull()
    }
}

class AppUpdateManager(
    private val context: Context,
    private val manifestUrl: String = BuildConfig.UPDATE_MANIFEST_URL,
    private val githubApiUrl: String = BuildConfig.UPDATE_GITHUB_API_URL
) {
    private val appContext = context.applicationContext

    private val httpClient: HttpClient by lazy {
        HttpClient(OkHttp) {
            followRedirects = true
            engine {
                config {
                    connectTimeout(15, TimeUnit.SECONDS)
                    readTimeout(60, TimeUnit.SECONDS)
                    followRedirects(true)
                    followSslRedirects(true)
                }
            }
        }
    }

    suspend fun checkForUpdate(
        currentVersionCode: Int = BuildConfig.VERSION_CODE,
        currentVersionName: String = BuildConfig.VERSION_NAME
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val remoteInfo = fetchFromManifest() ?: fetchFromGitHubApi()
            ?: return@withContext UpdateCheckResult.Error(
                "Belum dapat memeriksa pembaruan saat ini. Pastikan koneksi internet aktif."
            )

        val hasNewer = AppUpdateEvaluator.isNewerVersion(
            remoteVersionCode = remoteInfo.versionCode,
            remoteVersionName = remoteInfo.versionName,
            currentVersionCode = currentVersionCode,
            currentVersionName = currentVersionName
        )

        if (hasNewer) {
            UpdateCheckResult.UpdateAvailable(remoteInfo)
        } else {
            UpdateCheckResult.UpToDate
        }
    }

    private suspend fun fetchFromManifest(): AppUpdateInfo? {
        if (manifestUrl.isBlank()) return null
        return runCatching {
            val response = httpClient.get(manifestUrl) {
                header(HttpHeaders.Accept, "application/json")
                header(HttpHeaders.CacheControl, "no-cache")
            }
            if (!response.status.isSuccess()) return@runCatching null
            AppUpdateEvaluator.parseManifest(response.bodyAsText())
        }.getOrNull()
    }

    private suspend fun fetchFromGitHubApi(): AppUpdateInfo? {
        if (githubApiUrl.isBlank()) return null
        return runCatching {
            val response = httpClient.get(githubApiUrl) {
                header(HttpHeaders.Accept, "application/vnd.github+json")
                header(HttpHeaders.UserAgent, "Sakinah-Android/${BuildConfig.VERSION_NAME}")
            }
            if (!response.status.isSuccess()) return@runCatching null
            AppUpdateEvaluator.parseGitHubRelease(response.bodyAsText())
        }.getOrNull()
    }

    suspend fun downloadApk(
        info: AppUpdateInfo,
        onProgress: (Int) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(appContext.cacheDir, "updates").apply {
            if (!exists()) mkdirs()
            // Bersihkan file APK lama agar penyimpanan tetap lega
            listFiles()?.forEach { runCatching { it.delete() } }
        }

        val safeVersion = info.versionName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "latest" }
        val targetFile = File(updatesDir, "Sakinah-$safeVersion.apk")

        onProgress(0)
        httpClient.prepareGet(info.apkUrl) {
            header(HttpHeaders.UserAgent, "Sakinah-Android/${BuildConfig.VERSION_NAME}")
        }.execute { response ->
            if (!response.status.isSuccess()) {
                throw IllegalStateException("Gagal mengunduh APK pembaruan (HTTP ${response.status.value}).")
            }

            val totalBytes = response.contentLength() ?: -1L
            val channel = response.bodyAsChannel()
            val buffer = ByteArray(16 * 1024)
            var downloaded = 0L
            var lastReported = -1

            FileOutputStream(targetFile).use { output ->
                while (true) {
                    val read = channel.readAvailable(buffer, 0, buffer.size)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    downloaded += read

                    if (totalBytes > 0L) {
                        val percent = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                        if (percent != lastReported) {
                            lastReported = percent
                            onProgress(percent)
                        }
                    }
                }
                output.flush()
            }
        }

        if (!targetFile.exists() || targetFile.length() < 100_000L) {
            throw IllegalStateException("Berkas APK pembaruan tidak lengkap. Silakan coba unduh kembali.")
        }
        onProgress(100)
        targetFile
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appContext.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(activityContext: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${appContext.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            activityContext.startActivity(intent)
        }
    }

    fun launchApkInstaller(activityContext: Context, apkFile: File) {
        val contentUri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        activityContext.startActivity(installIntent)
    }
}
