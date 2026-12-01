package com.example.project.auth

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.project.components.AppButton
import com.example.project.components.AppTextField
import com.example.project.components.FindItLogo
import com.example.project.network.RetrofitInstance
import com.example.project.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    onRegisterSuccess: (String) -> Unit,
    onNavigateToLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    fun validate(): Boolean {
        if (name.isBlank() || email.isBlank() || password.isBlank() || phone.isBlank() || location.isBlank()) {
            Toast.makeText(context, "All fields are required", Toast.LENGTH_SHORT).show()
            return false
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            Toast.makeText(context, "Please enter a valid email address", Toast.LENGTH_SHORT).show()
            return false
        }
        if (password.length < 6) {
            Toast.makeText(context, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { },
                navigationIcon = {
                    IconButton(onClick = onNavigateToLogin) {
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
        containerColor = BackgroundColor
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            FindItLogo(
                isDark = false,
                showText = true,
                iconSize = 28.dp,
                textSize = 22.sp
            )

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = "Create account",
                style = AppTypography.displayLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    color = AppColors.TextPrimary
                )
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Connect with students & staff across your campus",
                style = AppTypography.bodyMedium.copy(color = AppColors.TextSecondary)
            )

            Spacer(modifier = Modifier.height(30.dp))

            AppTextField(
                value = name,
                onValueChange = { name = it },
                label = "",
                placeholder = "Full Name",
                leadingIcon = {
                    Icon(Icons.Outlined.Person, null, tint = AppColors.TextSecondary, modifier = Modifier.size(18.dp))
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            AppTextField(
                value = email,
                onValueChange = { email = it },
                label = "",
                placeholder = "College Email",
                keyboardType = KeyboardType.Email,
                leadingIcon = {
                    Icon(Icons.Outlined.Mail, null, tint = AppColors.TextSecondary, modifier = Modifier.size(18.dp))
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Password with visibility toggle
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                placeholder = {
                    Text("Password (min 6 characters)", style = AppTypography.bodyMedium.copy(color = AppColors.TextHint))
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                leadingIcon = {
                    Icon(Icons.Outlined.Lock, null, tint = AppColors.TextSecondary, modifier = Modifier.size(18.dp))
                },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                            contentDescription = null,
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

            Spacer(modifier = Modifier.height(14.dp))

            AppTextField(
                value = phone,
                onValueChange = { phone = it },
                label = "",
                placeholder = "Phone Number",
                keyboardType = KeyboardType.Phone,
                leadingIcon = {
                    Icon(Icons.Outlined.Phone, null, tint = AppColors.TextSecondary, modifier = Modifier.size(18.dp))
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            AppTextField(
                value = location,
                onValueChange = { location = it },
                label = "",
                placeholder = "Department / Hostel Block",
                leadingIcon = {
                    Icon(Icons.Outlined.LocationOn, null, tint = AppColors.TextSecondary, modifier = Modifier.size(18.dp))
                }
            )

            Spacer(modifier = Modifier.height(32.dp))

            AppButton(
                text = "Create Account",
                isLoading = loading,
                onClick = {
                    if (!validate()) return@AppButton
                    scope.launch {
                        try {
                            loading = true
                            val req = RegisterRequest(
                                fullName = name.trim(),
                                email = email.trim(),
                                password = password,
                                phone = phone.trim(),
                                location = location.trim()
                            )
                            val res = RetrofitInstance.getApi(context).register(req)
                            if (res.isSuccessful) {
                                // Also send OTP
                                try {
                                    RetrofitInstance.getApi(context).sendOtp(SendOtpRequest(email.trim()))
                                } catch (_: Exception) {}
                                Toast.makeText(context, "Account created! Verification code sent.", Toast.LENGTH_LONG).show()
                                onRegisterSuccess(email.trim())
                            } else {
                                Toast.makeText(context, "Registration failed (${res.code()})", Toast.LENGTH_SHORT).show()
                            }
                        } catch (e: Exception) {
                            Log.e("APP_DEBUG", "Register error", e)
                            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                        } finally {
                            loading = false
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(28.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Already have an account? ",
                    style = AppTypography.bodyMedium.copy(color = AppColors.TextSecondary)
                )
                Text(
                    text = "Sign in",
                    style = AppTypography.bodyMedium.copy(
                        color = AppColors.TextPrimary,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.clickable { onNavigateToLogin() }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
