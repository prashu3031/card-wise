package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.CardArtworkCropConfig
import com.example.domain.CardArtworkMode
import com.example.domain.CardArtworkRegistry
import com.example.domain.CardArtworkRegistryEntry
import com.example.domain.CardImageFitMode
import com.example.domain.CardProductSpec
import com.example.model.CreditCard
import com.example.ui.theme.AmberBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GlassMaterialTier
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.livelyInnerGlassSurface

/**
 * Privacy & security reminder shown BEFORE launching the gallery picker or system camera.
 */
@Composable
fun CardArtworkPrivacyWarningDialog(
    sourceLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Security,
                contentDescription = null,
                tint = AmberBright,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Protect Sensitive Card Details",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Before using your $sourceLabel, please cover or blur these details on your physical card:",
                    style = MaterialTheme.typography.bodyMedium
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AmberBright.copy(alpha = 0.12f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("• Full 15 or 16-digit card number", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text("• Expiration date", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text("• CVV / security code", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text("• Cardholder name & personal signature", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(16.dp).padding(top = 2.dp)
                    )
                    Text(
                        text = "Official card artwork without personal details is recommended. CardWise never uses OCR, never stores CVV or full card numbers, never uploads your photo, and stores it privately on this device. You can remove it anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("artwork_privacy_continue_button")
            ) {
                Text("Continue")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Interactive crop, zoom, alignment, rotation, and Fit/Fill preview dialog locked to the exact
 * 1.586:1 ISO/IEC 7810 ID-1 credit card carousel frame.
 */
@Composable
fun CardArtworkCropEditorDialog(
    card: CreditCard,
    sourceUri: Uri,
    initialCrop: CardArtworkCropConfig = CardArtworkCropConfig(),
    isSaving: Boolean,
    onSave: (CardArtworkCropConfig) -> Unit,
    onCancel: () -> Unit
) {
    var zoom by remember { mutableFloatStateOf(initialCrop.zoom.coerceIn(1f, 3f)) }
    var offsetX by remember { mutableFloatStateOf(initialCrop.offsetXFraction.coerceIn(-1f, 1f)) }
    var offsetY by remember { mutableFloatStateOf(initialCrop.offsetYFraction.coerceIn(-1f, 1f)) }
    var rotation by remember { mutableIntStateOf(initialCrop.rotationDegrees) }
    var fitMode by remember { mutableStateOf(initialCrop.fitMode) }
    var hasPrintedBranding by remember { mutableStateOf(initialCrop.artworkHasPrintedBranding) }
    var privacyConfirmed by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = { if (!isSaving) onCancel() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .livelyCardSurface(shape = RoundedCornerShape(24.dp), borderWidth = 1.2.dp)
                .verticalScroll(rememberScrollState())
                .padding(18.dp)
                .testTag("artwork_crop_editor_dialog"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val currentCrop = CardArtworkCropConfig(
                zoom = zoom,
                offsetXFraction = offsetX,
                offsetYFraction = offsetY,
                rotationDegrees = rotation,
                fitMode = fitMode,
                overlayPreset = initialCrop.overlayPreset,
                overlayInkMode = initialCrop.overlayInkMode,
                artworkHasPrintedBranding = hasPrintedBranding
            )

            Text(
                text = "Preview & Position Card Artwork",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Drag or pinch to frame your artwork inside ${card.bankName} ${card.cardName}. Account details stay cleanly below the card.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Live preview inside the exact 1.586:1 card image frame with rule-of-thirds crop guide
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            zoom = (zoom * gestureZoom).coerceIn(1f, 3f)
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            offsetX = (offsetX + (pan.x / (w * 0.5f))).coerceIn(-1f, 1f)
                            offsetY = (offsetY + (pan.y / (h * 0.5f))).coerceIn(-1f, 1f)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                VerifiedCardArtwork(
                    card = card,
                    showBalancesOnFace = false,
                    walletAspectMode = true,
                    previewImageUri = sourceUri,
                    previewCropConfig = currentCrop,
                    modifier = Modifier.fillMaxWidth()
                )
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    val guideColor = Color.White.copy(alpha = 0.20f)
                    val thirdW = size.width / 3f
                    val thirdH = size.height / 3f
                    drawLine(guideColor, Offset(thirdW, 0f), Offset(thirdW, size.height), strokeWidth = 1f)
                    drawLine(guideColor, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, size.height), strokeWidth = 1f)
                    drawLine(guideColor, Offset(0f, thirdH), Offset(size.width, thirdH), strokeWidth = 1f)
                    drawLine(guideColor, Offset(0f, thirdH * 2f), Offset(size.width, thirdH * 2f), strokeWidth = 1f)
                }
            }

            // Live preview of the frosted glass account summary strip rendered below the card
            CardDetailsFooterStrip(
                card = card,
                modifier = Modifier.fillMaxWidth()
            )

            // Zoom slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Zoom", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Slider(
                    value = zoom,
                    onValueChange = { zoom = it },
                    valueRange = 1f..3f,
                    modifier = Modifier.weight(1f)
                )
                Text("${"%.1f".format(zoom)}x", style = MaterialTheme.typography.labelSmall)
            }

            // Quick transform controls: Fit/Fill, Rotate 90°, Reset
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        fitMode = if (fitMode == CardImageFitMode.FIT) CardImageFitMode.COVER else CardImageFitMode.FIT
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.FitScreen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (fitMode == CardImageFitMode.FIT) "Fit" else "Fill", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { rotation = (rotation + 90) % 360 },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Rotate", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        zoom = 1f
                        offsetX = 0f
                        offsetY = 0f
                        rotation = 0
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset", maxLines = 1)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { hasPrintedBranding = !hasPrintedBranding }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = hasPrintedBranding,
                    onCheckedChange = { hasPrintedBranding = it },
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
                Text(
                    text = "Photo already prints issuer logo, chip & network mark (avoid duplicates)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Manual privacy confirmation (zero OCR — strictly user-verified)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AmberBright.copy(alpha = 0.10f))
                    .clickable { privacyConfirmed = !privacyConfirmed }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = privacyConfirmed,
                    onCheckedChange = { privacyConfirmed = it },
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
                Text(
                    text = "I checked this preview and confirmed my full card number, expiration date, CVV, and cardholder name are covered.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onSave(
                            CardArtworkCropConfig(
                                zoom = zoom,
                                offsetXFraction = offsetX,
                                offsetYFraction = offsetY,
                                rotationDegrees = rotation,
                                fitMode = fitMode,
                                overlayPreset = initialCrop.overlayPreset,
                                overlayInkMode = initialCrop.overlayInkMode,
                                artworkHasPrintedBranding = hasPrintedBranding
                            )
                        )
                    },
                    enabled = privacyConfirmed && !isSaving,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("artwork_crop_save_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Applying…")
                    } else {
                        Text("Apply Artwork")
                    }
                }
            }
        }
    }
}

