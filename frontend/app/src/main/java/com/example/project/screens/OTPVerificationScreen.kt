package com.example.project.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.project.components.AppButton
import com.example.project.model.OtpUiState
import com.example.project.ui.theme.AppColors
import com.example.project.ui.theme.AppTypography

@Composable
fun OTPVerificationScreen(
    uiState: OtpUiState,
    onOtpChange: (String) -> Unit,
    onVerify: () -> Unit,
    onResend: () -> Unit
) {
    var otp by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(24.dp)
    ) {
        Spacer(modifier = Modifier.height(48.dp))

        Text(
            text = "Verification",
            style = AppTypography.displayLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                color = AppColors.TextPrimary
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Enter the 6-digit verification code sent to\n${uiState.phoneDisplay}",
            style = AppTypography.bodyMedium.copy(color = AppColors.TextSecondary, lineHeight = 22.sp)
        )

        Spacer(modifier = Modifier.height(36.dp))

        // Visual boxes
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            for (i in 0 until 6) {
                val digit = if (i < otp.length) otp[i].toString() else ""
                val isFocused = otp.length == i
                Surface(
                    modifier = Modifier
                        .width(46.dp)
                        .height(54.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = AppColors.InputBackground,
                    border = androidx.compose.foundation.BorderStroke(
                        width = if (isFocused) 1.5.dp else 1.dp,
                        color = if (isFocused) AppColors.Primary else AppColors.BorderDefault
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = digit,
                            style = AppTypography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = AppColors.TextPrimary
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = otp,
            onValueChange = {
                if (it.length <= 6 && it.all { c -> c.isDigit() }) {
                    otp = it
                    onOtpChange(it)
                }
            },
            label = { Text("6-digit code") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = AppColors.InputBackground,
                unfocusedContainerColor = AppColors.InputBackground,
                focusedBorderColor = AppColors.Primary,
                unfocusedBorderColor = AppColors.BorderDefault
            )
        )

        if (uiState.isError) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = uiState.errorMessage,
                style = AppTypography.labelSmall.copy(color = AppColors.Error)
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        AppButton(
            text = "Verify Code",
            isLoading = uiState.isLoading,
            onClick = onVerify
        )

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (uiState.canResend) {
                Text(
                    text = "Didn't receive code? ",
                    style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary)
                )
                Text(
                    text = "Resend Code",
                    style = AppTypography.bodySmall.copy(color = AppColors.TextPrimary, fontWeight = FontWeight.Bold),
                    modifier = Modifier.clickable { onResend() }
                )
            } else {
                Text(
                    text = "Resend code in ${uiState.resendCountdown}s",
                    style = AppTypography.bodySmall.copy(color = AppColors.TextHint)
                )
            }
        }
    }
}

@Preview
@Composable
fun OTPVerificationScreenPreview() {
    OTPVerificationScreen(
        uiState = OtpUiState(phoneDisplay = "+91 98765 43210", isLoading = false, isError = false, errorMessage = "", canResend = true, resendCountdown = 0),
        onOtpChange = {},
        onVerify = {},
        onResend = {}
    )
}
