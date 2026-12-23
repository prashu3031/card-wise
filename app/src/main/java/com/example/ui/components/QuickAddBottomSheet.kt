package com.example.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassMaterialTier
import com.example.ui.theme.LocalCardWiseVisualStyle
import com.example.ui.theme.livelyInnerGlassSurface
import com.example.ui.theme.pressableGlassScale

enum class QuickAddAction {
    ADD_EXPENSE,
    ADD_PAYMENT,
    IMPORT_STATEMENT,
    SCAN_RECEIPT,
    OTHER_TRANSACTION
}

/**
 * Dedicated Liquid Glass Quick Add bottom sheet launched by the center floating (+) button.
 * Uses a clean 2-column grid for primary actions plus a compact full-width row for other
 * adjustments/refunds/fees.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddBottomSheet(
    onSelectAction: (QuickAddAction) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalCardWiseVisualStyle.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetContainerColor = when {
        style.isDark -> Color(0xFF141B26).copy(alpha = 0.96f)
        style.isLiquidGlass -> Color(0xFFF3F8FF).copy(alpha = 0.97f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = sheetContainerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = Color(0xFF0A192F).copy(alpha = if (style.isDark) 0.62f else 0.44f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 22.dp)
                .testTag("quick_add_bottom_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Quick Add",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Record spending, payments, or import statements",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("quick_add_close_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .livelyInnerGlassSurface(
                                shape = CircleShape,
                                tintColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                    alpha = if (style.isDark) 0.55f else 0.72f
                                ),
                                accentColor = MaterialTheme.colorScheme.primary,
                                tier = GlassMaterialTier.CLEAR_GLASS
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Quick Add",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // 2-column grid for primary actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickAddGridTile(
                    title = "Add Expense",
                    subtitle = "New card purchase",
                    icon = Icons.Default.ShoppingBag,
                    accent = Color(0xFF2563EB),
                    accentSecondary = Color(0xFF38BDF8),
                    testTag = "quick_add_action_expense",
                    onClick = { onSelectAction(QuickAddAction.ADD_EXPENSE) },
                    modifier = Modifier.weight(1f)
                )
                QuickAddGridTile(
                    title = "Add Payment",
                    subtitle = "Pay down a balance",
                    icon = Icons.Default.Payments,
                    accent = Color(0xFF059669),
                    accentSecondary = Color(0xFF34D399),
                    testTag = "quick_add_action_payment",
                    onClick = { onSelectAction(QuickAddAction.ADD_PAYMENT) },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickAddGridTile(
                    title = "Import Statement",
                    subtitle = "Upload PDF or CSV",
                    icon = Icons.Default.UploadFile,
                    accent = Color(0xFF6366F1),
                    accentSecondary = Color(0xFFA78BFA),
                    testTag = "quick_add_action_import",
                    onClick = { onSelectAction(QuickAddAction.IMPORT_STATEMENT) },
                    modifier = Modifier.weight(1f)
                )
                QuickAddGridTile(
                    title = "Scan Receipt",
                    subtitle = "Photo or camera AI",
                    icon = Icons.Default.DocumentScanner,
                    accent = Color(0xFFD97706),
                    accentSecondary = Color(0xFFFB923C),
                    testTag = "quick_add_action_scan_receipt",
                    onClick = { onSelectAction(QuickAddAction.SCAN_RECEIPT) },
                    modifier = Modifier.weight(1f)
                )
            }

            // 5th action: full-width sleek glass row
            QuickAddWideRow(
                title = "Other Transaction",
                subtitle = "Refunds, credits, fees or adjustments",
                icon = Icons.Default.SwapHoriz,
                accent = Color(0xFF7C3AED),
                accentSecondary = Color(0xFFC084FC),
                testTag = "quick_add_action_other",
                onClick = { onSelectAction(QuickAddAction.OTHER_TRANSACTION) }
            )
        }
    }
}

@Composable
private fun QuickAddGridTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    accentSecondary: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalCardWiseVisualStyle.current
    val shape = RoundedCornerShape(22.dp)
    val interactionSource = remember { MutableInteractionSource() }

    val fillBrush = remember(style.isDark, accent, accentSecondary) {
        if (style.isDark) {
            Brush.linearGradient(
                listOf(
                    accent.copy(alpha = 0.22f),
                    Color(0xFF1C2533).copy(alpha = 0.90f),
                    accentSecondary.copy(alpha = 0.14f)
                )
            )
        } else {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.94f),
                    accent.copy(alpha = 0.08f),
                    accentSecondary.copy(alpha = 0.11f)
                )
            )
        }
    }
    val borderBrush = remember(style.isDark, accent, accentSecondary) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (style.isDark) 0.26f else 0.92f),
                accent.copy(alpha = if (style.isDark) 0.36f else 0.24f),
                accentSecondary.copy(alpha = if (style.isDark) 0.22f else 0.28f)
            )
        )
    }

    Column(
        modifier = modifier
            .height(126.dp)
            .pressableGlassScale(interactionSource, pressedScale = 0.97f)
            .shadow(
                elevation = if (style.isDark) 10.dp else 8.dp,
                shape = shape,
                ambientColor = accent.copy(alpha = if (style.isDark) 0.24f else 0.14f),
                spotColor = accent.copy(alpha = if (style.isDark) 0.28f else 0.18f)
            )
            .clip(shape)
            .background(fillBrush)
            .border(1.1.dp, borderBrush, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .semantics { contentDescription = "$title. $subtitle" }
            .padding(14.dp)
            .testTag(testTag),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(accent, accentSecondary)
                    )
                )
                .border(
                    width = 0.9.dp,
                    color = Color.White.copy(alpha = if (style.isDark) 0.30f else 0.62f),
                    shape = RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(21.dp)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickAddWideRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    accentSecondary: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val style = LocalCardWiseVisualStyle.current
    val shape = RoundedCornerShape(20.dp)
    val interactionSource = remember { MutableInteractionSource() }

    val fillBrush = remember(style.isDark, accent, accentSecondary) {
        if (style.isDark) {
            Brush.linearGradient(
                listOf(
                    accent.copy(alpha = 0.18f),
                    Color(0xFF1C2533).copy(alpha = 0.88f)
                )
            )
        } else {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.92f),
                    accent.copy(alpha = 0.08f)
                )
            )
        }
    }
    val borderBrush = remember(style.isDark, accent, accentSecondary) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (style.isDark) 0.24f else 0.92f),
                accent.copy(alpha = if (style.isDark) 0.34f else 0.22f)
            )
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressableGlassScale(interactionSource, pressedScale = 0.985f)
            .shadow(
                elevation = if (style.isDark) 8.dp else 6.dp,
                shape = shape,
                ambientColor = accent.copy(alpha = 0.14f),
                spotColor = accent.copy(alpha = 0.18f)
            )
            .clip(shape)
            .background(fillBrush)
            .border(1.1.dp, borderBrush, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .semantics { contentDescription = "$title. $subtitle" }
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(accent, accentSecondary)))
                .border(
                    width = 0.9.dp,
                    color = Color.White.copy(alpha = if (style.isDark) 0.30f else 0.62f),
                    shape = RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(21.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(2.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
        )
    }
}
