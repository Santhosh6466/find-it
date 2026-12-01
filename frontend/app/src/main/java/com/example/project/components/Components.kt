package com.example.project.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.project.model.*
import com.example.project.ui.theme.*

// -------------------------------------------------------------
// FIND-IT BRANDING LOGO COMPONENT
// -------------------------------------------------------------
@Composable
fun FindItLogo(
    modifier: Modifier = Modifier,
    isDark: Boolean = false,
    showText: Boolean = true,
    iconSize: Dp = 28.dp,
    textSize: TextUnit = 22.sp
) {
    val tintColor = if (isDark) Color.White else PrimaryColor
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Find-It Stylized Location Pin with Inner Ring
        Canvas(modifier = Modifier.size(iconSize)) {
            val w = size.width
            val h = size.height
            val strokeW = w * 0.16f
            
            // Outer loop
            val headRadius = w * 0.38f
            val center = Offset(w / 2f, headRadius + strokeW / 2f)
            
            val path = Path().apply {
                // Circle top
                addArc(
                    oval = androidx.compose.ui.geometry.Rect(
                        left = center.x - headRadius,
                        top = center.y - headRadius,
                        right = center.x + headRadius,
                        bottom = center.y + headRadius
                    ),
                    startAngleDegrees = -180f,
                    sweepAngleDegrees = 180f
                )
                // Down to bottom point
                lineTo(w / 2f, h)
                close()
            }
            drawPath(path = path, color = tintColor)

            // Inner cutout ring
            drawCircle(
                color = if (isDark) AppColors.Secondary else Color.White,
                radius = headRadius * 0.44f,
                center = center
            )
        }

        if (showText) {
            Text(
                text = "Find-It",
                style = AppTypography.headlineMedium.copy(
                    fontSize = textSize,
                    fontWeight = FontWeight.Bold,
                    color = tintColor
                )
            )
        }
    }
}

// -------------------------------------------------------------
// STATUS CHIP / BADGE (Strict semantic colors: LOST / FOUND / etc.)
// -------------------------------------------------------------
@Composable
fun StatusChip(status: ReportStatusUi, modifier: Modifier = Modifier) {
    val (bgColor, contentColor) = when (status) {
        ReportStatusUi.OPEN -> AppColors.SuccessBg to AppColors.Success
        ReportStatusUi.UNDER_REVIEW -> AppColors.WarningBg to AppColors.Warning
        ReportStatusUi.CLAIMED -> AppColors.WarningBg to AppColors.Warning
        ReportStatusUi.RETURNED -> Color(0xFFEFF6FF) to Color(0xFF2563EB)
        ReportStatusUi.REJECTED -> AppColors.ErrorBg to AppColors.Error
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bgColor
    ) {
        Text(
            text = status.name.replace("_", " ").lowercase()
                .replaceFirstChar { it.uppercase() },
            style = AppTypography.labelSmall.copy(
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            ),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun StatusBadge(
    status: String,
    modifier: Modifier = Modifier
) {
    val upper = status.uppercase()
    val isLost = upper == "LOST" || upper.contains("LOST")
    val isFound = upper == "FOUND" || upper.contains("FOUND")
    val isApproved = upper == "APPROVED" || upper == "CLAIMED" || upper == "RETURNED"

    val (bg, textColor) = when {
        isLost -> AppColors.ErrorBg to AppColors.Error
        isFound -> AppColors.SuccessBg to AppColors.Success
        isApproved -> Color(0xFFEFF6FF) to Color(0xFF2563EB)
        else -> Color(0xFFF5F5F5) to AppColors.TextSecondary
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = if (isLost) "Lost" else if (isFound) "Found" else status,
            style = AppTypography.labelSmall.copy(
                color = textColor,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            ),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun TypeChip(type: ReportTypeUi, modifier: Modifier = Modifier) {
    val (bgColor, contentColor) = when (type) {
        ReportTypeUi.LOST -> AppColors.ErrorBg to AppColors.Error
        ReportTypeUi.FOUND -> AppColors.SuccessBg to AppColors.Success
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bgColor
    ) {
        Text(
            text = if (type == ReportTypeUi.LOST) "Lost" else "Found",
            style = AppTypography.labelSmall.copy(
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            ),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

// -------------------------------------------------------------
// TEXT FIELDS (Monochrome #FAFAFA, #E5E5E5 border, 12-14dp radius)
// -------------------------------------------------------------
@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    errorMessage: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {},
    trailingIcon: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    maxLines: Int = 1,
    minLines: Int = 1,
    readOnly: Boolean = false
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                style = AppTypography.labelMedium.copy(
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.Medium
                ),
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    placeholder,
                    style = AppTypography.bodyMedium.copy(color = AppColors.TextHint)
                )
            },
            modifier = Modifier.fillMaxWidth(),
            isError = isError,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
            keyboardActions = KeyboardActions(onAny = { onImeAction() }),
            trailingIcon = trailingIcon,
            leadingIcon = leadingIcon,
            maxLines = maxLines,
            minLines = minLines,
            readOnly = readOnly,
            textStyle = AppTypography.bodyMedium.copy(color = AppColors.TextPrimary),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = AppColors.InputBackground,
                unfocusedContainerColor = AppColors.InputBackground,
                disabledContainerColor = AppColors.InputBackground,
                focusedBorderColor = AppColors.Primary,
                unfocusedBorderColor = AppColors.BorderDefault,
                errorBorderColor = AppColors.Error,
                cursorColor = AppColors.Primary
            )
        )
        if (isError && errorMessage != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = AppColors.Error,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = errorMessage,
                    style = AppTypography.labelSmall.copy(color = AppColors.Error)
                )
            }
        }
    }
}

