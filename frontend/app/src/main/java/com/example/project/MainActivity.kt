package com.example.project

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.project.admin.*
import com.example.project.auth.*
import com.example.project.chat.*
import com.example.project.claims.*
import com.example.project.components.map.initOsmConfiguration
import com.example.project.navigation.ScreenRoutes
import com.example.project.network.TokenManager
import com.example.project.notifications.*
import com.example.project.profile.*
import com.example.project.reports.*
import com.example.project.ui.theme.PROJECTTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initOsmConfiguration(this)
        setContent {
            PROJECTTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    AppNavigation()
                }
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val context = LocalContext.current

    NavHost(navController = navController, startDestination = ScreenRoutes.SPLASH) {
        // 1. Splash Screen (Mockup 1)
        composable(ScreenRoutes.SPLASH) {
            SplashScreen(
                onFinished = {
                    val token = TokenManager.getToken(context)
                    val role = TokenManager.getRole(context) ?: "USER"
                    val target = if (token != null) {
                        if (role == "ADMIN") ScreenRoutes.ADMIN_DASHBOARD else ScreenRoutes.HOME
                    } else {
                        ScreenRoutes.LOGIN
                    }
                    navController.navigate(target) {
                        popUpTo(ScreenRoutes.SPLASH) { inclusive = true }
                    }
                }
            )
        }

        // 2. Login Screen (Mockup 2)
        composable(ScreenRoutes.LOGIN) {
            LoginScreen(
                onLoginSuccess = {
                    val role = TokenManager.getRole(context) ?: "USER"
                    val target = if (role == "ADMIN") ScreenRoutes.ADMIN_DASHBOARD else ScreenRoutes.HOME
                    navController.navigate(target) {
                        popUpTo(ScreenRoutes.LOGIN) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(ScreenRoutes.REGISTER)
                },
                onNavigateToForgotPassword = {
                    navController.navigate(ScreenRoutes.FORGOT_PASSWORD)
                },
                onNavigateToOtp = { email ->
                    navController.navigate("${ScreenRoutes.OTP}/$email")
                }
            )
        }

        // Forgot / Reset Password Screen
        composable(ScreenRoutes.FORGOT_PASSWORD) {
            ResetPasswordScreen(
                onPasswordResetSuccess = {
                    navController.navigate(ScreenRoutes.LOGIN) {
                        popUpTo(ScreenRoutes.LOGIN) { inclusive = true }
                    }
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        // 3. Register Screen
        composable(ScreenRoutes.REGISTER) {
            RegisterScreen(
                onRegisterSuccess = { email ->
                    navController.navigate("${ScreenRoutes.OTP}/$email")
                },
                onNavigateToLogin = {
                    navController.navigate(ScreenRoutes.LOGIN) {
                        popUpTo(ScreenRoutes.REGISTER) { inclusive = true }
                    }
                }
            )
        }

        // 4. OTP Screen
        composable("${ScreenRoutes.OTP}/{email}") { backStackEntry ->
            val email = backStackEntry.arguments?.getString("email") ?: ""
            OtpScreen(
                email = email,
                onOtpVerified = {
                    navController.navigate(ScreenRoutes.LOGIN) {
                        popUpTo(ScreenRoutes.LOGIN) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        // 5. Main Screen with 5-item Bottom Bar (Mockups 3, 4, 8, 10)
        composable(ScreenRoutes.HOME) {
            MainTabScreen(
                onCreateReportClick = {
                    navController.navigate(ScreenRoutes.CREATE_REPORT)
                },
                onCreateLostClick = {
                    navController.navigate("${ScreenRoutes.CREATE_REPORT}?type=LOST")
                },
                onCreateFoundClick = {
                    navController.navigate("${ScreenRoutes.CREATE_REPORT}?type=FOUND")
                },
                onReportClick = { reportId ->
                    navController.navigate("${ScreenRoutes.REPORT_DETAILS}/$reportId")
                },
                onChatClick = { chatId ->
                    navController.navigate("${ScreenRoutes.INDIVIDUAL_CHAT}/$chatId")
                },
                onNearbyMapClick = {
                    navController.navigate(ScreenRoutes.NEARBY)
                },
                onNotificationClick = {
                    navController.navigate(ScreenRoutes.NOTIFICATIONS)
                },
                onAdminClick = {
                    navController.navigate(ScreenRoutes.ADMIN_DASHBOARD)
                },
                onNavigateToEditProfile = {
                    navController.navigate(ScreenRoutes.EDIT_PROFILE)
                },
                onNavigateToMyReports = {
                    navController.navigate(ScreenRoutes.MY_REPORTS)
                },
                onNavigateToMyClaims = {
                    navController.navigate(ScreenRoutes.MY_CLAIMS)
                },
                onNavigateToSavedItems = {
                    navController.navigate(ScreenRoutes.SAVED_ITEMS)
                },
                onNavigateToSupport = {
                    navController.navigate(ScreenRoutes.SUPPORT)
                },
                onChangePassword = {
                    navController.navigate(ScreenRoutes.CHANGE_PASSWORD)
                },
                onLogout = {
                    TokenManager.clear(context)
                    navController.navigate(ScreenRoutes.LOGIN) {
                    popUpTo(ScreenRoutes.HOME) { inclusive = true }
                    }
                }
            )
        }

        // 6. Create Report Screen (Mockup 6)
        composable(
            route = "${ScreenRoutes.CREATE_REPORT}?type={type}",
            arguments = listOf(
                navArgument("type") {
                    defaultValue = "LOST"
                    nullable = true
                }
            )
        ) { backStackEntry ->
            val typeParam = backStackEntry.arguments?.getString("type") ?: "LOST"
            val initialType = if (typeParam.equals("FOUND", ignoreCase = true)) ReportType.FOUND else ReportType.LOST
            CreateReportScreen(
                initialType = initialType,
                onBack = { navController.popBackStack() },
                onSuccess = {
                    navController.navigate(ScreenRoutes.HOME) {
                        popUpTo(ScreenRoutes.HOME) { inclusive = true }
                    }
                }
            )
        }

        composable(ScreenRoutes.CREATE_REPORT) {
            CreateReportScreen(
                initialType = ReportType.LOST,
                onBack = { navController.popBackStack() },
                onSuccess = {
                    navController.navigate(ScreenRoutes.HOME) {
                        popUpTo(ScreenRoutes.HOME) { inclusive = true }
                    }
                }
            )
        }

        // 7. Report Details Screen (Mockup 5)
        composable("${ScreenRoutes.REPORT_DETAILS}/{reportId}") { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: ""
            ReportDetailsScreen(
                reportId = reportId,
                onBack = { navController.popBackStack() },
                onContactClick = { conversationId ->
                    navController.navigate("${ScreenRoutes.INDIVIDUAL_CHAT}/$conversationId")
                },
                onClaimClick = { id ->
                    navController.navigate("${ScreenRoutes.CLAIM}/$id")
                },
                onNavigateToChats = {
                    navController.navigate(ScreenRoutes.CHAT)
                }
            )
        }

        // 8. Claim Screen
        composable("${ScreenRoutes.CLAIM}/{reportId}") { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: ""
            ClaimScreen(
                reportId = reportId,
                onBack = { navController.popBackStack() },
                onSuccess = {
                    navController.navigate("${ScreenRoutes.REPORT_DETAILS}/$reportId") {
                        popUpTo("${ScreenRoutes.REPORT_DETAILS}/$reportId") { inclusive = true }
                    }
                }
            )
        }

        // 9. Nearby Items (Mockup 7)
        composable(ScreenRoutes.NEARBY) {
            NearbyItemsScreen(
                onBack = { navController.popBackStack() },
                onReportClick = { reportId ->
                    navController.navigate("${ScreenRoutes.REPORT_DETAILS}/$reportId")
                }
            )
        }

        // 10. Individual Chat (Mockup 9)
        composable("${ScreenRoutes.INDIVIDUAL_CHAT}/{chatId}") { backStackEntry ->
            val chatId = backStackEntry.arguments?.getString("chatId") ?: ""
            IndividualChatScreen(
                chatId = chatId,
                onBack = { navController.popBackStack() }
            )
        }

        // 11. Admin Moderation Desk
        composable(ScreenRoutes.ADMIN_DASHBOARD) {
            AdminDashboardScreen(
                onLogout = {
                    TokenManager.clear(context)
                    navController.navigate(ScreenRoutes.LOGIN) {
                        popUpTo(ScreenRoutes.ADMIN_DASHBOARD) { inclusive = true }
                    }
                }
            )
        }

        // 12. Notifications Screen
        composable(ScreenRoutes.NOTIFICATIONS) {
            NotificationScreen(
                onBack = { navController.popBackStack() },
                onReportClick = { reportId ->
                    navController.navigate("${ScreenRoutes.REPORT_DETAILS}/$reportId")
                }
            )
        }

        // 13. History / Activity
        composable(ScreenRoutes.HISTORY) {
            HistoryScreen(
                onBack = { navController.popBackStack() },
                onReportClick = { reportId ->
                    navController.navigate("${ScreenRoutes.REPORT_DETAILS}/$reportId")
                }
            )
        }

        // 14. My Reports
        composable(ScreenRoutes.MY_REPORTS) {
            HistoryScreen(
                onBack = { navController.popBackStack() },
                onReportClick = { reportId ->
                    navController.navigate("${ScreenRoutes.REPORT_DETAILS}/$reportId")
                },
                onChatClick = { chatId ->
                    navController.navigate("${ScreenRoutes.INDIVIDUAL_CHAT}/$chatId")
                },
                initialTab = "My Reports"
            )
        }

        // 15. My Claims
        composable(ScreenRoutes.MY_CLAIMS) {
            HistoryScreen(
                onBack = { navController.popBackStack() },
                onReportClick = { reportId ->
                    navController.navigate("${ScreenRoutes.REPORT_DETAILS}/$reportId")
                },
                onChatClick = { chatId ->
                    navController.navigate("${ScreenRoutes.INDIVIDUAL_CHAT}/$chatId")
                },
                initialTab = "My Claims"
            )
        }

        // 16. Saved Items
        composable(ScreenRoutes.SAVED_ITEMS) {
            ItemsScreen(
                onReportClick = { reportId ->
                    navController.navigate("${ScreenRoutes.REPORT_DETAILS}/$reportId")
                }
            )
        }

        // 17. Edit Profile
        composable(ScreenRoutes.EDIT_PROFILE) {
            EditProfileScreen(
                onBack = { navController.popBackStack() },
                onSuccess = { navController.popBackStack() }
            )
        }

        // 18. Change Password
        composable(ScreenRoutes.CHANGE_PASSWORD) {
            ChangePasswordScreen(
                onBack = { navController.popBackStack() }
            )
        }

        // 19. Support / Help Desk
        composable(ScreenRoutes.SUPPORT) {
            SupportTicketsScreen(
                onBack = { navController.popBackStack() }
            )
        }

        // Legacy profile route compatibility
        composable("profile/{userId}") { backStackEntry ->
            val userId = backStackEntry.arguments?.getString("userId") ?: ""
            ProfileScreen(
                userId = userId,
                onBack = { navController.popBackStack() },
                onNavigateToEditProfile = { navController.navigate(ScreenRoutes.EDIT_PROFILE) },
                onNavigateToMyReports = { navController.navigate(ScreenRoutes.MY_REPORTS) },
                onNavigateToMyClaims = { navController.navigate(ScreenRoutes.MY_CLAIMS) },
                onNavigateToSavedItems = { navController.navigate(ScreenRoutes.SAVED_ITEMS) },
                onNavigateToNotifications = { navController.navigate(ScreenRoutes.NOTIFICATIONS) },
                onNavigateToSupport = { navController.navigate(ScreenRoutes.SUPPORT) },
                onChangePassword = { navController.navigate(ScreenRoutes.CHANGE_PASSWORD) },
                onLogout = {
                    TokenManager.clear(context)
                    navController.navigate(ScreenRoutes.LOGIN) {
                        popUpTo(ScreenRoutes.HOME) { inclusive = true }
                    }
                }
            )
        }
    }
}