/**
 * Reusable "Customize Card Artwork" section displayed in Card Details.
 * Supports Official vs Custom mode switching, physical design variants, privacy-gated
 * Gallery/Camera upload, and permanent custom photo deletion.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardArtworkCustomizerSection(
    card: CreditCard,
    spec: CardProductSpec?,
    onSelectMode: (CardArtworkMode) -> Unit,
    onSelectVariant: (String) -> Unit,
    onRequestGalleryUpload: () -> Unit,
    onRequestCameraCapture: () -> Unit,
    onDeleteCustomArtwork: () -> Unit
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val entry: CardArtworkRegistryEntry? = remember(card.productId, spec?.productId) {
        CardArtworkRegistry.resolveEntry(card, spec)
    }
    val selectedVariant = remember(entry, card.artworkVariantId) {
        CardArtworkRegistry.resolveVariant(entry, card.artworkVariantId)
    }
    val hasSavedCustomPhoto = card.localBackgroundFile.isNotBlank()
    val activeMode = if (card.useCustomArtwork && hasSavedCustomPhoto) {
        CardArtworkMode.CUSTOM
    } else {
        CardArtworkMode.OFFICIAL
    }
    val isOfficialAssetBundled = remember(selectedVariant?.officialAssetPath) {
        selectedVariant?.let { CardArtworkRegistry.isOfficialAssetBundled(context, it.officialAssetPath) } == true
    }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(20.dp), borderWidth = 1.dp)
            .padding(16.dp)
            .testTag("customize_card_artwork_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Customize Card Artwork",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = (if (activeMode == CardArtworkMode.CUSTOM) EmeraldPrimary else MaterialTheme.colorScheme.primary).copy(alpha = 0.14f)
            ) {
                Text(
                    text = if (activeMode == CardArtworkMode.CUSTOM) "My Custom Design" else "Official Design",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (activeMode == CardArtworkMode.CUSTOM) EmeraldPrimary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Live card carousel preview using the exact integrated card component
        VerifiedCardArtwork(
            card = card,
            spec = spec,
            showBalancesOnFace = true,
            walletAspectMode = true,
            modifier = Modifier.fillMaxWidth()
        )

        // Two-mode selector: Official Card Design vs My Custom Design
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ModeChoiceTile(
                label = "Official Card Design",
                selected = activeMode == CardArtworkMode.OFFICIAL,
                onClick = { onSelectMode(CardArtworkMode.OFFICIAL) },
                modifier = Modifier.weight(1f).testTag("artwork_mode_official")
            )
            ModeChoiceTile(
                label = "My Custom Design",
                selected = activeMode == CardArtworkMode.CUSTOM,
                enabled = hasSavedCustomPhoto,
                onClick = { onSelectMode(CardArtworkMode.CUSTOM) },
                modifier = Modifier.weight(1f).testTag("artwork_mode_custom")
            )
        }

        // Official Variant Selector (when card supports multiple editions/generations)
        if (entry != null && entry.variants.size > 1 && activeMode == CardArtworkMode.OFFICIAL) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Card Design Edition",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    entry.variants.forEach { variant ->
                        val isSel = selectedVariant?.variantId == variant.variantId
                        FilterChip(
                            selected = isSel,
                            onClick = { onSelectVariant(variant.variantId) },
                            label = { Text(variant.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }
        }

        // Authentic asset registry info / honest neutral placeholder note
        if (activeMode == CardArtworkMode.OFFICIAL && selectedVariant != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyInnerGlassSurface(shape = RoundedCornerShape(12.dp), tier = GlassMaterialTier.CLEAR_GLASS)
                    .padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = if (isOfficialAssetBundled) {
                        "Official artwork active • ${selectedVariant.imageSourceReference} (v${selectedVariant.imageVersion})"
                    } else {
                        "Using neutral verified placeholder • No official raster image bundled for ${selectedVariant.label} (v${selectedVariant.imageVersion})."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (entry != null) {
                    Text(
                        text = "Product ID: ${entry.productId} • ${entry.network}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                    )
                }
            }
        }

        // Upload Your Card Photo actions (Gallery + Camera, both privacy-gated)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Custom Card Artwork (JPG, PNG, WebP)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRequestGalleryUpload,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("pick_card_background_button")
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (hasSavedCustomPhoto) "Replace Artwork" else "Upload Custom Artwork",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onRequestCameraCapture,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("capture_card_photo_button")
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Camera", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (hasSavedCustomPhoto) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (activeMode == CardArtworkMode.CUSTOM) {
                        OutlinedButton(
                            onClick = { onSelectMode(CardArtworkMode.OFFICIAL) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("reset_official_artwork_button")
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset to Official", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("restore_official_art_button")
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Remove Custom Artwork", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else if (spec != null && spec.officialUrl.isNotBlank()) {
                TextButton(
                    onClick = { runCatching { uriHandler.openUri(spec.officialUrl) } },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("official_terms_link")
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Official Product Page")
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Remove Custom Artwork?", fontWeight = FontWeight.Bold) },
            text = {
                Text("This permanently deletes your uploaded card photo and thumbnail from this device and switches back to the official card artwork.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDeleteCustomArtwork()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Remove Artwork")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ModeChoiceTile(
    label: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .livelyInnerGlassSurface(
                shape = RoundedCornerShape(12.dp),
                tintColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.68f) else null,
                accentColor = accent,
                tier = if (selected) GlassMaterialTier.FROSTED_GLASS else GlassMaterialTier.CLEAR_GLASS
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.AddPhotoAlternate,
            contentDescription = null,
            tint = when {
                !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                selected -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