// -------------------------------------------------------------
// BUTTONS (Consistent 52dp height, Semibold typography, monochrome)
// -------------------------------------------------------------
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    enabled: Boolean = true,
    containerColor: Color = AppColors.PrimaryLight,
    contentColor: Color = AppColors.TextPrimary,
    icon: ImageVector? = null,
    shape: RoundedCornerShape = RoundedCornerShape(14.dp)
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = Color(0xFFF0F0F0),
            disabledContentColor = AppColors.TextHint
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = contentColor,
                strokeWidth = 2.dp
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = AppTypography.labelLarge.copy(
                        color = contentColor,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }
    }
}

@Composable
fun AppOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    borderColor: Color = AppColors.BorderDefault,
    contentColor: Color = AppColors.TextPrimary,
    icon: ImageVector? = null,
    shape: RoundedCornerShape = RoundedCornerShape(14.dp)
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = shape,
        border = BorderStroke(1.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.White,
            contentColor = contentColor
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = contentColor)
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = AppTypography.labelLarge.copy(
                    color = contentColor,
                    fontWeight = FontWeight.SemiBold
                )
            )
        }
    }
}

// -------------------------------------------------------------
// SEARCH BAR (Mockup 3 & 4)
// -------------------------------------------------------------
@Composable
fun FindItSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search lost or found items",
    onSearch: () -> Unit = {}
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AppColors.BorderDefault)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search",
                tint = AppColors.TextHint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = AppTypography.bodyMedium.copy(color = AppColors.TextHint)
                    )
                }
                androidx.compose.foundation.text.BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = AppTypography.bodyMedium.copy(color = AppColors.TextPrimary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear",
                        tint = AppColors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// ACTION CARDS (Mockup 3: Report Lost Item [Dark], Report Found Item [Light])
// -------------------------------------------------------------
@Composable
fun FindItActionCard(
    title: String,
    isDark: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isDark) AppColors.Secondary else Color.White
    val contentColor = if (isDark) Color.White else AppColors.TextPrimary
    val iconBoxBg = if (isDark) Color.White.copy(alpha = 0.12f) else AppColors.PrimaryUltra
    val borderColor = if (isDark) Color.Transparent else AppColors.BorderDefault

    Surface(
        modifier = modifier
            .height(120.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = iconBoxBg,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isDark) AppColors.PrimaryLight else AppColors.Primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = AppTypography.titleSmall.copy(
                        color = contentColor,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 20.sp
                    ),
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// -------------------------------------------------------------
// ITEM ROW COMPONENT (Mockup 4: Items listing screen)
// -------------------------------------------------------------
@Composable
fun FindItItemRow(
    title: String,
    status: String,
    location: String,
    timeAgo: String,
    imageUrl: String?,
    isFavorite: Boolean = false,
    onFavoriteToggle: (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AppColors.BorderDefault)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Square rounded image thumbnail
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(AppColors.SecondaryBackground),
                contentAlignment = Alignment.Center
            ) {
                if (!imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Inventory2,
                        contentDescription = null,
                        tint = AppColors.TextHint,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Details
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = AppTypography.titleSmall.copy(
                        color = AppColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                StatusBadge(status = status)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = AppColors.TextSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = location,
                        style = AppTypography.bodySmall.copy(
                            color = AppColors.TextSecondary,
                            fontSize = 12.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = AppColors.TextHint,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = formatReportDate(timeAgo),
                        style = AppTypography.bodySmall.copy(
                            color = AppColors.TextHint,
                            fontSize = 12.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Show a save action only when the screen provides one.
            if (onFavoriteToggle != null) {
            IconButton(
                onClick = onFavoriteToggle,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) AppColors.Error else AppColors.TextHint,
                    modifier = Modifier.size(20.dp)
                )
            }
            } else {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null,
                    tint = AppColors.Primary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

// -------------------------------------------------------------
// RECENT ITEM CARD (Mockup 3: Horizontal scroll on Home screen)
// -------------------------------------------------------------
@Composable
fun FindItRecentCard(
    title: String,
    status: String,
    timeAgo: String,
    imageUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLost = status.uppercase() == "LOST" || status.uppercase().contains("LOST")
    val statusColor = if (isLost) AppColors.Error else AppColors.Success

    Surface(
        modifier = modifier
            .width(136.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AppColors.BorderDefault)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(AppColors.SecondaryBackground),
                contentAlignment = Alignment.Center
            ) {
                if (!imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Inventory2,
                        contentDescription = null,
                        tint = AppColors.TextHint,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = title,
                style = AppTypography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.TextPrimary
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isLost) "Lost" else "Found",
                    style = AppTypography.labelSmall.copy(
                        color = statusColor,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp
                    )
                )
                Text(
                    text = " • $timeAgo",
                    style = AppTypography.labelSmall.copy(
                        color = AppColors.TextHint,
                        fontSize = 11.sp
                    )
                )
            }
        }
    }
}

// -------------------------------------------------------------
// FILTER CHIP ROW (Mockup 4: "All", "Lost", "Found")
// -------------------------------------------------------------
@Composable
fun FilterChipRow(
    chips: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        chips.forEach { chip ->
            val isSelected = chip.equals(selected, ignoreCase = true)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isSelected) AppColors.PrimaryLight else Color.White,
                border = BorderStroke(1.dp, if (isSelected) AppColors.Primary else AppColors.BorderDefault),
                modifier = Modifier.clickable { onSelect(chip) }
            ) {
                Text(
                    text = chip,
                    style = AppTypography.labelMedium.copy(
                        color = AppColors.TextPrimary,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }
        }
    }
}

// -------------------------------------------------------------
// SEGMENTED TOGGLE (Mockup 6: Lost Item vs Found Item)
// -------------------------------------------------------------
@Composable
fun SegmentedToggle(
    leftLabel: String,
    rightLabel: String,
    isLeftSelected: Boolean,
    onLeftSelect: () -> Unit,
    onRightSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = RoundedCornerShape(24.dp),
        color = AppColors.SecondaryBackground,
        border = BorderStroke(1.dp, AppColors.BorderDefault)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable { onLeftSelect() },
                shape = RoundedCornerShape(20.dp),
                color = if (isLeftSelected) AppColors.Primary else Color.Transparent
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = leftLabel,
                        style = AppTypography.labelMedium.copy(
                            color = if (isLeftSelected) Color.White else AppColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable { onRightSelect() },
                shape = RoundedCornerShape(20.dp),
                color = if (!isLeftSelected) AppColors.Primary else Color.Transparent
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = rightLabel,
                        style = AppTypography.labelMedium.copy(
                            color = if (!isLeftSelected) Color.White else AppColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// MONOCHROME VECTOR MAP PREVIEW (Mockup 7)
// -------------------------------------------------------------
@Composable
fun FindItMapPreview(
    modifier: Modifier = Modifier,
    pinsCount: Int = 4,
    onExpand: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, AppColors.BorderDefault, RoundedCornerShape(16.dp))
            .background(Color(0xFFEBEBEB))
    ) {
        // Minimalist vector road grid
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Background tiles
            drawRect(Color(0xFFF3F3F3))

            // Main roads
            val roadColor = Color.White
            drawLine(roadColor, Offset(0f, h * 0.45f), Offset(w, h * 0.45f), strokeWidth = 26f)
            drawLine(roadColor, Offset(w * 0.4f, 0f), Offset(w * 0.4f, h), strokeWidth = 22f)
            drawLine(roadColor, Offset(w * 0.75f, 0f), Offset(w * 0.75f, h), strokeWidth = 16f)
            drawLine(roadColor, Offset(0f, h * 0.18f), Offset(w, h * 0.75f), strokeWidth = 18f)

            // Campus boundary / radius circle
            val centerLoc = Offset(w * 0.4f, h * 0.45f)
            drawCircle(
                color = Color(0x26171717),
                radius = 70f,
                center = centerLoc
            )
            drawCircle(
                color = Color.White,
                radius = 10f,
                center = centerLoc
            )
            drawCircle(
                color = Color(0xFF171717),
                radius = 6f,
                center = centerLoc
            )

            // Sample item pins
            val pinOffsets = listOf(
                Offset(w * 0.22f, h * 0.28f),
                Offset(w * 0.7f, h * 0.32f),
                Offset(w * 0.35f, h * 0.8f),
                Offset(w * 0.82f, h * 0.65f)
            )

            for (i in 0 until minOf(pinsCount, pinOffsets.size)) {
                val p = pinOffsets[i]
                drawCircle(color = Color(0xFF171717), radius = 10f, center = p)
                drawCircle(color = Color.White, radius = 4f, center = p)
            }
        }

        // Expand Button on Top Right
        IconButton(
            onClick = onExpand,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .size(34.dp)
                .background(Color.White, CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.Fullscreen,
                contentDescription = "Expand Map",
                tint = AppColors.TextPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

// -------------------------------------------------------------
// USER AVATAR & PROFILES
// -------------------------------------------------------------
@Composable
fun UserAvatar(
    initial: String,
    size: Dp = 40.dp,
    imageUrl: String? = null,
    fontSize: TextUnit = 15.sp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(AppColors.SecondaryBackground)
            .border(1.dp, AppColors.BorderDefault, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initial.take(1).uppercase(),
                style = AppTypography.titleMedium.copy(
                    color = AppColors.TextPrimary,
                    fontSize = fontSize,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

// -------------------------------------------------------------
// REPORT CARD (Model adapter for legacy screens)
// -------------------------------------------------------------
@Composable
fun ReportCard(
    report: ReportUiModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FindItItemRow(
        title = report.title,
        status = report.type.name,
        location = report.location,
        timeAgo = report.date,
        imageUrl = report.imageUrl,
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
fun HistoryCard(
    report: ReportUiModel,
    modifier: Modifier = Modifier
) {
    FindItItemRow(
        title = report.title,
        status = report.status.name,
        location = report.location,
        timeAgo = report.date,
        imageUrl = report.imageUrl,
        onClick = {},
        modifier = modifier
    )
}

@Composable
fun ImageUploadZone(
    imageUrl: String?,
    isUploading: Boolean,
    onPickImage: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = AppColors.Primary,
    label: String = "Upload item photo",
    subLabel: String = "Camera or Gallery"
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp)
            .clickable(onClick = onPickImage),
        shape = RoundedCornerShape(14.dp),
        color = AppColors.InputBackground,
        border = BorderStroke(1.dp, AppColors.BorderDefault)
    ) {
        if (isUploading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AppColors.Primary, strokeWidth = 2.dp)
            }
        } else if (!imageUrl.isNullOrBlank()) {
            Box(Modifier.fillMaxSize()) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Black.copy(alpha = 0.6f)
                ) {
                    Text(
                        "Change photo",
                        color = Color.White,
                        style = AppTypography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(1.dp, AppColors.BorderDefault),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = null,
                            tint = AppColors.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(label, style = AppTypography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                Text(subLabel, style = AppTypography.bodySmall.copy(color = AppColors.TextHint))
            }
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = AppColors.SecondaryBackground,
            border = BorderStroke(1.dp, AppColors.BorderDefault),
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AppColors.TextSecondary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = AppTypography.titleMedium.copy(
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = description,
            style = AppTypography.bodyMedium.copy(color = AppColors.TextSecondary),
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(20.dp))
            AppButton(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = AppTypography.titleMedium.copy(
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
        )
        if (actionText != null && onAction != null) {
            Text(
                text = actionText,
                style = AppTypography.labelMedium.copy(
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold
                ),
                modifier = Modifier.clickable { onAction() }
            )
        }
    }
}

@Composable
fun AppSnackbarHost(hostState: SnackbarHostState) {
    SnackbarHost(hostState) { data ->
        Surface(
            modifier = Modifier.padding(16.dp),
            color = AppColors.Primary,
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                data.visuals.message,
                color = Color.White,
                style = AppTypography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
fun CategoryGrid(
    categories: List<String>,
    selected: String?,
    onSelect: (String) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.heightIn(max = 240.dp)
    ) {
        items(categories) { cat ->
            val isSelected = cat == selected
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(cat) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) AppColors.Primary else Color.White,
                border = BorderStroke(1.dp, if (isSelected) AppColors.Primary else AppColors.BorderDefault)
            ) {
                Text(
                    text = cat,
                    style = AppTypography.labelMedium.copy(
                        color = if (isSelected) Color.White else AppColors.TextPrimary,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = Modifier.padding(14.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun VerificationProgressTracker(steps: List<ProgressStepUi>) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        steps.forEachIndexed { index, step ->
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val circleColor = when (step.state) {
                        StepState.DONE -> AppColors.Success
                        StepState.ACTIVE -> AppColors.Primary
                        StepState.PENDING -> AppColors.BorderDefault
                    }
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(circleColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (step.state == StepState.DONE) {
                            Text("✓", color = Color.White, fontSize = 12.sp)
                        } else if (step.state == StepState.PENDING) {
                            Text("${index + 1}", color = AppColors.TextSecondary, fontSize = 10.sp)
                        }
                    }
                    if (index < steps.size - 1) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(32.dp)
                                .background(if (step.state == StepState.DONE) AppColors.Success else AppColors.BorderDefault)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.padding(bottom = if (index < steps.size - 1) 24.dp else 0.dp)) {
                    Text(
                        text = step.label,
                        style = AppTypography.titleMedium.copy(
                            color = if (step.state == StepState.PENDING) AppColors.TextHint else AppColors.TextPrimary
                        )
                    )
                    Text(
                        text = step.date,
                        style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary)
                    )
                }
            }
        }
    }
}

@Composable
fun ContactShareCard(contact: ContactInfoUi, onCall: () -> Unit, onWhatsApp: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, AppColors.BorderDefault),
        color = Color.White
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Finder / Owner Contact", style = AppTypography.labelMedium.copy(color = AppColors.TextSecondary))
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(initial = contact.initial, size = 44.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(contact.name, style = AppTypography.titleSmall)
                    Text(contact.phone, style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary))
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppButton(
                    text = "Call Finder",
                    onClick = onCall,
                    containerColor = AppColors.Primary,
                    modifier = Modifier.weight(1f)
                )
                AppOutlinedButton(
                    text = "Message",
                    onClick = onWhatsApp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun AdminReviewPanel(
    label: String,
    imageUrl: String?,
    emoji: String,
    title: String,
    description: String,
    location: String,
    date: String,
    userName: String,
    userInitial: String,
    userRole: String,
    accentColor: Color = AppColors.TextSecondary
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, AppColors.BorderDefault),
        color = Color.White
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = AppTypography.labelMedium.copy(color = accentColor, fontWeight = FontWeight.SemiBold))
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(AppColors.SecondaryBackground),
                contentAlignment = Alignment.Center
            ) {
                if (imageUrl != null) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(emoji, fontSize = 32.sp)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(title, style = AppTypography.titleSmall)
            Text(description, style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(8.dp))
            Text("$location • $date", style = AppTypography.labelSmall.copy(color = AppColors.TextHint))
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = AppColors.BorderDefault)
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(initial = userInitial, size = 24.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(userName, style = AppTypography.labelMedium)
                    Text(userRole, style = AppTypography.labelSmall.copy(color = AppColors.TextHint))
                }
            }
        }
    }
}
