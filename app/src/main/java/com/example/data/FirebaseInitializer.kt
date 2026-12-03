package com.example.data

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings

/**
 * FirebaseInitializer initializes FirebaseApp and provides singleton instances
 * for FirebaseAuth and FirebaseFirestore to be used throughout the app safely.
 */
object FirebaseInitializer {

    private const val TAG = "FirebaseInitializer"
    private var appContext: Context? = null
    @Volatile
    private var isInitialized = false

    /**
     * Safe accessor for FirebaseAuth instance.
     */
    val auth: FirebaseAuth
        get() {
            ensureInitialized()
            return try {
                FirebaseAuth.getInstance()
            } catch (e: Exception) {
                Log.w(TAG, "FirebaseAuth.getInstance() default note: ${e.message}")
                try {
                    val app = FirebaseApp.getInstance()
                    FirebaseAuth.getInstance(app)
                } catch (e2: Exception) {
                    Log.w(TAG, "FirebaseAuth fallback note: ${e2.message}")
                    appContext?.let { initialize(it) }
                    try {
                        FirebaseAuth.getInstance()
                    } catch (e3: Exception) {
                        val app = FirebaseApp.getInstance()
                        FirebaseAuth.getInstance(app)
                    }
                }
            }
        }

    private val _firestore: FirebaseFirestore by lazy {
        val instance = try {
            FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            try {
                val app = FirebaseApp.getInstance()
                FirebaseFirestore.getInstance(app)
            } catch (e2: Exception) {
                Log.w(TAG, "FirebaseFirestore fallback note: ${e2.message}")
                appContext?.let { initialize(it) }
                FirebaseFirestore.getInstance()
            }
        }
        try {
            instance.firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setPersistenceEnabled(true)
                .build()
        } catch (e: Exception) {
            Log.w(TAG, "Firestore settings initialization note: ${e.message}")
        }
        instance
    }

    /**
     * Safe accessor for FirebaseFirestore instance with persistence.
     */
    val firestore: FirebaseFirestore
        get() {
            ensureInitialized()
            return _firestore
        }

    /**
     * Initializes FirebaseApp using the given context if not already initialized.
     *
     * @param context Application context or component context.
     * @return The initialized or existing FirebaseApp instance, or null if initialization fails.
     */
    fun initialize(context: Context): FirebaseApp? {
        appContext = context.applicationContext
        if (!isInitialized) {
            try {
                val app = if (FirebaseApp.getApps(context.applicationContext).isEmpty()) {
                    try {
                        FirebaseApp.initializeApp(context.applicationContext)
                    } catch (e: Exception) {
                        Log.w(TAG, "Default initializeApp note, falling back to explicit options: ${e.message}")
                        null
                    } ?: run {
                        val options = FirebaseOptions.Builder()
                            .setApplicationId("1:933920351177:android:633057298c29b78bf7be18")
                            .setProjectId("amjadgam-199c4")
                            .setApiKey("AIzaSyBUIIoF8eSs4E3FxBOVEoUNVyEeG1zRa48")
                            .setStorageBucket("amjadgam-199c4.firebasestorage.app")
                            .setGcmSenderId("933920351177")
                            .build()
                        FirebaseApp.initializeApp(context.applicationContext, options)
                    }
                } else {
                    FirebaseApp.getInstance()
                }
                isInitialized = true
                Log.d(TAG, "Firebase initialized successfully: ${app?.name}")
                return app
            } catch (e: Exception) {
                Log.e(TAG, "Failed to initialize FirebaseApp", e)
                return null
            }
        }
        return try {
            FirebaseApp.getInstance()
        } catch (e: Exception) {
            null
        }
    }

    private fun ensureInitialized() {
        if (!isInitialized && appContext != null) {
            initialize(appContext!!)
        }
    }
}
