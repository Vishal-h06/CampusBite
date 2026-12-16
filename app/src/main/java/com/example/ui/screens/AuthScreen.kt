package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.auth.StudentAuthResult
import com.example.auth.StudentAuthSession
import com.example.data.CanteenCatalog

private enum class AuthStep {
    WELCOME,
    LOGIN,
    SIGN_UP,
}

/**
 * Orchestrates the 3-screen AMC Education CampusBite onboarding & authentication flow:
 * 1. Welcome / Splash Screen
 * 2. Login Screen (Email + Password + Remember Me + Forgot Password + Continue with Google)
 * 3. Sign Up Screen (Full Name + College Email + Password + Confirm Password)
 */
@Composable
fun AuthFlowScreen(
    initialEmail: String,
    isGoogleLoading: Boolean,
    googleErrorMessage: String?,
    onClearGoogleError: () -> Unit,
    onGoogleSignInClick: () -> Unit,
    onEmailLogin: (email: String, password: String, rememberMe: Boolean) -> StudentAuthResult,
    onEmailSignUp: (fullName: String, email: String, password: String, confirmPassword: String) -> StudentAuthResult,
    onResetPassword: (email: String, newPassword: String, confirmPassword: String) -> String?,
    onAuthAuthenticated: (StudentAuthSession) -> Unit,
) {
    var currentStep by rememberSaveable { mutableStateOf(AuthStep.WELCOME) }
    var localError by remember { mutableStateOf<String?>(null) }
    var infoBanner by remember { mutableStateOf<String?>(null) }

    val activeError = localError ?: googleErrorMessage

    BackHandler(enabled = currentStep != AuthStep.WELCOME) {
        localError = null
        infoBanner = null
        onClearGoogleError()
        currentStep = when (currentStep) {
            AuthStep.SIGN_UP -> AuthStep.LOGIN
            AuthStep.LOGIN -> AuthStep.WELCOME
            AuthStep.WELCOME -> AuthStep.WELCOME
        }
    }

    AnimatedContent(
        targetState = currentStep,
        transitionSpec = {
            val forward = targetState.ordinal >= initialState.ordinal
            if (forward) {
                (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                    (slideOutHorizontally { -it / 4 } + fadeOut())
            } else {
                (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith
                    (slideOutHorizontally { it / 4 } + fadeOut())
            }
        },
        label = "auth_step_transition",
    ) { step ->
        when (step) {
            AuthStep.WELCOME -> WelcomeScreen(
                isGoogleLoading = isGoogleLoading,
                errorMessage = activeError,
                onGetStartedClick = {
                    localError = null
                    infoBanner = null
                    onClearGoogleError()
                    currentStep = AuthStep.LOGIN
                },
                onGoogleSignInClick = {
                    localError = null
                    onGoogleSignInClick()
                },
                onCollegeLoginClick = {
                    localError = null
                    infoBanner = null
                    onClearGoogleError()
                    currentStep = AuthStep.LOGIN
                },
            )

            AuthStep.LOGIN -> LoginScreen(
                initialEmail = initialEmail,
                isGoogleLoading = isGoogleLoading,
                errorMessage = activeError,
                infoMessage = infoBanner,
                onBack = {
                    localError = null
                    infoBanner = null
                    onClearGoogleError()
                    currentStep = AuthStep.WELCOME
                },
                onSubmitLogin = { email, password, rememberMe ->
                    onClearGoogleError()
                    infoBanner = null
                    when (val result = onEmailLogin(email, password, rememberMe)) {
                        is StudentAuthResult.Success -> {
                            localError = null
                            onAuthAuthenticated(result.session)
                        }
                        is StudentAuthResult.Error -> {
                            localError = result.message
                        }
                    }
                },
                onGoogleSignInClick = {
                    localError = null
                    infoBanner = null
                    onGoogleSignInClick()
                },
                onGoToSignUp = {
                    localError = null
                    infoBanner = null
                    onClearGoogleError()
                    currentStep = AuthStep.SIGN_UP
                },
                onResetPassword = { email, newPass, confirmPass ->
                    val err = onResetPassword(email, newPass, confirmPass)
                    if (err == null) {
                        localError = null
                        infoBanner = "Password updated for $email. You can now log in."
                    }
                    err
                },
            )

            AuthStep.SIGN_UP -> SignUpScreen(
                errorMessage = activeError,
                onBack = {
                    localError = null
                    onClearGoogleError()
                    currentStep = AuthStep.LOGIN
                },
                onSubmitSignUp = { fullName, email, password, confirmPassword ->
                    onClearGoogleError()
                    when (val result = onEmailSignUp(fullName, email, password, confirmPassword)) {
                        is StudentAuthResult.Success -> {
                            localError = null
                            onAuthAuthenticated(result.session)
                        }
                        is StudentAuthResult.Error -> {
                            localError = result.message
                        }
                    }
                },
                onGoToLogin = {
                    localError = null
                    onClearGoogleError()
                    currentStep = AuthStep.LOGIN
                },
            )
        }
    }
}

/**
 * Screen 2 — Login Screen matching the exact reference design:
 * deep navy-to-black gradient, top-left back button, larger exact AMC Education logo,
 * prominent CampusBite branding with original icon, bold "Login to continue", larger rounded
 * Email & Password inputs with icons & visibility toggle, functional Remember Me & Forgot Password,
 * bright red Login CTA, crisp OR divider, visible 4-color Continue with Google button,
 * red Sign Up link, and sweeping red bottom-right corner curve.
 */
@Composable
fun LoginScreen(
    initialEmail: String,
    isGoogleLoading: Boolean,
    errorMessage: String?,
    infoMessage: String?,
    onBack: () -> Unit,
    onSubmitLogin: (email: String, password: String, rememberMe: Boolean) -> Unit,
    onGoogleSignInClick: () -> Unit,
    onGoToSignUp: () -> Unit,
    onResetPassword: (email: String, newPassword: String, confirmPassword: String) -> String?,
    modifier: Modifier = Modifier,
) {
    var email by rememberSaveable { mutableStateOf(initialEmail) }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var rememberMe by rememberSaveable { mutableStateOf(true) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }

    AmcAuthBackground(
        showTopLeftCurve = false,
        showBottomRightCurve = true,
        modifier = modifier.testTag("login_screen"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Top-left Back button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                            .clickable(onClick = onBack)
                            .testTag("login_back_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Welcome screen",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Larger exact AMC Education logo centered near top
                AmcEducationLogo(
                    size = 122.dp,
                    modifier = Modifier.testTag("login_amc_logo"),
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Prominent CampusBite branding with original icon
                CampusBiteBrandLockup(
                    fontSize = 34.sp,
                    iconSize = 38.dp,
                    showIconBadge = true,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = CanteenCatalog.COLLEGE_NAME,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        letterSpacing = 0.25.sp,
                    ),
                    color = AmcMutedText,
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Prominent "Login to continue" heading
                Text(
                    text = "Login to continue",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = Color.White,
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (!errorMessage.isNullOrBlank()) {
                    AuthInlineErrorBanner(
                        message = errorMessage,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (!infoMessage.isNullOrBlank()) {
                    Surface(
                        color = Color(0xFF15803D).copy(alpha = 0.24f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFF22C55E).copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = infoMessage,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = Color(0xFFDCFCE7),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Larger Email input field with crisp mail icon
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it.take(120) },
                    label = { Text("Email Address", fontSize = 14.sp) },
                    placeholder = { Text("student@amceducation.in") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Email,
                            contentDescription = "Email icon",
                            modifier = Modifier.size(22.dp),
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        color = Color.White,
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = amcAuthTextFieldColors(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .testTag("login_email_input"),
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Larger Password input field with lock icon + working visibility toggle
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it.take(64) },
                    label = { Text("Password", fontSize = 14.sp) },
                    placeholder = { Text("Enter your password") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "Password lock icon",
                            modifier = Modifier.size(22.dp),
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier.testTag("login_password_toggle"),
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        color = Color.White,
                    ),
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = amcAuthTextFieldColors(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onSubmitLogin(email, password, rememberMe) },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .testTag("login_password_input"),
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Functional Remember Me checkbox + clickable Forgot Password link
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { rememberMe = !rememberMe }
                            .padding(end = 6.dp),
                    ) {
                        Checkbox(
                            checked = rememberMe,
                            onCheckedChange = { rememberMe = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = AmcBrightRed,
                                uncheckedColor = AmcMutedText,
                                checkmarkColor = Color.White,
                            ),
                            modifier = Modifier.testTag("login_remember_me_checkbox"),
                        )
                        Text(
                            text = "Remember Me",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = Color(0xFFE6ECF8),
                        )
                    }

                    TextButton(
                        onClick = { showForgotPasswordDialog = true },
                        modifier = Modifier.testTag("login_forgot_password_button"),
                    ) {
                        Text(
                            text = "Forgot Password?",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = AmcBrightRed,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bright red rounded Login button (always vibrant red & active)
                Button(
                    onClick = { onSubmitLogin(email, password, rememberMe) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmcBrightRed,
                        contentColor = Color.White,
                        disabledContainerColor = AmcAccentRed,
                        disabledContentColor = Color.White,
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("login_submit_button"),
                ) {
                    Text(
                        text = "Login",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Balanced OR divider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        thickness = 1.dp,
                        color = AmcFieldBorder,
                    )
                    Text(
                        text = "OR",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                        ),
                        color = AmcMutedText,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        thickness = 1.dp,
                        color = AmcFieldBorder,
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Clearly visible Continue with Google button with 4-color Google logo
                OutlinedButton(
                    onClick = onGoogleSignInClick,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.25f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFF151F38),
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("login_google_button"),
                ) {
                    GoogleBrandCircleBadge(size = 26.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (isGoogleLoading) "Connecting to Google..." else "Continue with Google",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White,
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Bottom Sign Up prompt with bright red Sign Up CTA
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onGoToSignUp)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("login_go_to_signup_link"),
                ) {
                    Text(
                        text = "Don't have an account? ",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                        color = Color(0xFFDCE4F5),
                    )
                    Text(
                        text = "Sign Up",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = AmcBrightRed,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    if (showForgotPasswordDialog) {
        ForgotPasswordDialog(
            initialEmail = email,
            onDismiss = { showForgotPasswordDialog = false },
            onConfirmReset = { resetEmail, newPass, confirmPass ->
                val err = onResetPassword(resetEmail, newPass, confirmPass)
                if (err == null) {
                    email = resetEmail.trim()
                    showForgotPasswordDialog = false
                }
                err
            },
        )
    }
}

/**
 * Screen 3 — Sign Up Screen matching the exact dark navy/black + red curve CampusBite design.
 * Preserves exact original AMC Education logo and CampusBite icon.
 */
@Composable
fun SignUpScreen(
    errorMessage: String?,
    onBack: () -> Unit,
    onSubmitSignUp: (fullName: String, email: String, password: String, confirmPassword: String) -> Unit,
    onGoToLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var confirmPasswordVisible by rememberSaveable { mutableStateOf(false) }

    AmcAuthBackground(
        showTopLeftCurve = false,
        showBottomRightCurve = true,
        modifier = modifier.testTag("signup_screen"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                            .clickable(onClick = onBack)
                            .testTag("signup_back_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Login",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                AmcEducationLogo(
                    size = 104.dp,
                    modifier = Modifier.testTag("signup_amc_logo"),
                )

                Spacer(modifier = Modifier.height(8.dp))

                CampusBiteBrandLockup(
                    fontSize = 30.sp,
                    iconSize = 34.dp,
                    showIconBadge = true,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = CanteenCatalog.COLLEGE_NAME,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    ),
                    color = AmcMutedText,
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Create your student account",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (!errorMessage.isNullOrBlank()) {
                    AuthInlineErrorBanner(
                        message = errorMessage,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it.take(80) },
                    label = { Text("Full Name") },
                    placeholder = { Text("Enter your full name") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Outlined.Person, contentDescription = null)
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = amcAuthTextFieldColors(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("signup_name_input"),
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it.take(120) },
                    label = { Text("College Email") },
                    placeholder = { Text("student@amceducation.in") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Outlined.Email, contentDescription = null)
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = amcAuthTextFieldColors(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("signup_email_input"),
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it.take(64) },
                    label = { Text("Password") },
                    placeholder = { Text("Minimum 6 characters") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Outlined.Lock, contentDescription = null)
                    },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            )
                        }
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = amcAuthTextFieldColors(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("signup_password_input"),
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it.take(64) },
                    label = { Text("Confirm Password") },
                    placeholder = { Text("Re-enter your password") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Outlined.Lock, contentDescription = null)
                    },
                    trailingIcon = {
                        IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                            Icon(
                                imageVector = if (confirmPasswordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (confirmPasswordVisible) "Hide confirm password" else "Show confirm password",
                            )
                        }
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                    visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = amcAuthTextFieldColors(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onSubmitSignUp(fullName, email, password, confirmPassword) },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("signup_confirm_password_input"),
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = { onSubmitSignUp(fullName, email, password, confirmPassword) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmcBrightRed,
                        contentColor = Color.White,
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("signup_submit_button"),
                ) {
                    Text(
                        text = "Create Account",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onGoToLogin)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("signup_go_to_login_link"),
                ) {
                    Text(
                        text = "Already have an account? ",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                        color = Color(0xFFDCE4F5),
                    )
                    Text(
                        text = "Login",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = AmcBrightRed,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun ForgotPasswordDialog(
    initialEmail: String,
    onDismiss: () -> Unit,
    onConfirmReset: (email: String, newPassword: String, confirmPassword: String) -> String?,
) {
    var email by remember { mutableStateOf(initialEmail) }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var dialogError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AmcNavyDeep,
        titleContentColor = Color.White,
        textContentColor = Color(0xFFE2E8F0),
        title = {
            Text(
                text = "Reset Student Password",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter your registered AMC student email and set a new password.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AmcMutedText,
                )
                if (!dialogError.isNullOrBlank()) {
                    AuthInlineErrorBanner(
                        message = dialogError.orEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it.take(120) },
                    label = { Text("Registered Email") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = amcAuthTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it.take(64) },
                    label = { Text("New Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = amcAuthTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it.take(64) },
                    label = { Text("Confirm New Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = amcAuthTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    dialogError = onConfirmReset(email, newPassword, confirmPassword)
                },
                colors = ButtonDefaults.buttonColors(containerColor = AmcBrightRed),
            ) {
                Text("Update Password", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = AmcMutedText)
            }
        },
    )
}
