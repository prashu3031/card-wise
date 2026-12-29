package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.WalletColorPalette
import com.example.domain.WalletColorPreset
import com.example.model.CreditCard

/**
 * Per-card wallet color customization UI embedded inside the Choose Theme Style dialog.
 *
 * Includes:
 * - Card selector chips (so users can customize any card without leaving the dialog).
 * - Live mini stitched physical card-holder preview with accurate leather/titanium contrast.
 * - All 12 named preset swatches with clear active state.
 * - Expandable custom HSV + Hex color picker.
 */
@Composable
fun WalletColorPickerSection(
    cards: List<CreditCard>,
    initialCardId: String?,
    walletColors: Map<String, Long>,
    onSelectColorForCard: (String, Long) -> Unit,
    onApplyColorToAll: (Long) -> Unit,
    onResetCardColor: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (cards.isEmpty()) return

    var targetCardId by remember(cards, initialCardId) {
        mutableStateOf(
            cards.firstOrNull { it.id == initialCardId }?.id ?: cards.first().id
        )
    }
    val targetCard = cards.firstOrNull { it.id == targetCardId } ?: cards.first()
    val currentArgb = walletColors[targetCard.id] ?: WalletColorPalette.DEFAULT_COLOR_ARGB
    val currentMaterial = remember(currentArgb) { WalletColorPalette.computeMaterialStyle(currentArgb) }
    val selectedPreset = remember(currentArgb) { WalletColorPalette.findPreset(currentArgb) }

    var showCustomPicker by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("wallet_color_picker_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Wallet Card Holder Color",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${WalletColorPalette.resolveLabel(currentArgb)} • ${WalletColorPalette.formatHex(currentArgb)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(currentMaterial.baseColor)
                    .border(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), CircleShape)
            )
        }

        // Mini per-card switcher so any card in the portfolio can be styled immediately
        if (cards.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                cards.forEach { card ->
                    val chipSelected = card.id == targetCard.id
                    FilterChip(
                        selected = chipSelected,
                        onClick = { targetCardId = card.id },
                        label = {
                            Text(
                                text = card.cardName,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("wallet_color_target_${card.id}")
                    )
                }
            }
        }

        // Live mini physical card-holder preview matching the real stitched leather/titanium wallet
        MiniWalletPreview(
            card = targetCard,
            argb = currentArgb,
            modifier = Modifier.fillMaxWidth()
        )

        // 12 Named Preset Swatches (2-column clean grid for full legibility)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            WalletColorPalette.presets.chunked(2).forEach { rowPresets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowPresets.forEach { preset ->
                        WalletPresetSwatchTile(
                            preset = preset,
                            selected = selectedPreset?.id == preset.id,
                            onClick = { onSelectColorForCard(targetCard.id, preset.argb) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowPresets.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Expandable Custom Color Picker trigger
        val isCustomActive = selectedPreset == null
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (isCustomActive || showCustomPicker) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f)
                    }
                )
                .border(
                    width = if (isCustomActive) 1.4.dp else 1.dp,
                    color = if (isCustomActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable(role = Role.Button) { showCustomPicker = !showCustomPicker }
                .padding(horizontal = 12.dp, vertical = 14.dp)
                .testTag("wallet_custom_color_toggle"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Colorize,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isCustomActive) "Custom Color (${WalletColorPalette.formatHex(currentArgb)})" else "Custom Color Picker",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = if (showCustomPicker) "Hide" else "Edit",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }

        AnimatedVisibility(visible = showCustomPicker) {
            WalletCustomColorPanel(
                currentArgb = currentArgb,
                onPickColor = { newArgb -> onSelectColorForCard(targetCard.id, newArgb) }
            )
        }

        // Utility row: apply current color across all cards or reset selected card
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = { onResetCardColor(targetCard.id) },
                modifier = Modifier.testTag("wallet_color_reset_button")
            ) {
                Text("Reset Card")
            }
            if (cards.size > 1) {
                TextButton(
                    onClick = { onApplyColorToAll(currentArgb) },
                    modifier = Modifier.testTag("wallet_color_apply_all_button")
                ) {
                    Text("Apply to All Cards")
                }
            }
        }
    }
}

