package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldBackground
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldMintAccent
import com.example.ui.theme.EmeraldOnMint
import com.example.ui.theme.EmeraldOutline
import com.example.ui.theme.EmeraldPrimaryText
import com.example.ui.theme.EmeraldSecondaryAccent
import com.example.ui.theme.EmeraldSecondaryText
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.EmeraldTrackDark
import com.example.ui.theme.tabular

// ============================================================================
// Deep Emerald Fintech Dark — Core Reusable Building Blocks
// ============================================================================

@Composable
fun EmeraldCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    containerColor: Color = EmeraldSurface,
    borderColor: Color = EmeraldOutline,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        modifier.fillMaxWidth()
    }
    Card(
        modifier = baseModifier,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun EmeraldIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    iconSize: Dp = 18.dp,
    cornerRadius: Dp = 10.dp,
    containerColor: Color = EmeraldContainer,
    iconTint: Color = EmeraldMintAccent,
    contentDescription: String? = null
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Dashboard Top App Bar:
 * - Left: Rounded menu drawer icon (#F2FBF9) + Farm/Season title (bold 15sp) & subtitle (12sp #88ABA4)
 * - Right: Minimalist user profile icon button (#F2FBF9)
 */
@Composable
fun EmeraldDashboardTopBar(
    title: String,
    subtitle: String,
    onMenuClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
    menuTestTag: String = "dashboard_menu_button",
    profileTestTag: String = "dashboard_profile_button"
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = onMenuClick,
                modifier = Modifier
                    .size(44.dp)
                    .testTag(menuTestTag)
            ) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Menu",
                    tint = EmeraldPrimaryText,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    color = EmeraldPrimaryText,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = EmeraldSecondaryText,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        IconButton(
            onClick = onProfileClick,
            modifier = Modifier
                .size(44.dp)
                .testTag(profileTestTag)
        ) {
            Icon(
                imageVector = Icons.Outlined.AccountCircle,
                contentDescription = "Profile",
                tint = EmeraldPrimaryText,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

/**
 * Unboxed Hero KPI Section directly on #071917 background.
 */
@Composable
fun EmeraldHeroKpiSection(
    overline: String,
    heroAmount: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = overline.uppercase(),
            color = EmeraldSecondaryText,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.8.sp
        )
        Text(
            text = heroAmount,
            style = MaterialTheme.typography.displayLarge.tabular().copy(
                fontSize = 36.sp,
                lineHeight = 42.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            ),
            color = EmeraldPrimaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            color = EmeraldSecondaryText,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * 2-Column KPI Summary Card (16dp radius, #0E2926, 1dp #1D4742 border).
 */
@Composable
fun EmeraldKpiSummaryCard(
    label: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    iconTint: Color = EmeraldMintAccent,
    onClick: (() -> Unit)? = null
) {
    EmeraldCard(
        modifier = modifier,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EmeraldIconBadge(
                    icon = icon,
                    size = 26.dp,
                    iconSize = 15.dp,
                    cornerRadius = 8.dp,
                    containerColor = EmeraldContainer,
                    iconTint = iconTint
                )
                Text(
                    text = label.uppercase(),
                    color = EmeraldSecondaryText,
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.tabular().copy(
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = EmeraldPrimaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = subtitle,
                color = EmeraldSecondaryText,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact Quick Action Tile (14dp radius, #0E2926, 1dp #1D4742 border, 36dp #153834 icon box).
 */
@Composable
fun EmeraldQuickActionTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val tileModifier = if (testTag != null) modifier.testTag(testTag) else modifier
    EmeraldCard(
        modifier = tileModifier,
        cornerRadius = 14.dp,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 12.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EmeraldIconBadge(
                icon = icon,
                size = 36.dp,
                iconSize = 18.dp,
                cornerRadius = 10.dp,
                containerColor = EmeraldContainer,
                iconTint = EmeraldMintAccent
            )
            Text(
                text = label,
                color = EmeraldSecondaryText,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Custom 8dp rounded progress bar with #2CE6B8 fill on #061412 track.
 */
@Composable
fun EmeraldProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    fillColor: Color = EmeraldMintAccent,
    trackColor: Color = EmeraldTrackDark,
    height: Dp = 8.dp
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 450),
        label = "emerald_progress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        if (animatedProgress > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress.coerceAtLeast(0.03f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(fillColor)
            )
        }
    }
}

/**
 * Full-width Comparison Progress Card ("Current Cycle Overview").
 */
@Composable
fun EmeraldComparisonProgressCard(
    title: String,
    subtitle: String,
    headerIcon: ImageVector,
    incomeLabel: String,
    incomeFormatted: String,
    incomeAmount: Double,
    expenseLabel: String,
    expenseFormatted: String,
    expenseAmount: Double,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val maxAmount = maxOf(incomeAmount, expenseAmount, 1.0)
    val incomeFraction = if (incomeAmount <= 0.0) 0f else (incomeAmount / maxAmount).toFloat()
    val expenseFraction = if (expenseAmount <= 0.0) 0f else (expenseAmount / maxAmount).toFloat()

    EmeraldCard(
        modifier = modifier,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                EmeraldIconBadge(
                    icon = headerIcon,
                    size = 34.dp,
                    iconSize = 18.dp,
                    cornerRadius = 10.dp
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        color = EmeraldPrimaryText,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        color = EmeraldSecondaryText,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Income Row
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = incomeLabel,
                        color = EmeraldSecondaryText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = incomeFormatted,
                        style = MaterialTheme.typography.titleSmall.tabular().copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = EmeraldPrimaryText
                    )
                }
                EmeraldProgressBar(
                    progress = incomeFraction,
                    fillColor = EmeraldMintAccent,
                    trackColor = EmeraldTrackDark
                )
            }

            // Expense Row
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = expenseLabel,
                        color = EmeraldSecondaryText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = expenseFormatted,
                        style = MaterialTheme.typography.titleSmall.tabular().copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = EmeraldPrimaryText
                    )
                }
                EmeraldProgressBar(
                    progress = expenseFraction,
                    fillColor = EmeraldSecondaryAccent,
                    trackColor = EmeraldTrackDark
                )
            }
        }
    }
}

/**
 * Compact horizontal Bottom Summary Banner Card ("This season so far ... Report").
 */
@Composable
fun EmeraldSummaryBannerCard(
    title: String,
    subtitle: String,
    actionText: String,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Default.GridView
) {
    EmeraldCard(
        modifier = modifier,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onActionClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EmeraldIconBadge(
                icon = icon,
                size = 36.dp,
                iconSize = 18.dp,
                cornerRadius = 10.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    color = EmeraldPrimaryText,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = EmeraldSecondaryText,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = onActionClick,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = actionText,
                    color = EmeraldMintAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * 5-Tab Bottom Navigation Bar (#0E2926 surface, 1dp #1D4742 top border, #2CE6B8 active, #88ABA4 inactive).
 */
@Composable
fun EmeraldBottomNavigationBar(
    items: List<BottomNavItemData>,
    selectedRoute: String,
    onItemSelected: (BottomNavItemData) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(
            thickness = 1.dp,
            color = EmeraldOutline
        )
        NavigationBar(
            containerColor = EmeraldSurface,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets.navigationBars
        ) {
            items.forEach { item ->
                val isSelected = selectedRoute == item.route
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onItemSelected(item) },
                    modifier = Modifier.testTag(item.testTag),
                    icon = {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            modifier = Modifier.size(21.dp)
                        )
                    },
                    label = {
                        Text(
                            text = item.label,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = EmeraldMintAccent,
                        selectedTextColor = EmeraldMintAccent,
                        indicatorColor = EmeraldContainer,
                        unselectedIconColor = EmeraldSecondaryText,
                        unselectedTextColor = EmeraldSecondaryText
                    )
                )
            }
        }
    }
}

@Composable
fun EmeraldPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier.heightIn(min = 50.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = EmeraldMintAccent,
            contentColor = EmeraldOnMint,
            disabledContainerColor = EmeraldContainer,
            disabledContentColor = EmeraldSecondaryText
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = EmeraldOnMint,
                strokeWidth = 2.dp
            )
        } else {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun EmeraldSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 50.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = EmeraldContainer,
            contentColor = EmeraldMintAccent,
            disabledContainerColor = EmeraldSurface,
            disabledContentColor = EmeraldSecondaryText
        ),
        border = BorderStroke(1.dp, EmeraldOutline),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}
