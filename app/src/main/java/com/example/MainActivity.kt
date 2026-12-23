package com.example

import android.os.Bundle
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
import com.example.ui.components.AiAssistantSheet
import com.example.ui.components.AiFloatingChip
import com.example.ui.components.AppUpdatePromptDialog
import com.example.ui.components.AutoSaathiBottomBar
import com.example.ui.components.BottomNavItemData
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ConflictsScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.FeesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.RouteMapScreen
import com.example.ui.screens.SchoolsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudentDetailScreen
import com.example.ui.screens.StudentsScreen
import com.example.ui.screens.SubscriptionScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.screens.WalkthroughScreen
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.SchoolAutoTheme

private enum class MainTab(
    val tag: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("nav_home", Icons.Rounded.Home, Icons.Outlined.Home),
    ATTENDANCE("nav_attendance", Icons.Rounded.FactCheck, Icons.Outlined.FactCheck),
    FEES("nav_fees", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    STUDENTS("nav_students", Icons.Rounded.Groups, Icons.Outlined.Groups),
    MORE("nav_more", Icons.Rounded.MoreHoriz, Icons.Outlined.MoreHoriz)
}

private sealed interface OverlayRoute {
    data object None : OverlayRoute
    data class StudentDetail(val studentId: String) : OverlayRoute
    data object Schools : OverlayRoute
    data object Reminders : OverlayRoute
    data object Expenses : OverlayRoute
    data object Reports : OverlayRoute
    data object Templates : OverlayRoute
    data object Conflicts : OverlayRoute
    data object Subscription : OverlayRoute
    data object Settings : OverlayRoute
    data object RouteMap : OverlayRoute
}

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: MainViewModel = viewModel()
            val prefs by vm.prefs.collectAsStateWithLifecycle()
            val pinUnlocked by vm.pinUnlocked.collectAsStateWithLifecycle()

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

                when {
                    prefs.driverId == null -> {
                        AuthScreen(
                            selectedLanguage = prefs.language,
                            busy = authBusy,
                            errorText = authError,
                            onSelectLanguage = vm::setLanguage,
                            onSignIn = vm::signIn,
                            onSignUp = vm::signUp,
                            onClearError = vm::clearAuthError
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
                        SchoolAutoShell(vm = vm)
                    }
                }
            }
        }
    }
}

