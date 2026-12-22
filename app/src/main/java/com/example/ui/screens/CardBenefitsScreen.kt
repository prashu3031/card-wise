package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CardProductSpec
import com.example.domain.CardVerificationStatus
import com.example.domain.CardWiseEngine
import com.example.model.CardBenefit
import com.example.model.CreditCard
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AnimatedModalBody
import com.example.ui.theme.CardWiseMotion
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.rememberPrefersReducedMotion

private enum class BenefitCategoryGroup(val label: String, val icon: ImageVector) {
    TRAVEL_LOUNGE("Travel & Airport Lounge", Icons.Default.Flight),
    TRAVEL_INSURANCE("Travel Insurance", Icons.Default.Security),
    PURCHASE_PROTECTION("Purchase Protection", Icons.Default.VerifiedUser),
    EXTENDED_WARRANTY("Extended Warranty", Icons.Default.VerifiedUser),
    CELL_PHONE("Cell Phone Protection", Icons.Default.PhoneIphone),
    DINING("Dining", Icons.Default.Restaurant),
    ENTERTAINMENT("Entertainment", Icons.Default.Movie),
    SHOPPING("Shopping", Icons.Default.ShoppingBag),
    MEMBERSHIPS("Exclusive Memberships", Icons.Default.WorkspacePremium),
    OTHER("Other Card Benefits", Icons.Default.CardGiftcard)
}

private data class UnifiedBenefitItem(
    val id: String,
    val name: String,
    val group: BenefitCategoryGroup,
    val description: String,
    val coverageOrLimit: String,
    val eligibilityNote: String,
    val expirationDate: String,
    val sourceLabel: String,
    val officialUrl: String,
    val isVerified: Boolean,
    val trackedBenefit: CardBenefit? = null
)

