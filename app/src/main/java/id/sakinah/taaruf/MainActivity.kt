package id.sakinah.taaruf

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import id.sakinah.taaruf.ui.screens.SakinahRootScreen
import id.sakinah.taaruf.ui.state.SakinahViewModel
import id.sakinah.taaruf.ui.theme.SakinahTheme

class MainActivity : ComponentActivity() {

    private val viewModel: SakinahViewModel by viewModels {
        val app = application as SakinahApp
        SakinahViewModel.Factory(app.repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SakinahTheme {
                SakinahRootScreen(viewModel = viewModel)
            }
        }
    }
}
