package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppPage
import com.example.data.AppUpdateManager
import com.example.data.SocialDownloaderEngine
import com.example.data.StudioRuntime
import com.example.ui.CineAiApp
import com.example.viewmodel.EditorViewModel

class MainActivity : ComponentActivity() {
    private val openUpdatesSignal = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        StudioRuntime.ensureInitialized(applicationContext)
        SocialDownloaderEngine.onAppOpened(
            context = applicationContext,
            isOnline = StudioRuntime.networkMonitor.isOnline.value,
        )
        handleLaunchIntent(intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            val editorViewModel: EditorViewModel = viewModel()
            val isLight by editorViewModel.isLightTheme.collectAsStateWithLifecycle()
            val updatesTrigger by openUpdatesSignal

            LaunchedEffect(updatesTrigger) {
                if (updatesTrigger > 0) {
                    editorViewModel.openPage(AppPage.UPDATES)
                }
            }

            LaunchedEffect(isLight) {
                enableEdgeToEdge(
                    statusBarStyle = if (isLight) {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isLight) {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    },
                )
            }

            CineAiApp(editorViewModel = editorViewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(AppUpdateManager.EXTRA_OPEN_UPDATES, false)) {
            openUpdatesSignal.intValue += 1
        }
        val projectId = intent.getStringExtra(StudioRuntime.EXTRA_OPEN_PROJECT_ID)
        if (!projectId.isNullOrBlank()) {
            StudioRuntime.triggerOpenProjectFromNotification(projectId)
        }
    }
}
