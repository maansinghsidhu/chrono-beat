package com.northfield.chronobeat

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.northfield.chronobeat.ui.ChronoBeatAppRoot
import com.northfield.chronobeat.ui.viewmodel.BenchDeckTab
import com.northfield.chronobeat.ui.viewmodel.ChronoBeatDestination
import com.northfield.chronobeat.ui.viewmodel.ChronoBeatViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: ChronoBeatViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            handleIntentAction(intent)
        }
        setContent {
            ChronoBeatAppRoot(viewModel = viewModel)
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onForegroundResumed()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshEntitlements()
    }

    override fun onStop() {
        viewModel.onBackgroundPaused()
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntentAction(intent)
    }

    private fun handleIntentAction(intent: Intent?) {
        when (intent?.action) {
            ACTION_COSC_WORKFLOW -> {
                viewModel.navigateTo(ChronoBeatDestination.CONSOLE)
                viewModel.selectDeckTab(BenchDeckTab.COSC_WORKFLOW)
            }
            ACTION_AI_LOOKUP -> {
                viewModel.navigateTo(ChronoBeatDestination.AI_TRIAGE)
            }
            ACTION_LIVE_TRACE -> {
                viewModel.navigateTo(ChronoBeatDestination.CONSOLE)
            }
        }
    }

    companion object {
        const val ACTION_LIVE_TRACE = "com.northfield.chronobeat.ACTION_LIVE_TRACE"
        const val ACTION_COSC_WORKFLOW = "com.northfield.chronobeat.ACTION_COSC_WORKFLOW"
        const val ACTION_AI_LOOKUP = "com.northfield.chronobeat.ACTION_AI_LOOKUP"
    }
}
