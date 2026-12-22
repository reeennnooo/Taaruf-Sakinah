package id.sakinah.taaruf

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import id.sakinah.taaruf.data.update.AppUpdateNotificationHelper
import id.sakinah.taaruf.ui.screens.SakinahRootScreen
import id.sakinah.taaruf.ui.state.SakinahViewModel
import id.sakinah.taaruf.ui.theme.SakinahTheme

class MainActivity : ComponentActivity() {

    private val viewModel: SakinahViewModel by viewModels {
        val app = application as SakinahApp
        SakinahViewModel.Factory(app.repository, app.updateManager)
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Jika ditolak, notifikasi update tetap tampil melalui banner & dialog di dalam aplikasi */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        handleUpdateIntent(intent)

        val app = application as SakinahApp
        setContent {
            SakinahTheme {
                SakinahRootScreen(
                    viewModel = viewModel,
                    updateManager = app.updateManager
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleUpdateIntent(intent)
    }

    private fun handleUpdateIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(AppUpdateNotificationHelper.EXTRA_OPEN_UPDATE_DIALOG, false) == true) {
            viewModel.openUpdateDialog()
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !AppUpdateNotificationHelper.hasNotificationPermission(this)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
