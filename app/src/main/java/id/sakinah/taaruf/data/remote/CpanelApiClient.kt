package id.sakinah.taaruf.data.remote

import android.content.Context
import id.sakinah.taaruf.BuildConfig
import id.sakinah.taaruf.data.model.ChatModerationException
import id.sakinah.taaruf.data.model.QuotaExceededException
import id.sakinah.taaruf.data.model.QuotaKind
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.concurrent.TimeUnit

class CpanelApiException(
    val statusCode: Int,
    val errorCode: String?,
    override val message: String
) : Exception(message)

@Serializable
internal data class CpanelErrorEnvelope(
    @SerialName("error") val error: String? = null,
    @SerialName("code") val code: String? = null,
    @SerialName("chat_warning_count") val chatWarningCount: Int? = null,
    @SerialName("is_chat_blocked") val isChatBlocked: Boolean? = null
)

class CpanelApiClient(
    context: Context,
    baseUrlOverride: String = BuildConfig.CPANEL_API_URL
) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val baseUrl: String = baseUrlOverride.trim().trimEnd('/')

    val json: Json = SupabaseClientProvider.json

    private val httpClient: HttpClient = HttpClient(OkHttp) {
        engine {
            config {
                connectTimeout(20, TimeUnit.SECONDS)
                readTimeout(30, TimeUnit.SECONDS)
                writeTimeout(30, TimeUnit.SECONDS)
            }
        }
    }

    fun getToken(): String? = prefs.getString(KEY_AUTH_TOKEN, null)?.takeIf { it.isNotBlank() }

    fun hasToken(): Boolean = getToken() != null

    fun saveToken(token: String) {
        prefs.edit().putString(KEY_AUTH_TOKEN, token.trim()).apply()
    }

    fun clearToken() {
        prefs.edit().remove(KEY_AUTH_TOKEN).apply()
    }

    suspend fun getJson(
        route: String,
        queryParams: Map<String, String> = emptyMap(),
        requireAuth: Boolean = true
    ): String {
        val token = getToken()
        if (requireAuth && token == null) {
            throw CpanelApiException(401, "UNAUTHORIZED", "Sesi masuk tidak ditemukan. Silakan masuk kembali.")
        }

        val response = httpClient.get(buildUrl(route)) {
            header(HttpHeaders.Accept, "application/json")
            if (token != null) {
                header(HttpHeaders.Authorization, "Bearer $token")
                header("X-Auth-Token", token)
            }
            queryParams.forEach { (k, v) -> parameter(k, v) }
        }
        return handleResponse(response, requireAuth)
    }

    suspend fun postJson(
        route: String,
        bodyJson: String = "{}",
        requireAuth: Boolean = true
    ): String {
        val token = getToken()
        if (requireAuth && token == null) {
            throw CpanelApiException(401, "UNAUTHORIZED", "Sesi masuk tidak ditemukan. Silakan masuk kembali.")
        }

        val response = httpClient.post(buildUrl(route)) {
            header(HttpHeaders.Accept, "application/json")
            contentType(ContentType.Application.Json)
            if (token != null) {
                header(HttpHeaders.Authorization, "Bearer $token")
                header("X-Auth-Token", token)
            }
            setBody(bodyJson)
        }
        return handleResponse(response, requireAuth)
    }

    private fun buildUrl(route: String): String {
        val cleanRoute = route.trimStart('/')
        return "$baseUrl/$cleanRoute"
    }

    private suspend fun handleResponse(response: HttpResponse, wasAuthenticated: Boolean): String {
        val text = response.bodyAsText()
        if (response.status.isSuccess()) {
            return text
        }

        val status = response.status.value
        val parsed = runCatching { json.decodeFromString<CpanelErrorEnvelope>(text) }.getOrNull()
        val errorMsg = parsed?.error?.takeIf { it.isNotBlank() }
            ?: "Terjadi kendala pada server Sakinah (HTTP $status)."
        val errorCode = parsed?.code

        if (status == 401 && wasAuthenticated) {
            clearToken()
        }

        if (errorCode.equals("CHAT_CONTACT_WARNING", ignoreCase = true)) {
            throw ChatModerationException(
                warningCount = parsed?.chatWarningCount ?: 1,
                isChatBlocked = false,
                message = errorMsg
            )
        }

        if (errorCode.equals("CHAT_BLOCKED_BY_MODERATION", ignoreCase = true) ||
            errorMsg.contains("CHAT_BLOCKED_BY_MODERATION", ignoreCase = true)
        ) {
            throw ChatModerationException(
                warningCount = parsed?.chatWarningCount ?: 4,
                isChatBlocked = true,
                message = errorMsg.removePrefix("CHAT_BLOCKED_BY_MODERATION:").trim()
            )
        }

        if (errorCode.equals("QUOTA_CHAT_PARTNERS_EXCEEDED", ignoreCase = true) ||
            errorMsg.contains("QUOTA_CHAT_PARTNERS_EXCEEDED", ignoreCase = true)
        ) {
            throw QuotaExceededException(
                kind = QuotaKind.CHAT_PARTNERS,
                message = errorMsg.removePrefix("QUOTA_CHAT_PARTNERS_EXCEEDED:").trim()
            )
        }

        if (errorCode.equals("QUOTA_LIKES_EXCEEDED", ignoreCase = true) ||
            errorMsg.contains("QUOTA_LIKES_EXCEEDED", ignoreCase = true)
        ) {
            throw QuotaExceededException(
                kind = QuotaKind.LIKES,
                message = errorMsg.removePrefix("QUOTA_LIKES_EXCEEDED:").trim()
            )
        }

        if (errorCode.equals("QUOTA_MESSAGES_EXCEEDED", ignoreCase = true) ||
            errorMsg.contains("QUOTA_MESSAGES_EXCEEDED", ignoreCase = true)
        ) {
            throw QuotaExceededException(
                kind = QuotaKind.MESSAGES,
                message = errorMsg.removePrefix("QUOTA_MESSAGES_EXCEEDED:").trim()
            )
        }

        throw CpanelApiException(statusCode = status, errorCode = errorCode, message = errorMsg)
    }

    companion object {
        private const val PREFS_NAME = "sakinah_cpanel_auth"
        private const val KEY_AUTH_TOKEN = "auth_token"

        val isConfigured: Boolean
            get() {
                val url = BuildConfig.CPANEL_API_URL.trim()
                return url.startsWith("https://", ignoreCase = true) ||
                    url.startsWith("http://", ignoreCase = true)
            }
    }
}
