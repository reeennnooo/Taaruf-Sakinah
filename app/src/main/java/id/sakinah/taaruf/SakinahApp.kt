package id.sakinah.taaruf

import android.app.Application
import id.sakinah.taaruf.data.remote.CpanelApiClient
import id.sakinah.taaruf.data.remote.SupabaseClientProvider
import id.sakinah.taaruf.data.repository.CpanelApiSakinahRepository
import id.sakinah.taaruf.data.repository.DemoSakinahRepository
import id.sakinah.taaruf.data.repository.SakinahRepository
import id.sakinah.taaruf.data.repository.SupabaseSakinahRepository

class SakinahApp : Application() {

    val repository: SakinahRepository by lazy {
        when {
            CpanelApiClient.isConfigured -> CpanelApiSakinahRepository(CpanelApiClient(applicationContext))
            SupabaseClientProvider.client != null -> SupabaseSakinahRepository(SupabaseClientProvider.client!!)
            else -> DemoSakinahRepository()
        }
    }
}
