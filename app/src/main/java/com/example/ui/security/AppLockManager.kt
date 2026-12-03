package com.example.ui.security

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.math.roundToInt

/**
 * Manages optional 4-digit App Lock PIN (stored as salted SHA-256 hash — never plaintext)
 * plus Android system device-credential / biometric quick unlock.
 */
object AppLockManager {
    private const val PREFS_NAME = "amjad_app_security_prefs"
    private const val KEY_LOCK_ENABLED = "pin_lock_enabled"
    private const val KEY_PIN_HASH = "pin_hash"
    private const val KEY_PIN_SALT = "pin_salt"
    private const val KEY_BIOMETRIC_ENABLED = "device_credential_enabled"

    var isLockEnabled by mutableStateOf(false)
        private set

    var isBiometricEnabled by mutableStateOf(true)
        private set

    var isLocked by mutableStateOf(false)
        private set

    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean(KEY_LOCK_ENABLED, false)
        val hasHash = !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank()
        isLockEnabled = enabled && hasHash
        isBiometricEnabled = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, true)
        isLocked = isLockEnabled
    }

    fun setPinAndEnable(pin: String, enableBiometric: Boolean = true, context: Context? = null): Boolean {
        if (pin.length != 4 || !pin.all { it.isDigit() }) return false
        val ctx = context?.applicationContext ?: appContext ?: return false
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltB64 = Base64.encodeToString(saltBytes, Base64.NO_WRAP)
        val hash = hashPin(pin, saltB64)
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PIN_SALT, saltB64)
            .putString(KEY_PIN_HASH, hash)
            .putBoolean(KEY_LOCK_ENABLED, true)
            .putBoolean(KEY_BIOMETRIC_ENABLED, enableBiometric)
            .apply()
        isLockEnabled = true
        isBiometricEnabled = enableBiometric
        isLocked = false
        return true
    }

    fun disableLock(context: Context? = null) {
        val ctx = context?.applicationContext ?: appContext ?: return
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_LOCK_ENABLED, false)
            .remove(KEY_PIN_HASH)
            .remove(KEY_PIN_SALT)
            .apply()
        isLockEnabled = false
        isLocked = false
    }

    fun verifyPin(pin: String, context: Context? = null): Boolean {
        val ctx = context?.applicationContext ?: appContext ?: return false
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val salt = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val storedHash = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val candidateHash = hashPin(pin, salt)
        return MessageDigest.isEqual(storedHash.toByteArray(), candidateHash.toByteArray())
    }

    fun unlock() {
        isLocked = false
    }

    fun lockNow() {
        if (isLockEnabled) {
            isLocked = true
        }
    }

    fun isDeviceCredentialAvailable(context: Context): Boolean {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        return km?.isDeviceSecure == true
    }

    private fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$pin:amjad_secure_v1".toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }
}

@Composable
fun AppLockOverlay(
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val shakeOffset = remember { Animatable(0f) }

    val deviceSecure = remember(context) {
        AppLockManager.isBiometricEnabled && AppLockManager.isDeviceCredentialAvailable(context)
    }

    val credentialLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            if (AppThemeManager.isHapticsEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            AppLockManager.unlock()
            onUnlocked()
        }
    }

    fun launchSystemUnlock() {
        try {
            val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            @Suppress("DEPRECATION")
            val intent = km?.createConfirmDeviceCredentialIntent(
                "قفل تطبيق الأستاذ أمجد",
                "استخدم البصمة أو قفل الشاشة لفتح التطبيق"
            )
            if (intent != null) {
                credentialLauncher.launch(intent)
            }
        } catch (_: Exception) {
            errorMessage = "يرجى إدخال رمز PIN المكون من 4 أرقام"
        }
    }

    fun triggerErrorShake() {
        scope.launch {
            if (AppThemeManager.isHapticsEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            val offsets = listOf(-18f, 18f, -14f, 14f, -8f, 8f, 0f)
            for (target in offsets) {
                shakeOffset.animateTo(target, animationSpec = tween(42))
            }
            enteredPin = ""
        }
    }

    fun appendDigit(digit: String) {
        if (enteredPin.length >= 4) return
        if (AppThemeManager.isHapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        errorMessage = null
        val updated = enteredPin + digit
        enteredPin = updated
        if (updated.length == 4) {
            if (AppLockManager.verifyPin(updated, context)) {
                AppLockManager.unlock()
                onUnlocked()
            } else {
                errorMessage = "رمز الدخول غير صحيح، حاول مرة أخرى"
                triggerErrorShake()
            }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("app_lock_overlay"),
        color = BackgroundLight
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header with Logo
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    border = BorderStroke(1.5.dp, PrimaryTeal.copy(alpha = 0.5f)),
                    modifier = Modifier.size(72.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_app_logo),
                        contentDescription = "شعار التطبيق",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = PrimaryTeal,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "التطبيق محمي برمز دخول",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                Text(
                    text = "أدخل رمز PIN المكون من 4 أرقام للمتابعة",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }

            // PIN Dots Indicator
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(4) { index ->
                        val filled = index < enteredPin.length
                        Surface(
                            modifier = Modifier.size(18.dp),
                            shape = CircleShape,
                            color = if (filled) PrimaryTeal else SurfaceWhite,
                            border = BorderStroke(
                                width = 2.dp,
                                color = if (errorMessage != null) ErrorRed else if (filled) PrimaryTeal else OutlineBorder
                            )
                        ) {}
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = ErrorRed,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Spacer(modifier = Modifier.height(18.dp))
                }
            }

            // Numeric Keypad
            Column(
                modifier = Modifier.widthIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        row.forEach { digit ->
                            PinKeypadButton(
                                label = digit,
                                onClick = { appendDigit(digit) }
                            )
                        }
                    }
                }

                // Bottom row: Biometric / 0 / Backspace
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (deviceSecure) {
                        Surface(
                            onClick = { launchSystemUnlock() },
                            shape = CircleShape,
                            color = PrimaryContainerTeal,
                            border = BorderStroke(1.dp, PrimaryTeal.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .size(68.dp)
                                .testTag("app_lock_biometric_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Fingerprint,
                                    contentDescription = "فتح بالبصمة",
                                    tint = PrimaryTeal,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.size(68.dp))
                    }

                    PinKeypadButton(
                        label = "0",
                        onClick = { appendDigit("0") }
                    )

                    Surface(
                        onClick = {
                            if (enteredPin.isNotEmpty()) {
                                enteredPin = enteredPin.dropLast(1)
                            }
                        },
                        shape = CircleShape,
                        color = SurfaceSubtle,
                        border = BorderStroke(1.dp, OutlineBorder),
                        modifier = Modifier
                            .size(68.dp)
                            .testTag("app_lock_backspace_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = "مسح",
                                tint = TextPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinKeypadButton(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineBorder),
        modifier = Modifier
            .size(68.dp)
            .testTag("pin_key_$label")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }
    }
}
