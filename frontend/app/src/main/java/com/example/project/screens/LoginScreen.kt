package com.example.project.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.project.components.AppButton
import com.example.project.components.AppOutlinedButton
import com.example.project.components.AppTextField
import com.example.project.components.FindItLogo
import com.example.project.model.LoginUiState
import com.example.project.ui.theme.AppColors
import com.example.project.ui.theme.AppTypography

@Composable
fun LoginScreen(
    uiState: LoginUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLogin: () -> Unit,
    onForgotPassword: () -> Unit,
    onNavigateToRegister: () -> Unit
) {
    var passwordVisible by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.White
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.Center
        ) {
            FindItLogo(
                isDark = false,
                showText = true,
                iconSize = 28.dp,
                textSize = 22.sp
            )

            Spacer(modifier = Modifier.height(36.dp))

            Text(
                text = "Welcome back",
                style = AppTypography.displayLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    color = AppColors.TextPrimary
                )
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Sign in to find or report items on your campus",
                style = AppTypography.bodyMedium.copy(color = AppColors.TextSecondary)
            )

            Spacer(modifier = Modifier.height(32.dp))

            AppTextField(
                value = uiState.email,
                onValueChange = onEmailChange,
                label = "",
                placeholder = "College Email",
                leadingIcon = {
                    Icon(Icons.Outlined.Mail, null, tint = AppColors.TextSecondary, modifier = Modifier.size(18.dp))
                },
                keyboardType = KeyboardType.Email,
                isError = uiState.emailError != null,
                errorMessage = uiState.emailError
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = uiState.password,
                onValueChange = onPasswordChange,
                placeholder = { Text("Password", style = AppTypography.bodyMedium.copy(color = AppColors.TextHint)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = uiState.passwordError != null,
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

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = "Forgot password?",
                    style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary, fontWeight = FontWeight.Medium),
                    modifier = Modifier.clickable { onForgotPassword() }.padding(vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            AppButton(
                text = "Sign In",
                isLoading = uiState.isLoading,
                onClick = onLogin
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = AppColors.BorderDefault)
                Text(
                    text = "or",
                    style = AppTypography.bodySmall.copy(color = AppColors.TextHint),
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = AppColors.BorderDefault)
            }

            Spacer(modifier = Modifier.height(24.dp))

            AppOutlinedButton(
                text = "Continue with Google",
                onClick = {}
            )

            Spacer(modifier = Modifier.height(32.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("New here? ", style = AppTypography.bodyMedium.copy(color = AppColors.TextSecondary))
                Text(
                    text = "Create an account",
                    style = AppTypography.bodyMedium.copy(color = AppColors.TextPrimary, fontWeight = FontWeight.Bold),
                    modifier = Modifier.clickable { onNavigateToRegister() }
                )
            }
        }
    }
}

@Preview
@Composable
fun LoginScreenPreview() {
    LoginScreen(
        uiState = LoginUiState(),
        onEmailChange = {},
        onPasswordChange = {},
        onLogin = {},
        onForgotPassword = {},
        onNavigateToRegister = {}
    )
}
