package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.remote.AiScreenContext
import com.example.ui.MainViewModel
import com.example.ui.components.AppUpdatePromptDialog
import com.example.ui.components.AutoSaathiBottomBar
import com.example.ui.components.BottomNavItemData
import com.example.ui.components.ForceUpdateScreen
import com.example.ui.components.MaintenanceModeScreen
import com.example.ui.components.SyncStatusSheet
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ConflictsScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.FeesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.PaymentResultScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.ReferAndEarnScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.RouteMapScreen
import com.example.ui.screens.SchoolsScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudentDetailScreen
import com.example.ui.screens.StudentsScreen
import com.example.ui.screens.SubscriptionScreen
import com.example.ui.screens.SplashIntroScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.screens.WalkthroughScreen
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.SchoolAutoTheme
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.remote.RazorpayOrderResponse
import com.razorpay.Checkout
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import org.json.JSONObject

private enum class MainTab(
    val tag: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("nav_home", Icons.Rounded.Home, Icons.Outlined.Home),
    STUDENTS("nav_students", Icons.Rounded.Groups, Icons.Outlined.Groups),
    ATTENDANCE("nav_attendance", Icons.Rounded.FactCheck, Icons.Outlined.FactCheck),
    FEES("nav_fees", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    MORE("nav_more", Icons.Rounded.MoreHoriz, Icons.Outlined.MoreHoriz)
}

private sealed interface OverlayRoute {
    data object None : OverlayRoute
    data object Attendance : OverlayRoute
    data object Search : OverlayRoute
    data class StudentDetail(val studentId: String) : OverlayRoute
    data object Schools : OverlayRoute
    data object Reminders : OverlayRoute
    data object Expenses : OverlayRoute
    data object Reports : OverlayRoute
    data object Templates : OverlayRoute
    data object Conflicts : OverlayRoute
    data object Subscription : OverlayRoute
    data object ReferAndEarn : OverlayRoute
    data object Settings : OverlayRoute
    data object RouteMap : OverlayRoute
    data object AiAssistant : OverlayRoute
}

class MainActivity : FragmentActivity(), PaymentResultWithDataListener {
    private var activeViewModel: MainViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching { Checkout.preload(applicationContext) }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        setContent {
            val vm: MainViewModel = viewModel()
            activeViewModel = vm
            val prefs by vm.prefs.collectAsStateWithLifecycle()
            val pinUnlocked by vm.pinUnlocked.collectAsStateWithLifecycle()

            LaunchedEffect(vm) {
                vm.razorpayLaunchEvent.collect { order ->
                    openRazorpayCheckout(order)
                }
            }

            SchoolAutoTheme(
                themeMode = prefs.themeMode,
                themeStyle = prefs.themeStyle,
                cardStyle = prefs.cardStyle,
                soundEnabled = prefs.soundEffectsEnabled,
                language = prefs.language,
                reducedMotion = prefs.reducedMotion
            ) {
                val authBusy by vm.authBusy.collectAsStateWithLifecycle()
                val authError by vm.authError.collectAsStateWithLifecycle()
                val integrityVerdict = remember {
                    com.example.security.AppIntegrityGuard.verify(this@MainActivity)
                }
                var showSplash by remember { mutableStateOf(true) }
                var replaySplash by remember { mutableStateOf(false) }

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_START -> vm.setAppForeground(true)
                            Lifecycle.Event.ON_STOP -> vm.setAppForeground(false)
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        vm.setAppForeground(false)
                    }
                }

                when {
                    !integrityVerdict.isTrusted -> {
                        com.example.security.IntegrityBlockedScreen(
                            verdict = integrityVerdict,
                            onExitApp = { finishAffinity() }
                        )
                    }
                    showSplash || replaySplash -> {
                        SplashIntroScreen(
                            soundEnabled = prefs.soundEffectsEnabled,
                            onFinish = {
                                showSplash = false
                                replaySplash = false
                            }
                        )
                    }
                    prefs.driverId == null -> {
                        val phoneAuthStep by vm.phoneAuthStep.collectAsStateWithLifecycle()
                        val pendingPhone by vm.pendingPhone.collectAsStateWithLifecycle()
                        val phoneAuthBusy by vm.phoneAuthBusy.collectAsStateWithLifecycle()
                        val phoneAuthError by vm.phoneAuthError.collectAsStateWithLifecycle()
                        val phoneAuthSuccessNotice by vm.phoneAuthSuccessNotice.collectAsStateWithLifecycle()
                        val phoneAuthNotRegistered by vm.phoneAuthNotRegistered.collectAsStateWithLifecycle()
                        val otpCooldownSeconds by vm.otpCooldownSeconds.collectAsStateWithLifecycle()
                        val phoneRegistrationTick by vm.phoneRegistrationTick.collectAsStateWithLifecycle()

                        AuthScreen(
                            selectedLanguage = prefs.language,
                            busy = authBusy,
                            errorText = authError,
                            onSelectLanguage = vm::setLanguage,
                            onSignIn = vm::signIn,
                            onSignUp = { name, email, password, phone, vehicleNo, upiId, languageCode ->
                                vm.signUp(name, email, password, phone, vehicleNo, upiId, languageCode)
                            },
                            onClearError = vm::clearAuthError,
                            phoneAuthStep = phoneAuthStep,
                            pendingPhone = pendingPhone,
                            phoneAuthBusy = phoneAuthBusy,
                            phoneAuthError = phoneAuthError,
                            phoneAuthSuccessNotice = phoneAuthSuccessNotice,
                            phoneAuthNotRegistered = phoneAuthNotRegistered,
                            otpCooldownSeconds = otpCooldownSeconds,
                            phoneRegistrationTick = phoneRegistrationTick,
                            onRequestWhatsAppOtp = vm::requestWhatsAppOtp,
                            onVerifyWhatsAppOtp = vm::verifyWhatsAppOtp,
                            onResendWhatsAppOtp = vm::resendWhatsAppOtp,
                            onRegisterDriver = { name, phone, vehicleNo, upiId, languageCode ->
                                vm.registerDriverAccount(name, phone, vehicleNo, upiId, languageCode)
                            },
                            onBackToPhone = { vm.setPhoneAuthStep(com.example.ui.PhoneAuthStep.ENTER_PHONE) },
                            onClearPhoneError = vm::clearPhoneAuthError
                        )
                    }
                    prefs.pinHash != null && !pinUnlocked -> {
                        PinLockScreen(
                            biometricEnabled = prefs.biometricEnabled,
                            onVerifyPin = vm::unlockWithPin,
                            onBiometricUnlock = vm::unlockWithBiometric
                        )
                    }
                    !prefs.hasSeenWalkthrough -> {
                        WalkthroughScreen(
                            onFinish = { vm.setHasSeenWalkthrough(true) }
                        )
                    }
                    else -> {
                        SchoolAutoShell(
                            vm = vm,
                            onReplaySplash = { replaySplash = true }
                        )
                    }
                }
            }
        }
    }

    private fun openRazorpayCheckout(order: RazorpayOrderResponse) {
        try {
            val checkout = Checkout()
            checkout.setKeyID(order.keyId)
            val cleanPhone = order.driverPhone.filter { it.isDigit() || it == '+' }.let { raw ->
                val digitsOnly = raw.filter(Char::isDigit)
                when {
                    digitsOnly.length == 10 -> digitsOnly
                    digitsOnly.length == 12 && digitsOnly.startsWith("91") -> "+$digitsOnly"
                    raw.isNotBlank() -> raw
                    else -> ""
                }
            }
            val options = JSONObject().apply {
                put("name", order.merchantName.ifBlank { "AutoSaathi" })
                put("description", order.description.ifBlank { "${order.planName.ifBlank { "Pro" }} Plan" })
                put("order_id", order.orderId)
                put("currency", order.currency.ifBlank { "INR" })
                put("amount", order.amountPaise)
                put("retry", JSONObject().apply {
                    put("enabled", true)
                    put("max_count", 2)
                })
                put("theme", JSONObject().apply {
                    put("color", "#FF5E1A")
                })
                put("prefill", JSONObject().apply {
                    if (order.driverEmail.isNotBlank()) put("email", order.driverEmail.trim())
                    if (cleanPhone.isNotBlank()) put("contact", cleanPhone)
                })
                put("notes", JSONObject().apply {
                    put("plan_code", order.planCode)
                    if (order.driverName.isNotBlank()) put("driver_name", order.driverName)
                })
            }
            checkout.open(this, options)
            activeViewModel?.onCheckoutSheetLaunched()
        } catch (e: Exception) {
            activeViewModel?.onRazorpaySdkError(
                code = -1,
                description = e.message ?: "Unable to open online checkout screen."
            )
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        activeViewModel?.onRazorpaySdkSuccess(
            orderId = paymentData?.orderId,
            paymentId = razorpayPaymentId ?: paymentData?.paymentId,
            signature = paymentData?.signature
        )
    }

    override fun onPaymentError(code: Int, response: String?, paymentData: PaymentData?) {
        activeViewModel?.onRazorpaySdkError(code = code, description = response)
    }
}

