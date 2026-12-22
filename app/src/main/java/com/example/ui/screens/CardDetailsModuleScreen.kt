package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HideImage
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CardProductSpec
import com.example.domain.CardVerificationStatus
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.RewardCalculationEngine
import com.example.model.CreditCard
import com.example.ui.theme.AmberBright
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.livelyCardSurface

@Composable
internal fun CardDetailsModuleScreen(
    card: CreditCard,
    spec: CardProductSpec?,
    verificationStatus: CardVerificationStatus,
    onPickCustomPhoto: () -> Unit,
    onRestoreOfficialArt: () -> Unit,
    onOpenConfig: () -> Unit,
    onEditCard: () -> Unit,
    onRequestDelete: () -> Unit,
    onBack: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val hasCustomBg = card.localBackgroundFile.isNotBlank() ||
        card.cardImageUrl.startsWith(RewardCalculationEngine.LOCAL_BG_PREFIX)
    val country = CountryCurrencyCatalog.findCountry(card.countryCode)

    val statusColor = when (verificationStatus) {
        CardVerificationStatus.VERIFIED -> EmeraldPrimary
        CardVerificationStatus.USER_CUSTOMIZED -> CobaltSecondary
        CardVerificationStatus.NOT_VERIFIED -> AmberBright
    }
    val statusText = when (verificationStatus) {
        CardVerificationStatus.VERIFIED -> "Verified • ${spec?.lastVerifiedDate ?: "Official"}"
        CardVerificationStatus.USER_CUSTOMIZED -> "User Customized"
        CardVerificationStatus.NOT_VERIFIED -> "Not Verified"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("card_module_details_screen")
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            CardModuleTopBar(
                card = card,
                spec = spec,
                section = CardModuleSection.CARD_DETAILS,
                onBack = onBack
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

        // Core Metadata Grid
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyCardSurface(shape = RoundedCornerShape(20.dp), borderWidth = 1.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("Card Specifications", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    CardModuleBadgePill(
                        label = statusText,
                        tint = statusColor,
                        icon = if (verificationStatus == CardVerificationStatus.NOT_VERIFIED) Icons.Default.WarningAmber else Icons.Default.Verified
                    )
                }

                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardModuleInfoTile("Issuing Bank", spec?.issuer ?: card.bankName, Modifier.weight(1f).fillMaxHeight())
                    CardModuleInfoTile("Card Product", spec?.productName ?: card.cardName, Modifier.weight(1f).fillMaxHeight())
                }
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardModuleInfoTile("Card Network", card.network, Modifier.weight(1f).fillMaxHeight())
                    CardModuleInfoTile("Masked Number", "•••• •••• •••• ${card.lastFourDigits}", Modifier.weight(1f).fillMaxHeight(), isMono = true)
                }
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardModuleInfoTile("Country of Issuance", "${country.badgeText} • ${country.name}", Modifier.weight(1f).fillMaxHeight())
                    CardModuleInfoTile("Billing Currency", card.currency, Modifier.weight(1f).fillMaxHeight())
                }
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardModuleInfoTile("Cardholder", card.cardholderName.ifBlank { "Primary Member" }, Modifier.weight(1f).fillMaxHeight())
                    CardModuleInfoTile("Credit Limit", CardWiseEngine.formatMoney(card.creditLimit, card.currency), Modifier.weight(1f).fillMaxHeight())
                }
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardModuleInfoTile("Annual Fee", CardWiseEngine.formatMoney(card.annualFee, card.currency), Modifier.weight(1f).fillMaxHeight())
                    CardModuleInfoTile(
                        "Foreign Tx Fee",
                        if (card.noForeignTransactionFee || card.foreignTransactionFeePercent == 0.0) "0% (No FX Fee)" else "${card.foreignTransactionFeePercent}%",
                        Modifier.weight(1f).fillMaxHeight()
                    )
                }
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardModuleInfoTile("Opening Date", card.openingDate.ifBlank { "Not recorded" }, Modifier.weight(1f).fillMaxHeight(), isMono = card.openingDate.isNotBlank())
                    CardModuleInfoTile("Renewal Date", card.renewalDate.ifBlank { "Not recorded" }, Modifier.weight(1f).fillMaxHeight(), isMono = card.renewalDate.isNotBlank())
                }
                CardModuleInfoTile(
                    "Data Source",
                    spec?.sourceName ?: card.dataSource,
                    Modifier.fillMaxWidth()
                )
            }
        }

        // Artwork & Official Terms
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyCardSurface(shape = RoundedCornerShape(20.dp), borderWidth = 1.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Card Artwork & Terms", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onPickCustomPhoto,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("pick_card_background_button")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (hasCustomBg) "Change Art" else "Custom Photo", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (hasCustomBg) {
                        FilledTonalButton(
                            onClick = onRestoreOfficialArt,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("restore_official_art_button")
                        ) {
                            Icon(Icons.Default.HideImage, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Official Art", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    } else if (spec != null && spec.officialUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = { runCatching { uriHandler.openUri(spec.officialUrl) } },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("official_terms_link")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Official Terms", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Management Actions
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyCardSurface(shape = RoundedCornerShape(20.dp), borderWidth = 1.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Card Settings & Management", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedButton(
                    onClick = onOpenConfig,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("detail_product_rules_button")
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Product & Reward Rules")
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onEditCard,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("detail_edit_card_button")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Edit Card")
                    }
                    OutlinedButton(
                        onClick = onRequestDelete,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_card_${card.id}")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete ${card.cardName}", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Delete")
                    }
                }
            }
        }
        }
    }
}
