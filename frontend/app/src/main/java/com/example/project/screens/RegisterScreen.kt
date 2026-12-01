package com.example.project.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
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
import com.example.project.components.AppTextField
import com.example.project.components.FindItLogo
import com.example.project.model.RegisterUiState
import com.example.project.ui.theme.AppColors
import com.example.project.ui.theme.AppTypography

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    uiState: RegisterUiState,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onRegister: () -> Unit,
    onBack: () -> Unit
) {
    var passwordVisible by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { },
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
        containerColor = Color.White
    ) { padding ->
        Column(
            modifier = Modifier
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

            Spacer(modifier = Modifier.height(28.dp))

            AppTextField(
                value = uiState.name,
                onValueChange = onNameChange,
                label = "",
                placeholder = "Full Name",
                leadingIcon = {
                    Icon(Icons.Outlined.Person, null, tint = AppColors.TextSecondary, modifier = Modifier.size(18.dp))
                },
                isError = uiState.nameError != null,
                errorMessage = uiState.nameError
            )

            Spacer(modifier = Modifier.height(14.dp))

            AppTextField(
                value = uiState.email,
                onValueChange = onEmailChange,
                label = "",
                placeholder = "College Email",
                keyboardType = KeyboardType.Email,
                leadingIcon = {
                    Icon(Icons.Outlined.Mail, null, tint = AppColors.TextSecondary, modifier = Modifier.size(18.dp))
                },
                isError = uiState.emailError != null,
                errorMessage = uiState.emailError
            )

            Spacer(modifier = Modifier.height(14.dp))

            AppTextField(
                value = uiState.phone,
                onValueChange = onPhoneChange,
                label = "",
                placeholder = "Phone Number",
                keyboardType = KeyboardType.Phone,
                leadingIcon = {
                    Icon(Icons.Outlined.Phone, null, tint = AppColors.TextSecondary, modifier = Modifier.size(18.dp))
                },
                isError = uiState.phoneError != null,
                errorMessage = uiState.phoneError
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

            Spacer(modifier = Modifier.height(32.dp))

            AppButton(
                text = "Create Account",
                isLoading = uiState.isLoading,
                onClick = onRegister
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Already have an account? ", style = AppTypography.bodyMedium.copy(color = AppColors.TextSecondary))
                Text(
                    text = "Sign in",
                    style = AppTypography.bodyMedium.copy(color = AppColors.TextPrimary, fontWeight = FontWeight.Bold),
                    modifier = Modifier.clickable { onBack() }
                )
            }
        }
    }
}

@Preview
@Composable
fun RegisterScreenPreview() {
    RegisterScreen(
        uiState = RegisterUiState(),
        onNameChange = {},
        onEmailChange = {},
        onPhoneChange = {},
        onPasswordChange = {},
        onRegister = {},
        onBack = {}
    )
}