@Composable
private fun SchoolAutoShell(vm: MainViewModel) {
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
    val subEval by vm.subscriptionEval.collectAsStateWithLifecycle()
    val entitlements by vm.planEntitlements.collectAsStateWithLifecycle()
    val updateState by vm.updateState.collectAsStateWithLifecycle()
    val aiMessages by vm.aiMessages.collectAsStateWithLifecycle()
    val aiBusy by vm.aiBusy.collectAsStateWithLifecycle()
    val aiError by vm.aiError.collectAsStateWithLifecycle()
    val aiQuickInsight by vm.aiQuickInsight.collectAsStateWithLifecycle()
    val aiInsightBusy by vm.aiInsightBusy.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var overlay by remember { mutableStateOf<OverlayRoute>(OverlayRoute.None) }
    var openAddStudentSignal by remember { mutableStateOf(false) }
    var showWalkthroughReplay by remember { mutableStateOf(false) }
    var showAiSheet by remember { mutableStateOf(false) }

    val activeAiContext = when (overlay) {
        OverlayRoute.Expenses -> AiScreenContext.EXPENSES
        OverlayRoute.Reports -> AiScreenContext.REPORTS
        OverlayRoute.RouteMap -> AiScreenContext.ROUTE_MAP
        is OverlayRoute.StudentDetail -> AiScreenContext.STUDENTS
        OverlayRoute.Reminders -> AiScreenContext.FEES
        OverlayRoute.Schools -> AiScreenContext.STUDENTS
        OverlayRoute.Settings, OverlayRoute.Subscription, OverlayRoute.Templates, OverlayRoute.Conflicts -> AiScreenContext.MORE
        OverlayRoute.None -> when (currentTab) {
            MainTab.HOME -> AiScreenContext.HOME
            MainTab.ATTENDANCE -> AiScreenContext.ATTENDANCE
            MainTab.FEES -> AiScreenContext.FEES
            MainTab.STUDENTS -> AiScreenContext.STUDENTS
            MainTab.MORE -> AiScreenContext.MORE
        }
    }

    if (showWalkthroughReplay) {
        BackHandler { showWalkthroughReplay = false }
        WalkthroughScreen(onFinish = { showWalkthroughReplay = false })
        return
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        vm.toastEvent.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    // Hard membership lock screen once the 3-day trial or paid plan expires / is blocked
    if (subEval.isReadOnly) {
        Box(modifier = Modifier.fillMaxSize()) {
            SubscriptionScreen(
                planConfig = planConfig,
                eval = subEval,
                payments = subPayments,
                onSubmitUtr = { utr, amt, months -> vm.submitSubscriptionUtr(utr, amt, months) },
                onRefreshSync = { vm.syncNow() },
                onBack = {},
                isLockedMode = true,
                onLogout = { vm.logout(clearLocal = false) },
                availablePlans = prefs.subscriptionPlans,
                activePlanCode = entitlements.planCode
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
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (overlay is OverlayRoute.None) {
                val navItems = remember(s) {
                    MainTab.entries.map { tab ->
                        val label = when (tab) {
                            MainTab.HOME -> s.navHome
                            MainTab.ATTENDANCE -> s.navAttendance
                            MainTab.FEES -> s.navFees
                            MainTab.STUDENTS -> s.navStudents
                            MainTab.MORE -> s.navMore
                        }
                        BottomNavItemData(
                            tag = tab.tag,
                            label = label,
                            selectedIcon = tab.selectedIcon,
                            unselectedIcon = tab.unselectedIcon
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
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            val reduced = prefs.reducedMotion
            AnimatedContent(
                targetState = overlay,
                transitionSpec = {
                    if (reduced) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else if (targetState !is OverlayRoute.None) {
                        (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it / 18 }) togetherWith
                            fadeOut(tween(180, easing = FastOutSlowInEasing))
                    } else {
                        fadeIn(tween(250, easing = FastOutSlowInEasing)) togetherWith
                            (fadeOut(tween(220, easing = FastOutSlowInEasing)) +
                                slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it / 20 })
                    }
                },
                label = "overlayTransition"
            ) { active ->
            when (active) {
                is OverlayRoute.StudentDetail -> StudentDetailScreen(
                    studentId = active.studentId,
                    viewModel = vm,
                    schools = schools,
                    allPayments = allPayments,
                    subscriptionEval = subEval,
                    onBack = { overlay = OverlayRoute.None }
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
                    allowQrShare = entitlements.allowQrShare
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
                    onBack = { overlay = OverlayRoute.None }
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
                    onSubmitUtr = { utr, amt, months -> vm.submitSubscriptionUtr(utr, amt, months) },
                    onRefreshSync = { vm.syncNow() },
                    onBack = { overlay = OverlayRoute.None },
                    availablePlans = prefs.subscriptionPlans,
                    activePlanCode = entitlements.planCode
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
                    onSetBillingCycleMode = vm::setBillingCycleMode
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
                OverlayRoute.None -> {
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = {
                            if (reduced) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                val dir = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                                (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                                    slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { it / 14 * dir }) togetherWith
                                    (fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                                        slideOutHorizontally(tween(190, easing = FastOutSlowInEasing)) { -it / 16 * dir })
                            }
                        },
                        label = "tabTransition"
                    ) { tab ->
                    when (tab) {
                        MainTab.HOME -> HomeScreen(
                            driver = driver,
                            schools = schools,
                            students = students,
                            todayAttendance = todayAttendance,
                            recentAttendance = recentAttendance,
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
                            onAddStudent = {
                                openAddStudentSignal = true
                                currentTab = MainTab.STUDENTS
                            },
                            onOpenStudents = { currentTab = MainTab.STUDENTS },
                            onOpenSubscription = { overlay = OverlayRoute.Subscription },
                            hasGeminiKey = prefs.geminiApiKey.isNotBlank(),
                            aiQuickInsight = aiQuickInsight,
                            aiInsightBusy = aiInsightBusy,
                            onRefreshAiInsight = { vm.refreshQuickAiInsight(AiScreenContext.HOME) },
                            onOpenAiSheet = {
                                if (entitlements.allowAi) showAiSheet = true
                                else {
                                    vm.toast("Upgrade to Premium to unlock AI Assistant")
                                    overlay = OverlayRoute.Subscription
                                }
                            },
                            allowQrShare = entitlements.allowQrShare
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
                            guardians = guardians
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
                            allowQrShare = entitlements.allowQrShare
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
                                onAddCustomLocation = vm::addDriverCustomLocation
                            )
                        }
                        MainTab.MORE -> MoreScreen(
                            driver = driver,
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
                            onReplayWalkthrough = { showWalkthroughReplay = true }
                        )
                    }
                    }
                }
            }
            }
            // Global Gemini AI Floating Button accessible from EVERY screen
            AiFloatingChip(
                screenLabel = activeAiContext.label,
                hasApiKey = prefs.geminiApiKey.isNotBlank(),
                onClick = {
                    if (entitlements.allowAi) showAiSheet = true
                    else {
                        vm.toast("Upgrade to Premium to unlock AI Assistant")
                        overlay = OverlayRoute.Subscription
                    }
                },
                modifier = Modifier
                    .align(androidx.compose.ui.Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = if (overlay is OverlayRoute.RouteMap) 210.dp else 16.dp)
            )
        }
    }

    if (showAiSheet) {
        AiAssistantSheet(
            screenContext = activeAiContext,
            apiKey = prefs.geminiApiKey,
            model = prefs.geminiModel,
            messages = aiMessages,
            busy = aiBusy,
            errorText = aiError,
            onSaveConfig = vm::saveGeminiConfig,
            onTestKey = vm::testGeminiKey,
            onSendPrompt = { prompt -> vm.askGemini(prompt, activeAiContext) },
            onClearChat = vm::clearAiChat,
            onDismiss = { showAiSheet = false },
            adminModels = prefs.adminAiModels,
            customModels = prefs.driverCustomModels,
            useManualOverride = prefs.geminiUseManualModel,
            onAddCustomModel = vm::addDriverCustomModel,
            onUseAdminDefaultModel = vm::useAdminDefaultModel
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
