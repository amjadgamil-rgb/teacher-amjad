package com.example.presentation.auth

import android.content.Context
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialCustomException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.domain.model.UserRole
import com.example.presentation.AppViewModelProvider
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.OutlineBorder
import com.example.ui.theme.PrimaryContainerTeal
import com.example.ui.theme.PrimaryTeal
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: AuthViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateToRegister: () -> Unit,
    onNavigateToTeacherDashboard: () -> Unit,
    onNavigateToStudentDashboard: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val authState by viewModel.authState.collectAsState()

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }

    // Forgot Password State
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }
    var isResetLoading by remember { mutableStateOf(false) }
    var resetDialogMessage by remember { mutableStateOf<String?>(null) }
    var isResetSuccess by remember { mutableStateOf(false) }

    val credentialManager = remember { CredentialManager.create(context) }

    LaunchedEffect(authState) {
        when (val state = authState) {
            is AuthState.Authenticated -> {
                if (state.role == UserRole.TEACHER || state.isTeacher) {
                    onNavigateToTeacherDashboard()
                } else {
                    onNavigateToStudentDashboard()
                }
            }
            else -> {}
        }
    }

    val isFormLoading = authState is AuthState.Loading || isGoogleLoading

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundLight)
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Brand Emblem Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, OutlineBorder),
                    shadowElevation = 1.dp,
                    modifier = Modifier.size(84.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_app_logo),
                            contentDescription = "شعار التطبيق",
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("app_logo_image")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "منصات الأستاذ أمجد المحمدي",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "سجّل دخولك للوصول السريع إلى الفصول والحلقات",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Main Bento Form Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, OutlineBorder),
                    shadowElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = email,
                            onValueChange = {
                                email = it
                                viewModel.resetError()
                            },
                            label = { Text("البريد الإلكتروني") },
                            placeholder = { Text("example@domain.com") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Email,
                                    contentDescription = "أيقونة البريد الإلكتروني",
                                    tint = PrimaryTeal,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_email_input"),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = SurfaceWhite,
                                unfocusedContainerColor = BackgroundLight,
                                focusedBorderColor = PrimaryTeal,
                                unfocusedBorderColor = OutlineBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedLabelColor = PrimaryTeal,
                                unfocusedLabelColor = TextSecondary
                            ),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                viewModel.resetError()
                            },
                            label = { Text("كلمة المرور") },
                            placeholder = { Text("••••••••") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "أيقونة كلمة المرور",
                                    tint = PrimaryTeal,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            trailingIcon = {
                                val icon = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff
                                val description = if (passwordVisible) "إخفاء كلمة المرور" else "إظهار كلمة المرور"
                                IconButton(
                                    onClick = { passwordVisible = !passwordVisible },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = description,
                                        tint = TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_password_input"),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = SurfaceWhite,
                                unfocusedContainerColor = BackgroundLight,
                                focusedBorderColor = PrimaryTeal,
                                unfocusedBorderColor = OutlineBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedLabelColor = PrimaryTeal,
                                unfocusedLabelColor = TextSecondary
                            ),
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    if (!isFormLoading) {
                                        viewModel.login(email, password)
                                    }
                                }
                            ),
                            singleLine = true
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    resetEmail = email
                                    resetDialogMessage = null
                                    isResetSuccess = false
                                    showForgotPasswordDialog = true
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("forgot_password_button")
                            ) {
                                Text(
                                    text = "نسيت كلمة المرور؟",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PrimaryTeal
                                )
                            }
                        }

                        AnimatedVisibility(visible = authState is AuthState.Error) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = ErrorContainer,
                                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Error,
                                        contentDescription = null,
                                        tint = ErrorRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = (authState as? AuthState.Error)?.message ?: "",
                                        color = ErrorRed,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                viewModel.login(email, password)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("login_submit_button"),
                            shape = RoundedCornerShape(12.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryTeal,
                                contentColor = Color.White,
                                disabledContainerColor = PrimaryTeal.copy(alpha = 0.5f),
                                disabledContentColor = Color.White
                            ),
                            enabled = !isFormLoading
                        ) {
                            if (authState is AuthState.Loading && !isGoogleLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Login,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "تسجيل الدخول",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = OutlineBorder,
                                thickness = 1.dp
                            )
                            Text(
                                text = "أو",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = OutlineBorder,
                                thickness = 1.dp
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                focusManager.clearFocus()
                                viewModel.resetError()
                                coroutineScope.launch {
                                    try {
                                        isGoogleLoading = true
                                        Log.i("GoogleSignIn", "GOOGLE_SIGN_IN_START: Initiating Google Sign-In flow")
                                        val serverClientId = getGoogleWebClientId(context)

                                        Log.i("GoogleSignIn", "WEB_CLIENT_ID_FOUND: serverClientId=$serverClientId")
                                        if (serverClientId.isBlank()) {
                                            Log.e("GoogleSignIn", "WEB_CLIENT_ID_MISSING: No server Web Client ID available")
                                            viewModel.setCustomError("لم يتم العثور على Web Client ID في إعدادات Firebase.")
                                            return@launch
                                        }

                                        var credentialResult = try {
                                            val authOption = GetGoogleIdOption.Builder()
                                                .setFilterByAuthorizedAccounts(true)
                                                .setServerClientId(serverClientId)
                                                .setAutoSelectEnabled(false)
                                                .build()

                                            val req = GetCredentialRequest.Builder()
                                                .addCredentialOption(authOption)
                                                .build()

                                            credentialManager.getCredential(request = req, context = context)
                                        } catch (e: NoCredentialException) {
                                            null
                                        } catch (e: GetCredentialCancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            null
                                        }

                                        if (credentialResult == null) {
                                            val allAccountsOption = GetGoogleIdOption.Builder()
                                                .setFilterByAuthorizedAccounts(false)
                                                .setServerClientId(serverClientId)
                                                .setAutoSelectEnabled(false)
                                                .build()

                                            val req = GetCredentialRequest.Builder()
                                                .addCredentialOption(allAccountsOption)
                                                .build()

                                            credentialResult = credentialManager.getCredential(
                                                request = req,
                                                context = context
                                            )
                                        }

                                        val credential = credentialResult.credential
                                        if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                                            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                                            val idToken = googleIdTokenCredential.idToken
                                            if (idToken.isNotBlank()) {
                                                viewModel.signInWithGoogle(idToken)
                                            } else {
                                                viewModel.setCustomError("تعذر استخراج رمز التحقق (ID Token) من حساب Google.")
                                            }
                                        } else {
                                            viewModel.setCustomError("تعذر التحقق من بيانات حساب Google.")
                                        }
                                    } catch (e: GetCredentialCancellationException) {
                                        Log.i("GoogleSignIn", "GOOGLE_SIGN_IN_CANCELLED")
                                    } catch (e: NoCredentialException) {
                                        val msg = when {
                                            e.message?.contains("10", ignoreCase = true) == true ||
                                            e.cause?.message?.contains("10", ignoreCase = true) == true ||
                                            e.message?.contains("Developer console", ignoreCase = true) == true ->
                                                "خطأ في إعدادات تطبيق Google: تأكد من إضافة بصمة SHA-1 الخاصة بنسخة التطبيق الحالية إلى Firebase Console."
                                            else ->
                                                "تعذر العثور على بيانات اعتماد Google صالحة. تأكد من توفر حساب Google وخدمات Google Play على الهاتف."
                                        }
                                        viewModel.setCustomError(msg)
                                    } catch (e: GetCredentialCustomException) {
                                        val msg = when {
                                            e.type.contains("16") || e.message?.contains("16") == true || e.message?.contains("CANCELED", ignoreCase = true) == true -> null
                                            e.type.contains("10") || e.message?.contains("10") == true || e.message?.contains("Developer console", ignoreCase = true) == true ->
                                                "خطأ في إعدادات تطبيق Google: تأكد من إضافة بصمة SHA-1 في Firebase Console وتفعيل Google Sign-In."
                                            e.message?.contains("network", ignoreCase = true) == true || e.message?.contains("connection", ignoreCase = true) == true ->
                                                "تعذر الاتصال بالإنترنت، يرجى التحقق من اتصالك والمحاولة مرة أخرى."
                                            else -> "تعذر تسجيل الدخول عبر Google (${e.type.substringAfterLast('.')})"
                                        }
                                        if (msg != null) viewModel.setCustomError(msg)
                                    } catch (e: GetCredentialProviderConfigurationException) {
                                        viewModel.setCustomError("خدمات Google Play غير مهيأة بشكل صحيح على هذا الجهاز.")
                                    } catch (e: GetCredentialUnsupportedException) {
                                        viewModel.setCustomError("تسجيل الدخول عبر Google غير مدعوم على هذا الجهاز أو يلزم تحديث خدمات Google Play.")
                                    } catch (e: GetCredentialException) {
                                        val msg = when {
                                            e.message?.contains("network", ignoreCase = true) == true ||
                                            e.message?.contains("connection", ignoreCase = true) == true ->
                                                "تعذر الاتصال بالإنترنت، يرجى التحقق من اتصالك والمحاولة مرة أخرى."
                                            e.message?.contains("16") == true || e.message?.contains("CANCELED", ignoreCase = true) == true -> null
                                            e.message?.contains("10") == true || e.message?.contains("Developer console", ignoreCase = true) == true ->
                                                "خطأ في إعدادات تطبيق Google: تأكد من مطابقة بصمة SHA-1 في Firebase Console."
                                            else -> "تعذر إكمال تسجيل الدخول عبر Google: ${e.message ?: "خطأ غير معروف"}"
                                        }
                                        if (msg != null) viewModel.setCustomError(msg)
                                    } catch (e: Exception) {
                                        val errorMsg = when {
                                            e.message?.contains("network", ignoreCase = true) == true ||
                                            e.message?.contains("connection", ignoreCase = true) == true ||
                                            e.message?.contains("timeout", ignoreCase = true) == true -> "تعذر الاتصال بالإنترنت، حاول مرة أخرى."
                                            e.message?.contains("16:") == true || e.message?.contains("CANCELED", ignoreCase = true) == true -> null
                                            e.message?.contains("Developer console", ignoreCase = true) == true ||
                                            e.message?.contains("10:") == true ||
                                            e.message?.contains("Web client", ignoreCase = true) == true ->
                                                "خطأ في إعدادات Firebase: يرجى التحقق من إضافة SHA-1 واستخدام Web Client ID."
                                            else -> "تعذر تسجيل الدخول باستخدام Google: ${e.localizedMessage ?: "حدث خطأ غير متوقع"}"
                                        }
                                        if (errorMsg != null) viewModel.setCustomError(errorMsg)
                                    } finally {
                                        isGoogleLoading = false
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("google_sign_in_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = SurfaceWhite,
                                contentColor = TextPrimary
                            ),
                            border = BorderStroke(1.dp, OutlineBorder),
                            enabled = !isFormLoading
                        ) {
                            if (isGoogleLoading) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = PrimaryTeal,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "جارٍ تسجيل الدخول...",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextSecondary
                                    )
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_google_logo),
                                        contentDescription = "شعار Google",
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "المتابعة باستخدام Google",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                TextButton(
                    onClick = onNavigateToRegister,
                    modifier = Modifier.testTag("navigate_to_register_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "ليس لديك حساب؟ ",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = "إنشاء حساب جديد (طالب)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryTeal
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = PrimaryTeal
                        )
                    }
                }
            }
        }

        // Forgot Password ModalBottomSheet (Clean M3 24dp radius)
        if (showForgotPasswordDialog) {
            ModalBottomSheet(
                onDismissRequest = { if (!isResetLoading) showForgotPasswordDialog = false },
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                containerColor = SurfaceWhite,
                dragHandle = { BottomSheetDefaults.DragHandle() }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PrimaryContainerTeal,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.LockReset,
                                    contentDescription = null,
                                    tint = PrimaryTeal,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "استعادة كلمة المرور",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "أدخل بريدك الإلكتروني لإرسال رابط إعادة التعيين",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = {
                            resetEmail = it
                            resetDialogMessage = null
                        },
                        label = { Text("البريد الإلكتروني") },
                        placeholder = { Text("student@example.com") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Email,
                                contentDescription = null,
                                tint = PrimaryTeal,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reset_email_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SurfaceWhite,
                            unfocusedContainerColor = BackgroundLight,
                            focusedBorderColor = PrimaryTeal,
                            unfocusedBorderColor = OutlineBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true
                    )

                    if (resetDialogMessage != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isResetSuccess) SuccessContainer else ErrorContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isResetSuccess) Icons.Default.CheckCircle else Icons.Default.Error,
                                    contentDescription = null,
                                    tint = if (isResetSuccess) SuccessGreen else ErrorRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = resetDialogMessage ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isResetSuccess) SuccessGreen else ErrorRed
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showForgotPasswordDialog = false },
                            modifier = Modifier
                                .weight(0.8f)
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, OutlineBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                            enabled = !isResetLoading
                        ) {
                            Text("إلغاء")
                        }
                        Button(
                            onClick = {
                                isResetLoading = true
                                resetDialogMessage = null
                                viewModel.sendPasswordReset(resetEmail) { success, msg ->
                                    isResetLoading = false
                                    isResetSuccess = success
                                    resetDialogMessage = msg
                                }
                            },
                            modifier = Modifier
                                .weight(1.2f)
                                .height(46.dp)
                                .testTag("send_reset_link_button"),
                            shape = RoundedCornerShape(12.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryTeal,
                                contentColor = Color.White
                            ),
                            enabled = !isResetLoading
                        ) {
                            if (isResetLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إرسال الرابط")
                            }
                        }
                    }
                }
            }
        }

        // Unassigned Role Dialog
        if (authState is AuthState.UnassignedRole) {
            val unassignedState = authState as AuthState.UnassignedRole
            AlertDialog(
                onDismissRequest = { /* Force explicit action */ },
                icon = {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = null,
                        tint = PrimaryTeal,
                        modifier = Modifier.size(34.dp)
                    )
                },
                title = {
                    Text(
                        text = "تنبيه صلاحية الحساب",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        color = TextPrimary,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "لم يتم تحديد صلاحية هذا الحساب، يرجى التواصل مع المعلم.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        if (unassignedState.userName.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "الحساب: ${unassignedState.userName} (${unassignedState.userEmail})",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.logout() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("logout_unassigned_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryTeal,
                            contentColor = Color.White
                        )
                    ) {
                        Text("حسناً (تسجيل الخروج)", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = null,
                containerColor = SurfaceWhite,
                shape = RoundedCornerShape(20.dp)
            )
        }
    }
}

private fun getGoogleWebClientId(context: Context): String {
    try {
        val directResId = R.string.default_web_client_id
        val clientId = context.getString(directResId).trim()
        if (clientId.isNotBlank()) return clientId
    } catch (_: Exception) {}

    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId != 0) {
        val clientId = context.getString(resId).trim()
        if (clientId.isNotBlank()) return clientId
    }

    val customResId = context.resources.getIdentifier("google_web_client_id", "string", context.packageName)
    if (customResId != 0) {
        val clientId = context.getString(customResId).trim()
        if (clientId.isNotBlank()) return clientId
    }

    return "933920351177-n9r7iki57fdh2ngml2jalertq6rhs9ld.apps.googleusercontent.com"
}
