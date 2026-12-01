package com.example.project.profile

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.project.auth.ChangePasswordRequest
import com.example.project.components.AppButton
import com.example.project.network.RetrofitInstance
import com.example.project.network.TokenManager
import com.example.project.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangePasswordScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showCurrent by remember { mutableStateOf(false) }
    var showNew by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Change Password",
                        style = AppTypography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Text(
                text = "Keep your account secure by using a strong password with at least 6 characters.",
                style = AppTypography.bodyMedium.copy(color = AppColors.TextSecondary)
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Current Password
            PasswordField(
                value = currentPassword,
                onValueChange = { currentPassword = it },
                label = "Current Password",
                visible = showCurrent,
                onToggleVisibility = { showCurrent = !showCurrent }
            )

            Spacer(modifier = Modifier.height(18.dp))

            // New Password
            PasswordField(
                value = newPassword,
                onValueChange = { newPassword = it },
                label = "New Password",
                visible = showNew,
                onToggleVisibility = { showNew = !showNew }
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Confirm New Password
            PasswordField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                label = "Confirm New Password",
                visible = showConfirm,
                onToggleVisibility = { showConfirm = !showConfirm }
            )

            Spacer(modifier = Modifier.height(36.dp))

            AppButton(
                text = "Update Password",
                isLoading = loading,
                onClick = {
                    if (currentPassword.isBlank() || newPassword.isBlank() || confirmPassword.isBlank()) {
                        Toast.makeText(context, "Please fill in all fields", Toast.LENGTH_SHORT).show()
                        return@AppButton
                    }
                    if (newPassword != confirmPassword) {
                        Toast.makeText(context, "New passwords do not match", Toast.LENGTH_SHORT).show()
                        return@AppButton
                    }
                    if (newPassword.length < 6) {
                        Toast.makeText(context, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
                        return@AppButton
                    }

                    val userId = TokenManager.getUserId(context)
                    if (userId.isNullOrBlank()) {
                        Toast.makeText(context, "Session expired, please log in again", Toast.LENGTH_SHORT).show()
                        return@AppButton
                    }

                    scope.launch {
                        try {
                            loading = true
                            val req = ChangePasswordRequest(
                                userId = userId,
                                oldPassword = currentPassword,
                                newPassword = newPassword
                            )
                            val res = RetrofitInstance.getApi(context).changePassword(req)
                            if (res.isSuccessful) {
                                Toast.makeText(context, "Password updated successfully!", Toast.LENGTH_SHORT).show()
                                onBack()
                            } else {
                                val err = res.errorBody()?.string() ?: ""
                                val displayErr = if (err.contains("Old password incorrect", ignoreCase = true)) {
                                    "Current password is incorrect"
                                } else {
                                    "Failed to update password (${res.code()})"
                                }
                                Toast.makeText(context, displayErr, Toast.LENGTH_SHORT).show()
                            }
                        } catch (e: Exception) {
                            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                        } finally {
                            loading = false
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visible: Boolean,
    onToggleVisibility: () -> Unit
) {
    Column {
        Text(
            text = label,
            style = AppTypography.labelMedium.copy(fontWeight = FontWeight.Medium),
            modifier = Modifier.padding(bottom = 6.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text("••••••••", style = AppTypography.bodyMedium.copy(color = AppColors.TextHint)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            leadingIcon = {
                Icon(Icons.Outlined.Lock, null, tint = AppColors.TextSecondary, modifier = Modifier.size(18.dp))
            },
            trailingIcon = {
                IconButton(onClick = onToggleVisibility) {
                    Icon(
                        imageVector = if (visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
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
    }
}

