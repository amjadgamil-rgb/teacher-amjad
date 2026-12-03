package com.example

import android.app.Application
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.FirebaseInitializer
import com.example.presentation.AppContainer
import com.example.service.LocalNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AmjadApplication : Application(), ImageLoaderFactory {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()

        // Setup global safety exception logging to prevent silent crashes
        try {
            val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                Log.e("AmjadApplication", "Uncaught exception on thread ${thread.name}: ${throwable.message}", throwable)
                val isMainThread = thread == android.os.Looper.getMainLooper().thread || thread.name.equals("main", ignoreCase = true)
                if (isMainThread) {
                    defaultHandler?.uncaughtException(thread, throwable)
                } else {
                    Log.w("AmjadApplication", "Swallowed crash on background thread ${thread.name}: ${throwable.message}")
                }
            }
        } catch (e: Exception) {
            Log.w("AmjadApplication", "UncaughtExceptionHandler note: ${e.message}")
        }

        // Initialize Firebase safely
        try {
            FirebaseInitializer.initialize(this)
        } catch (t: Throwable) {
            Log.e("AmjadApplication", "FirebaseInitializer.initialize failed: ${t.message}", t)
        }

        // Initialize AppContainer safely
        try {
            AppContainer.initialize(this)
        } catch (t: Throwable) {
            Log.e("AmjadApplication", "AppContainer.initialize failed: ${t.message}", t)
        }

        // Defer non-critical warmup tasks to background thread for instant splash and rendering
        appScope.launch {
            try {
                LocalNotificationHelper.initChannels(this@AmjadApplication)
            } catch (t: Throwable) {
                Log.w("AmjadApplication", "LocalNotificationHelper.initChannels background note: ${t.message}")
            }
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(50L * 1024 * 1024)
                    .build()
            }
            .allowHardware(true)
            .crossfade(150)
            .respectCacheHeaders(false)
            .build()
    }
}
