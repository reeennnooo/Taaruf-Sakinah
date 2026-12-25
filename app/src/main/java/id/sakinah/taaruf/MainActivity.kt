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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import id.sakinah.taaruf.data.update.AppUpdateNotificationHelper
import id.sakinah.taaruf.data.update.ActivityNotificationHelper
import id.sakinah.taaruf.data.update.ActivityNotificationJobService
import id.sakinah.taaruf.data.update.PhotoAccessNotificationHelper
import id.sakinah.taaruf.ui.components.LocalPhotoAccessActions
import id.sakinah.taaruf.ui.components.PhotoAccessActions
import kotlinx.coroutines.launch
import id.sakinah.taaruf.ui.screens.SakinahRootScreen
import id.sakinah.taaruf.ui.state.SakinahViewModel
import id.sakinah.taaruf.ui.theme.FloralThemePreferences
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

        ActivityNotificationJobService.schedule(applicationContext)

        // Notifikasi sistem untuk permohonan / jawaban izin melihat foto & nama
        lifecycleScope.launch {
            viewModel.photoEvents.collect { event ->
                PhotoAccessNotificationHelper.show(
                    context = applicationContext,
                    notificationId = event.id,
                    title = event.title,
                    text = event.text
                )
            }
        }

        // Notifikasi sistem HP untuk seluruh aktivitas peserta (biodata dilihat, disukai, cocok, pesan baru, nadzor, izin foto/nama)
        lifecycleScope.launch {
            viewModel.activityNotificationEvents.collect { items ->
                ActivityNotificationHelper.notifyIfNew(applicationContext, items)
            }
        }

        setContent {
            var floralTheme by remember { mutableStateOf(FloralThemePreferences.load(applicationContext)) }
            SakinahTheme(
                floralTheme = floralTheme,
                onSelectFloralTheme = { next ->
                    floralTheme = next
                    FloralThemePreferences.save(applicationContext, next)
                }
            ) {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                CompositionLocalProvider(
                    LocalPhotoAccessActions provides PhotoAccessActions(
                        onRequest = viewModel::requestPhotoAccess,
                        busyIds = state.photoActionIds
                    )
                ) {
                    SakinahRootScreen(
                        viewModel = viewModel,
                        updateManager = app.updateManager
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleUpdateIntent(intent)
    }

    private fun handleUpdateIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(PhotoAccessNotificationHelper.EXTRA_OPEN_PHOTO_REQUESTS, false) == true ||
            intent?.getBooleanExtra(ActivityNotificationHelper.EXTRA_OPEN_NOTIFICATIONS, false) == true
        ) {
            viewModel.openPhotoRequestsSheet()
        }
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
