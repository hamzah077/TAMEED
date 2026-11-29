package com.gothmi.tameed

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.gothmi.tameed.ui.AppRoot
import com.gothmi.tameed.ui.MainViewModel
import com.gothmi.tameed.ui.Route
import com.gothmi.tameed.ui.theme.TameedTheme

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()

    private val askNotify = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.parseColor("#0F3D6B")),
            navigationBarStyle = SystemBarStyle.light(Color.WHITE, Color.parseColor("#33000000")),
        )
        super.onCreate(savedInstanceState)
        handle(intent)
        setContent {
            TameedTheme {
                AppRoot(vm)
            }
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        if (intent?.getStringExtra(EXTRA_OPEN) == "replies") {
            vm.stack.clear()
            vm.push(Route.Replies)
            vm.refreshReplies()
        }
    }

    override fun onStart() {
        super.onStart()
        vm.foreground = true
    }

    override fun onStop() {
        super.onStop()
        vm.foreground = false
    }

    companion object {
        const val EXTRA_OPEN = "open"
    }
}
