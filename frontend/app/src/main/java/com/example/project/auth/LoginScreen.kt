package com.example.project.auth

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.project.common.Constants
import com.example.project.components.AppButton
import com.example.project.components.AppOutlinedButton
import com.example.project.components.AppTextField
import com.example.project.components.FindItLogo
import com.example.project.network.RetrofitInstance
import com.example.project.network.TokenManager
import com.example.project.ui.theme.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onNavigateToForgotPassword: () -> Unit = {},
    onNavigateToOtp: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var showServerConfigDialog by remember { mutableStateOf(false) }
    var showConnectionErrorDialog by remember { mutableStateOf(false) }
    var failedServerUrl by remember { mutableStateOf("") }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    fun validate(): Boolean {
        var valid = true
        if (email.isBlank()) {
            emailError = "Please enter your college email"
            valid = false
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            emailError = "Please enter a valid email address"
            valid = false
        } else {
            emailError = null
        }

        if (password.isBlank()) {
            passwordError = "Please enter your password"
            valid = false
        } else {
            passwordError = null
        }
        return valid
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // -------------------------------------------------------------
            // 1. BRAND LOGO (Mockup 2: Top-left Find-It logo) + Server Config
            // -------------------------------------------------------------
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FindItLogo(
                    isDark = false,
                    showText = true,
                    iconSize = 28.dp,
                    textSize = 22.sp
                )
                IconButton(
                    onClick = { showServerConfigDialog = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Server Settings",
                        tint = AppColors.TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(44.dp))

            // -------------------------------------------------------------
            // 2. HEADER TEXT (Mockup 2)
            // -------------------------------------------------------------
            Text(
                text = "Welcome back.",
                style = AppTypography.displayLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    color = AppColors.TextPrimary
                )
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Sign in to browse campus reports and manage your items.",
                style = AppTypography.bodyMedium.copy(
                    color = AppColors.TextSecondary,
                    lineHeight = 20.sp
                )
            )

            Spacer(modifier = Modifier.height(36.dp))

            // -------------------------------------------------------------
            // 3. INPUT FIELDS (Mockup 2: College Email & Password)
            // -------------------------------------------------------------
            AppTextField(
                value = email,
                onValueChange = {
                    email = it
                    emailError = null
                },
                label = "",
                placeholder = "College Email",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Mail,
                        contentDescription = null,
                        tint = AppColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                keyboardType = KeyboardType.Email,
                isError = emailError != null,
                errorMessage = emailError
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Password with eye toggle
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        passwordError = null
                    },
                    placeholder = {
                        Text(
                            "Password",
                            style = AppTypography.bodyMedium.copy(color = AppColors.TextHint)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = passwordError != null,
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
                        unfocusedBorderColor = AppColors.BorderDefault,
                        errorBorderColor = AppColors.Error
                    )
                )

                if (passwordError != null) {
                    Text(
                        text = passwordError!!,
                        style = AppTypography.labelSmall.copy(color = AppColors.Error),
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Forgot password? right aligned (Mockup 2)
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = "Forgot password?",
                    style = AppTypography.bodySmall.copy(
                        color = AppColors.TextSecondary,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = Modifier
                        .clickable { onNavigateToForgotPassword() }
                        .padding(vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // -------------------------------------------------------------
            // 4. SIGN IN BUTTON (Mockup 2: Black Pill Button)
            // -------------------------------------------------------------
            AppButton(
                text = "Sign In",
                isLoading = loading,
                onClick = {
                    if (!validate()) return@AppButton
                    scope.launch {
                        try {
                            loading = true
                            val req = LoginRequest(email.trim(), password)
                            val res = RetrofitInstance.getApi(context).login(req)
                            if (res.isSuccessful && res.body() != null) {
                                val body = res.body()!!
                                TokenManager.saveToken(context, body.token)
                                TokenManager.saveUserId(context, body.userId)
                                TokenManager.saveRole(context, body.role)
                                Toast.makeText(context, "Welcome back!", Toast.LENGTH_SHORT).show()
                                onLoginSuccess()
                            } else {
                                val errorBodyStr = res.errorBody()?.string() ?: ""
                                val displayMsg = try {
                                    val json = org.json.JSONObject(errorBodyStr)
                                    json.optString("error", errorBodyStr)
                                } catch (_: Exception) {
                                    if (errorBodyStr.isNotBlank()) errorBodyStr else "Invalid credentials (${res.code()})"
                                }
                                Toast.makeText(context, displayMsg, Toast.LENGTH_LONG).show()
                                if (displayMsg.contains("verify", ignoreCase = true) && displayMsg.contains("OTP", ignoreCase = true)) {
                                    onNavigateToOtp(email.trim())
                                }
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.e("APP_DEBUG", "Login error", e)
                            val currentUrl = RetrofitInstance.getBaseUrl(context)
                            val isNetworkError = e is java.net.ConnectException || 
                                                 e is java.net.SocketTimeoutException || 
                                                 e is java.net.UnknownHostException ||
                                                 (e.message?.contains("failed to connect", ignoreCase = true) == true)
                            if (isNetworkError) {
                                failedServerUrl = currentUrl
                                showConnectionErrorDialog = true
                            } else {
                                Toast.makeText(context, "Login error: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        } finally {
                            loading = false
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // -------------------------------------------------------------
            // 5. "OR" DIVIDER (Mockup 2)
            // -------------------------------------------------------------
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = AppColors.BorderDefault,
                    thickness = 0.8.dp
                )
                Text(
                    text = "or",
                    style = AppTypography.bodySmall.copy(
                        color = AppColors.TextHint,
                        fontSize = 13.sp
                    ),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = AppColors.BorderDefault,
                    thickness = 0.8.dp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // -------------------------------------------------------------
            // 6. CONTINUE WITH GOOGLE (Mockup 2)
            // -------------------------------------------------------------
            AppOutlinedButton(
                text = "Continue with Google",
                onClick = {
                    Toast.makeText(context, "Google SSO verification", Toast.LENGTH_SHORT).show()
                }
            )

            Spacer(modifier = Modifier.height(36.dp))

            // -------------------------------------------------------------
            // 7. FOOTER LINK (Mockup 2: "New here? Create an account")
            // -------------------------------------------------------------
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "New here? ",
                    style = AppTypography.bodyMedium.copy(color = AppColors.TextSecondary)
                )
                Text(
                    text = "Create an account",
                    style = AppTypography.bodyMedium.copy(
                        color = AppColors.TextPrimary,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.clickable { onNavigateToRegister() }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showConnectionErrorDialog) {
        AlertDialog(
            onDismissRequest = { showConnectionErrorDialog = false },
            title = {
                Text(
                    "Connection Failed",
                    style = AppTypography.titleMedium.copy(fontWeight = FontWeight.Bold, color = AppColors.Error)
                )
            },
            text = {
                Column {
                    Text(
                        "Cannot connect to the backend server at:\n$failedServerUrl",
                        style = AppTypography.bodySmall.copy(color = AppColors.TextPrimary)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "Check that the backend is running and your phone and laptop are on the same Wi-Fi. The default address for this build is:\n${RetrofitInstance.getDefaultBaseUrl()}",
                        style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        RetrofitInstance.resetBaseUrl(context)
                        showConnectionErrorDialog = false
                        Toast.makeText(context, "Default address restored. Try signing in again.", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary)
                ) {
                    Text("Use Default Address", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showConnectionErrorDialog = false
                        showServerConfigDialog = true
                    }
                ) {
                    Text("Server Settings", color = AppColors.Primary)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp)
        )
    }

    if (showServerConfigDialog) {
        var serverInput by remember { mutableStateOf(RetrofitInstance.getBaseUrl(context)) }
        var testStatus by remember { mutableStateOf<String?>(null) }
        var isTesting by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showServerConfigDialog = false },
            title = {
                Text("Server Configuration", style = AppTypography.titleMedium.copy(fontWeight = FontWeight.Bold))
            },
            text = {
                Column {
                    Text(
                        "Set backend server URL. Ensure phone & PC are on the same Wi-Fi or Hotspot.",
                        style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = serverInput,
                        onValueChange = {
                            serverInput = it
                            testStatus = null
                        },
                        label = { Text("Server URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (testStatus != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = testStatus!!,
                            style = AppTypography.labelSmall.copy(
                                color = if (testStatus!!.startsWith("Connected")) Color(0xFF2E7D32) else AppColors.Error,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "Quick Presets:",
                        style = AppTypography.labelSmall.copy(color = AppColors.TextSecondary, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                serverInput = Constants.CURRENT_WIFI_URL
                                testStatus = null
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                        ) {
                            Text("Wi-Fi", style = AppTypography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = {
                                serverInput = RetrofitInstance.getDefaultBaseUrl()
                                testStatus = null
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                        ) {
                            Text("Default", style = AppTypography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = {
                                serverInput = Constants.EMULATOR_URL
                                testStatus = null
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                        ) {
                            Text("Emulator", style = AppTypography.labelSmall)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                isTesting = true
                                testStatus = "Testing connection..."
                                val reachable = RetrofitInstance.testServerConnection(serverInput)
                                testStatus = if (reachable) "Connected to Find-It" else "Cannot reach Find-It at $serverInput. Check the address and start the backend."
                                isTesting = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isTesting
                    ) {
                        Text(if (isTesting) "Testing..." else "Test Connection", style = AppTypography.labelSmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        try {
                            RetrofitInstance.setBaseUrl(context, serverInput)
                            Toast.makeText(context, "Server URL updated", Toast.LENGTH_SHORT).show()
                            showServerConfigDialog = false
                        } catch (e: IllegalArgumentException) {
                            testStatus = e.message
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary)
                ) {
                    Text("Save", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showServerConfigDialog = false }) {
                    Text("Cancel", color = AppColors.TextSecondary)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp)
        )
    }
}