@Composable
private fun WalletPresetSwatchTile(
    preset: WalletColorPreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val material = remember(preset.argb) { WalletColorPalette.computeMaterialStyle(preset.argb) }
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surfaceContainerLowest
            )
            .border(
                width = if (selected) 1.6.dp else 0.9.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                shape = shape
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp)
            .semantics {
                contentDescription = "${preset.name} wallet color ${if (selected) "selected" else ""}"
            }
            .testTag("wallet_color_preset_${preset.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(material.surfaceTop, material.surfaceBottom)
                    )
                )
                .border(
                    width = 1.dp,
                    color = material.stitchColor.copy(alpha = 0.7f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = material.wordmarkColor,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = preset.name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniWalletPreview(
    card: CreditCard,
    argb: Long,
    modifier: Modifier = Modifier
) {
    val material = remember(argb) { WalletColorPalette.computeMaterialStyle(argb) }
    val previewShape = RoundedCornerShape(14.dp)
    val claspShape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp, topEnd = 4.dp, bottomEnd = 4.dp)

    Box(
        modifier = modifier
            .height(62.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            // Subtle back cavity wall
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .align(Alignment.BottomCenter)
                    .clip(previewShape)
                    .background(material.backWallTop)
            )
            // Front stitched card holder face
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(3.dp, previewShape)
                    .clip(previewShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(material.surfaceTop, material.surfaceMid, material.surfaceBottom)
                        )
                    )
                    .drawWithCache {
                        val r = 14.dp.toPx()
                        val inset = 4.5.dp.toPx()
                        val dash = PathEffect.dashPathEffect(floatArrayOf(3.5.dp.toPx(), 2.8.dp.toPx()), 0f)
                        val stitchStroke = Stroke(width = 0.9.dp.toPx(), pathEffect = dash)
                        val rimStroke = Stroke(width = 0.9.dp.toPx())
                        onDrawBehind {
                            drawRoundRect(
                                color = material.stitchColor,
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                                cornerRadius = CornerRadius(r - inset, r - inset),
                                style = stitchStroke
                            )
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    listOf(material.rimHighlightColor, material.rimShadowColor)
                                ),
                                cornerRadius = CornerRadius(r, r),
                                style = rimStroke
                            )
                        }
                    }
                    .padding(start = 14.dp, end = 42.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "CardWise",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.2).sp
                        ),
                        color = material.wordmarkColor,
                        maxLines = 1
                    )
                    Text(
                        text = "• ${card.cardName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = material.wordmarkColor.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            // Right clasp tab preview
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(28.dp)
                    .height(24.dp)
                    .clip(claspShape)
                    .background(Brush.horizontalGradient(listOf(material.claspTop, material.claspBottom))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = material.claspIconColor,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun WalletCustomColorPanel(
    currentArgb: Long,
    onPickColor: (Long) -> Unit
) {
    val initialHsv = remember(currentArgb) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(currentArgb.toInt(), it) }
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2]) }
    var hexInput by remember { mutableStateOf(WalletColorPalette.formatHex(currentArgb)) }

    LaunchedEffect(currentArgb) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(currentArgb.toInt(), hsv)
        hue = hsv[0]
        sat = hsv[1]
        value = hsv[2]
        hexInput = WalletColorPalette.formatHex(currentArgb)
    }

    fun emitHsv(h: Float, s: Float, v: Float) {
        val intColor = android.graphics.Color.HSVToColor(floatArrayOf(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), v.coerceIn(0.08f, 1f)))
        onPickColor((intColor.toLong() and 0x00FFFFFFL) or 0xFF000000L)
    }

    val hueGradient = remember {
        listOf(
            Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
        )
    }
    val satStart = remember(hue, value) { Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 0f, value))) }
    val satEnd = remember(hue, value) { Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, value))) }
    val valStart = remember(hue, sat) { Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, 0.08f))) }
    val valEnd = remember(hue, sat) { Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, 1f))) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(0.9.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .padding(12.dp)
            .testTag("wallet_custom_color_panel"),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        HsvTrackSlider(
            label = "Hue",
            fraction = (hue / 360f).coerceIn(0f, 1f),
            colors = hueGradient,
            onFractionChange = { f ->
                hue = f * 360f
                emitHsv(hue, sat, value)
            }
        )
        HsvTrackSlider(
            label = "Saturation",
            fraction = sat.coerceIn(0f, 1f),
            colors = listOf(satStart, satEnd),
            onFractionChange = { f ->
                sat = f
                emitHsv(hue, sat, value)
            }
        )
        HsvTrackSlider(
            label = "Brightness",
            fraction = ((value - 0.08f) / 0.92f).coerceIn(0f, 1f),
            colors = listOf(valStart, valEnd),
            onFractionChange = { f ->
                value = 0.08f + f * 0.92f
                emitHsv(hue, sat, value)
            }
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = hexInput,
                onValueChange = { raw ->
                    val filtered = raw.take(7)
                    hexInput = filtered
                    WalletColorPalette.parseHex(filtered)?.let { parsed ->
                        onPickColor(parsed)
                    }
                },
                label = { Text("Hex Code") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("wallet_custom_hex_input")
            )
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(currentArgb))
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            )
        }
    }
}

@Composable
private fun HsvTrackSlider(
    label: String,
    fraction: Float,
    colors: List<Color>,
    onFractionChange: (Float) -> Unit
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        onFractionChange((offset.x / w).coerceIn(0f, 1f))
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        onFractionChange((change.position.x / w).coerceIn(0f, 1f))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .clip(RoundedCornerShape(100.dp))
            ) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(colors),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
                val thumbX = (fraction * (size.width - size.height)) + size.height / 2f
                drawCircle(
                    color = Color.White,
                    radius = size.height * 0.44f,
                    center = Offset(thumbX, size.height / 2f)
                )
                drawCircle(
                    color = Color.Black.copy(alpha = 0.45f),
                    radius = size.height * 0.44f,
                    center = Offset(thumbX, size.height / 2f),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
        }
    }
}
