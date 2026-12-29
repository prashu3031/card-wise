package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.provider.Settings
import android.view.WindowManager
import java.io.File
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.CardWebMetadata
import com.example.ai.CardWebMetadataService
import com.example.ai.CardWiseAiService
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.CardWiseRepository
import com.example.data.ThemePreferences
import com.example.domain.CardArtworkCropConfig
import com.example.domain.CardArtworkMode
import com.example.domain.RewardCurrency
import com.example.domain.WalletColorPreferences
import com.example.firebase.configureAppCheck
import com.example.localization.LocalCardWiseStrings
import com.example.localization.stringsForLanguage
import com.example.model.CardBenefit
import com.example.model.CardOffer
import com.example.model.CardTransaction
import com.example.model.CardWiseDestination
import com.example.model.CreditCard
import com.example.model.DashboardPortfolioFilter
import com.example.model.FamilyMember
import com.example.model.PaymentRecord
import com.example.model.ReminderItem
import com.example.model.StatementSummaryEdits
import com.example.model.SubscriptionItem
import com.example.model.TravelTrip
import com.example.model.UserProfile
import com.example.model.WelcomeBonus
import com.example.security.CardWiseSecurityManager
import com.example.notifications.DESTINATION_BILLS
import com.example.notifications.EXTRA_OPEN_DESTINATION
import com.example.notifications.PaymentReminderScheduler
import com.example.ui.screens.AddEditCardDialog
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AnnualFeeOptimizerScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BenefitsScreen
import com.example.ui.screens.BillsScreen
import com.example.ui.screens.CardsScreen
import com.example.ui.screens.CreditHealthScreen
import com.example.ui.screens.ExpenseTrackerCallbacks
import com.example.ui.screens.ExpenseTrackerRootScreen
import com.example.ui.screens.ExpirationRadarScreen
import com.example.ui.screens.FamilyManagementScreen
import com.example.ui.screens.NotificationCenterScreen
import com.example.ui.screens.OffersScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.RewardsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmartWalletScreen
import com.example.ui.screens.SpendingAnalyticsScreen
import com.example.ui.screens.SubscriptionsScreen
import com.example.ui.screens.TransactionAlertsScreen
import com.example.ui.screens.TravelWalletScreen
import com.example.ai.ExtractedReceiptDraft
import com.example.ui.components.ExpenseEntryMode
import com.example.ui.components.QuickAddAction
import com.example.ui.components.QuickAddBottomSheet
import com.example.ui.components.QuickAddExpenseSheet
import com.example.ui.components.QuickAddPaymentSheet
import com.example.ui.components.ScanReceiptChooserSheet
import com.example.ui.components.ThemeOptionCard
import com.example.ui.components.WalletColorPickerSection
import com.example.ui.screens.WelcomeBonusTrackerScreen
import com.example.ui.theme.AnimatedModalBody
import com.example.ui.theme.CardWiseBackdrop
import com.example.ui.theme.CardWiseLoadingSkeleton
import com.example.ui.theme.CardWiseMotion
import com.example.ui.theme.CardWiseTheme
import com.example.ui.theme.CardWiseThemeOption
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DisplayPerformanceController
import com.example.ui.theme.GlassMaterialTier
import com.example.ui.theme.LocalCardWiseVisualStyle
import com.example.ui.theme.LocalDisplayRefreshRateHz
import com.example.ui.theme.appleLiquidGlassOptics
import com.example.ui.theme.drawerFrostedContainerColor
import com.example.ui.theme.drawerScrimColor
import com.example.ui.theme.livelyFrostedDrawerSurface
import com.example.ui.theme.livelyInnerGlassSurface
import com.example.ui.theme.pressableGlassScale
import com.example.ui.theme.rememberPrefersReducedMotion
import com.example.viewmodel.CardWiseUiState
import com.example.viewmodel.CardWiseViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    private var pendingExternalDestination by mutableStateOf<CardWiseDestination?>(null)
    private var activeRefreshRateHz by mutableFloatStateOf(60f)
    private var displayPerfController: DisplayPerformanceController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // CRITICAL: Initialize Firebase App Check before any Firebase AI or ViewModel access
        configureAppCheck(this, intent)
        extractExternalDestination(intent)
        displayPerfController = DisplayPerformanceController(this) { hz ->
            activeRefreshRateHz = hz
        }.also { it.start() }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        setContent {
            CompositionLocalProvider(LocalDisplayRefreshRateHz provides activeRefreshRateHz) {
                CardWiseRootApp(
                    externalDestination = pendingExternalDestination,
                    onConsumedExternalDestination = { pendingExternalDestination = null }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        displayPerfController?.refresh()
    }

    override fun onDestroy() {
        displayPerfController?.stop()
        displayPerfController = null
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractExternalDestination(intent)
    }

    private fun extractExternalDestination(intent: Intent?) {
        if (intent?.getStringExtra(EXTRA_OPEN_DESTINATION) == DESTINATION_BILLS) {
            pendingExternalDestination = CardWiseDestination.BILLS
            intent.removeExtra(EXTRA_OPEN_DESTINATION)
        }
    }
}

@Composable
private fun CardWiseRootApp(
    externalDestination: CardWiseDestination?,
    onConsumedExternalDestination: () -> Unit
) {
    val context = LocalContext.current
    val initialThemeMode = remember(context) { ThemePreferences.getSavedThemeMode(context) }
    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    if (currentUser == null) {
        CardWiseTheme(themeMode = initialThemeMode) {
            AuthScreen(
                onAuthSuccess = {
                    // authStateFlow automatically updates currentUser and enters the authenticated shell
                }
            )
        }
    } else {
        val user = currentUser!!
        key(user.uid) {
            AuthenticatedCardWiseApp(
                user = user,
                externalDestination = externalDestination,
                onConsumedExternalDestination = onConsumedExternalDestination
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedCardWiseApp(
    user: FirebaseUser,
    externalDestination: CardWiseDestination?,
    onConsumedExternalDestination: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: CardWiseViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val dbId = appContext.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(dbId)
                CardWiseViewModel(
                    repository = CardWiseRepository(firestore),
                    aiService = CardWiseAiService(appContext),
                    currentUserId = user.uid,
                    userDisplayName = user.displayName?.takeIf { it.isNotBlank() } ?: "CardWise Member",
                    userEmail = user.email,
                    webMetadataService = CardWebMetadataService(),
                    appContext = appContext
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    var hasNotificationPermission by remember {
        mutableStateOf(PaymentReminderScheduler.hasNotificationPermission(context))
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationPermission = PaymentReminderScheduler.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        PaymentReminderScheduler.markPermissionPrompted(context)
        if (granted) {
            viewModel.resyncDevicePaymentAlarms()
            viewModel.sendTestPaymentNotification()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Payment notifications disabled. You can turn them on anytime in Bills or Settings.")
            }
        }
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (PaymentReminderScheduler.hasNotificationPermission(context)) {
                hasNotificationPermission = true
                viewModel.resyncDevicePaymentAlarms()
            } else {
                val activity = context as? Activity
                val canShowPrompt = !PaymentReminderScheduler.hasPromptedPermissionOnce(context) ||
                    (activity != null && ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS))
                if (canShowPrompt) {
                    PaymentReminderScheduler.markPermissionPrompted(context)
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    val settingsIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    }
                    context.startActivity(settingsIntent)
                }
            }
        } else {
            hasNotificationPermission = true
            viewModel.resyncDevicePaymentAlarms()
        }
    }

    LaunchedEffect(Unit) {
        PaymentReminderScheduler.ensureNotificationChannel(appContext)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !hasNotificationPermission &&
            !PaymentReminderScheduler.hasPromptedPermissionOnce(context)
        ) {
            PaymentReminderScheduler.markPermissionPrompted(context)
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(externalDestination) {
        if (externalDestination != null) {
            viewModel.navigateTo(externalDestination, isDeepLink = true)
            onConsumedExternalDestination()
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { err ->
            snackbarHostState.showSnackbar(err)
            viewModel.clearError()
        }
    }

    val expenseCallbacks = remember(viewModel) { ExpenseTrackerCallbacks.fromViewModel(viewModel) }
    val resolvedDisplayName = user.displayName?.takeIf { it.isNotBlank() } ?: "CardWise Member"
    val shellActions = remember(viewModel, credentialManager, scope, snackbarHostState, requestNotificationPermission) {
        CardWiseShellActions(
            onNavigate = { dest -> viewModel.navigateTo(dest) },
            onNavigateBack = viewModel::navigateBack,
            onSwitchMode = viewModel::setDemoMode,
            onToggleLightDarkTheme = viewModel::toggleLightDarkTheme,
            onUpdateProfile = { updated ->
                CardWiseSecurityManager.setLockEnabledLocal(context, updated.biometricLockEnabled)
                viewModel.updateProfile(updated)
            },
            onSelectCard = viewModel::selectCard,
            onSaveCard = viewModel::saveCard,
            onDeleteCard = viewModel::deleteCard,
            onAnalyzeStatement = viewModel::analyzeUploadedStatement,
            onToggleDraftTx = viewModel::toggleDraftTransaction,
            onConfirmStatementImport = viewModel::confirmStatementImport,
            onConfirmNewCardImport = viewModel::confirmStatementImportToNewCard,
            onStatementReadError = viewModel::reportStatementError,
            onDismissStatementDraft = viewModel::dismissStatementDraft,
            onSyncCardMetadata = viewModel::refreshAllCardsMetadata,
            onLookupCardMetadata = viewModel::lookupMetadataForDraft,
            onUpdateBenefitUsage = viewModel::updateBenefitUsage,
            onUpdateValuation = viewModel::updateCardValuation,
            onSaveProductOverride = { card, fee, program, cur, base, dining, grocery, travel, gas, shopping, valCents, valLabel, rulesNote ->
                viewModel.saveCardProductOverride(
                    card = card,
                    annualFee = fee,
                    rewardProgram = program,
                    rewardCurrency = cur,
                    baseRate = base,
                    diningRate = dining,
                    groceryRate = grocery,
                    travelRate = travel,
                    gasRate = gas,
                    shoppingRate = shopping,
                    valuationCents = valCents,
                    valuationLabel = valLabel,
                    customRulesSummary = rulesNote
                )
            },
            onResetProductDefaults = viewModel::resetCardToVerifiedDefaults,
            onSetCustomBackground = viewModel::setCardCustomBackground,
            onSaveCustomArtwork = viewModel::saveCardCustomArtwork,
            onSetArtworkMode = viewModel::setCardArtworkMode,
            onSetArtworkVariant = viewModel::setCardArtworkVariant,
            onClearCustomBackground = viewModel::clearCardCustomBackground,
            onOpenCardTransactions = viewModel::openTransactionsForCard,
            onRecordPayment = { card, amt, type, ref -> viewModel.recordPayment(card, amt, type, ref) },
            onRecordQuickPayment = { card, amt, type, ref, date, method, notes ->
                viewModel.recordPayment(card, amt, type, ref, date, method, notes)
            },
            onRecordBillPayment = { card, amt, type, ref, date, method, notes, status ->
                viewModel.recordPayment(card, amt, type, ref, date, method, notes, status)
            },
            onUpdatePaymentRecord = viewModel::updatePaymentRecord,
            onDeletePaymentRecord = viewModel::deletePaymentRecord,
            onResyncPaymentAlerts = viewModel::resyncDevicePaymentAlarms,
            onScanReceiptBitmap = viewModel::scanReceiptBitmap,
            getCustomRulesSummary = viewModel::getCardCustomRulesSummary,
            onEnableNotifications = requestNotificationPermission,
            onSendTestNotification = viewModel::sendTestPaymentNotification,
            onGenerateReminders = viewModel::generateSmartReminders,
            onAddOffer = viewModel::addOffer,
            onUpdateOfferFlags = viewModel::updateOfferFlags,
            onAddWelcomeBonus = viewModel::addWelcomeBonus,
            onUpdateWelcomeBonus = viewModel::updateWelcomeBonus,
            onAddTransaction = viewModel::addTransaction,
            onUpdateTransactionAlert = viewModel::updateTransactionAlert,
            onBuildExportCsvContent = viewModel::buildExportCsvContent,
            onAddBenefit = viewModel::addBenefit,
            onAddSubscription = viewModel::addSubscription,
            onToggleSubscription = viewModel::toggleSubscription,
            onSendAiQuestion = viewModel::sendAiQuestion,
            onStopAiResponse = viewModel::stopAiResponse,
            onClearAiChat = viewModel::clearAiChat,
            onInviteFamilyMember = viewModel::inviteFamilyMember,
            onUpdateFamilyRole = viewModel::updateFamilyRole,
            onUpdateReminder = viewModel::updateReminder,
            onUpdateDashboardFilter = viewModel::updateDashboardFilter,
            onRefreshFx = { viewModel.refreshFxRates(silent = false) },
            onSetManualFx = viewModel::setManualFxRate,
            onClearManualFx = viewModel::clearManualFxRate,
            onExportJson = viewModel::buildExportJsonContent,
            onSaveTrip = viewModel::saveTrip,
            onDeleteTrip = viewModel::deleteTrip,
            onSignOut = {
                signOutUser(credentialManager = credentialManager, scope = scope)
            },
            onDeleteAccountData = {
                viewModel.deleteLiveAccountData(
                    onComplete = {
                        signOutUser(credentialManager = credentialManager, scope = scope)
                    }
                )
            },
            onShowFeedback = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
    }

    CardWiseAppShell(
        uiState = uiState,
        userDisplayName = resolvedDisplayName,
        userEmail = user.email,
        hasNotificationPermission = hasNotificationPermission,
        actions = shellActions,
        expenseCallbacks = expenseCallbacks,
        snackbarHostState = snackbarHostState,
        drawerState = drawerState
    )
}

@Immutable
data class CardWiseShellActions(
    val onNavigate: (CardWiseDestination) -> Unit = {},
    val onNavigateBack: () -> Unit = {},
    val onSwitchMode: (Boolean) -> Unit = {},
    val onToggleLightDarkTheme: (Boolean) -> Unit = {},
    val onUpdateProfile: (UserProfile) -> Unit = {},
    val onSelectCard: (String) -> Unit = {},
    val onSaveCard: (CreditCard, Boolean) -> Unit = { _, _ -> },
    val onDeleteCard: (String) -> Unit = {},
    val onAnalyzeStatement: (String, String, ByteArray) -> Unit = { _, _, _ -> },
    val onToggleDraftTx: (Int) -> Unit = {},
    val onConfirmStatementImport: (CreditCard, Boolean, StatementSummaryEdits) -> Unit = { _, _, _ -> },
    val onConfirmNewCardImport: (CreditCard) -> Unit = {},
    val onStatementReadError: (String) -> Unit = {},
    val onDismissStatementDraft: () -> Unit = {},
    val onSyncCardMetadata: () -> Unit = {},
    val onLookupCardMetadata: (String, String, (CardWebMetadata) -> Unit) -> Unit = { _, _, _ -> },
    val onUpdateBenefitUsage: (String, Double) -> Unit = { _, _ -> },
    val onUpdateValuation: (CreditCard, Double, String) -> Unit = { _, _, _ -> },
    val onSaveProductOverride: (CreditCard, Double, String, RewardCurrency, Double, Double, Double, Double, Double, Double, Double, String, String) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    val onResetProductDefaults: (CreditCard) -> Unit = {},
    val onSetCustomBackground: (CreditCard, Uri) -> Unit = { _, _ -> },
    val onSaveCustomArtwork: (CreditCard, Uri, CardArtworkCropConfig, File?, (Boolean) -> Unit) -> Unit = { _, _, _, _, cb -> cb(false) },
    val onSetArtworkMode: (CreditCard, CardArtworkMode) -> Unit = { _, _ -> },
    val onSetArtworkVariant: (CreditCard, String) -> Unit = { _, _ -> },
    val onClearCustomBackground: (CreditCard) -> Unit = {},
    val onOpenCardTransactions: (String) -> Unit = {},
    val onRecordPayment: (CreditCard, Double, String, String) -> Unit = { _, _, _, _ -> },
    val onRecordQuickPayment: (CreditCard, Double, String, String, String, String, String) -> Unit = { _, _, _, _, _, _, _ -> },
    val onRecordBillPayment: (CreditCard, Double, String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _, _, _ -> },
    val onUpdatePaymentRecord: (PaymentRecord, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    val onDeletePaymentRecord: (PaymentRecord) -> Unit = {},
    val onResyncPaymentAlerts: () -> Unit = {},
    val onScanReceiptBitmap: suspend (android.graphics.Bitmap) -> Result<ExtractedReceiptDraft> = {
        Result.failure(IllegalStateException("Receipt scanning is unavailable."))
    },
    val getCustomRulesSummary: (String) -> String? = { null },
    val onEnableNotifications: () -> Unit = {},
    val onSendTestNotification: () -> Unit = {},
    val onGenerateReminders: () -> Unit = {},
    val onAddOffer: (CardOffer) -> Unit = {},
    val onUpdateOfferFlags: (CardOffer, Boolean, Boolean, Boolean) -> Unit = { _, _, _, _ -> },
    val onAddWelcomeBonus: (WelcomeBonus) -> Unit = {},
    val onUpdateWelcomeBonus: (String, Double, Boolean) -> Unit = { _, _, _ -> },
    val onAddTransaction: (CardTransaction) -> Unit = {},
    val onUpdateTransactionAlert: (String, String, String) -> Unit = { _, _, _ -> },
    val onBuildExportCsvContent: () -> String = { "" },
    val onAddBenefit: (CardBenefit) -> Unit = {},
    val onAddSubscription: (SubscriptionItem) -> Unit = {},
    val onToggleSubscription: (String, Boolean) -> Unit = { _, _ -> },
    val onSendAiQuestion: (String) -> Unit = {},
    val onStopAiResponse: () -> Unit = {},
    val onClearAiChat: () -> Unit = {},
    val onInviteFamilyMember: (FamilyMember) -> Unit = {},
    val onUpdateFamilyRole: (String, String, String) -> Unit = { _, _, _ -> },
    val onUpdateReminder: (ReminderItem, Boolean, String, Boolean) -> Unit = { _, _, _, _ -> },
    val onUpdateDashboardFilter: (DashboardPortfolioFilter) -> Unit = {},
    val onRefreshFx: () -> Unit = {},
    val onSetManualFx: (String, Double) -> Unit = { _, _ -> },
    val onClearManualFx: (String) -> Unit = {},
    val onExportJson: () -> String = { "{}" },
    val onSaveTrip: (TravelTrip, Boolean) -> Unit = { _, _ -> },
    val onDeleteTrip: (String) -> Unit = {},
    val onSignOut: () -> Unit = {},
    val onDeleteAccountData: () -> Unit = {},
    val onShowFeedback: (String) -> Unit = {}
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CardWiseAppShell(
    uiState: CardWiseUiState,
    userDisplayName: String,
    userEmail: String?,
    hasNotificationPermission: Boolean,
    actions: CardWiseShellActions,
    expenseCallbacks: ExpenseTrackerCallbacks,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    drawerState: androidx.compose.material3.DrawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Intercept system back to return through internal screen history to Overview
    BackHandler(enabled = drawerState.isOpen || uiState.currentDestination != CardWiseDestination.OVERVIEW) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            actions.onNavigateBack()
        }
    }

    val unreadReminderCount = remember(uiState.portfolio.reminders) {
        uiState.portfolio.reminders.count { !it.read && !it.resolved }
    }

    var showThemeDialog by remember { mutableStateOf(false) }
    var showHomeAddCardDialog by remember { mutableStateOf(false) }
    var cardsResetSignal by remember { mutableStateOf(0) }
    var walletColors by remember { mutableStateOf(WalletColorPreferences.getAllCardColors(context)) }
    var showQuickAddSheet by remember { mutableStateOf(false) }
    var activeQuickFlow by remember { mutableStateOf<QuickAddAction?>(null) }
    var pendingReceiptDraft by remember { mutableStateOf<ExtractedReceiptDraft?>(null) }
    var pendingReceiptUri by remember { mutableStateOf<Uri?>(null) }

    val quickStatementPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val contentResolver = context.contentResolver
                val mime = contentResolver.getType(uri) ?: "application/octet-stream"
                var fileName = "statement"
                contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && idx >= 0) {
                        fileName = cursor.getString(idx) ?: "statement"
                    }
                }
                val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null && bytes.isNotEmpty()) {
                    actions.onAnalyzeStatement(fileName, mime, bytes)
                    if (uiState.currentDestination != CardWiseDestination.CARDS &&
                        uiState.currentDestination != CardWiseDestination.EXPENSE_TRACKER
                    ) {
                        actions.onNavigate(CardWiseDestination.CARDS)
                    }
                } else {
                    actions.onStatementReadError("The selected file appears to be empty.")
                }
            } catch (e: Exception) {
                actions.onStatementReadError("Could not read statement: ${e.localizedMessage ?: "Permission or format error"}")
            }
        }
    }

    val primaryDestinations = remember {
        listOf(
            CardWiseDestination.OVERVIEW,
            CardWiseDestination.EXPENSE_TRACKER,
            CardWiseDestination.CARDS,
            CardWiseDestination.BILLS
        )
    }
    val destinationListStates = remember {
        CardWiseDestination.entries.associateWith { LazyListState() }
    }
    val saveableStateHolder = rememberSaveableStateHolder()

    val lifecycleOwner = LocalLifecycleOwner.current
    val remoteBiometricEnabled = uiState.portfolio.profile.biometricLockEnabled
    val localBiometricEnabled = remember(remoteBiometricEnabled) {
        if (CardWiseSecurityManager.hasLocalLockSetting(context)) {
            CardWiseSecurityManager.isLockEnabledLocal(context)
        } else {
            remoteBiometricEnabled
        }
    }
    var biometricEnabled by remember { mutableStateOf(localBiometricEnabled) }
    var biometricUnlocked by remember { mutableStateOf(!localBiometricEnabled) }
    var biometricStatusMessage by remember { mutableStateOf<String?>(null) }
    var promptInFlight by remember { mutableStateOf(false) }

    // Mirror profile updates into local flag so cold start locks instantly before Firestore connects
    LaunchedEffect(remoteBiometricEnabled, uiState.isLoading) {
        if (!uiState.isLoading) {
            if (!CardWiseSecurityManager.hasLocalLockSetting(context)) {
                CardWiseSecurityManager.setLockEnabledLocal(context, remoteBiometricEnabled)
                biometricEnabled = remoteBiometricEnabled
                if (remoteBiometricEnabled) biometricUnlocked = false
            } else {
                biometricEnabled = CardWiseSecurityManager.isLockEnabledLocal(context)
            }
        }
    }

    // Apply FLAG_SECURE privacy shield if enabled in Security & Privacy settings
    LaunchedEffect(uiState.currentDestination, biometricUnlocked) {
        val window = CardWiseSecurityManager.findFragmentActivity(context)?.window ?: return@LaunchedEffect
        if (CardWiseSecurityManager.isPrivacyShieldEnabled(context)) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    fun triggerBiometricUnlock() {
        if (promptInFlight || !biometricEnabled || biometricUnlocked) return
        val activity = CardWiseSecurityManager.findFragmentActivity(context)
        if (activity == null) {
            biometricStatusMessage = "Device authentication is unavailable in this window."
            return
        }
        if (!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
        promptInFlight = true
        CardWiseSecurityManager.promptUnlock(
            activity = activity,
            onAuthenticated = {
                promptInFlight = false
                biometricUnlocked = true
                biometricStatusMessage = null
                CardWiseSecurityManager.clearBackgroundTimestamp(context)
            },
            onError = { msg ->
                promptInFlight = false
                biometricStatusMessage = msg
            },
            onCancelled = {
                promptInFlight = false
                biometricStatusMessage = "Authentication cancelled. Tap Unlock to try again."
            },
            onUnavailableFallback = { reason ->
                promptInFlight = false
                biometricUnlocked = true
                biometricStatusMessage = null
                actions.onShowFeedback(reason)
            }
        )
    }

    // Lock reliably when app goes to background & re-prompt on reopen based on timeout
    DisposableEffect(lifecycleOwner, biometricEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    val activity = CardWiseSecurityManager.findFragmentActivity(context)
                    if (biometricEnabled && activity?.isChangingConfigurations != true) {
                        CardWiseSecurityManager.recordAppBackgrounded(context)
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    val latestEnabled = if (CardWiseSecurityManager.hasLocalLockSetting(context)) {
                        CardWiseSecurityManager.isLockEnabledLocal(context)
                    } else {
                        remoteBiometricEnabled
                    }
                    biometricEnabled = latestEnabled
                    if (!latestEnabled) {
                        biometricUnlocked = true
                        biometricStatusMessage = null
                    } else if (CardWiseSecurityManager.shouldRelockOnResume(context)) {
                        biometricUnlocked = false
                        biometricStatusMessage = null
                        triggerBiometricUnlock()
                    } else if (!biometricUnlocked) {
                        triggerBiometricUnlock()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Initial cold-start prompt once the UI is ready and locked
    LaunchedEffect(biometricEnabled, biometricUnlocked) {
        if (!biometricEnabled) {
            biometricUnlocked = true
            biometricStatusMessage = null
        } else if (!biometricUnlocked) {
            triggerBiometricUnlock()
        }
    }

    val localizedStrings = remember(uiState.portfolio.profile.preferredLanguage) {
        stringsForLanguage(uiState.portfolio.profile.preferredLanguage)
    }

    CompositionLocalProvider(
        LocalCardWiseStrings provides localizedStrings
    ) {
    CardWiseTheme(
        themeMode = uiState.portfolio.profile.themeMode
    ) {
        val style = LocalCardWiseVisualStyle.current
        val reducedMotion = rememberPrefersReducedMotion()
        val l10n = LocalCardWiseStrings.current
        if (biometricEnabled && !biometricUnlocked) {
            CardWiseBackdrop {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .widthIn(max = 360.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.90f))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(28.dp))
                            .padding(28.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = l10n.biometricLockedTitle,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = l10n.biometricLockedTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = biometricStatusMessage ?: l10n.biometricLockedSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { triggerBiometricUnlock() },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("biometric_unlock_button")
                        ) {
                            Text(l10n.unlockWithBiometrics)
                        }
                    }
                }
            }
        } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val drawerWidth = (maxWidth * 0.84f).coerceIn(272.dp, 360.dp)
            val drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = true,
            scrimColor = style.drawerScrimColor(),
            drawerContent = {
                ModalDrawerSheet(
                    drawerShape = drawerShape,
                    drawerContainerColor = style.drawerFrostedContainerColor(),
                    drawerContentColor = MaterialTheme.colorScheme.onSurface,
                    drawerTonalElevation = 0.dp,
                    windowInsets = WindowInsets.safeDrawing,
                    modifier = Modifier
                        .width(drawerWidth)
                        .fillMaxHeight()
                        .zIndex(20f)
                        .livelyFrostedDrawerSurface(shape = drawerShape)
                        .testTag("navigation_drawer_sheet")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 12.dp, bottom = 24.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    if (style.isDark) Color.White.copy(alpha = 0.06f)
                                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (style.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CreditCard,
                                    contentDescription = "CardWise",
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CardWise",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${style.option.label} Theme",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )

                        val groups = remember {
                            listOf("Core", "Intelligence", "Rewards", "Insights", "Portfolio", "Account")
                        }
                        groups.forEach { group ->
                            Text(
                                text = group.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                            )
                            CardWiseDestination.entries.filter { it.group == group }.forEach { dest ->
                                val selected = uiState.currentDestination == dest
                                NavigationDrawerItem(
                                    label = {
                                        Text(
                                            text = dest.title,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    selected = selected,
                                    onClick = {
                                        actions.onNavigate(dest)
                                        scope.launch { drawerState.close() }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = destinationIcon(dest),
                                            contentDescription = dest.title
                                        )
                                    },
                                    badge = if (dest == CardWiseDestination.NOTIFICATIONS && unreadReminderCount > 0) {
                                        { Badge { Text("$unreadReminderCount") } }
                                    } else null,
                                    colors = NavigationDrawerItemDefaults.colors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(
                                            alpha = if (style.isDark) 0.45f else 0.85f
                                        ),
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = if (style.isDark) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimaryContainer,
                                        unselectedContainerColor = Color.Transparent,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .padding(horizontal = 12.dp, vertical = 2.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("drawer_item_${dest.name.lowercase()}")
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }
        ) {
            CardWiseBackdrop {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavigationRail = maxWidth >= 600.dp

                    Scaffold(
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onBackground,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            TopAppBar(
                                title = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (uiState.currentDestination == CardWiseDestination.OVERVIEW) {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(MaterialTheme.colorScheme.primary),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CreditCard,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Text(
                                                text = "CardWise",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        } else {
                                            Text(
                                                text = uiState.currentDestination.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                },
                                navigationIcon = {
                                    IconButton(
                                        onClick = { scope.launch { drawerState.open() } },
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("open_drawer_button")
                                    ) {
                                        Icon(Icons.Default.Menu, contentDescription = "Open navigation menu")
                                    }
                                },
                                actions = {
                                    val orbTint = if (style.isDark) Color(0xFF222A35).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.66f)
                                    val orbIconInk = if (style.isDark) Color(0xFFF3F5F8) else MaterialTheme.colorScheme.onSurfaceVariant
                                    if (uiState.currentDestination == CardWiseDestination.CARDS) {
                                        IconButton(
                                            onClick = { quickStatementPicker.launch(arrayOf("*/*")) },
                                            enabled = !uiState.isExtractingStatement,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("upload_statement_button")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .livelyInnerGlassSurface(
                                                        shape = CircleShape,
                                                        tintColor = orbTint,
                                                        accentColor = MaterialTheme.colorScheme.primary,
                                                        tier = GlassMaterialTier.CLEAR_GLASS
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (uiState.isExtractingStatement) {
                                                    androidx.compose.material3.CircularProgressIndicator(
                                                        modifier = Modifier.size(16.dp),
                                                        strokeWidth = 2.dp,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Default.UploadFile,
                                                        contentDescription = "Import statement (PDF or CSV)",
                                                        tint = orbIconInk,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    val isOnAiScreen = uiState.currentDestination == CardWiseDestination.AI_ASSISTANT
                                    IconButton(
                                        onClick = { actions.onNavigate(CardWiseDestination.AI_ASSISTANT) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("open_ai_assistant_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .livelyInnerGlassSurface(
                                                    shape = CircleShape,
                                                    tintColor = if (isOnAiScreen) {
                                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
                                                    } else {
                                                        orbTint
                                                    },
                                                    accentColor = MaterialTheme.colorScheme.primary,
                                                    tier = GlassMaterialTier.CLEAR_GLASS
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = "Open AI Financial Assistant",
                                                tint = if (isOnAiScreen) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
                                                },
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { showThemeDialog = true },
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("open_theme_picker_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .livelyInnerGlassSurface(
                                                    shape = CircleShape,
                                                    tintColor = orbTint,
                                                    accentColor = Color(0xFF94A3B8),
                                                    tier = GlassMaterialTier.CLEAR_GLASS
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Palette,
                                                contentDescription = "Choose Theme or Liquid Glass",
                                                tint = orbIconInk,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { actions.onNavigate(CardWiseDestination.NOTIFICATIONS) },
                                        modifier = Modifier
                                            .padding(end = 4.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("topbar_notifications_button")
                                    ) {
                                        Box(
                                            modifier = Modifier.size(48.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .livelyInnerGlassSurface(
                                                        shape = CircleShape,
                                                        tintColor = orbTint,
                                                        accentColor = Color(0xFF94A3B8),
                                                        tier = GlassMaterialTier.CLEAR_GLASS
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Default.Notifications,
                                                    contentDescription = "Notification Center",
                                                    tint = orbIconInk,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            if (unreadReminderCount > 0) {
                                                Badge(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(top = 4.dp, end = 2.dp)
                                                        .testTag("topbar_notifications_badge")
                                                ) {
                                                    Text(
                                                        text = if (unreadReminderCount > 99) "99+" else "$unreadReminderCount",
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = Color.Transparent,
                                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                                    actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        },
                        bottomBar = {
                            val isImeOpen = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
                            if (!useNavigationRail && !(isImeOpen && uiState.currentDestination == CardWiseDestination.AI_ASSISTANT)) {
                                FloatingPillBottomDock(
                                    currentDestination = uiState.currentDestination,
                                    onSelectDestination = actions.onNavigate,
                                    onCenterAction = { showQuickAddSheet = true }
                                )
                            }
                        }
                    ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavigationRail) {
                            NavigationRail {
                                primaryDestinations.forEach { dest ->
                                    val isSel = uiState.currentDestination == dest
                                    val railScale by animateFloatAsState(
                                        targetValue = if (isSel && !reducedMotion) 1.08f else 1.0f,
                                        animationSpec = if (reducedMotion) tween(0) else CardWiseMotion.IndicatorSpring,
                                        label = "rail_icon_scale"
                                    )
                                    NavigationRailItem(
                                        selected = isSel,
                                        onClick = { actions.onNavigate(dest) },
                                        icon = {
                                            Icon(
                                                imageVector = destinationIcon(dest),
                                                contentDescription = dest.title,
                                                modifier = Modifier.graphicsLayer {
                                                    scaleX = railScale
                                                    scaleY = railScale
                                                }
                                            )
                                        },
                                        label = { Text(l10n.shortNavLabel(dest)) }
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 880.dp)
                                    .fillMaxSize()
                            ) {
                            AnimatedContent(
                                targetState = uiState.isLoading,
                                transitionSpec = {
                                    if (reducedMotion) {
                                        EnterTransition.None togetherWith ExitTransition.None
                                    } else {
                                        fadeIn(tween(CardWiseMotion.StandardMs, easing = CardWiseMotion.EnterEasing)) togetherWith
                                            fadeOut(tween(CardWiseMotion.FastMs, easing = CardWiseMotion.ExitEasing))
                                    }
                                },
                                label = "loading_to_content"
                            ) { isLoading ->
                                if (isLoading) {
                                    CardWiseLoadingSkeleton()
                                } else {
                                    AnimatedContent(
                                        targetState = uiState.currentDestination,
                                        contentKey = { it.name },
                                        transitionSpec = {
                                            CardWiseMotion.pageSlideTransform(
                                                isForward = uiState.navIsForward,
                                                reducedMotion = reducedMotion,
                                                isDeepLink = uiState.navIsDeepLink
                                            )
                                        },
                                        label = "primary_destination_transition"
                                    ) { targetDest ->
                                        saveableStateHolder.SaveableStateProvider(key = targetDest.name) {
                                        when (targetDest) {
                                            CardWiseDestination.OVERVIEW -> OverviewScreen(
                                                uiState = uiState,
                                                onNavigate = { dest ->
                                                    if (dest == CardWiseDestination.CARDS) {
                                                        cardsResetSignal++
                                                    }
                                                    actions.onNavigate(dest)
                                                },
                                                walletColorOverrides = walletColors,
                                                onSelectCard = actions.onSelectCard,
                                                onAddCardClick = { showHomeAddCardDialog = true },
                                                onSwitchMode = actions.onSwitchMode,
                                                onUpdateDashboardFilter = actions.onUpdateDashboardFilter,
                                                onRefreshFx = actions.onRefreshFx,
                                                listState = destinationListStates.getValue(CardWiseDestination.OVERVIEW)
                                            )

                                            CardWiseDestination.EXPENSE_TRACKER -> ExpenseTrackerRootScreen(
                                                uiState = uiState,
                                                callbacks = expenseCallbacks
                                            )

                                            CardWiseDestination.CARDS -> CardsScreen(
                                                uiState = uiState,
                                                selectedCardId = uiState.selectedCardId,
                                                walletColorOverrides = walletColors,
                                                resetToOverviewSignal = cardsResetSignal,
                                                onSelectCard = actions.onSelectCard,
                                                onSaveCard = actions.onSaveCard,
                                                onDeleteCard = actions.onDeleteCard,
                                                onAnalyzeStatement = actions.onAnalyzeStatement,
                                                onToggleDraftTx = actions.onToggleDraftTx,
                                                onConfirmStatementImport = actions.onConfirmStatementImport,
                                                onConfirmNewCardImport = actions.onConfirmNewCardImport,
                                                onStatementReadError = actions.onStatementReadError,
                                                onDismissStatementDraft = actions.onDismissStatementDraft,
                                                onSyncCardMetadata = actions.onSyncCardMetadata,
                                                onLookupCardMetadata = actions.onLookupCardMetadata,
                                                onUpdateBenefitUsage = actions.onUpdateBenefitUsage,
                                                onUpdateValuation = actions.onUpdateValuation,
                                                onSaveProductOverride = actions.onSaveProductOverride,
                                                onResetProductDefaults = actions.onResetProductDefaults,
                                                onSetCustomBackground = actions.onSetCustomBackground,
                                                onSaveCustomArtwork = actions.onSaveCustomArtwork,
                                                onSetArtworkMode = actions.onSetArtworkMode,
                                                onSetArtworkVariant = actions.onSetArtworkVariant,
                                                onClearCustomBackground = actions.onClearCustomBackground,
                                                onOpenCardTransactions = actions.onOpenCardTransactions,
                                                onOpenBills = { actions.onNavigate(CardWiseDestination.BILLS) },
                                                onOpenSmartWallet = { actions.onNavigate(CardWiseDestination.SMART_WALLET) },
                                                onOpenTravelWallet = { actions.onNavigate(CardWiseDestination.TRAVEL_WALLET) },
                                                onRecordPayment = actions.onRecordPayment,
                                                getCustomRulesSummary = actions.getCustomRulesSummary,
                                                onSwitchMode = actions.onSwitchMode,
                                                listState = destinationListStates.getValue(CardWiseDestination.CARDS)
                                            )

                                            CardWiseDestination.BILLS -> BillsScreen(
                                                uiState = uiState,
                                                hasNotificationPermission = hasNotificationPermission,
                                                onEnableNotifications = actions.onEnableNotifications,
                                                onSendTestNotification = actions.onSendTestNotification,
                                                onRecordPayment = actions.onRecordPayment,
                                                onRecordBillPayment = actions.onRecordBillPayment,
                                                onUpdatePaymentRecord = actions.onUpdatePaymentRecord,
                                                onDeletePaymentRecord = actions.onDeletePaymentRecord,
                                                onResyncPaymentAlerts = actions.onResyncPaymentAlerts,
                                                onGenerateReminders = actions.onGenerateReminders,
                                                onOpenNotifications = { actions.onNavigate(CardWiseDestination.NOTIFICATIONS) },
                                                onSwitchMode = actions.onSwitchMode,
                                                listState = destinationListStates.getValue(CardWiseDestination.BILLS)
                                            )

                                            CardWiseDestination.REWARDS -> RewardsScreen(
                                                uiState = uiState,
                                                onUpdateCard = { actions.onSaveCard(it, true) },
                                                onUpdateValuation = actions.onUpdateValuation,
                                                onOpenRadar = { actions.onNavigate(CardWiseDestination.EXPIRATION_RADAR) },
                                                onSwitchMode = actions.onSwitchMode,
                                                listState = destinationListStates.getValue(CardWiseDestination.REWARDS)
                                            )

                                            CardWiseDestination.OFFERS -> OffersScreen(
                                                uiState = uiState,
                                                onAddOffer = actions.onAddOffer,
                                                onUpdateOfferFlags = actions.onUpdateOfferFlags,
                                                onSwitchMode = actions.onSwitchMode
                                            )

                                            CardWiseDestination.SMART_WALLET -> SmartWalletScreen(
                                                uiState = uiState,
                                                onNavigate = actions.onNavigate,
                                                onSwitchMode = actions.onSwitchMode
                                            )

                                            CardWiseDestination.TRAVEL_WALLET -> TravelWalletScreen(
                                                uiState = uiState,
                                                onSaveTrip = actions.onSaveTrip,
                                                onDeleteTrip = actions.onDeleteTrip,
                                                onRefreshFx = actions.onRefreshFx,
                                                onSwitchMode = actions.onSwitchMode
                                            )

                                            CardWiseDestination.EXPIRATION_RADAR -> ExpirationRadarScreen(
                                                uiState = uiState,
                                                onSwitchMode = actions.onSwitchMode
                                            )

                                            CardWiseDestination.FEE_OPTIMIZER -> AnnualFeeOptimizerScreen(
                                                uiState = uiState,
                                                onSwitchMode = actions.onSwitchMode
                                            )

                                            CardWiseDestination.WELCOME_BONUSES -> WelcomeBonusTrackerScreen(
                                                uiState = uiState,
                                                onAddBonus = actions.onAddWelcomeBonus,
                                                onUpdateBonus = actions.onUpdateWelcomeBonus,
                                                onSwitchMode = actions.onSwitchMode
                                            )

                                            CardWiseDestination.TRANSACTION_ALERTS -> TransactionAlertsScreen(
                                                uiState = uiState,
                                                onAddTransaction = actions.onAddTransaction,
                                                onUpdateAlert = actions.onUpdateTransactionAlert,
                                                onSwitchMode = actions.onSwitchMode
                                            )

                                            CardWiseDestination.ANALYTICS -> SpendingAnalyticsScreen(
                                                uiState = uiState,
                                                onExportCsv = actions.onBuildExportCsvContent,
                                                onExportFeedback = actions.onShowFeedback,
                                                onSwitchMode = actions.onSwitchMode
                                            )

                                            CardWiseDestination.CREDIT_HEALTH -> CreditHealthScreen(
                                                uiState = uiState,
                                                onSwitchMode = actions.onSwitchMode
                                            )

                                            CardWiseDestination.BENEFITS -> BenefitsScreen(
                                                uiState = uiState,
                                                onAddBenefit = actions.onAddBenefit,
                                                onUpdateBenefitUsage = actions.onUpdateBenefitUsage,
                                                onSwitchMode = actions.onSwitchMode
                                            )

                                            CardWiseDestination.SUBSCRIPTIONS -> SubscriptionsScreen(
                                                uiState = uiState,
                                                onAddSubscription = actions.onAddSubscription,
                                                onToggleSubscription = actions.onToggleSubscription,
                                                onSwitchMode = actions.onSwitchMode
                                            )

                                            CardWiseDestination.AI_ASSISTANT -> AiAssistantScreen(
                                                uiState = uiState,
                                                onSendQuestion = actions.onSendAiQuestion,
                                                onClearChat = actions.onClearAiChat,
                                                onSwitchMode = actions.onSwitchMode,
                                                onStopResponse = actions.onStopAiResponse
                                            )

                                            CardWiseDestination.FAMILY -> FamilyManagementScreen(
                                                uiState = uiState,
                                                onInviteMember = actions.onInviteFamilyMember,
                                                onUpdateRole = actions.onUpdateFamilyRole,
                                                onSwitchMode = actions.onSwitchMode
                                            )

                                            CardWiseDestination.NOTIFICATIONS -> NotificationCenterScreen(
                                                uiState = uiState,
                                                hasNotificationPermission = hasNotificationPermission,
                                                onEnableNotifications = actions.onEnableNotifications,
                                                onSendTestNotification = actions.onSendTestNotification,
                                                onGenerateReminders = actions.onGenerateReminders,
                                                onUpdateReminder = actions.onUpdateReminder,
                                                onSwitchMode = actions.onSwitchMode
                                            )

                                            CardWiseDestination.SETTINGS -> SettingsScreen(
                                                uiState = uiState,
                                                userDisplayName = userDisplayName,
                                                userEmail = userEmail,
                                                hasNotificationPermission = hasNotificationPermission,
                                                onEnableNotifications = actions.onEnableNotifications,
                                                onSendTestNotification = actions.onSendTestNotification,
                                                onUpdateProfile = actions.onUpdateProfile,
                                                onSwitchMode = actions.onSwitchMode,
                                                onExportCsv = actions.onBuildExportCsvContent,
                                                onFeedback = actions.onShowFeedback,
                                                onSignOut = actions.onSignOut,
                                                onDeleteAccountData = actions.onDeleteAccountData,
                                                onRefreshFx = actions.onRefreshFx,
                                                onSetManualFx = actions.onSetManualFx,
                                                onClearManualFx = actions.onClearManualFx,
                                                onExportJson = actions.onExportJson
                                            )
                                        }
                                        }
                                    }
                                }
                            }
                            }
                        }
                    }
                }
            }
        }
        }

        if (showThemeDialog) {
            val systemDark = isSystemInDarkTheme()
            val rawTheme = uiState.portfolio.profile.themeMode
            val isSystemMode = rawTheme.equals("SYSTEM", ignoreCase = true)
            val activeTheme = CardWiseThemeOption.resolve(rawTheme, systemDark)
            AlertDialog(
                onDismissRequest = { showThemeDialog = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 0.dp,
                properties = DialogProperties(usePlatformDefaultWidth = false),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(l10n.chooseThemeTitle, fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    AnimatedModalBody {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilterChip(
                            selected = isSystemMode,
                            onClick = {
                                actions.onUpdateProfile(
                                    uiState.portfolio.profile.copy(themeMode = "SYSTEM")
                                )
                                showThemeDialog = false
                            },
                            label = { Text(l10n.followSystemTheme) },
                            modifier = Modifier.testTag("theme_option_system")
                        )
                        CardWiseThemeOption.entries.forEach { option ->
                            ThemeOptionCard(
                                option = option,
                                selected = !isSystemMode && activeTheme == option,
                                onClick = {
                                    actions.onUpdateProfile(
                                        uiState.portfolio.profile.copy(themeMode = option.key)
                                    )
                                    showThemeDialog = false
                                }
                            )
                        }
                        if (uiState.portfolio.cards.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            WalletColorPickerSection(
                                cards = uiState.portfolio.cards,
                                initialCardId = uiState.selectedCardId,
                                walletColors = walletColors,
                                onSelectColorForCard = { cardId, argb ->
                                    WalletColorPreferences.saveCardColor(context, cardId, argb)
                                    walletColors = walletColors + (cardId to argb)
                                },
                                onApplyColorToAll = { argb ->
                                    val ids = uiState.portfolio.cards.map { it.id }
                                    WalletColorPreferences.saveAllCardsColor(context, ids, argb)
                                    walletColors = ids.associateWith { argb }
                                },
                                onResetCardColor = { cardId ->
                                    WalletColorPreferences.resetCardColor(context, cardId)
                                    walletColors = walletColors - cardId
                                }
                            )
                        }
                    }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showThemeDialog = false }) {
                        Text(l10n.done)
                    }
                }
            )
        }

        if (showHomeAddCardDialog) {
            AddEditCardDialog(
                initial = null,
                defaultHolder = uiState.portfolio.profile.displayName,
                defaultCountryCode = uiState.portfolio.profile.homeCountryCode,
                defaultCurrency = uiState.portfolio.profile.effectiveDisplayCurrency,
                onLookupMetadata = actions.onLookupCardMetadata,
                onDismiss = { showHomeAddCardDialog = false },
                onSave = { card, isEdit ->
                    actions.onSaveCard(card, isEdit)
                    if (card.id.isNotBlank()) {
                        actions.onSelectCard(card.id)
                    }
                    showHomeAddCardDialog = false
                }
            )
        }

        if (showQuickAddSheet) {
            QuickAddBottomSheet(
                onSelectAction = { action ->
                    showQuickAddSheet = false
                    pendingReceiptDraft = null
                    pendingReceiptUri = null
                    when (action) {
                        QuickAddAction.IMPORT_STATEMENT -> quickStatementPicker.launch(arrayOf("*/*"))
                        else -> activeQuickFlow = action
                    }
                },
                onDismiss = { showQuickAddSheet = false }
            )
        }

        when (activeQuickFlow) {
            QuickAddAction.ADD_EXPENSE -> QuickAddExpenseSheet(
                mode = ExpenseEntryMode.PURCHASE,
                cards = uiState.portfolio.cards,
                activeCardId = uiState.selectedCardId,
                defaultCurrency = uiState.portfolio.profile.effectiveDisplayCurrency,
                isDemoMode = uiState.isDemoMode,
                initialDraft = pendingReceiptDraft,
                initialReceiptUri = pendingReceiptUri,
                onScanReceiptBitmap = actions.onScanReceiptBitmap,
                onSaveTransaction = actions.onAddTransaction,
                onDismiss = {
                    activeQuickFlow = null
                    pendingReceiptDraft = null
                    pendingReceiptUri = null
                }
            )

            QuickAddAction.OTHER_TRANSACTION -> QuickAddExpenseSheet(
                mode = ExpenseEntryMode.OTHER,
                cards = uiState.portfolio.cards,
                activeCardId = uiState.selectedCardId,
                defaultCurrency = uiState.portfolio.profile.effectiveDisplayCurrency,
                isDemoMode = uiState.isDemoMode,
                onScanReceiptBitmap = actions.onScanReceiptBitmap,
                onSaveTransaction = actions.onAddTransaction,
                onDismiss = { activeQuickFlow = null }
            )

            QuickAddAction.ADD_PAYMENT -> QuickAddPaymentSheet(
                cards = uiState.portfolio.cards,
                activeCardId = uiState.selectedCardId,
                onRecordPayment = actions.onRecordQuickPayment,
                onDismiss = { activeQuickFlow = null }
            )

            QuickAddAction.SCAN_RECEIPT -> ScanReceiptChooserSheet(
                onScanReceiptBitmap = actions.onScanReceiptBitmap,
                onExtracted = { draft, uri ->
                    pendingReceiptDraft = draft
                    pendingReceiptUri = uri
                    activeQuickFlow = QuickAddAction.ADD_EXPENSE
                },
                onDismiss = { activeQuickFlow = null }
            )

            else -> Unit
        }
        }
        }
    }
    }
}

@Composable
private fun FloatingPillBottomDock(
    currentDestination: CardWiseDestination,
    onSelectDestination: (CardWiseDestination) -> Unit,
    onCenterAction: () -> Unit
) {
    val style = LocalCardWiseVisualStyle.current
    val reducedMotion = rememberPrefersReducedMotion()
    val l10n = LocalCardWiseStrings.current
    val dockShape = RoundedCornerShape(28.dp)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        val compactDock = maxWidth < 360.dp
        val dockTopSheen = remember(style.isDark) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (style.isDark) 0.06f else 0.36f),
                    Color.Transparent
                )
            )
        }
        Row(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = when {
                        style.isDark -> 18.dp
                        style.isAppleLiquidGlass -> 16.dp
                        else -> 12.dp
                    },
                    shape = dockShape,
                    ambientColor = style.cardShadowColor,
                    spotColor = style.cardShadowColor
                )
                .clip(dockShape)
                .background(style.navDockFillBrush)
                .background(dockTopSheen)
                .border(
                    width = if (style.isAppleLiquidGlass) 1.25.dp else 1.1.dp,
                    brush = style.navDockBorderBrush,
                    shape = dockShape
                )
                .then(
                    if (style.isAppleLiquidGlass) {
                        Modifier.appleLiquidGlassOptics(
                            shape = dockShape,
                            accent = style.availableCreditWidget.accent,
                            isInnerLayer = false,
                            isDark = style.isDark,
                            tier = GlassMaterialTier.CLEAR_GLASS
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = if (compactDock) 6.dp else 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(if (compactDock) 2.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DockNavItem(
                label = l10n.navHome,
                icon = Icons.Default.Home,
                selected = currentDestination == CardWiseDestination.OVERVIEW,
                reducedMotion = reducedMotion,
                onClick = { onSelectDestination(CardWiseDestination.OVERVIEW) },
                tag = "bottom_nav_overview",
                modifier = Modifier.weight(1f)
            )
            DockNavItem(
                label = l10n.navExpenses,
                icon = Icons.Default.Analytics,
                selected = currentDestination == CardWiseDestination.EXPENSE_TRACKER,
                reducedMotion = reducedMotion,
                onClick = { onSelectDestination(CardWiseDestination.EXPENSE_TRACKER) },
                tag = "bottom_nav_expenses",
                modifier = Modifier.weight(1f)
            )
            val centerInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .pressableGlassScale(centerInteraction, pressedScale = 0.94f)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = centerInteraction,
                        indication = LocalIndication.current,
                        onClick = onCenterAction
                    )
                    .testTag("quick_add_dock_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .shadow(
                            elevation = if (style.isAppleLiquidGlass) 11.dp else 8.dp,
                            shape = CircleShape,
                            ambientColor = style.centerActionBg.copy(alpha = 0.36f),
                            spotColor = style.centerActionBg.copy(alpha = 0.44f)
                        )
                        .clip(CircleShape)
                        .background(
                            remember(style.centerActionBg) {
                                Brush.linearGradient(
                                    listOf(
                                        style.centerActionBg,
                                        style.centerActionBg.copy(alpha = 0.88f)
                                    )
                                )
                            }
                        )
                        .border(
                            width = if (style.isAppleLiquidGlass) 1.3.dp else 1.1.dp,
                            color = Color.White.copy(alpha = if (style.isDark) 0.34f else 0.48f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Quick Add",
                        tint = style.centerActionContent,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            DockNavItem(
                label = l10n.navCards,
                icon = Icons.Default.CreditCard,
                selected = currentDestination == CardWiseDestination.CARDS,
                reducedMotion = reducedMotion,
                onClick = { onSelectDestination(CardWiseDestination.CARDS) },
                tag = "bottom_nav_cards",
                modifier = Modifier.weight(1f)
            )
            DockNavItem(
                label = l10n.navBills,
                icon = Icons.Default.CalendarMonth,
                selected = currentDestination == CardWiseDestination.BILLS,
                reducedMotion = reducedMotion,
                onClick = { onSelectDestination(CardWiseDestination.BILLS) },
                tag = "bottom_nav_bills",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DockNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    val style = LocalCardWiseVisualStyle.current
    val isAppleGlass = style.isAppleLiquidGlass
    val interactionSource = remember { MutableInteractionSource() }
    val darkActiveBlue = MaterialTheme.colorScheme.primary
    val activeBg = when {
        style.isDark -> darkActiveBlue.copy(alpha = 0.18f)
        isAppleGlass -> style.availableCreditWidget.accent.copy(alpha = 0.12f)
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val activeBorder = if (selected) {
        when {
            style.isDark -> darkActiveBlue.copy(alpha = 0.44f)
            isAppleGlass -> Color.White.copy(alpha = 0.92f)
            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
        }
    } else {
        Color.Transparent
    }
    val activeInk = when {
        style.isDark -> darkActiveBlue
        isAppleGlass -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    val inactiveInk = if (style.isDark) {
        Color(0xFFF3F5F8).copy(alpha = 0.90f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val animatedBg by animateColorAsState(
        targetValue = if (selected) activeBg else Color.Transparent,
        animationSpec = tween(if (reducedMotion) 0 else CardWiseMotion.StandardMs, easing = CardWiseMotion.TransitionEasing),
        label = "dock_bg"
    )
    val animatedInk by animateColorAsState(
        targetValue = if (selected) activeInk else inactiveInk,
        animationSpec = tween(if (reducedMotion) 0 else CardWiseMotion.StandardMs, easing = CardWiseMotion.TransitionEasing),
        label = "dock_ink"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected && !reducedMotion) 1.09f else 1.0f,
        animationSpec = if (reducedMotion) tween(0) else CardWiseMotion.IndicatorSpring,
        label = "dock_scale"
    )

    val itemShape = RoundedCornerShape(22.dp)
    val dropletModifier = if (selected && isAppleGlass) {
        val dropletGradient = remember(style.isDark, darkActiveBlue, animatedBg) {
            if (style.isDark) {
                Brush.verticalGradient(
                    listOf(
                        darkActiveBlue.copy(alpha = 0.24f),
                        animatedBg
                    )
                )
            } else {
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.80f),
                        animatedBg
                    )
                )
            }
        }
        Modifier
            .shadow(
                elevation = if (style.isDark) 8.dp else 6.dp,
                shape = itemShape,
                ambientColor = if (style.isDark) Color.Black.copy(alpha = 0.55f) else style.availableCreditWidget.accent.copy(alpha = 0.14f),
                spotColor = if (style.isDark) Color.Black.copy(alpha = 0.60f) else style.availableCreditWidget.accent.copy(alpha = 0.18f)
            )
            .clip(itemShape)
            .background(dropletGradient)
            .border(1.dp, activeBorder, itemShape)
            .appleLiquidGlassOptics(
                shape = itemShape,
                accent = if (style.isDark) darkActiveBlue else style.availableCreditWidget.accent,
                isInnerLayer = true,
                isDark = style.isDark,
                tier = GlassMaterialTier.CLEAR_GLASS
            )
    } else {
        Modifier
            .clip(itemShape)
            .background(animatedBg)
            .border(1.dp, activeBorder, itemShape)
    }

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .pressableGlassScale(interactionSource, pressedScale = 0.95f)
            .then(dropletModifier)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(vertical = 4.dp, horizontal = 4.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = animatedInk,
            modifier = Modifier
                .size(19.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
        Text(
            text = label,
            fontFamily = DisplayFontFamily,
            fontSize = 10.5.sp,
            lineHeight = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = animatedInk,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun shortNavLabel(dest: CardWiseDestination): String = when (dest) {
    CardWiseDestination.OVERVIEW -> "Home"
    CardWiseDestination.EXPENSE_TRACKER -> "Expenses"
    CardWiseDestination.ANALYTICS -> "Insights"
    CardWiseDestination.CARDS -> "Cards"
    CardWiseDestination.BILLS -> "Bills"
    CardWiseDestination.SMART_WALLET -> "Wallet"
    CardWiseDestination.AI_ASSISTANT -> "AI Coach"
    else -> dest.title
}

private fun destinationIcon(dest: CardWiseDestination): ImageVector = when (dest) {
    CardWiseDestination.OVERVIEW -> Icons.Default.Dashboard
    CardWiseDestination.EXPENSE_TRACKER -> Icons.Default.Analytics
    CardWiseDestination.CARDS -> Icons.Default.CreditCard
    CardWiseDestination.BILLS -> Icons.Default.CalendarMonth
    CardWiseDestination.REWARDS -> Icons.Default.Redeem
    CardWiseDestination.OFFERS -> Icons.Default.LocalOffer
    CardWiseDestination.SMART_WALLET -> Icons.Default.AccountBalanceWallet
    CardWiseDestination.TRAVEL_WALLET -> Icons.Default.FlightTakeoff
    CardWiseDestination.EXPIRATION_RADAR -> Icons.Default.Timer
    CardWiseDestination.FEE_OPTIMIZER -> Icons.Default.Payments
    CardWiseDestination.WELCOME_BONUSES -> Icons.Default.EmojiEvents
    CardWiseDestination.TRANSACTION_ALERTS -> Icons.Default.Warning
    CardWiseDestination.ANALYTICS -> Icons.Default.Analytics
    CardWiseDestination.CREDIT_HEALTH -> Icons.Default.HealthAndSafety
    CardWiseDestination.BENEFITS -> Icons.Default.CardGiftcard
    CardWiseDestination.SUBSCRIPTIONS -> Icons.Default.Autorenew
    CardWiseDestination.AI_ASSISTANT -> Icons.Default.AutoAwesome
    CardWiseDestination.FAMILY -> Icons.Default.FamilyRestroom
    CardWiseDestination.NOTIFICATIONS -> Icons.Default.Notifications
    CardWiseDestination.SETTINGS -> Icons.Default.Settings
}