@Composable
internal fun CardBenefitsScreen(
    card: CreditCard,
    spec: CardProductSpec?,
    verificationStatus: CardVerificationStatus,
    cardBenefits: List<CardBenefit>,
    onUpdateBenefitUsage: (String, Double) -> Unit,
    onBack: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val reducedMotion = rememberPrefersReducedMotion()
    var selectedBenefit by remember { mutableStateOf<UnifiedBenefitItem?>(null) }

    val groupedItems = remember(card, spec, cardBenefits) {
        val list = mutableListOf<UnifiedBenefitItem>()
        val sourceLabel = spec?.sourceName?.ifBlank { "Official Terms" } ?: "User-Tracked Benefit"
        val url = spec?.officialUrl.orEmpty()
        val verified = spec != null && verificationStatus == CardVerificationStatus.VERIFIED

        // Tracked monetary credits (always show accurately with usage progress)
        cardBenefits.forEach { ben ->
            list += UnifiedBenefitItem(
                id = "tracked_${ben.id}",
                name = ben.benefitName,
                group = classifyBenefitGroup(ben.benefitName, ben.category),
                description = "${CardWiseEngine.formatMoney(ben.usedValue, ben.currency)} used of ${CardWiseEngine.formatMoney(ben.totalValue, ben.currency)} (${CardWiseEngine.formatMoney(ben.remainingValue, ben.currency)} remaining).",
                coverageOrLimit = "${CardWiseEngine.formatMoney(ben.totalValue, ben.currency)} allowance",
                eligibilityNote = "Tracked credit balance; verify merchant eligibility with issuer terms.",
                expirationDate = ben.expirationDate,
                sourceLabel = if (spec != null) "$sourceLabel • User Tracked" else "User Tracked",
                officialUrl = url,
                isVerified = spec != null,
                trackedBenefit = ben
            )
        }

        // Verified Lounge Access
        if (spec != null && spec.loungeAccess.isNotBlank()) {
            list += UnifiedBenefitItem(
                id = "lounge_${spec.productId}",
                name = "Airport Lounge Access",
                group = BenefitCategoryGroup.TRAVEL_LOUNGE,
                description = spec.loungeAccess,
                coverageOrLimit = "Per cardholder access policy",
                eligibilityNote = "Enrollment, guest limits, and visit caps vary by issuer and region.",
                expirationDate = "",
                sourceLabel = "$sourceLabel (${spec.lastVerifiedDate})",
                officialUrl = url,
                isVerified = true
            )
        }

        // Non-trackable verified perks
        spec?.benefits?.filter { !it.isTrackableCredit }?.forEach { perk ->
            list += UnifiedBenefitItem(
                id = "spec_${perk.id}",
                name = perk.name,
                group = classifyBenefitGroup(perk.name, perk.category),
                description = perk.summary,
                coverageOrLimit = if (perk.annualValueUsd > 0.0) {
                    "Up to ${CardWiseEngine.formatMoney(perk.annualValueUsd, card.currency)} • ${perk.frequencyLabel}"
                } else {
                    perk.frequencyLabel
                },
                eligibilityNote = "Activation or enrollment may be required; check official guide to benefits.",
                expirationDate = "",
                sourceLabel = "$sourceLabel (${spec.lastVerifiedDate})",
                officialUrl = url,
                isVerified = true
            )
        }

        // Verified Protections
        spec?.protections?.forEachIndexed { idx, prot ->
            list += UnifiedBenefitItem(
                id = "prot_${spec.productId}_$idx",
                name = prot,
                group = classifyProtectionGroup(prot),
                description = "Included protection listed in verified card product terms. Coverage limits, deductibles, and exclusions apply per issuer guide.",
                coverageOrLimit = "See official guide for limits & deductibles",
                eligibilityNote = "Eligible purchase or trip must typically be charged to this card.",
                expirationDate = "",
                sourceLabel = "$sourceLabel (${spec.lastVerifiedDate})",
                officialUrl = url,
                isVerified = true
            )
        }

        list.groupBy { it.group }
            .entries
            .sortedBy { it.key.ordinal }
    }

    var expandedGroups by remember(card.id) {
        mutableStateOf(groupedItems.take(2).map { it.key }.toSet())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("card_module_benefits_screen")
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            CardModuleTopBar(
                card = card,
                spec = spec,
                section = CardModuleSection.BENEFITS,
                onBack = onBack
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

        if (spec == null || verificationStatus == CardVerificationStatus.NOT_VERIFIED) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AmberBright.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = AmberBright, modifier = Modifier.size(18.dp))
                        Text(
                            text = "This card's official benefits catalog is not yet verified. Only benefits you explicitly track are listed — verify protections and credits directly with ${card.bankName}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        if (groupedItems.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(20.dp), borderWidth = 1.dp)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("No Verified Benefits Loaded", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Use Verify Terms on the wallet screen or add tracked credits in the Benefits hub to monitor allowances for this card.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(groupedItems, key = { it.key.name }) { (group, itemsInGroup) ->
                val isExpanded = group in expandedGroups
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(18.dp), borderWidth = 1.dp)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable {
                                expandedGroups = if (isExpanded) expandedGroups - group else expandedGroups + group
                            }
                            .testTag("benefit_group_${group.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(group.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = group.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${itemsInGroup.size} benefit${if (itemsInGroup.size == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse ${group.label}" else "Expand ${group.label}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = CardWiseMotion.accordionEnter(reducedMotion),
                        exit = CardWiseMotion.accordionExit(reducedMotion)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            itemsInGroup.forEach { item ->
                                BenefitRowCard(
                                    item = item,
                                    reducedMotion = reducedMotion,
                                    onOpenDetails = { selectedBenefit = item },
                                    onUpdateBenefitUsage = onUpdateBenefitUsage
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }

    selectedBenefit?.let { benefit ->
        AlertDialog(
            onDismissRequest = { selectedBenefit = null },
            title = { Text(benefit.name, fontWeight = FontWeight.Bold) },
            text = {
                AnimatedModalBody {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CardModuleBadgePill(
                            label = if (benefit.isVerified) "Verified Source" else "User Tracked",
                            tint = if (benefit.isVerified) EmeraldPrimary else AmberBright
                        )
                        Text(benefit.description, style = MaterialTheme.typography.bodyMedium)
                        CardModuleInfoTile("Coverage / Limit", benefit.coverageOrLimit, Modifier.fillMaxWidth())
                        CardModuleInfoTile("Eligibility & Deductibles", benefit.eligibilityNote, Modifier.fillMaxWidth())
                        if (benefit.expirationDate.isNotBlank()) {
                            CardModuleInfoTile("Expiration Date", benefit.expirationDate, Modifier.fillMaxWidth(), isMono = true)
                        }
                        CardModuleInfoTile("Source", benefit.sourceLabel, Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                if (benefit.officialUrl.isNotBlank()) {
                    Button(
                        onClick = { runCatching { uriHandler.openUri(benefit.officialUrl) } },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Official Terms")
                    }
                } else {
                    Button(onClick = { selectedBenefit = null }) { Text("Done") }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedBenefit = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun BenefitRowCard(
    item: UnifiedBenefitItem,
    reducedMotion: Boolean,
    onOpenDetails: () -> Unit,
    onUpdateBenefitUsage: (String, Double) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
            .clickable(onClick = onOpenDetails)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (item.trackedBenefit != null && item.trackedBenefit.remainingValue <= 0.01) {
                Icon(Icons.Default.CheckCircle, contentDescription = "Fully used", tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
            }
        }
        Text(
            text = item.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.coverageOrLimit,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Details",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        item.trackedBenefit?.let { ben ->
            val pct = if (ben.totalValue > 0.0) (ben.usedValue / ben.totalValue).toFloat().coerceIn(0f, 1f) else 0f
            val animatedPct by animateFloatAsState(
                targetValue = pct,
                animationSpec = tween(
                    durationMillis = CardWiseMotion.duration(CardWiseMotion.ChartMs, reducedMotion),
                    easing = CardWiseMotion.GentleDecelEasing
                ),
                label = "module_benefit_pct_${ben.id}"
            )
            val isFullyUsed = ben.remainingValue <= 0.01
            LinearProgressIndicator(
                progress = { animatedPct },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                color = if (isFullyUsed) EmeraldPrimary else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )
            if (!isFullyUsed) {
                val quickStep = when (ben.currency.uppercase()) {
                    "JPY", "KRW", "HUF" -> 2500.0
                    "INR" -> 1000.0
                    else -> 25.0
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onUpdateBenefitUsage(ben.id, (ben.usedValue + quickStep).coerceAtMost(ben.totalValue)) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("+${CardWiseEngine.formatMoney(quickStep, ben.currency)}", style = MaterialTheme.typography.labelSmall)
                    }
                    FilledTonalButton(
                        onClick = { onUpdateBenefitUsage(ben.id, ben.totalValue) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Mark Used", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

private fun classifyBenefitGroup(name: String, category: String): BenefitCategoryGroup {
    val text = "$name $category".lowercase()
    return when {
        "lounge" in text || "airport" in text || "priority pass" in text || "global entry" in text || "tsa" in text || "travel credit" in text || "clear" in text -> BenefitCategoryGroup.TRAVEL_LOUNGE
        "insurance" in text || "trip delay" in text || "trip cancellation" in text || "baggage" in text || "rental" in text -> BenefitCategoryGroup.TRAVEL_INSURANCE
        "cell phone" in text || "mobile phone" in text -> BenefitCategoryGroup.CELL_PHONE
        "warranty" in text -> BenefitCategoryGroup.EXTENDED_WARRANTY
        "purchase protection" in text || "return protection" in text -> BenefitCategoryGroup.PURCHASE_PROTECTION
        "dining" in text || "restaurant" in text || "resy" in text || "uber" in text || "doordash" in text -> BenefitCategoryGroup.DINING
        "entertainment" in text || "streaming" in text || "digital" in text || "movie" in text || "music" in text -> BenefitCategoryGroup.ENTERTAINMENT
        "shop" in text || "saks" in text || "retail" in text || "walmart" in text || "amazon" in text -> BenefitCategoryGroup.SHOPPING
        "member" in text || "status" in text || "dashpass" in text || "equinox" in text || "hotel" in text -> BenefitCategoryGroup.MEMBERSHIPS
        else -> BenefitCategoryGroup.OTHER
    }
}

private fun classifyProtectionGroup(protection: String): BenefitCategoryGroup {
    val text = protection.lowercase()
    return when {
        "cell" in text || "phone" in text -> BenefitCategoryGroup.CELL_PHONE
        "warranty" in text -> BenefitCategoryGroup.EXTENDED_WARRANTY
        "purchase" in text || "return" in text || "price" in text -> BenefitCategoryGroup.PURCHASE_PROTECTION
        "trip" in text || "travel" in text || "baggage" in text || "rental" in text || "auto" in text || "collision" in text || "evacuation" in text || "delay" in text -> BenefitCategoryGroup.TRAVEL_INSURANCE
        else -> BenefitCategoryGroup.OTHER
    }
}
