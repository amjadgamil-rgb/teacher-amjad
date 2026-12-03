package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import android.util.Log
import com.example.data.FirebaseInitializer
import com.example.data.local.AmjadAppDatabase
import com.example.navigation.MainAppNavigation
import com.example.presentation.dashboard.SplashScreen
import com.example.service.DailyReminderManager
import com.example.service.LocalNotificationHelper
import com.example.ui.security.AppLockManager
import com.example.ui.security.AppLockOverlay
import com.example.ui.theme.AmjadAppTheme
import com.example.ui.theme.AppThemeManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    AppThemeManager.init(this)
    AppLockManager.init(this)
    DailyReminderManager.init(this)
    enableEdgeToEdge()
    setContent {
      AmjadAppTheme(themePreference = AppThemeManager.currentPreference) {
        val context = LocalContext.current
        val isAlreadyLoggedIn = remember {
          try { FirebaseInitializer.auth.currentUser != null } catch (e: Throwable) { false }
        }
        var showSplash by rememberSaveable { mutableStateOf(!isAlreadyLoggedIn) }

        // Android 13+ (API 33+) Runtime Notification Permission launcher
        val notificationPermissionLauncher = rememberLauncherForActivityResult(
          contract = ActivityResultContracts.RequestPermission()
        ) { isGranted ->
          if (isGranted) {
            LocalNotificationHelper.initChannels(context)
          }
        }

        LaunchedEffect(Unit) {
          try {
            LocalNotificationHelper.initChannels(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              val permissionStatus = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
              )
              if (permissionStatus != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              }
            }
          } catch (e: Exception) {
            Log.w("MainActivity", "Notification permission note: ${e.message}")
          }


        }

        Surface(
          modifier = Modifier.fillMaxSize(),
          color = androidx.compose.material3.MaterialTheme.colorScheme.background
        ) {
          when {
            showSplash -> SplashScreen(onAnimationFinished = { showSplash = false })
            AppLockManager.isLocked -> AppLockOverlay(onUnlocked = {})
            else -> MainAppNavigation()
          }
        }
      }
    }
  }
}

