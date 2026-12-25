package id.sakinah.taaruf.data.update

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import id.sakinah.taaruf.data.model.ActivityNotificationItem
import id.sakinah.taaruf.data.remote.CpanelApiClient
import id.sakinah.taaruf.data.remote.SupabaseClientProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.net.HttpURLConnection
import java.net.URL

/**
 * JobService latar belakang berkala (tiap 15 menit) agar peserta tetap menerima
 * notifikasi ke HP ketika biodata dilihat, disukai, ada pesan baru, atau izin foto/nama
 * walaupun aplikasi sedang tidak dibuka.
 */
class ActivityNotificationJobService : JobService() {

    private var workerJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        if (!CpanelApiClient.isConfigured) {
            return false
        }
        val apiClient = CpanelApiClient(applicationContext)
        val token = apiClient.getToken() ?: return false
        val baseUrl = apiClient.baseUrl

        workerJob = CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val url = URL("$baseUrl/notifications")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 12_000
                    readTimeout = 15_000
                    setRequestProperty("Authorization", "Bearer $token")
                    setRequestProperty("Accept", "application/json")
                }
                val code = conn.responseCode
                if (code in 200..299) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val items = SupabaseClientProvider.json
                        .decodeFromString<List<ActivityNotificationItem>>(body)
                    ActivityNotificationHelper.notifyIfNew(applicationContext, items)
                }
                conn.disconnect()
            } catch (_: Exception) {
                // Abaikan gangguan jaringan sementara di latar belakang
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        workerJob?.cancel()
        return true
    }

    companion object {
        private const val JOB_ID = 41_901
        private const val INTERVAL_MS = 15L * 60L * 1000L

        fun schedule(context: Context) {
            if (!CpanelApiClient.isConfigured) return
            val scheduler = context.applicationContext
                .getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            if (scheduler.getPendingJob(JOB_ID) != null) return

            val component = ComponentName(context.applicationContext, ActivityNotificationJobService::class.java)
            val info = JobInfo.Builder(JOB_ID, component)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(INTERVAL_MS)
                .build()
            runCatching { scheduler.schedule(info) }
        }
    }
}
