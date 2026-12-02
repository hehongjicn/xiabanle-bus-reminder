package com.example.xiabanle

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.xiabanle.service.AlarmScheduler
import com.example.xiabanle.service.ReminderService
import com.example.xiabanle.ui.AppViewModel
import com.example.xiabanle.ui.MainScreen
import com.example.xiabanle.ui.SettingsScreen
import com.example.xiabanle.ui.TechTheme

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* 用户选择后继续运行，提醒会以不带声音的方式呈现 */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        AlarmScheduler.schedule(this)

        setContent {
            val vm: AppViewModel = viewModel(factory = AppViewModel.Factory(this))
            val config by vm.config.collectAsState()
            TechTheme(themeId = config.theme) {
                AppRoot(vm)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val running = isServiceRunning()
        serviceRunningState = running
    }

    private var serviceRunningState: Boolean = false

    private fun isServiceRunning(): Boolean {
        val manager = getSystemService(ACTIVITY_SERVICE) as android.app.ActivityManager
        @Suppress("DEPRECATION")
        return manager.getRunningServices(Int.MAX_VALUE)
            .any { it.service.className == ReminderService::class.java.name }
    }

    @Composable
    private fun AppRoot(vm: AppViewModel) {
        var settings by remember { mutableStateOf(false) }
        val message by vm.message.collectAsState()
        val snackbar = remember { SnackbarHostState() }

        LaunchedEffect(Unit) { vm.setServiceState(serviceRunningState) }

        LaunchedEffect(message) {
            if (message != null) {
                snackbar.showSnackbar(message!!)
                vm.consumeMessage()
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            if (settings) {
                SettingsScreen(vm = vm, onBack = { settings = false })
            } else {
                MainScreen(vm = vm, onOpenSettings = { settings = true })
            }
            androidx.compose.material3.SnackbarHost(
                hostState = snackbar,
                modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter),
            )
        }
    }
}
