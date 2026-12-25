package id.sakinah.taaruf

import android.app.Application
import id.sakinah.taaruf.data.remote.CpanelApiClient
import id.sakinah.taaruf.data.remote.SupabaseClientProvider
import id.sakinah.taaruf.data.repository.CpanelApiSakinahRepository
import id.sakinah.taaruf.data.repository.DemoSakinahRepository
import id.sakinah.taaruf.data.repository.SakinahRepository
import id.sakinah.taaruf.data.repository.SupabaseSakinahRepository
import id.sakinah.taaruf.data.update.AppUpdateManager
import id.sakinah.taaruf.data.update.ActivityNotificationHelper
import id.sakinah.taaruf.data.update.ActivityNotificationJobService
import id.sakinah.taaruf.data.update.AppUpdateNotificationHelper

class SakinahApp : Application() {

    val repository: SakinahRepository by lazy {
        when {
            CpanelApiClient.isConfigured -> CpanelApiSakinahRepository(CpanelApiClient(applicationContext))
            SupabaseClientProvider.client != null -> SupabaseSakinahRepository(SupabaseClientProvider.client!!)
            else -> DemoSakinahRepository()
        }
    }

    val updateManager: AppUpdateManager by lazy {
        AppUpdateManager(applicationContext)
    }

    override fun onCreate() {
        super.onCreate()
        AppUpdateNotificationHelper.ensureChannel(this)
        ActivityNotificationHelper.ensureChannel(this)
        ActivityNotificationJobService.schedule(this)
    }
}
