package com.example.project.auth

import android.util.Log
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.project.components.AppButton
import com.example.project.components.AppTextField
import com.example.project.network.RetrofitInstance
import com.example.project.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResetPasswordScreen(
    onPasswordResetSuccess: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var step by remember { mutableIntStateOf(1) } // 1 = Email, 2 = OTP, 3 = New Password
    var email by remember { mutableStateOf("") }
    var otp by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }

    var loading by remember { mutableStateOf(false) }
    var resendCountdown by remember { mutableIntStateOf(60) }
    var canResend by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    LaunchedEffect(step) {
        if (step == 2) {
            resendCountdown = 60
            canResend = false
            while (resendCountdown > 0) {
                delay(1000)
                resendCountdown--
            }
            canResend = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { },
                navigationIcon = {
                    IconButton(onClick = {
                        if (step > 1) {
                            step--
                        } else {
                            onBack()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = AppColors.TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color.White
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            // Step Progress Indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (i in 1..3) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .background(
                                color = if (i <= step) AppColors.Primary else AppColors.BorderDefault,
                                shape = RoundedCornerShape(2.dp)
                            )
                    )
                }
            }

            AnimatedContent(
                targetState = step,
                label = "reset_password_step"
            ) { currentStep ->
                when (currentStep) {
                    1 -> {
                        // -------------------------------------------------------------
                        // STEP 1: ENTER REGISTERED EMAIL
                        // -------------------------------------------------------------
                        Column {
                            Text(
                                text = "Forgot Password",
                                style = AppTypography.displayLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 28.sp,
                                    color = AppColors.TextPrimary
                                )
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "Enter your registered college email and we'll send a 6-digit verification code to reset your password.",
                                style = AppTypography.bodyMedium.copy(
                                    color = AppColors.TextSecondary,
                                    lineHeight = 22.sp
                                )
                            )

                            Spacer(modifier = Modifier.height(36.dp))

                            AppTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = "College Email",
                                placeholder = "student@college.edu",
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Mail,
                                        contentDescription = null,
                                        tint = AppColors.TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                keyboardType = KeyboardType.Email
                            )

                            Spacer(modifier = Modifier.height(32.dp))

                            AppButton(
                                text = "Send Verification Code",
                                isLoading = loading,
                                onClick = {
                                    val cleanEmail = email.trim()
                                    if (cleanEmail.isBlank()) {
                                        Toast.makeText(context, "Please enter your email", Toast.LENGTH_SHORT).show()
                                        return@AppButton
                                    }
                                    if (!android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
                                        Toast.makeText(context, "Please enter a valid email", Toast.LENGTH_SHORT).show()
                                        return@AppButton
                                    }

                                    scope.launch {
                                        try {
                                            loading = true
                                            val res = RetrofitInstance.getApi(context).forgotPassword(SendOtpRequest(cleanEmail))
                                            if (res.isSuccessful) {
                                                Toast.makeText(context, "Verification code sent to $cleanEmail", Toast.LENGTH_SHORT).show()
                                                step = 2
                                            } else {
                                                val errMsg = res.errorBody()?.string() ?: ""
                                                val displayMsg = if (errMsg.contains("No account registered", ignoreCase = true)) {
                                                    "No account registered with this email"
                                                } else {
                                                    "Failed to send code (${res.code()})"
                                                }
                                                Toast.makeText(context, displayMsg, Toast.LENGTH_SHORT).show()
                                            }
                                        } catch (e: Exception) {
                                            Log.e("RESET_PASSWORD", "Error sending OTP", e)
                                            Toast.makeText(context, "Connection error: ${e.message}", Toast.LENGTH_SHORT).show()
                                        } finally {
                                            loading = false
                                        }
                                    }
                                }
                            )
                        }
                    }

                    2 -> {
                        // -------------------------------------------------------------
                        // STEP 2: VERIFY OTP
                        // -------------------------------------------------------------
                        Column {
                            Text(
                                text = "Verify Code",
                                style = AppTypography.displayLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 28.sp,
                                    color = AppColors.TextPrimary
                                )
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "We've sent a 6-digit verification code to:\n$email",
                                style = AppTypography.bodyMedium.copy(
                                    color = AppColors.TextSecondary,
                                    lineHeight = 22.sp
                                )
                            )

                            Spacer(modifier = Modifier.height(36.dp))

                            // 6-digit code display
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                for (i in 0 until 6) {
                                    val digit = if (i < otp.length) otp[i].toString() else ""
                                    val isFocused = i == otp.length.coerceAtMost(5)
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .background(
                                                color = if (isFocused) Color.White else AppColors.InputBackground,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .border(
                                                width = if (isFocused) 1.5.dp else 1.dp,
                                                color = if (isFocused) AppColors.Primary else AppColors.BorderDefault,
                                                shape = RoundedCornerShape(12.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = digit,
                                            style = AppTypography.headlineMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = AppColors.TextPrimary
                                            )
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Hidden input field for typing digits
                            OutlinedTextField(
                                value = otp,
                                onValueChange = {
                                    if (it.length <= 6 && it.all { char -> char.isDigit() }) {
                                        otp = it
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent
                                )
                            )

                            Spacer(modifier = Modifier.height(28.dp))

                            AppButton(
                                text = "Verify Code",
                                isLoading = loading,
                                onClick = {
                                    if (otp.length != 6) {
                                        Toast.makeText(context, "Please enter the complete 6-digit code", Toast.LENGTH_SHORT).show()
                                        return@AppButton
                                    }

                                    scope.launch {
                                        try {
                                            loading = true
                                            val res = RetrofitInstance.getApi(context).verifyResetOtp(
                                                VerifyOtpRequest(email.trim(), otp.trim())
                                            )
                                            if (res.isSuccessful) {
                                                Toast.makeText(context, "Code verified!", Toast.LENGTH_SHORT).show()
                                                step = 3
                                            } else {
                                                Toast.makeText(context, "Invalid or expired verification code", Toast.LENGTH_SHORT).show()
                                            }
                                        } catch (e: Exception) {
                                            Log.e("RESET_PASSWORD", "Error verifying OTP", e)
                                            Toast.makeText(context, "Connection error: ${e.message}", Toast.LENGTH_SHORT).show()
                                        } finally {
                                            loading = false
                                        }
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(20.dp))

                            // Resend link
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (canResend) {
                                    Text(
                                        text = "Didn't receive code? ",
                                        style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary)
                                    )
                                    Text(
                                        text = "Resend Code",
                                        style = AppTypography.bodySmall.copy(
                                            color = AppColors.TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        modifier = Modifier.clickable {
                                            scope.launch {
                                                try {
                                                    RetrofitInstance.getApi(context).forgotPassword(SendOtpRequest(email.trim()))
                                                    Toast.makeText(context, "Code resent to $email", Toast.LENGTH_SHORT).show()
                                                    resendCountdown = 60
                                                    canResend = false
                                                } catch (_: Exception) {}
                                            }
                                        }
                                    )
                                } else {
                                    Text(
                                        text = "Resend code in ${resendCountdown}s",
                                        style = AppTypography.bodySmall.copy(color = AppColors.TextHint)
                                    )
                                }
                            }
                        }
                    }

                    3 -> {
                        // -------------------------------------------------------------
                        // STEP 3: NEW PASSWORD & CONFIRM PASSWORD
                        // -------------------------------------------------------------
                        Column {
                            Text(
                                text = "Create New Password",
                                style = AppTypography.displayLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 28.sp,
                                    color = AppColors.TextPrimary
                                )
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "Your new password must be at least 6 characters long.",
                                style = AppTypography.bodyMedium.copy(
                                    color = AppColors.TextSecondary,
                                    lineHeight = 22.sp
                                )
                            )

                            Spacer(modifier = Modifier.height(36.dp))

                            // New Password Field
                            OutlinedTextField(
                                value = newPassword,
                                onValueChange = { newPassword = it },
                                label = { Text("New Password") },
                                placeholder = { Text("Enter new password") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = null,
                                        tint = AppColors.TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(
                                            imageVector = if (passwordVisible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                            contentDescription = "Toggle password visibility",
                                            tint = AppColors.TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = AppColors.InputBackground,
                                    unfocusedContainerColor = AppColors.InputBackground,
                                    focusedBorderColor = AppColors.Primary,
                                    unfocusedBorderColor = AppColors.BorderDefault
                                )
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // Confirm Password Field
                            OutlinedTextField(
                                value = confirmPassword,
                                onValueChange = { confirmPassword = it },
                                label = { Text("Confirm New Password") },
                                placeholder = { Text("Re-enter new password") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = null,
                                        tint = AppColors.TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                trailingIcon = {
                                    IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                                        Icon(
                                            imageVector = if (confirmPasswordVisible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                            contentDescription = "Toggle password visibility",
                                            tint = AppColors.TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = AppColors.InputBackground,
                                    unfocusedContainerColor = AppColors.InputBackground,
                                    focusedBorderColor = AppColors.Primary,
                                    unfocusedBorderColor = AppColors.BorderDefault
                                )
                            )

                            Spacer(modifier = Modifier.height(32.dp))

                            AppButton(
                                text = "Reset Password",
                                isLoading = loading,
                                onClick = {
                                    if (newPassword.isBlank()) {
                                        Toast.makeText(context, "Please enter a new password", Toast.LENGTH_SHORT).show()
                                        return@AppButton
                                    }
                                    if (newPassword.length < 6) {
                                        Toast.makeText(context, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
                                        return@AppButton
                                    }
                                    if (newPassword != confirmPassword) {
                                        Toast.makeText(context, "Passwords do not match", Toast.LENGTH_SHORT).show()
                                        return@AppButton
                                    }

                                    scope.launch {
                                        try {
                                            loading = true
                                            val req = ResetPasswordRequest(
                                                email = email.trim(),
                                                otp = otp.trim(),
                                                newPassword = newPassword
                                            )
                                            val res = RetrofitInstance.getApi(context).resetPassword(req)
                                            if (res.isSuccessful) {
                                                Toast.makeText(
                                                    context,
                                                    "Password reset successfully! Please sign in with your new password.",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                                onPasswordResetSuccess()
                                            } else {
                                                val err = res.errorBody()?.string() ?: ""
                                                Toast.makeText(context, "Failed to reset password: $err", Toast.LENGTH_SHORT).show()
                                            }
                                        } catch (e: Exception) {
                                            Log.e("RESET_PASSWORD", "Error resetting password", e)
                                            Toast.makeText(context, "Connection error: ${e.message}", Toast.LENGTH_SHORT).show()
                                        } finally {
                                            loading = false
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

