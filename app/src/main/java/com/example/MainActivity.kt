package com.example

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.ai.configureAppCheck
import com.example.ui.RemansoApp
import com.example.ui.theme.RemansoTheme
import com.example.viewmodel.RemansoViewModel
import com.example.widget.RemansoWidgetProvider
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: RemansoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or ViewModel/Firebase call
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        // Ensure FLAG_SECURE starts cleared unless explicitly enabled by the user
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.settings.collect { s ->
                    if (s.flagSecureEnabled) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
            }
        }

        handleWidgetIntent(intent)

        setContent {
            RemansoTheme {
                RemansoApp(vm = viewModel)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            viewModel.lockNow()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        val tab = intent?.getStringExtra(RemansoWidgetProvider.EXTRA_OPEN_TAB)
        if (!tab.isNullOrBlank()) {
            viewModel.openTabFromKey(tab)
            intent.removeExtra(RemansoWidgetProvider.EXTRA_OPEN_TAB)
        }
    }
}
