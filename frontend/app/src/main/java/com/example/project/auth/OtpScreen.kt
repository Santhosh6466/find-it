package com.example.project.auth

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.project.components.AppButton
import com.example.project.network.RetrofitInstance
import com.example.project.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OtpScreen(
    email: String,
    onOtpVerified: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var otp by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var resendCountdown by remember { mutableStateOf(45) }
    var canResend by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        while (resendCountdown > 0) {
            delay(1000)
            resendCountdown--
        }
        canResend = true
    }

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
        containerColor = BackgroundColor
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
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
                text = "We've sent a 6-digit verification code to:\n$email",
                style = AppTypography.bodyMedium.copy(
                    color = AppColors.TextSecondary,
                    lineHeight = 22.sp
                )
            )

            Spacer(modifier = Modifier.height(36.dp))

            // 6-digit visual boxes representation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (i in 0 until 6) {
                    val char = if (i < otp.length) otp[i].toString() else ""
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
                                text = char,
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

            // Invisible text input overlaid or single line numeric field
            OutlinedTextField(
                value = otp,
                onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) otp = it },
                label = { Text("Enter 6-digit code") },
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

            Spacer(modifier = Modifier.height(28.dp))

            AppButton(
                text = "Verify Code",
                isLoading = loading,
                onClick = {
                    if (otp.length != 6) {
                        Toast.makeText(context, "Please enter all 6 digits", Toast.LENGTH_SHORT).show()
                        return@AppButton
                    }
                    scope.launch {
                        try {
                            loading = true
                            val req = VerifyOtpRequest(email, otp)
                            val res = RetrofitInstance.getApi(context).verifyOtp(req)
                            if (res.isSuccessful) {
                                Toast.makeText(context, "Email verified successfully!", Toast.LENGTH_SHORT).show()
                                onOtpVerified()
                            } else {
                                Toast.makeText(context, "Invalid or expired code", Toast.LENGTH_SHORT).show()
                            }
                        } catch (e: Exception) {
                            Log.e("APP_DEBUG", "VerifyOtp error", e)
                            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                        } finally {
                            loading = false
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Resend link with countdown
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
                                    RetrofitInstance.getApi(context).sendOtp(SendOtpRequest(email))
                                    Toast.makeText(context, "Code resent!", Toast.LENGTH_SHORT).show()
                                    resendCountdown = 45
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
}
