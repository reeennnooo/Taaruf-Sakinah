package id.sakinah.taaruf

import android.app.Application
import id.sakinah.taaruf.data.remote.SupabaseClientProvider
import id.sakinah.taaruf.data.repository.DemoSakinahRepository
import id.sakinah.taaruf.data.repository.SakinahRepository
import id.sakinah.taaruf.data.repository.SupabaseSakinahRepository

class SakinahApp : Application() {

    val repository: SakinahRepository by lazy {
        val supabaseClient = SupabaseClientProvider.client
        if (supabaseClient != null) {
            SupabaseSakinahRepository(supabaseClient)
        } else {
            DemoSakinahRepository()
        }
    }
}
