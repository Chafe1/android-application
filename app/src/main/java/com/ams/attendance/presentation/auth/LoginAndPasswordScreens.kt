package com.ams.attendance.presentation.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ams.attendance.core.design.colors.AMSColors
import com.ams.attendance.core.design.components.AMSCard
import com.ams.attendance.core.design.components.AMSPrimaryButton
import com.ams.attendance.core.design.components.AMSTextField
import com.ams.attendance.core.design.components.AMSTopBar
import com.ams.attendance.core.design.components.DemoModeBanner
import com.ams.attendance.core.design.theme.AMSThemeDefaults
import com.ams.attendance.domain.models.User
import com.example.R

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onLoginSuccess: (User) -> Unit,
    onForgotPassword: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var email by rememberSaveable(state.rememberedEmail) { mutableStateOf(state.rememberedEmail) }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Campus hero header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_campus_hero),
                    contentDescription = "University campus",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    AMSColors.DeepNavy.copy(alpha = 0.62f),
                                    AMSColors.DeepNavy.copy(alpha = 0.90f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 24.dp, vertical = 18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_ams_logo),
                            contentDescription = stringResource(R.string.cd_ams_logo),
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(11.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "AMS Attendance",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp)
            ) {
                Text(
                    text = "Welcome back",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(18.dp))

                AMSTextField(
                    value = email,
                    onValueChange = { email = it; viewModel.clearFeedback() },
                    label = "Email",
                    placeholder = "student@ams.test",
                    leadingIcon = Icons.Rounded.Email,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    testTag = "login_email_input"
                )
                Spacer(modifier = Modifier.height(12.dp))
                AMSTextField(
                    value = password,
                    onValueChange = { password = it; viewModel.clearFeedback() },
                    label = "Password",
                    placeholder = "Enter password",
                    leadingIcon = Icons.Rounded.Lock,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(
                            onClick = { showPassword = !showPassword },
                            modifier = Modifier.testTag("login_toggle_password")
                        ) {
                            Icon(
                                imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = stringResource(R.string.cd_toggle_password)
                            )
                        }
                    },
                    testTag = "login_password_input"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = state.rememberMe,
                            onCheckedChange = { viewModel.setRememberMe(it) },
                            modifier = Modifier.testTag("login_remember_checkbox")
                        )
                        Text("Remember me", style = MaterialTheme.typography.bodyMedium)
                    }
                    TextButton(
                        onClick = onForgotPassword,
                        modifier = Modifier.testTag("login_forgot_button")
                    ) {
                        Text("Forgot password?")
                    }
                }

                if (!state.errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    FeedbackBanner(message = state.errorMessage!!, isError = true)
                }
                if (!state.statusMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    FeedbackBanner(message = state.statusMessage!!, isError = false)
                }

                Spacer(modifier = Modifier.height(14.dp))
                AMSPrimaryButton(
                    text = "Sign In",
                    onClick = { viewModel.login(email, password, onLoginSuccess) },
                    loading = state.isLoading,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "login_submit_button"
                )

                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Try a demo account",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DemoRoleCard(
                        label = "Student",
                        icon = Icons.Rounded.School,
                        modifier = Modifier.weight(1f),
                        testTag = "demo_fill_student",
                        onClick = {
                            email = "student@ams.test"
                            password = "Student123"
                            viewModel.clearFeedback()
                        }
                    )
                    DemoRoleCard(
                        label = "Lecturer",
                        icon = Icons.Rounded.Groups,
                        modifier = Modifier.weight(1f),
                        testTag = "demo_fill_lecturer",
                        onClick = {
                            email = "lecturer@ams.test"
                            password = "Lecturer123"
                            viewModel.clearFeedback()
                        }
                    )
                    DemoRoleCard(
                        label = "Admin",
                        icon = Icons.Rounded.AdminPanelSettings,
                        modifier = Modifier.weight(1f),
                        testTag = "demo_fill_admin",
                        onClick = {
                            email = "admin@ams.test"
                            password = "Admin123"
                            viewModel.clearFeedback()
                        }
                    )
                }
                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun DemoRoleCard(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, AMSThemeDefaults.colors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun ForgotPasswordScreen(
    viewModel: AuthViewModel,
    onBack: () -> Unit,
    onCodeSent: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var email by rememberSaveable { mutableStateOf("") }

    Scaffold(
        topBar = { AMSTopBar(title = "Forgot Password", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            DemoModeBanner(text = "Demo only · no email sent")
            Text(
                text = "We'll send a reset code to your email.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AMSTextField(
                value = email,
                onValueChange = { email = it; viewModel.clearFeedback() },
                label = "Email",
                placeholder = "student@ams.test",
                leadingIcon = Icons.Rounded.Email,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                testTag = "forgot_email_input"
            )
            state.errorMessage?.let { FeedbackBanner(it, isError = true) }
            AMSPrimaryButton(
                text = "Send Reset Code",
                onClick = { viewModel.requestPasswordReset(email, onCodeSent) },
                loading = state.isLoading,
                modifier = Modifier.fillMaxWidth(),
                testTag = "forgot_submit_button"
            )
        }
    }
}

@Composable
fun ResetPasswordScreen(
    viewModel: AuthViewModel,
    onBack: () -> Unit,
    onDone: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var code by rememberSaveable { mutableStateOf("482910") }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = { AMSTopBar(title = "Reset Password", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            state.statusMessage?.let { FeedbackBanner(it, isError = false) }
            AMSTextField(
                value = code,
                onValueChange = { code = it },
                label = "Verification Code",
                placeholder = "482910",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                testTag = "reset_code_input"
            )
            AMSTextField(
                value = newPassword,
                onValueChange = { newPassword = it; localError = null },
                label = "New Password",
                leadingIcon = Icons.Rounded.Lock,
                visualTransformation = PasswordVisualTransformation(),
                testTag = "reset_new_password_input"
            )
            AMSTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it; localError = null },
                label = "Confirm New Password",
                leadingIcon = Icons.Rounded.Lock,
                visualTransformation = PasswordVisualTransformation(),
                testTag = "reset_confirm_password_input"
            )
            (localError ?: state.errorMessage)?.let { FeedbackBanner(it, isError = true) }
            AMSPrimaryButton(
                text = "Update Password",
                onClick = {
                    if (newPassword != confirmPassword) {
                        localError = "Passwords do not match."
                    } else {
                        viewModel.resetPassword(code, newPassword, onDone)
                    }
                },
                loading = state.isLoading,
                modifier = Modifier.fillMaxWidth(),
                testTag = "reset_submit_button"
            )
        }
    }
}

