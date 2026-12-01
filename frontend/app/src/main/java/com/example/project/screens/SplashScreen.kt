package com.example.project.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.project.components.FindItLogo
import com.example.project.ui.theme.AppTypography
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(2200)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F0F))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val wavePath = Path().apply {
                moveTo(0f, h * 0.15f)
                cubicTo(w * 0.35f, h * 0.05f, w * 0.6f, h * 0.35f, w, h * 0.2f)
                lineTo(w, 0f)
                lineTo(0f, 0f)
                close()
            }
            drawPath(
                path = wavePath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0x1AFFFFFF), Color.Transparent)
                )
            )

            val wavePath2 = Path().apply {
                moveTo(0f, h * 0.75f)
                cubicTo(w * 0.4f, h * 0.6f, w * 0.7f, h * 0.9f, w, h * 0.8f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = wavePath2,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0x14FFFFFF))
                )
            )
        }

        // Center Content
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FindItLogo(
                isDark = true,
                showText = false,
                iconSize = 56.dp
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Find-It",
                style = AppTypography.displayLarge.copy(
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Campus Lost & Found",
                style = AppTypography.bodyMedium.copy(
                    color = Color(0xFFA3A3A3),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal
                )
            )
        }

        // Animated Dash Indicator at Bottom
        val infiniteTransition = rememberInfiniteTransition(label = "splash")
        val progress by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "progress"
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 60.dp)
                .width(64.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFF262626))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(28.dp)
                    .offset(x = (progress * 36).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White)
            )
        }
    }
}

@Preview
@Composable
fun SplashScreenPreview() {
    SplashScreen {}
}
