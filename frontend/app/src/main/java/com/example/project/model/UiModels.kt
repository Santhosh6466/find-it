package com.example.project.model

data class ReportUiModel(
    val id: String,
    val title: String,
    val category: String,
    val location: String,
    val date: String,
    val type: ReportTypeUi,
    val status: ReportStatusUi,
    val imageUrl: String?,
    val uploaderName: String,
    val uploaderInitial: String,
    val description: String
)

data class NotificationUiModel(
    val id: String,
    val title: String,
    val message: String,
    val type: NotificationTypeUi,
    val isRead: Boolean,
    val date: String,
    val contactInfo: ContactInfoUi?
)

data class ContactInfoUi(
    val name: String,
    val phone: String,
    val location: String,
    val initial: String
)

data class ClaimUiModel(
    val id: String,
    val proofImageUrl: String?,
    val proofDescription: String,
    val secretIdentifier: String,
    val claimantName: String,
    val claimantInitial: String,
    val status: ClaimStatusUi
)

data class AdminReviewUiModel(
    val claimId: String,
    val report: ReportUiModel,
    val claim: ClaimUiModel,
    val pendingCount: Int
)

data class UserProfileUiModel(
    val name: String,
    val initial: String,
    val email: String,
    val phone: String,
    val location: String,
    val isVerified: Boolean,
    val profileImageUrl: String?,
    val totalReports: Int,
    val returnedCount: Int,
    val pendingCount: Int
)

data class OtpUiState(
    val phoneDisplay: String = "",
    val isLoading: Boolean = false,
    val isError: Boolean = false,
    val errorMessage: String = "",
    val canResend: Boolean = true,
    val resendCountdown: Int = 0
)

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val emailError: String? = null,
    val passwordError: String? = null,
    val generalError: String? = null
)

data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val nameError: String? = null,
    val emailError: String? = null,
    val phoneError: String? = null,
    val passwordError: String? = null,
    val passwordStrength: Int = 0,
    val generalError: String? = null
)

data class CreateReportUiState(
    val title: String = "",
    val description: String = "",
    val location: String = "",
    val date: String = "",
    val imageUrl: String? = null,
    val uploadedImageUrl: String? = null,
    val isLoading: Boolean = false,
    val isUploading: Boolean = false,
    val titleError: String? = null,
    val categoryError: String? = null,
    val locationError: String? = null,
    val dateError: String? = null,
    val descriptionError: String? = null,
    val generalError: String? = null
)

data class ClaimFormUiState(
    val proofDescription: String = "",
    val secretIdentifier: String = "",
    val proofImageUrl: String? = null,
    val uploadedProofUrl: String? = null,
    val isLoading: Boolean = false,
    val isUploading: Boolean = false,
    val descriptionError: String? = null,
    val generalError: String? = null
)

enum class ReportTypeUi { LOST, FOUND }

enum class ReportStatusUi {
    OPEN,
    UNDER_REVIEW,
    CLAIMED,
    RETURNED,
    REJECTED
}

enum class NotificationTypeUi {
    CLAIM_APPROVED,
    CLAIM_REJECTED,
    UNDER_REVIEW,
    NEARBY_REPORT,
    CLAIM_RECEIVED
}

enum class ClaimStatusUi { PENDING, APPROVED, REJECTED }

val reportCategories = listOf(
    "Electronics", "Documents", "Bags & Luggage",
    "Keys", "Jewellery", "Pets", "Wallet", "Other"
)

val homeFilterChips = listOf(
    "All", "Lost", "Found", "Electronics",
    "Documents", "Pets", "Jewellery", "Keys"
)

data class ProgressStepUi(
    val label: String,
    val date: String,
    val state: StepState
)

enum class StepState { DONE, ACTIVE, PENDING }