@Composable
fun ChangePasswordScreen(
    viewModel: AuthViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var current by rememberSaveable { mutableStateOf("") }
    var next by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = { AMSTopBar(title = "Change Password", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            DemoModeBanner(text = "Demo only")
            AMSTextField(
                value = current,
                onValueChange = { current = it; viewModel.clearFeedback() },
                label = "Current Password",
                leadingIcon = Icons.Rounded.Lock,
                visualTransformation = PasswordVisualTransformation(),
                testTag = "change_current_password"
            )
            AMSTextField(
                value = next,
                onValueChange = { next = it; localError = null },
                label = "New Password",
                leadingIcon = Icons.Rounded.Lock,
                visualTransformation = PasswordVisualTransformation(),
                testTag = "change_new_password"
            )
            AMSTextField(
                value = confirm,
                onValueChange = { confirm = it; localError = null },
                label = "Confirm New Password",
                leadingIcon = Icons.Rounded.Lock,
                visualTransformation = PasswordVisualTransformation(),
                testTag = "change_confirm_password"
            )
            (localError ?: state.errorMessage)?.let { FeedbackBanner(it, isError = true) }
            state.statusMessage?.let { FeedbackBanner(it, isError = false) }
            AMSPrimaryButton(
                text = "Save New Password",
                onClick = {
                    if (next != confirm) {
                        localError = "New passwords do not match."
                    } else {
                        viewModel.changePassword(current, next) {
                            current = ""
                            next = ""
                            confirm = ""
                        }
                    }
                },
                loading = state.isLoading,
                modifier = Modifier.fillMaxWidth(),
                testTag = "change_password_submit"
            )
        }
    }
}

@Composable
fun FeedbackBanner(
    message: String,
    isError: Boolean,
    modifier: Modifier = Modifier
) {
    val ext = AMSThemeDefaults.colors
    val bg = if (isError) ext.dangerContainer else ext.successContainer
    val fg = if (isError) ext.onDangerContainer else ext.onSuccessContainer
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = message, style = MaterialTheme.typography.bodySmall, color = fg)
    }
}