@Composable
private fun SchoolAutoShell(
    vm: MainViewModel,
    onReplaySplash: () -> Unit = {}
) {
    val s = LocalStrings.current
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val driver by vm.driver.collectAsStateWithLifecycle()
    val schools by vm.schools.collectAsStateWithLifecycle()
    val students by vm.students.collectAsStateWithLifecycle()
    val guardians by vm.guardians.collectAsStateWithLifecycle()
    val selectedDate by vm.selectedDate.collectAsStateWithLifecycle()
    val selectedTrip by vm.selectedTrip.collectAsStateWithLifecycle()
    val selectedMonth by vm.selectedMonth.collectAsStateWithLifecycle()
    val attendance by vm.attendanceForSelected.collectAsStateWithLifecycle()
    val todayAttendance by vm.todayAllAttendance.collectAsStateWithLifecycle()
    val recentAttendance by vm.recent7DaysAttendance.collectAsStateWithLifecycle()
    val holidays by vm.holidays.collectAsStateWithLifecycle()
    val lastUndo by vm.lastUndoAttendance.collectAsStateWithLifecycle()
    val ledger by vm.ledgerForSelectedMonth.collectAsStateWithLifecycle()
    val currentMonthLedger by vm.currentMonthLedger.collectAsStateWithLifecycle()
    val allPayments by vm.allPayments.collectAsStateWithLifecycle()
    val expenses by vm.expenses.collectAsStateWithLifecycle()
    val conflicts by vm.conflicts.collectAsStateWithLifecycle()
    val planConfig by vm.planConfig.collectAsStateWithLifecycle()
    val subPayments by vm.subscriptionPayments.collectAsStateWithLifecycle()
    val syncStatus by vm.syncStatus.collectAsStateWithLifecycle()
    val isPullRefreshing by vm.isPullRefreshing.collectAsStateWithLifecycle()
    val subEval by vm.subscriptionEval.collectAsStateWithLifecycle()
    val entitlements by vm.planEntitlements.collectAsStateWithLifecycle()
    val updateState by vm.updateState.collectAsStateWithLifecycle()
    val aiMessages by vm.aiMessages.collectAsStateWithLifecycle()
    val activeAiSessionId by vm.activeAiSessionId.collectAsStateWithLifecycle()
    val aiBusy by vm.aiBusy.collectAsStateWithLifecycle()
    val aiError by vm.aiError.collectAsStateWithLifecycle()
    val plansLoading by vm.plansLoading.collectAsStateWithLifecycle()
    val plansError by vm.plansError.collectAsStateWithLifecycle()
    val hasPendingSubPayment by vm.hasPendingSubscriptionPayment.collectAsStateWithLifecycle()
    val razorpayBusy by vm.razorpayBusy.collectAsStateWithLifecycle()
    val razorpayStatusText by vm.razorpayStatusText.collectAsStateWithLifecycle()
    val razorpayError by vm.razorpayError.collectAsStateWithLifecycle()
    val razorpaySuccessMessage by vm.razorpaySuccessMessage.collectAsStateWithLifecycle()
    val checkoutNotice by vm.checkoutNotice.collectAsStateWithLifecycle()
    val razorpayProcessingPaymentId by vm.razorpayProcessingPaymentId.collectAsStateWithLifecycle()
    val paymentOutcome by vm.paymentOutcome.collectAsStateWithLifecycle()
    val referralInfo by vm.referralInfo.collectAsStateWithLifecycle()
    val referralLoading by vm.referralLoading.collectAsStateWithLifecycle()
    val referralError by vm.referralError.collectAsStateWithLifecycle()
    val walletTransactions by vm.walletTransactions.collectAsStateWithLifecycle()
    val walletLoading by vm.walletLoading.collectAsStateWithLifecycle()
    val applyReferralBusy by vm.applyReferralBusy.collectAsStateWithLifecycle()
    val applyReferralFeedback by vm.applyReferralFeedback.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var overlay by remember { mutableStateOf<OverlayRoute>(OverlayRoute.None) }
    var openAddStudentSignal by remember { mutableStateOf(false) }
    var showWalkthroughReplay by remember { mutableStateOf(false) }
    var showSyncSheet by remember { mutableStateOf(false) }

    if (showWalkthroughReplay) {
        BackHandler { showWalkthroughReplay = false }
        WalkthroughScreen(onFinish = { showWalkthroughReplay = false })
        return
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        vm.toastEvent.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    // Live Maintenance Mode gate controlled from Settings Studio
    if (planConfig.maintenanceMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            MaintenanceModeScreen(
                planConfig = planConfig,
                onRetry = { vm.syncNow() },
                onLogout = { vm.logout(clearLocal = false) }
            )
            SnackbarHost(hostState = snackbarHostState)
        }
        return
    }

    // Live Minimum App Version gate controlled from Settings Studio
    if (BuildConfig.VERSION_CODE < planConfig.minAppVersionCode) {
        Box(modifier = Modifier.fillMaxSize()) {
            ForceUpdateScreen(
                planConfig = planConfig,
                currentVersionCode = BuildConfig.VERSION_CODE,
                onCheckUpdate = { vm.checkForUpdates(manual = true) },
                onRetryStatus = { vm.syncNow() }
            )
            SnackbarHost(hostState = snackbarHostState)
            AppUpdatePromptDialog(
                updateState = updateState,
                onDownload = vm::downloadAndInstallUpdate,
                onInstall = vm::installDownloadedApk,
                onSkipVersion = vm::skipUpdateVersion,
                onDismiss = vm::dismissUpdatePrompt
            )
        }
        return
    }

    // Full-screen Payment Outcome overlay (Success celebration -> Home, or Failed / Cancelled -> Retry)
    paymentOutcome?.let { outcome ->
        Box(modifier = Modifier.fillMaxSize()) {
            PaymentResultScreen(
                outcome = outcome,
                onGoHome = {
                    vm.dismissPaymentOutcome()
                    overlay = OverlayRoute.None
                    currentTab = MainTab.HOME
                },
                onRetry = vm::retryFromPaymentOutcome,
                onBackToPlans = vm::dismissPaymentOutcome
            )
            SnackbarHost(hostState = snackbarHostState)
        }
        return
    }

    // Hard membership lock screen once the 3-day trial or paid plan expires / is blocked
    if (subEval.isReadOnly) {
        var showLockedRefer by remember { mutableStateOf(false) }
        if (showLockedRefer) {
            BackHandler { showLockedRefer = false }
            Box(modifier = Modifier.fillMaxSize()) {
                ReferAndEarnScreen(
                    referralInfo = referralInfo,
                    walletTransactions = walletTransactions,
                    loading = referralLoading,
                    walletLoading = walletLoading,
                    errorText = referralError,
                    applyBusy = applyReferralBusy,
                    applyFeedback = applyReferralFeedback,
                    onRefresh = { vm.refreshReferralAndWallet(silent = false) },
                    onApplyCode = vm::applyReferralCode,
                    onClearFeedback = vm::clearReferralFeedback,
                    onOpenSubscription = { showLockedRefer = false },
                    onBack = { showLockedRefer = false }
                )
                SnackbarHost(hostState = snackbarHostState)
            }
            return
        }
        Box(modifier = Modifier.fillMaxSize()) {
            SubscriptionScreen(
                planConfig = planConfig,
                eval = subEval,
                payments = subPayments,
                onSubmitUtr = { utr, amt, months, planCode, receiptUri, onDone ->
                    vm.submitSubscriptionUtr(
                        utr = utr,
                        amountPaise = amt,
                        planMonths = months,
                        planCode = planCode,
                        receiptUri = receiptUri,
                        onSuccess = { onDone(true) },
                        onError = { onDone(false) }
                    )
                },
                onRefreshSync = { vm.syncNow() },
                onBack = {},
                isLockedMode = true,
                onLogout = { vm.logout(clearLocal = false) },
                availablePlans = prefs.subscriptionPlans,
                activePlanCode = entitlements.planCode,
                activePlanName = entitlements.planName,
                plansLoading = plansLoading,
                plansError = plansError,
                onRefreshPlans = { vm.refreshSubscriptionPlans(silent = false) },
                walletBalancePaise = referralInfo.balancePaise,
                referralCode = referralInfo.code,
                directReferrals = referralInfo.directReferrals,
                razorpayBusy = razorpayBusy,
                razorpayStatusText = razorpayStatusText,
                razorpayError = razorpayError,
                razorpaySuccessMessage = razorpaySuccessMessage,
                checkoutNotice = checkoutNotice,
                razorpayProcessingPaymentId = razorpayProcessingPaymentId,
                onStartRazorpayPayment = vm::startRazorpayPayment,
                onRetryVerifyPending = vm::retryVerifyPendingPayment,
                onClearRazorpayError = vm::clearRazorpayError,
                onOpenReferAndEarn = { showLockedRefer = true },
                onRefreshReferral = { vm.refreshReferralAndWallet(silent = true) }
            )
            SnackbarHost(hostState = snackbarHostState)
        }
        return
    }

    if (overlay !is OverlayRoute.None) {
        BackHandler { overlay = OverlayRoute.None }
    } else if (currentTab != MainTab.HOME) {
        BackHandler { currentTab = MainTab.HOME }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (overlay is OverlayRoute.None) {
                val dueBadgeCount = remember(currentMonthLedger) {
                    currentMonthLedger.count { it.totalDuePaise > 0L && it.isOverdue }
                        .takeIf { it > 0 } ?: currentMonthLedger.count { it.totalDuePaise > 0L }
                }
                val navItems = remember(s, dueBadgeCount) {
                    MainTab.entries.map { tab ->
                        val label = when (tab) {
                            MainTab.HOME -> s.navHome
                            MainTab.STUDENTS -> s.navStudents
                            MainTab.ATTENDANCE -> s.navAttendance
                            MainTab.FEES -> s.navFees
                            MainTab.MORE -> s.navMore
                        }
                        BottomNavItemData(
                            tag = tab.tag,
                            label = label,
                            selectedIcon = tab.selectedIcon,
                            unselectedIcon = tab.unselectedIcon,
                            badgeCount = if (tab == MainTab.FEES) dueBadgeCount else 0
                        )
                    }
                }
                AutoSaathiBottomBar(
                    items = navItems,
                    selectedIndex = currentTab.ordinal,
                    onSelect = { idx -> currentTab = MainTab.entries[idx] }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .then(
                    if (overlay !is OverlayRoute.None && overlay !is OverlayRoute.AiAssistant && overlay !is OverlayRoute.RouteMap) {
                        Modifier.navigationBarsPadding()
                    } else {
                        Modifier
                    }
                )
        ) {
            val reduced = prefs.reducedMotion
            AnimatedContent(
                targetState = overlay,
                transitionSpec = {
                    if (reduced) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else if (targetState !is OverlayRoute.None) {
                        (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(250, easing = FastOutSlowInEasing)) { it / 20 }) togetherWith
                            fadeOut(tween(150, easing = FastOutSlowInEasing))
                    } else {
                        fadeIn(tween(200, easing = FastOutSlowInEasing)) togetherWith
                            (fadeOut(tween(200, easing = FastOutSlowInEasing)) +
                                slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 24 })
                    }
                },
                label = "overlayTransition"
            ) { active ->
            when (active) {
                OverlayRoute.Attendance -> AttendanceScreen(
                    students = students,
                    schools = schools,
                    attendance = attendance,
                    holidays = holidays,
                    selectedDate = selectedDate,
                    selectedTrip = selectedTrip,
                    lastUndo = lastUndo,
                    subscriptionEval = subEval,
                    onSelectDate = vm::selectDate,
                    onSelectTrip = vm::selectTrip,
                    onMark = vm::markAttendance,
                    onMarkAllPresent = vm::markAllPresent,
                    onUndo = vm::undoLastAttendance,
                    onAddHoliday = vm::addHoliday,
                    onRemoveHoliday = vm::removeHoliday,
                    onOpenStudentDetail = { id -> overlay = OverlayRoute.StudentDetail(id) },
                    onAddStudent = {
                        openAddStudentSignal = true
                        overlay = OverlayRoute.None
                        currentTab = MainTab.STUDENTS
                    },
                    onOpenSubscription = { overlay = OverlayRoute.Subscription },
                    guardians = guardians,
                    onDismissUndo = vm::dismissUndoAttendance,
                    onBack = { overlay = OverlayRoute.None },
                    isRefreshing = isPullRefreshing,
                    onRefresh = vm::refreshFromPull
                )
                OverlayRoute.Search -> SearchScreen(
                    students = students,
                    schools = schools,
                    guardians = guardians,
                    currentMonthLedger = currentMonthLedger,
                    onOpenStudentDetail = { id -> overlay = OverlayRoute.StudentDetail(id) },
                    onOpenAttendance = {
                        overlay = OverlayRoute.None
                        currentTab = MainTab.ATTENDANCE
                    },
                    onOpenFees = {
                        overlay = OverlayRoute.None
                        currentTab = MainTab.FEES
                    },
                    onOpenRouteMap = {
                        if (entitlements.allowRouteMap) overlay = OverlayRoute.RouteMap
                        else {
                            vm.toast("Upgrade plan to unlock Live Route Map")
                            overlay = OverlayRoute.Subscription
                        }
                    },
                    onBack = { overlay = OverlayRoute.None }
                )
                is OverlayRoute.StudentDetail -> StudentDetailScreen(
                    studentId = active.studentId,
                    viewModel = vm,
                    schools = schools,
                    allPayments = allPayments,
                    subscriptionEval = subEval,
                    onBack = { overlay = OverlayRoute.None },
                    onOpenFees = {
                        overlay = OverlayRoute.None
                        currentTab = MainTab.FEES
                    },
                    allowQrShare = entitlements.allowQrShare
                )
                OverlayRoute.Schools -> SchoolsScreen(
                    schools = schools,
                    students = students,
                    subscriptionEval = subEval,
                    stopCoords = prefs.stopCoords,
                    onSaveSchool = vm::saveSchool,
                    onDeleteSchool = vm::deleteSchool,
                    onBack = { overlay = OverlayRoute.None }
                )
                OverlayRoute.Reminders -> RemindersScreen(
                    driver = driver,
                    language = prefs.language,
                    ledger = ledger,
                    subscriptionEval = subEval,
                    loadTemplate = vm::getTemplateBody,
                    onLogOpened = vm::logMessageOpened,
                    onOpenSubscription = { overlay = OverlayRoute.Subscription },
                    onBack = { overlay = OverlayRoute.None },
                    allowQrShare = entitlements.allowQrShare,
                    customAppName = prefs.customAppName
                )
                OverlayRoute.Expenses -> ExpensesScreen(
                    expenses = expenses,
                    payments = allPayments,
                    selectedMonth = selectedMonth,
                    subscriptionEval = subEval,
                    onSaveExpense = vm::saveExpense,
                    onDeleteExpense = vm::deleteExpense,
                    onOpenSubscription = { overlay = OverlayRoute.Subscription },
                    onBack = { overlay = OverlayRoute.None }
                )
                OverlayRoute.Reports -> ReportsScreen(
                    selectedMonth = selectedMonth,
                    students = students,
                    todayAttendance = todayAttendance,
                    recentAttendance = recentAttendance,
                    ledger = ledger,
                    payments = allPayments,
                    expenses = expenses,
                    onBack = { overlay = OverlayRoute.None },
                    driverName = driver?.name.orEmpty(),
                    vehicleNo = driver?.vehicleNo.orEmpty(),
                    customAppName = prefs.customAppName
                )
                OverlayRoute.Templates -> TemplatesScreen(
                    language = prefs.language,
                    loadTemplate = vm::getTemplateBody,
                    onSaveTemplate = vm::saveTemplate,
                    onBack = { overlay = OverlayRoute.None }
                )
                OverlayRoute.Conflicts -> ConflictsScreen(
                    conflicts = conflicts,
                    onKeepLocal = vm::resolveConflictKeepLocal,
                    onKeepServer = vm::resolveConflictKeepServer,
                    onBack = { overlay = OverlayRoute.None }
                )
                OverlayRoute.Subscription -> SubscriptionScreen(
                    planConfig = planConfig,
                    eval = subEval,
                    payments = subPayments,
                    onSubmitUtr = { utr, amt, months, planCode, receiptUri, onDone ->
                        vm.submitSubscriptionUtr(
                            utr = utr,
                            amountPaise = amt,
                            planMonths = months,
                            planCode = planCode,
                            receiptUri = receiptUri,
                            onSuccess = { onDone(true) },
                            onError = { onDone(false) }
                        )
                    },
                    onRefreshSync = { vm.syncNow() },
                    onBack = { overlay = OverlayRoute.None },
                    availablePlans = prefs.subscriptionPlans,
                    activePlanCode = entitlements.planCode,
                    activePlanName = entitlements.planName,
                    plansLoading = plansLoading,
                    plansError = plansError,
                    onRefreshPlans = { vm.refreshSubscriptionPlans(silent = false) },
                    walletBalancePaise = referralInfo.balancePaise,
                    referralCode = referralInfo.code,
                    directReferrals = referralInfo.directReferrals,
                    razorpayBusy = razorpayBusy,
                    razorpayStatusText = razorpayStatusText,
                    razorpayError = razorpayError,
                    razorpaySuccessMessage = razorpaySuccessMessage,
                    checkoutNotice = checkoutNotice,
                    razorpayProcessingPaymentId = razorpayProcessingPaymentId,
                    onStartRazorpayPayment = vm::startRazorpayPayment,
                    onRetryVerifyPending = vm::retryVerifyPendingPayment,
                    onClearRazorpayError = vm::clearRazorpayError,
                    onOpenReferAndEarn = { overlay = OverlayRoute.ReferAndEarn },
                    onRefreshReferral = { vm.refreshReferralAndWallet(silent = true) }
                )
                OverlayRoute.ReferAndEarn -> ReferAndEarnScreen(
                    referralInfo = referralInfo,
                    walletTransactions = walletTransactions,
                    loading = referralLoading,
                    walletLoading = walletLoading,
                    errorText = referralError,
                    applyBusy = applyReferralBusy,
                    applyFeedback = applyReferralFeedback,
                    onRefresh = { vm.refreshReferralAndWallet(silent = false) },
                    onApplyCode = vm::applyReferralCode,
                    onClearFeedback = vm::clearReferralFeedback,
                    onOpenSubscription = { overlay = OverlayRoute.Subscription },
                    onBack = { overlay = OverlayRoute.None }
                )
                OverlayRoute.Settings -> SettingsScreen(
                    prefs = prefs,
                    driver = driver,
                    syncStatus = syncStatus,
                    updateState = updateState,
                    onSaveProfile = { n, p, v, u, silent -> vm.saveDriverProfile(n, p, v, u, silent) },
                    onSelectLanguage = vm::setLanguage,
                    onSelectTheme = vm::setThemeMode,
                    onSelectThemeStyle = vm::setThemeStyle,
                    onSelectCardStyle = vm::setCardStyle,
                    onSetSoundEffects = vm::setSoundEffectsEnabled,
                    onSetReducedMotion = vm::setReducedMotion,
                    onSetPin = vm::setPin,
                    onSetBiometricEnabled = vm::setBiometricEnabled,
                    onSaveReminders = vm::saveReminderSettings,
                    onSyncNow = { vm.syncNow() },
                    onSetAutoCheckUpdates = vm::setAutoCheckUpdates,
                    onCheckForUpdates = { vm.checkForUpdates(manual = true) },
                    onDownloadUpdate = vm::downloadAndInstallUpdate,
                    onExportBackup = vm::buildBackupJson,
                    onRestoreBackup = vm::restoreFromBackupUri,
                    onLogout = { vm.logout(clearLocal = false) },
                    onDeleteAccountData = vm::deleteAllAccountData,
                    onBack = { overlay = OverlayRoute.None },
                    onSaveGeminiConfig = vm::saveGeminiConfig,
                    onTestGeminiKey = vm::testGeminiKey,
                    onAddCustomModel = vm::addDriverCustomModel,
                    onUseAdminDefaultModel = vm::useAdminDefaultModel,
                    onSetBillingCycleMode = vm::setBillingCycleMode,
                    onSetAiMenuEnabled = vm::setAiMenuEnabled,
                    onOpenSyncSheet = { showSyncSheet = true },
                    onSaveCustomAppName = vm::setCustomAppName,
                    referralCode = referralInfo.code,
                    walletBalancePaise = referralInfo.balancePaise,
                    directReferrals = referralInfo.directReferrals,
                    onOpenReferAndEarn = { overlay = OverlayRoute.ReferAndEarn },
                    subscriptionEval = subEval,
                    activePlanCode = entitlements.planCode,
                    activePlanName = entitlements.planName,
                    entitlements = entitlements,
                    onOpenSubscription = { overlay = OverlayRoute.Subscription }
                )
                OverlayRoute.RouteMap -> RouteMapScreen(
                    students = students,
                    schools = schools,
                    guardians = guardians,
                    stopCoords = prefs.stopCoords,
                    onSaveStopCoord = vm::saveStopCoord,
                    onRemoveStopCoord = vm::removeStopCoord,
                    onToast = vm::toast,
                    onBack = { overlay = OverlayRoute.None }
                )
                OverlayRoute.AiAssistant -> {
                    val currentMonth = com.example.domain.MoneyAndDates.currentMonthIso()
                    val collectedMonth = currentMonthLedger.sumOf { it.paidThisMonthPaise }
                    val pendingMonth = currentMonthLedger.sumOf { it.totalDuePaise.coerceAtLeast(0L) }
                    val expensesMonth = expenses.filter { it.date.startsWith(currentMonth) }.sumOf { it.amountPaise }
                    val aiSnapshot = com.example.data.remote.AiDriverSnapshot(
                        driverName = driver?.name.orEmpty(),
                        vehicleNo = driver?.vehicleNo.orEmpty(),
                        planName = entitlements.planName,
                        activeStudents = students.count { it.active },
                        schoolsCount = schools.size,
                        monthCollectedPaise = collectedMonth,
                        monthPendingPaise = pendingMonth,
                        monthProfitPaise = collectedMonth - expensesMonth,
                        recentTransactionsCount = allPayments.size + expenses.size
                    )
                    AiAssistantScreen(
                        apiKey = prefs.geminiApiKey,
                        model = prefs.geminiModel,
                        messages = aiMessages,
                        sessions = prefs.aiChatSessions,
                        activeSessionId = activeAiSessionId,
                        busy = aiBusy,
                        errorText = aiError,
                        snapshot = aiSnapshot,
                        adminModels = prefs.adminAiModels,
                        customModels = prefs.driverCustomModels,
                        useManualOverride = prefs.geminiUseManualModel,
                        onSaveConfig = vm::saveGeminiConfig,
                        onTestKey = vm::testGeminiKey,
                        onSendPrompt = { prompt, ctx -> vm.askGemini(prompt, ctx) },
                        onNewChat = vm::startNewAiChat,
                        onSelectSession = vm::selectAiSession,
                        onDeleteSession = vm::deleteAiSession,
                        onClearAllHistory = vm::clearAllAiHistory,
                        onAddCustomModel = vm::addDriverCustomModel,
                        onUseAdminDefaultModel = vm::useAdminDefaultModel,
                        onBack = { overlay = OverlayRoute.None }
                    )
                }
                OverlayRoute.None -> {
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = {
                            if (reduced) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                fadeIn(tween(200, easing = FastOutSlowInEasing)) togetherWith
                                    fadeOut(tween(120, easing = FastOutSlowInEasing))
                            }
                        },
                        label = "tabTransition"
                    ) { tab ->
                    when (tab) {
                        MainTab.HOME -> HomeScreen(
                            driver = driver,
                            schools = schools,
                            students = students,
                            guardians = guardians,
                            expenses = expenses,
                            allPayments = allPayments,
                            todayAttendance = todayAttendance,
                            currentMonthLedger = currentMonthLedger,
                            stopCoords = prefs.stopCoords,
                            syncStatus = syncStatus,
                            subscriptionEval = subEval,
                            onSyncNow = { vm.syncNow() },
                            onSaveProfile = { n, p, v, u -> vm.saveDriverProfile(n, p, v, u, silent = false) },
                            onOpenTrip = { trip ->
                                vm.selectTrip(trip)
                                currentTab = MainTab.ATTENDANCE
                            },
                            onOpenFees = { currentTab = MainTab.FEES },
                            onOpenReminders = { overlay = OverlayRoute.Reminders },
                            onOpenExpenses = { overlay = OverlayRoute.Expenses },
                            onOpenReports = {
                                if (entitlements.allowReports) overlay = OverlayRoute.Reports
                                else {
                                    vm.toast("Upgrade plan to unlock Reports")
                                    overlay = OverlayRoute.Subscription
                                }
                            },
                            onOpenRouteMap = {
                                if (entitlements.allowRouteMap) overlay = OverlayRoute.RouteMap
                                else {
                                    vm.toast("Upgrade plan to unlock Live Route Map")
                                    overlay = OverlayRoute.Subscription
                                }
                            },
                            onOpenSearch = { overlay = OverlayRoute.Search },
                            onAddStudent = {
                                openAddStudentSignal = true
                                currentTab = MainTab.STUDENTS
                            },
                            onOpenStudents = { currentTab = MainTab.STUDENTS },
                            onOpenSubscription = { overlay = OverlayRoute.Subscription },
                            allowQrShare = entitlements.allowQrShare,
                            onOpenStudentDetail = { id -> overlay = OverlayRoute.StudentDetail(id) },
                            onOpenSyncSheet = { showSyncSheet = true },
                            customAppName = prefs.customAppName,
                            onSaveCustomAppName = vm::setCustomAppName,
                            activePlanName = entitlements.planName,
                            announcementText = if (planConfig.announcementActive) planConfig.announcementText else "",
                            hasPendingSubscriptionPayment = hasPendingSubPayment,
                            referralCode = referralInfo.code,
                            walletBalancePaise = referralInfo.balancePaise,
                            directReferrals = referralInfo.directReferrals,
                            onOpenReferAndEarn = { overlay = OverlayRoute.ReferAndEarn },
                            onMarkAttendance = vm::markTodayAttendance,
                            onMarkAllPresent = vm::markTodayAllPresent,
                            isRefreshing = isPullRefreshing,
                            onRefresh = vm::refreshFromPull
                        )
                        MainTab.ATTENDANCE -> AttendanceScreen(
                            students = students,
                            schools = schools,
                            attendance = attendance,
                            holidays = holidays,
                            selectedDate = selectedDate,
                            selectedTrip = selectedTrip,
                            lastUndo = lastUndo,
                            subscriptionEval = subEval,
                            onSelectDate = vm::selectDate,
                            onSelectTrip = vm::selectTrip,
                            onMark = vm::markAttendance,
                            onMarkAllPresent = vm::markAllPresent,
                            onUndo = vm::undoLastAttendance,
                            onAddHoliday = vm::addHoliday,
                            onRemoveHoliday = vm::removeHoliday,
                            onOpenStudentDetail = { id -> overlay = OverlayRoute.StudentDetail(id) },
                            onAddStudent = {
                                openAddStudentSignal = true
                                currentTab = MainTab.STUDENTS
                            },
                            onOpenSubscription = { overlay = OverlayRoute.Subscription },
                            guardians = guardians,
                            onDismissUndo = vm::dismissUndoAttendance,
                            isRefreshing = isPullRefreshing,
                            onRefresh = vm::refreshFromPull
                        )
                        MainTab.FEES -> FeesScreen(
                            driver = driver,
                            selectedMonth = selectedMonth,
                            ledger = ledger,
                            allPayments = allPayments,
                            subscriptionEval = subEval,
                            onSelectMonth = vm::selectMonth,
                            onGenerateInvoices = { vm.generateInvoicesForMonth(selectedMonth) },
                            onRecordPayment = { invId, month, amt, mode, paidOn, note ->
                                vm.recordPayment(invId, month, amt, mode, paidOn, note)
                            },
                            onDeletePayment = vm::deletePayment,
                            onOpenReminders = { overlay = OverlayRoute.Reminders },
                            onOpenSubscription = { overlay = OverlayRoute.Subscription },
                            allowQrShare = entitlements.allowQrShare,
                            customAppName = prefs.customAppName,
                            isRefreshing = isPullRefreshing,
                            onRefresh = vm::refreshFromPull
                        )
                        MainTab.STUDENTS -> {
                            val mergedClasses = remember(prefs.adminClasses, prefs.driverCustomClasses) {
                                (prefs.adminClasses + prefs.driverCustomClasses).distinctBy { it.lowercase() }
                            }
                            val mergedLocations = remember(prefs.adminLocations, prefs.driverCustomLocations, students) {
                                buildList {
                                    addAll(prefs.adminLocations)
                                    prefs.driverCustomLocations.forEach {
                                        add(com.example.data.local.PickupLocationOption(it))
                                    }
                                    students.mapNotNull { it.pickupPoint.trim().takeIf(String::isNotEmpty) }.forEach {
                                        add(com.example.data.local.PickupLocationOption(it))
                                    }
                                }.distinctBy { it.name.lowercase() }
                            }
                            StudentsScreen(
                                students = students,
                                schools = schools,
                                guardians = guardians,
                                subscriptionEval = subEval,
                                openAddSignal = openAddStudentSignal,
                                onAddSignalConsumed = { openAddStudentSignal = false },
                                onSaveSchool = { n, a, onCreated -> vm.saveSchoolAndReturn(n, a, onCreated) },
                                onOpenSchools = { overlay = OverlayRoute.Schools },
                                onSaveStudent = { existing, name, cls, scId, photo, pickup, drop, order, fee, due, join, leave, notes, gName, gRel, gPhone, gWa, lat, lng, billingMode, done ->
                                    vm.saveStudent(existing, name, cls, scId, photo, pickup, drop, order, fee, due, join, leave, notes, gName, gRel, gPhone, gWa, lat, lng, billingMode, done)
                                },
                                onOpenStudentDetail = { id -> overlay = OverlayRoute.StudentDetail(id) },
                                onOpenSubscription = { overlay = OverlayRoute.Subscription },
                                availableClasses = mergedClasses,
                                availableLocations = mergedLocations,
                                stopCoords = prefs.stopCoords,
                                defaultBillingMode = prefs.billingCycleMode,
                                onAddCustomClass = vm::addDriverCustomClass,
                                onAddCustomLocation = vm::addDriverCustomLocation,
                                currentMonthLedger = currentMonthLedger,
                                isRefreshing = isPullRefreshing,
                                onRefresh = vm::refreshFromPull
                            )
                        }
                        MainTab.MORE -> MoreScreen(
                            driver = driver,
                            driverEmail = prefs.driverEmail,
                            hasPin = prefs.pinHash != null,
                            syncStatus = syncStatus,
                            subscriptionEval = subEval,
                            updateState = updateState,
                            onSyncNow = { vm.syncNow() },
                            onSaveProfile = { n, p, v, u -> vm.saveDriverProfile(n, p, v, u, silent = false) },
                            onCheckUpdates = { vm.checkForUpdates(manual = true) },
                            onOpenReminders = { overlay = OverlayRoute.Reminders },
                            onOpenSchools = { overlay = OverlayRoute.Schools },
                            onOpenExpenses = { overlay = OverlayRoute.Expenses },
                            onOpenReports = {
                                if (entitlements.allowReports) overlay = OverlayRoute.Reports
                                else {
                                    vm.toast("Upgrade plan to unlock Reports")
                                    overlay = OverlayRoute.Subscription
                                }
                            },
                            onOpenTemplates = { overlay = OverlayRoute.Templates },
                            onOpenConflicts = { overlay = OverlayRoute.Conflicts },
                            onOpenSubscription = { overlay = OverlayRoute.Subscription },
                            onOpenSettings = { overlay = OverlayRoute.Settings },
                            onOpenRouteMap = {
                                if (entitlements.allowRouteMap) overlay = OverlayRoute.RouteMap
                                else {
                                    vm.toast("Upgrade plan to unlock Live Route Map")
                                    overlay = OverlayRoute.Subscription
                                }
                            },
                            onReplayWalkthrough = { showWalkthroughReplay = true },
                            onVerifyPin = vm::verifyCurrentPin,
                            onSetPin = vm::setPin,
                            onChangePassword = vm::changePassword,
                            onLogout = { vm.logout(clearLocal = false) },
                            aiMenuEnabled = prefs.aiMenuEnabled,
                            aiChatsCount = prefs.aiChatSessions.size,
                            onToggleAiMenu = vm::setAiMenuEnabled,
                            onOpenAiAssistant = {
                                if (entitlements.allowAi) {
                                    overlay = OverlayRoute.AiAssistant
                                } else {
                                    vm.toast("Upgrade to Premium to unlock AI Assistant")
                                    overlay = OverlayRoute.Subscription
                                }
                            },
                            onOpenSyncSheet = { showSyncSheet = true },
                            customAppName = prefs.customAppName,
                            onSaveCustomAppName = vm::setCustomAppName,
                            activePlanName = entitlements.planName,
                            activePlanCode = entitlements.planCode,
                            onReplaySplash = onReplaySplash,
                            ownerName = planConfig.ownerName,
                            ownerEmail = planConfig.ownerEmail,
                            ownerPhone = planConfig.ownerPhone,
                            supportWhatsapp = planConfig.supportWhatsapp,
                            supportHours = planConfig.supportHours,
                            privacyPolicyUrl = planConfig.privacyPolicyUrl,
                            termsUrl = planConfig.termsUrl,
                            onOpenAttendance = { overlay = OverlayRoute.Attendance },
                            referralBonusDays = planConfig.referralBonusDays,
                            hasPendingSubscriptionPayment = hasPendingSubPayment,
                            walletBalancePaise = referralInfo.balancePaise,
                            onOpenReferAndEarn = { overlay = OverlayRoute.ReferAndEarn },
                            entitlements = entitlements,
                            onDownloadUpdate = vm::downloadAndInstallUpdate,
                            onInstallUpdate = vm::installDownloadedApk,
                            isRefreshing = isPullRefreshing,
                            onRefresh = vm::refreshFromPull
                        )
                    }
                    }
                }
            }
            }
        }
    }

    if (showSyncSheet) {
        SyncStatusSheet(
            syncState = syncStatus,
            onSyncNow = { vm.syncNow() },
            onClearError = vm::clearLastSyncError,
            onDismiss = { showSyncSheet = false }
        )
    }

    AppUpdatePromptDialog(
        updateState = updateState,
        onDownload = vm::downloadAndInstallUpdate,
        onInstall = vm::installDownloadedApk,
        onSkipVersion = vm::skipUpdateVersion,
        onDismiss = vm::dismissUpdatePrompt
    )
}
