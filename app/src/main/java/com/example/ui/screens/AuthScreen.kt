package com.example.ui.screens

import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.onGoogleSignInClicked
import com.example.data.HarajRepository
import com.example.data.PendingProfileDraft
import com.example.ui.theme.HarajBackground
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajBlueDark
import com.example.ui.theme.HarajDivider
import com.example.ui.theme.HarajPriceGreen
import com.example.ui.theme.HarajPriceGreenSoft
import com.example.ui.theme.HarajTextPrimary
import com.example.ui.theme.HarajTextSecondary
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Locale

private val SAUDI_PHONE_REGEX = Regex("^05\\d{8}$")

@Composable
fun AuthScreen(
    promptMessage: String? = null,
    onPendingDraftChanged: (PendingProfileDraft) -> Unit = {},
    onAuthSuccess: () -> Unit,
    onContinueAsGuest: () -> Unit
) {
    BackHandler(onBack = onContinueAsGuest)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val dbId = remember { context.getString(R.string.firestore_database_id) }

    // 0 = تسجيل الدخول, 1 = إنشاء حساب جديد
    var selectedTab by remember { mutableIntStateOf(0) }

    // Sign-in fields
    var loginEmail by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var loginPasswordVisible by remember { mutableStateOf(false) }

    // Sign-up fields
    var fullName by remember { mutableStateOf("") }
    var saudiPhone by remember { mutableStateOf("") }
    var signupEmail by remember { mutableStateOf("") }
    var signupPassword by remember { mutableStateOf("") }
    var signupPasswordVisible by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    val startEmailLogin: () -> Unit = {
        errorMessage = null
        successMessage = null
        val email = loginEmail.trim().lowercase(Locale.ROOT)
        when {
            email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                errorMessage = "يرجى إدخال بريد إلكتروني صحيح."
            }
            loginPassword.length < 6 -> {
                errorMessage = "كلمة المرور يجب أن تكون 6 أحرف على الأقل."
            }
            else -> {
                isLoading = true
                scope.launch {
                    try {
                        Firebase.auth.signInWithEmailAndPassword(email, loginPassword).await()
                        val db = FirebaseFirestore.getInstance(dbId)
                        HarajRepository(db).ensureProfileAndSeedMarketplace(
                            PendingProfileDraft(
                                displayName = Firebase.auth.currentUser?.displayName.orEmpty(),
                                phone = ""
                            )
                        )
                        isLoading = false
                        onAuthSuccess()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        isLoading = false
                        errorMessage = mapFirebaseAuthError(e)
                    }
                }
            }
        }
    }

    val startEmailSignup: () -> Unit = {
        errorMessage = null
        successMessage = null
        val name = fullName.trim()
        val phone = saudiPhone.trim()
        val email = signupEmail.trim().lowercase(Locale.ROOT)
        when {
            name.length < 3 -> {
                errorMessage = "يرجى إدخال الاسم الكامل أو اسم المعلن (3 أحرف على الأقل)."
            }
            !SAUDI_PHONE_REGEX.matches(phone) -> {
                errorMessage = "يرجى إدخال رقم جوال سعودي صحيح يبدأ بـ 05 (10 أرقام)."
            }
            email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                errorMessage = "يرجى إدخال بريد إلكتروني صحيح."
            }
            signupPassword.length < 6 -> {
                errorMessage = "كلمة المرور يجب أن تكون 6 أحرف على الأقل."
            }
            else -> {
                isLoading = true
                onPendingDraftChanged(PendingProfileDraft(displayName = name, phone = phone))
                scope.launch {
                    try {
                        val result = Firebase.auth.createUserWithEmailAndPassword(email, signupPassword).await()
                        val createdUser = result.user
                        if (createdUser != null) {
                            runCatching {
                                createdUser.updateProfile(
                                    UserProfileChangeRequest.Builder()
                                        .setDisplayName(name)
                                        .build()
                                ).await()
                            }
                        }
                        val db = FirebaseFirestore.getInstance(dbId)
                        val repo = HarajRepository(db)
                        repo.ensureProfileAndSeedMarketplace(
                            PendingProfileDraft(displayName = name, phone = phone)
                        )
                        isLoading = false
                        onAuthSuccess()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        isLoading = false
                        errorMessage = mapFirebaseAuthError(e)
                    }
                }
            }
        }
    }

    val startPasswordReset: () -> Unit = {
        errorMessage = null
        successMessage = null
        val email = loginEmail.trim().lowercase(Locale.ROOT)
        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            errorMessage = "أدخل بريدك الإلكتروني أولاً لإرسال رابط إعادة تعيين كلمة المرور."
        } else {
            isLoading = true
            scope.launch {
                try {
                    Firebase.auth.sendPasswordResetEmail(email).await()
                    isLoading = false
                    successMessage = "تم إرسال رابط إعادة تعيين كلمة المرور إلى بريدك الإلكتروني."
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    isLoading = false
                    errorMessage = mapFirebaseAuthError(e)
                }
            }
        }
    }

    val startGoogleSignIn: () -> Unit = {
        errorMessage = null
        successMessage = null
        val draft = PendingProfileDraft(
            displayName = fullName.trim(),
            phone = saudiPhone.trim().takeIf { SAUDI_PHONE_REGEX.matches(it) } ?: ""
        )
        onPendingDraftChanged(draft)
        isLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                scope.launch {
                    runCatching {
                        val db = FirebaseFirestore.getInstance(dbId)
                        HarajRepository(db).ensureProfileAndSeedMarketplace(draft)
                    }
                    isLoading = false
                    onAuthSuccess()
                }
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HarajBackground)
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with back / guest close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onContinueAsGuest,
                    modifier = Modifier.testTag("auth_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "العودة للتصفح",
                        tint = HarajTextPrimary
                    )
                }
                TextButton(
                    onClick = onContinueAsGuest,
                    modifier = Modifier.testTag("continue_as_guest_top_button")
                ) {
                    Text(
                        text = "تصفح كزائر",
                        style = MaterialTheme.typography.titleSmall,
                        color = HarajBlue,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Brand header
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(HarajBlue, HarajBlueDark)))
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_haraj_icon_src),
                    contentDescription = "شعار حراج الأحساء",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "حراج الأحساء",
                style = MaterialTheme.typography.headlineMedium,
                color = HarajBlue,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = promptMessage ?: "سجّل دخولك للنشر والمزايدة وحفظ المفضلة والمحادثات",
                style = MaterialTheme.typography.bodyMedium,
                color = HarajTextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
            )

            // Main Auth Card with 2 Tabs
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                border = BorderStroke(0.6.dp, HarajDivider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = Color.White,
                        contentColor = HarajBlue,
                        indicator = { tabPositions ->
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                color = HarajBlue,
                                height = 3.dp
                            )
                        }
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = {
                                selectedTab = 0
                                errorMessage = null
                                successMessage = null
                            },
                            modifier = Modifier.testTag("auth_tab_login"),
                            text = {
                                Text(
                                    text = "تسجيل الدخول",
                                    fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selectedTab == 0) HarajBlue else HarajTextSecondary
                                )
                            }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = {
                                selectedTab = 1
                                errorMessage = null
                                successMessage = null
                            },
                            modifier = Modifier.testTag("auth_tab_signup"),
                            text = {
                                Text(
                                    text = "إنشاء حساب جديد",
                                    fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selectedTab == 1) HarajBlue else HarajTextSecondary
                                )
                            }
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (selectedTab == 0) {
                            // --- LOGIN TAB ---
                            OutlinedTextField(
                                value = loginEmail,
                                onValueChange = {
                                    loginEmail = it
                                    errorMessage = null
                                },
                                label = { Text("البريد الإلكتروني") },
                                placeholder = { Text("name@example.com") },
                                leadingIcon = { Icon(Icons.Filled.Email, null, tint = HarajBlue) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = HarajBlue,
                                    unfocusedBorderColor = HarajDivider
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_email_input")
                            )

                            OutlinedTextField(
                                value = loginPassword,
                                onValueChange = {
                                    loginPassword = it
                                    errorMessage = null
                                },
                                label = { Text("كلمة المرور") },
                                leadingIcon = { Icon(Icons.Filled.Lock, null, tint = HarajBlue) },
                                trailingIcon = {
                                    IconButton(onClick = { loginPasswordVisible = !loginPasswordVisible }) {
                                        Icon(
                                            imageVector = if (loginPasswordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = if (loginPasswordVisible) "إخفاء كلمة المرور" else "إظهار كلمة المرور"
                                        )
                                    }
                                },
                                singleLine = true,
                                visualTransformation = if (loginPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = HarajBlue,
                                    unfocusedBorderColor = HarajDivider
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_password_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = startPasswordReset,
                                    enabled = !isLoading,
                                    modifier = Modifier.testTag("forgot_password_button")
                                ) {
                                    Text(
                                        text = "نسيت كلمة المرور؟",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = HarajBlue
                                    )
                                }
                            }

                            Button(
                                onClick = startEmailLogin,
                                enabled = !isLoading,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = HarajBlue),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("email_login_submit_button")
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("تسجيل الدخول", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                }
                            }
                        } else {
                            // --- SIGN UP TAB ---
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = HarajPriceGreenSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.CardGiftcard, null, tint = HarajPriceGreen, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "احصل على 50 نقطة ترحيبية فور إنشاء حسابك لتثبيت إعلاناتك!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = HarajPriceGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = fullName,
                                onValueChange = {
                                    fullName = it
                                    errorMessage = null
                                    onPendingDraftChanged(
                                        PendingProfileDraft(
                                            displayName = it.trim(),
                                            phone = saudiPhone.trim().takeIf { p -> SAUDI_PHONE_REGEX.matches(p) } ?: ""
                                        )
                                    )
                                },
                                label = { Text("الاسم الكامل / اسم المعلن") },
                                placeholder = { Text("مثال: أبو عبدالله العتيبي") },
                                leadingIcon = { Icon(Icons.Filled.Person, null, tint = HarajBlue) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = HarajBlue,
                                    unfocusedBorderColor = HarajDivider
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signup_name_input")
                            )

                            OutlinedTextField(
                                value = saudiPhone,
                                onValueChange = { input ->
                                    val digits = input.filter { it.isDigit() }.take(10)
                                    saudiPhone = digits
                                    errorMessage = null
                                    onPendingDraftChanged(
                                        PendingProfileDraft(
                                            displayName = fullName.trim(),
                                            phone = digits.takeIf { p -> SAUDI_PHONE_REGEX.matches(p) } ?: ""
                                        )
                                    )
                                },
                                label = { Text("رقم الجوال السعودي") },
                                placeholder = { Text("05xxxxxxxx") },
                                leadingIcon = { Icon(Icons.Filled.Phone, null, tint = HarajPriceGreen) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                supportingText = {
                                    Text("يجب أن يبدأ بـ 05 ويتكون من 10 أرقام")
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = HarajBlue,
                                    unfocusedBorderColor = HarajDivider
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signup_phone_input")
                            )

                            OutlinedTextField(
                                value = signupEmail,
                                onValueChange = {
                                    signupEmail = it
                                    errorMessage = null
                                },
                                label = { Text("البريد الإلكتروني") },
                                placeholder = { Text("name@example.com") },
                                leadingIcon = { Icon(Icons.Filled.Email, null, tint = HarajBlue) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = HarajBlue,
                                    unfocusedBorderColor = HarajDivider
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signup_email_input")
                            )

                            OutlinedTextField(
                                value = signupPassword,
                                onValueChange = {
                                    signupPassword = it
                                    errorMessage = null
                                },
                                label = { Text("كلمة المرور") },
                                leadingIcon = { Icon(Icons.Filled.Lock, null, tint = HarajBlue) },
                                trailingIcon = {
                                    IconButton(onClick = { signupPasswordVisible = !signupPasswordVisible }) {
                                        Icon(
                                            imageVector = if (signupPasswordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = if (signupPasswordVisible) "إخفاء كلمة المرور" else "إظهار كلمة المرور"
                                        )
                                    }
                                },
                                singleLine = true,
                                visualTransformation = if (signupPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = HarajBlue,
                                    unfocusedBorderColor = HarajDivider
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signup_password_input")
                            )

                            Button(
                                onClick = startEmailSignup,
                                enabled = !isLoading,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = HarajPriceGreen),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("email_signup_submit_button")
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(
                                        text = "إنشاء حساب والحصول على 50 نقطة",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Real auth error feedback only (no instructional blue boxes)
                        if (errorMessage != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMessage ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        if (successMessage != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = HarajPriceGreenSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.CheckCircle, null, tint = HarajPriceGreen, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = successMessage ?: "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = HarajPriceGreen,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        // Divider
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = HarajDivider)
                            Text(
                                text = "أو",
                                style = MaterialTheme.typography.labelMedium,
                                color = HarajTextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f), color = HarajDivider)
                        }

                        // Google Sign-In button
                        OutlinedButton(
                            onClick = startGoogleSignIn,
                            enabled = !isLoading,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, HarajBlue),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.White,
                                contentColor = HarajBlue
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("google_sign_in_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = HarajBlue,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.AccountCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "المتابعة بحساب Google",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            OutlinedButton(
                onClick = onContinueAsGuest,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, HarajDivider),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White,
                    contentColor = HarajTextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("continue_as_guest_button")
            ) {
                Text(
                    text = "تصفح الإعلانات كزائر بدون تسجيل",
                    style = MaterialTheme.typography.titleSmall
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "بالدخول إلى حراج الأحساء فإنك توافق على سياسة الاستخدام وتعهد عمولة التطبيق 5% عند إتمام البيع.",
                style = MaterialTheme.typography.bodySmall,
                color = HarajTextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

private fun mapFirebaseAuthError(error: Exception): String = when (error) {
    is FirebaseAuthInvalidUserException -> "لا يوجد حساب مسجّل بهذا البريد الإلكتروني."
    is FirebaseAuthInvalidCredentialsException -> "البريد الإلكتروني أو كلمة المرور غير صحيحة."
    is FirebaseAuthUserCollisionException -> "هذا البريد الإلكتروني مسجّل مسبقاً، يرجى تسجيل الدخول."
    is FirebaseAuthWeakPasswordException -> "كلمة المرور ضعيفة جداً، اختر كلمة مرور أقوى (6 أحرف فأكثر)."
    is FirebaseNetworkException -> "تعذر الاتصال بالإنترنت، تحقق من الشبكة وحاول مجدداً."
    else -> error.localizedMessage ?: "حدث خطأ أثناء المصادقة، يرجى المحاولة مرة أخرى."
}
