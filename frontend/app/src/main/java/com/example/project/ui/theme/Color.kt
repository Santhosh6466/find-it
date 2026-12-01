package com.example.project.ui.theme

import androidx.compose.ui.graphics.Color

object AppColors {
    // White foundation, peach surfaces, orange actions, charcoal typography.
    val Background = Color(0xFFFFFFFF)
    val SecondaryBackground = Color(0xFFFFF1E6)
    val Primary = Color(0xFFE04E0C)
    val Surface = Color(0xFFFFFFFF)           // Clean white card surfaces
    val TextPrimary = Color(0xFF1F1F1F)
    val TextSecondary = Color(0xFF1F1F1F).copy(alpha = 0.76f)
    val TextHint = Color(0xFF1F1F1F).copy(alpha = 0.65f)
    val BorderDefault = Color(0xFF1F1F1F).copy(alpha = 0.12f)
    val InputBackground = Color(0xFFFFFFFF)

    // Semantic Status Colors (Used only for meaningful statuses: FOUND, LOST, APPROVED, REJECTED)
    val Success = Color(0xFF16A34A)           // Success: #16A34A (Found / Approved)
    val SuccessBg = Color(0xFFDCFCE7)         // Soft green tint
    val Error = Color(0xFFDC2626)             // Error: #DC2626 (Lost / Rejected)
    val ErrorBg = Color(0xFFFEE2E2)           // Soft red tint
    val Warning = Color(0xFFD97706)           // Neutral warm amber (Under Review / Claimed)
    val WarningBg = Color(0xFFFEF3C7)         // Soft amber tint

    // Legacy status mappings for compatibility
    val StatusOpen = Success
    val StatusOpenBg = SuccessBg
    val StatusReview = Warning
    val StatusReviewBg = WarningBg
    val StatusClaimed = Warning
    val StatusClaimedBg = WarningBg
    val StatusReturned = Color(0xFF2563EB)
    val StatusReturnedBg = Color(0xFFEFF6FF)
    val StatusRejected = Error
    val StatusRejectedBg = ErrorBg

    // Secondary & Accent elements
    val Secondary = Color(0xFF1F1F1F)
    val PrimaryLight = Color(0xFFFF7A00)
    val PrimaryUltra = Color(0xFFFFF1E6)
}

// Top-level color constants for seamless access throughout all app modules
val PrimaryColor = AppColors.Primary
val SecondaryColor = AppColors.Secondary
val BackgroundColor = AppColors.Background
val SecondaryBackground = AppColors.SecondaryBackground
val SurfaceColor = AppColors.Surface
val TextPrimary = AppColors.TextPrimary
val TextSecondary = AppColors.TextSecondary
val TextMuted = AppColors.TextHint
val BorderColor = AppColors.BorderDefault
val InputBackground = AppColors.InputBackground

// Semantic statuses
val StatusOpen = AppColors.StatusOpen
val StatusClaimed = AppColors.StatusClaimed
val StatusReturned = AppColors.StatusReturned
val StatusUnderReview = AppColors.StatusReview
val StatusError = AppColors.Error
val StatusSuccess = AppColors.Success
val ErrorColor = AppColors.Error
val SuccessColor = AppColors.Success
val TertiaryColor = Color(0xFF525252)

val SoftSuccess = AppColors.SuccessBg
val SoftError = AppColors.ErrorBg
val SoftWarning = AppColors.WarningBg

val DangerGradient = listOf(AppColors.Error, AppColors.Error)
val SuccessGradient = listOf(AppColors.Success, AppColors.Success)

val SoftShadowColor = Color(0x0D000000) // Extremely subtle modern shadow (5% opacity)

// MD Theme compatibility
val md_theme_light_primaryContainer = AppColors.PrimaryUltra
val md_theme_light_secondaryContainer = AppColors.SecondaryBackground
val md_theme_light_onSecondaryContainer = AppColors.TextPrimary
