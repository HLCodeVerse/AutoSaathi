package com.example.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.SchoolAutoApp
import com.example.config.AppUpdateConfig
import com.example.config.SupabaseConfig
import com.example.data.remote.AppUpdateInfo
import com.example.data.remote.AppUpdateManager
import com.example.data.remote.RazorpayOrderResponse
import com.example.data.remote.ReferralInfo
import com.example.data.remote.ReferralWalletService
import com.example.data.remote.UpdateCheckResult
import com.example.data.remote.UpdateUiState
import com.example.data.remote.WalletTransactionItem
import java.io.File
import com.example.data.local.AttendanceEntity
import com.example.data.local.DriverEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.FeeInvoiceEntity
import com.example.data.local.GuardianEntity
import com.example.data.local.HolidayEntity
import com.example.data.local.MessageLogEntity
import com.example.data.local.MessageTemplateEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.PlanConfigEntity
import com.example.data.local.SchoolEntity
import com.example.data.local.StudentEntity
import com.example.data.local.SubscriptionEntity
import com.example.data.local.SubscriptionPaymentEntity
import com.example.data.local.SyncConflictEntity
import com.example.data.local.UserPrefs
import com.example.domain.AppLanguage
import com.example.domain.AppThemeStyle
import com.example.domain.AttendanceStatus
import com.example.domain.BillingCycleMode
import com.example.domain.CardStyle
import com.example.domain.ExpenseCategory
import com.example.domain.InvoiceEngine
import com.example.domain.InvoiceLedgerRow
import com.example.domain.MessageChannel
import com.example.domain.MoneyAndDates
import com.example.domain.PaymentMode
import com.example.domain.PlanEntitlements
import com.example.domain.PlanFeatureGate
import com.example.domain.SecurityUtils
import com.example.domain.SoundEffectsManager
import com.example.domain.SubscriptionEvaluation
import com.example.domain.SubscriptionGuard
import com.example.domain.SyncStatusState
import com.example.domain.TemplateType
import com.example.domain.ThemeMode
import com.example.domain.TripType
import com.example.work.SyncWorker
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class UndoAttendanceAction(
    val snapshot: AttendanceEntity?,
    val driverId: String,
    val studentId: String,
    val studentName: String,
    val date: String,
    val trip: TripType
)

enum class PhoneAuthStep { ENTER_PHONE, VERIFY_OTP }

enum class PaymentOutcomeKind { SUCCESS, FAILED, CANCELLED }

data class PaymentOutcomeState(
    val kind: PaymentOutcomeKind,
    val paymentId: String = "",
    val gatewayOrderId: String = "",
    val gatewayPaymentId: String = "",
    val planCode: String = "",
    val planName: String = "",
    val durationDays: Int = 30,
    val amountPaidPaise: Long = 0L,
    val walletUsedPaise: Long = 0L,
    val totalPlanValuePaise: Long = 0L,
    val validUntilMs: Long? = null,
    val features: List<String> = emptyList(),
    val driverName: String = "",
    val useWallet: Boolean = false,
    val headline: String = "",
    val message: String = "",
    val timestampMs: Long = System.currentTimeMillis()
)

private data class ActiveCheckoutAttempt(
    val planCode: String,
    val planName: String,
    val durationDays: Int,
    val totalBillPaise: Long,
    val payablePaise: Long,
    val walletUsedPaise: Long,
    val useWallet: Boolean,
    val features: List<String>,
    val gatewayOrderId: String = "",
    val paymentId: String = ""
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as SchoolAutoApp
    private val repo = app.repository
    private val syncRepo = app.syncRepository
    val prefsStore = app.preferences

    val prefs: StateFlow<UserPrefs> = prefsStore.prefsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPrefs())

    private val _pinUnlocked = MutableStateFlow(false)
    val pinUnlocked: StateFlow<Boolean> = _pinUnlocked.asStateFlow()

    private val _authBusy = MutableStateFlow(false)
    val authBusy: StateFlow<Boolean> = _authBusy.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    val phoneAuthStep = MutableStateFlow(PhoneAuthStep.ENTER_PHONE)
    val pendingPhone = MutableStateFlow("")
    val pendingDriverName = MutableStateFlow("")
    val phoneAuthBusy = MutableStateFlow(false)
    val phoneAuthError = MutableStateFlow<String?>(null)
    val phoneAuthSuccessNotice = MutableStateFlow<String?>(null)
    val phoneAuthNotRegistered = MutableStateFlow(false)
    val phoneRegistrationTick = MutableStateFlow(0)
    val otpCooldownSeconds = MutableStateFlow(0)
    private var currentActiveOtp: String? = null
    private var otpExpiresAtMs: Long = 0L
    private var otpCooldownJob: Job? = null

    private val _isSyncing = MutableStateFlow(false)
    private val _isPullRefreshing = MutableStateFlow(false)
    val isPullRefreshing: StateFlow<Boolean> = _isPullRefreshing.asStateFlow()
    private val _isOnline = MutableStateFlow(syncRepo.isNetworkAvailable())
    private val _plansLoading = MutableStateFlow(false)
    val plansLoading: StateFlow<Boolean> = _plansLoading.asStateFlow()
    private val _plansError = MutableStateFlow<String?>(null)
    val plansError: StateFlow<String?> = _plansError.asStateFlow()
    private val _razorpayBusy = MutableStateFlow(false)
    val razorpayBusy: StateFlow<Boolean> = _razorpayBusy.asStateFlow()
    private val _razorpayStatusText = MutableStateFlow<String?>(null)
    val razorpayStatusText: StateFlow<String?> = _razorpayStatusText.asStateFlow()
    private val _razorpayError = MutableStateFlow<String?>(null)
    val razorpayError: StateFlow<String?> = _razorpayError.asStateFlow()
    private val _razorpayLaunchEvent = MutableSharedFlow<RazorpayOrderResponse>(extraBufferCapacity = 1)
    val razorpayLaunchEvent: SharedFlow<RazorpayOrderResponse> = _razorpayLaunchEvent.asSharedFlow()
    private val _razorpaySuccessMessage = MutableStateFlow<String?>(null)
    val razorpaySuccessMessage: StateFlow<String?> = _razorpaySuccessMessage.asStateFlow()
    private val _checkoutNotice = MutableStateFlow<String?>(null)
    val checkoutNotice: StateFlow<String?> = _checkoutNotice.asStateFlow()
    private val _razorpayProcessingPaymentId = MutableStateFlow<String?>(null)
    val razorpayProcessingPaymentId: StateFlow<String?> = _razorpayProcessingPaymentId.asStateFlow()
    private val _paymentOutcome = MutableStateFlow<PaymentOutcomeState?>(null)
    val paymentOutcome: StateFlow<PaymentOutcomeState?> = _paymentOutcome.asStateFlow()
    private var pendingRazorpayOrderId: String? = null
    private var activeEdgePaymentId: String? = null
    private var activeCheckoutAttempt: ActiveCheckoutAttempt? = null

    private val _referralInfo = MutableStateFlow(ReferralInfo())
    val referralInfo: StateFlow<ReferralInfo> = _referralInfo.asStateFlow()
    private val _referralLoading = MutableStateFlow(false)
    val referralLoading: StateFlow<Boolean> = _referralLoading.asStateFlow()
    private val _referralError = MutableStateFlow<String?>(null)
    val referralError: StateFlow<String?> = _referralError.asStateFlow()
    private val _walletTransactions = MutableStateFlow<List<WalletTransactionItem>>(emptyList())
    val walletTransactions: StateFlow<List<WalletTransactionItem>> = _walletTransactions.asStateFlow()
    private val _walletLoading = MutableStateFlow(false)
    val walletLoading: StateFlow<Boolean> = _walletLoading.asStateFlow()
    private val _applyReferralBusy = MutableStateFlow(false)
    val applyReferralBusy: StateFlow<Boolean> = _applyReferralBusy.asStateFlow()
    private val _applyReferralFeedback = MutableStateFlow<Pair<Boolean, String>?>(null)
    val applyReferralFeedback: StateFlow<Pair<Boolean, String>?> = _applyReferralFeedback.asStateFlow()
    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()
    private var lastAutoSyncAttemptMs = 0L
    private var liveSyncJob: Job? = null
    @Volatile private var isAppInForeground = false
    private val knownPaymentStatuses = mutableMapOf<String, String>()
    private var hasSeededPaymentStatuses = false
    private val connectivityManager =
        app.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = true
            val now = SystemClock.elapsedRealtime()
            if (now - lastAutoSyncAttemptMs > 4_000L && prefs.value.driverId != null) {
                lastAutoSyncAttemptMs = now
                syncNow(silent = true)
            }
        }

        override fun onLost(network: Network) {
            val stillOnline = syncRepo.isNetworkAvailable()
            _isOnline.value = stillOnline
        }

        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            _isOnline.value = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
    }

    init {
        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager?.registerNetworkCallback(request, networkCallback)
        }
        // Perform one quiet background session check, sync, referral/wallet load & pending payment check on launch
        viewModelScope.launch {
            val currentPrefs = prefsStore.current()
            if (currentPrefs.cachedReferralCode.isNotBlank() || currentPrefs.cachedWalletBalancePaise > 0L || currentPrefs.cachedDirectReferrals > 0) {
                _referralInfo.value = ReferralInfo(
                    code = currentPrefs.cachedReferralCode,
                    hasReferrer = currentPrefs.cachedHasReferrer,
                    balancePaise = currentPrefs.cachedWalletBalancePaise,
                    directReferrals = currentPrefs.cachedDirectReferrals
                )
            }
            if (currentPrefs.pendingPaymentId.isNotBlank()) {
                val ageMs = System.currentTimeMillis() - currentPrefs.pendingPaymentSavedAtMs
                if (currentPrefs.pendingPaymentSavedAtMs <= 0L || ageMs > ReferralWalletService.PENDING_PAYMENT_MAX_AGE_MS) {
                    prefsStore.clearPendingPayment()
                    _razorpayProcessingPaymentId.value = null
                } else {
                    activeEdgePaymentId = currentPrefs.pendingPaymentId
                }
            }
            if (_isOnline.value) {
                runCatching { syncRepo.refreshAdminConfig() }
            }
            val restored = syncRepo.ensureActiveSession(allowAutoRestore = true)
            if (_isOnline.value && (restored || prefs.value.driverId != null)) {
                lastAutoSyncAttemptMs = SystemClock.elapsedRealtime()
                syncNow(silent = true)
                verifyPendingPaymentIfPresent(silent = true)
                refreshReferralAndWallet(silent = true)
            }
            if (_isOnline.value && prefs.value.autoCheckUpdates) {
                val nowWall = System.currentTimeMillis()
                val lastCheck = prefs.value.lastUpdateCheckMs ?: 0L
                val repoSlug = AppUpdateManager.effectiveRepoSlug(prefs.value.githubRepo)
                if (repoSlug.isNotBlank() && nowWall - lastCheck > AppUpdateConfig.AUTO_CHECK_INTERVAL_MS) {
                    checkForUpdates(manual = false)
                }
            }
        }
    }

    /**
     * Keeps DB changes visible in real time without manual refresh while the app is open.
     * Pauses automatically when the app moves to the background.
     */
    fun setAppForeground(isForeground: Boolean) {
        isAppInForeground = isForeground
        if (!isForeground) {
            liveSyncJob?.cancel()
            liveSyncJob = null
            return
        }
        ensureLiveSyncRunning()
    }

    private fun ensureLiveSyncRunning() {
        if (!isAppInForeground || liveSyncJob?.isActive == true) return
        liveSyncJob = viewModelScope.launch {
            var tick = 0
            while (isActive) {
                val driverId = prefs.value.driverId
                if (!syncRepo.isSigningOut && _isOnline.value && !driverId.isNullOrBlank()) {
                    if (tick % 3 == 0) {
                        // Full delta sync (students, attendance, fees, expenses, schools, plans, subscription)
                        syncNow(silent = true)
                        if (tick % 6 == 0) {
                            refreshReferralAndWallet(silent = true)
                        }
                    } else {
                        // Fast live refresh for plan approval, owner UPI, and DB plans
                        runCatching {
                            if (syncRepo.ensureActiveSession()) {
                                syncRepo.refreshSubscriptionAndServerTime(driverId)
                            }
                        }
                    }
                    tick++
                } else if (_isOnline.value) {
                    runCatching { syncRepo.refreshSubscriptionPlansNow() }
                }
                delay(5_000L)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        liveSyncJob?.cancel()
        runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
    }

    private val _selectedDate = MutableStateFlow(MoneyAndDates.todayIso())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _selectedTrip = MutableStateFlow(TripType.MORNING)
    val selectedTrip: StateFlow<TripType> = _selectedTrip.asStateFlow()

    private val _selectedMonth = MutableStateFlow(MoneyAndDates.currentMonthIso())
    val selectedMonth: StateFlow<String> = _selectedMonth.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    private val _lastUndoAttendance = MutableStateFlow<UndoAttendanceAction?>(null)
    val lastUndoAttendance: StateFlow<UndoAttendanceAction?> = _lastUndoAttendance.asStateFlow()
    private var undoDismissJob: kotlinx.coroutines.Job? = null

    private val driverIdFlow = prefs.flatMapLatest { p -> flowOf(p.driverId) }

    val driver: StateFlow<DriverEntity?> = driverIdFlow.flatMapLatest { id ->
        if (id == null) flowOf(null) else repo.observeDriver(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val schools: StateFlow<List<SchoolEntity>> = driverIdFlow.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repo.observeSchools(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val students: StateFlow<List<StudentEntity>> = driverIdFlow.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repo.observeStudents(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val guardians: StateFlow<List<GuardianEntity>> = driverIdFlow.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repo.observeAllGuardians(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val attendanceForSelected: StateFlow<List<AttendanceEntity>> = combine(
        driverIdFlow, _selectedDate, _selectedTrip
    ) { id, date, trip -> Triple(id, date, trip) }
        .flatMapLatest { (id, date, trip) ->
            if (id == null) flowOf(emptyList()) else repo.observeAttendanceForTrip(id, date, trip)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayAllAttendance: StateFlow<List<AttendanceEntity>> = driverIdFlow.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repo.observeAttendanceForDate(id, MoneyAndDates.todayIso())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recent7DaysAttendance: StateFlow<List<AttendanceEntity>> = driverIdFlow.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else {
            val end = LocalDate.now().toString()
            val start = LocalDate.now().minusDays(6).toString()
            repo.observeAttendanceBetweenDates(id, start, end)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val holidays: StateFlow<List<HolidayEntity>> = driverIdFlow.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repo.observeHolidays(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allInvoices: StateFlow<List<FeeInvoiceEntity>> = driverIdFlow.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repo.observeAllInvoices(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPayments: StateFlow<List<PaymentEntity>> = driverIdFlow.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repo.observeAllPayments(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<ExpenseEntity>> = driverIdFlow.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repo.observeExpenses(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val messageLogs: StateFlow<List<MessageLogEntity>> = driverIdFlow.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repo.observeMessageLogs(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val templates: StateFlow<List<MessageTemplateEntity>> = driverIdFlow.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repo.observeTemplates(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val conflicts: StateFlow<List<SyncConflictEntity>> = repo.observeUnresolvedConflicts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val planConfig: StateFlow<PlanConfigEntity> = repo.observePlanConfig()
        .combine(flowOf(Unit)) { cfg, _ -> cfg ?: PlanConfigEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlanConfigEntity())

    val subscription: StateFlow<SubscriptionEntity?> = driverIdFlow.flatMapLatest { id ->
        if (id == null) flowOf(null) else repo.observeSubscription(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val subscriptionPayments: StateFlow<List<SubscriptionPaymentEntity>> = driverIdFlow.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repo.observeSubscriptionPayments(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Declared after subscriptionPayments so the StateFlow is initialized before collecting.
        viewModelScope.launch {
            subscriptionPayments.collect { list ->
                runCatching {
                    if (!hasSeededPaymentStatuses) {
                        list.forEach { knownPaymentStatuses[it.id] = it.status.lowercase() }
                        if (list.isNotEmpty()) hasSeededPaymentStatuses = true
                    } else {
                        for (pay in list) {
                            val next = pay.status.lowercase()
                            val prev = knownPaymentStatuses[pay.id]
                            if (prev == "pending" && next == "approved") {
                                val planLabel = prefs.value.subscriptionPlans
                                    .firstOrNull { it.code.equals(pay.planCode, ignoreCase = true) }
                                    ?.name
                                    ?: pay.planCode.replace('_', ' ').replaceFirstChar { it.uppercase() }
                                SoundEffectsManager.playPayment(prefs.value.soundEffectsEnabled)
                                toast("Plan Approved! You are now a $planLabel User")
                            } else if (prev == "pending" && next == "rejected") {
                                SoundEffectsManager.playError(prefs.value.soundEffectsEnabled)
                                toast("Payment receipt rejected — please verify UTR and resubmit.")
                            }
                            knownPaymentStatuses[pay.id] = next
                        }
                    }
                }
            }
        }
    }

    val syncStatus: StateFlow<SyncStatusState> = combine(
        _isSyncing,
        _isOnline,
        repo.observeOutboxCount(),
        repo.observeUnresolvedConflictCount(),
        prefs
    ) { syncing, online, outboxCount, conflictCount, p ->
        val cleanedError = if (!online) null else p.lastSyncError?.takeUnless {
            it.contains("offline", ignoreCase = true)
        }
        SyncStatusState(
            isSyncing = syncing,
            pendingCount = outboxCount,
            conflictCount = conflictCount,
            lastSyncedAtMs = p.lastSyncedAtMs,
            lastError = cleanedError,
            isOnline = online
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SyncStatusState())

    val hasPendingSubscriptionPayment: StateFlow<Boolean> = combine(subscriptionPayments) { arrays ->
        arrays[0].any { it.status.equals("pending", ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val subscriptionEval: StateFlow<SubscriptionEvaluation> = combine(
        subscription, planConfig, prefs, subscriptionPayments
    ) { sub, cfg, p, pays ->
        val hasApproved = pays.any { it.status.equals("approved", ignoreCase = true) }
        val integrityOk = com.example.security.AppIntegrityGuard.verify(app).isTrusted
        SubscriptionGuard.evaluate(
            trialEndsAtMs = sub?.trialEndsAtMs,
            paidUntilMs = sub?.paidUntilMs,
            graceDays = cfg.graceDays,
            isBlocked = sub?.isBlocked ?: false,
            lastServerTimeMs = p.lastServerTimeMs,
            lastServerElapsedRealtimeMs = p.lastServerElapsedMs,
            currentDeviceTimeMs = System.currentTimeMillis(),
            currentElapsedRealtimeMs = SystemClock.elapsedRealtime(),
            lastOnlineCheckMs = p.lastOnlineCheckMs,
            isNewLocalAccount = p.driverId != null && sub == null,
            hasApprovedPayment = hasApproved,
            integrityTrusted = integrityOk
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        SubscriptionGuard.evaluate(
            null,
            null,
            SupabaseConfig.DEFAULT_GRACE_DAYS,
            false,
            null,
            null,
            System.currentTimeMillis(),
            SystemClock.elapsedRealtime(),
            null,
            true,
            false,
            com.example.security.AppIntegrityGuard.verify(app).isTrusted
        )
    )

    val planEntitlements: StateFlow<PlanEntitlements> = combine(
        subscriptionEval, prefs, subscriptionPayments
    ) { subEval, p, pays ->
        val latestApprovedCode = pays
            .filter { it.status.equals("approved", ignoreCase = true) }
            .maxByOrNull { it.reviewedAtMs ?: it.submittedAtMs }
            ?.planCode
            ?.takeIf { it.isNotBlank() }
        val resolvedCode = when {
            p.activePlanCode.isNotBlank() && !p.activePlanCode.equals("trial", ignoreCase = true) -> p.activePlanCode
            latestApprovedCode != null -> latestApprovedCode
            else -> p.activePlanCode
        }
        PlanFeatureGate.resolve(
            subscriptionEval = subEval,
            activePlanCode = resolvedCode,
            plans = p.subscriptionPlans
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        PlanFeatureGate.resolve(
            subscriptionEval.value,
            "premium",
            emptyList()
        )
    )

    val ledgerForSelectedMonth: StateFlow<List<InvoiceLedgerRow>> = combine(
        students, schools, guardians, allInvoices, allPayments, messageLogs, _selectedMonth, prefs
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val stList = values[0] as List<StudentEntity>
        @Suppress("UNCHECKED_CAST")
        val scList = values[1] as List<SchoolEntity>
        @Suppress("UNCHECKED_CAST")
        val gList = values[2] as List<GuardianEntity>
        @Suppress("UNCHECKED_CAST")
        val invList = values[3] as List<FeeInvoiceEntity>
        @Suppress("UNCHECKED_CAST")
        val payList = values[4] as List<PaymentEntity>
        @Suppress("UNCHECKED_CAST")
        val msgList = values[5] as List<MessageLogEntity>
        val month = values[6] as String
        val p = values[7] as UserPrefs
        buildLedgerForMonth(stList, scList, gList, invList, payList, msgList, month, p)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentMonthLedger: StateFlow<List<InvoiceLedgerRow>> = combine(
        students, schools, guardians, allInvoices, allPayments, messageLogs, prefs
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        buildLedgerForMonth(
            values[0] as List<StudentEntity>,
            values[1] as List<SchoolEntity>,
            values[2] as List<GuardianEntity>,
            values[3] as List<FeeInvoiceEntity>,
            values[4] as List<PaymentEntity>,
            values[5] as List<MessageLogEntity>,
            MoneyAndDates.currentMonthIso(),
            values[6] as UserPrefs
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun buildLedgerForMonth(
        stList: List<StudentEntity>,
        scList: List<SchoolEntity>,
        gList: List<GuardianEntity>,
        invList: List<FeeInvoiceEntity>,
        payList: List<PaymentEntity>,
        msgList: List<MessageLogEntity>,
        month: String,
        userPrefs: UserPrefs
    ): List<InvoiceLedgerRow> {
        val studentMap = stList.associateBy { it.id }
        val schoolMap = scList.associateBy { it.id }
        val invMapById = invList.associateBy { it.id }
        val primaryGuardianByStudent = gList.groupBy { it.studentId }
            .mapValues { (_, list) -> list.firstOrNull { it.isPrimary } ?: list.firstOrNull() }
        val paymentsByInvoice = payList.groupBy { it.invoiceId }
        val lastReminderByStudent = msgList
            .filter { it.type == TemplateType.REMINDER.code }
            .groupBy { it.studentId }
            .mapValues { (_, list) -> list.maxOfOrNull { it.openedAt } }

        return invList.filter { it.month == month }.mapNotNull { inv ->
            val st = studentMap[inv.studentId] ?: return@mapNotNull null
            val priorInvoices = invList.filter { it.studentId == st.id && it.month < month }
            val priorNet = priorInvoices.map { (it.amountPaise - it.discountPaise).coerceAtLeast(0L) }
            val priorPaid = payList.filter { p ->
                val pInv = invMapById[p.invoiceId]
                pInv != null && pInv.studentId == st.id && pInv.month < month
            }.sumOf { it.amountPaise }
            val carry = InvoiceEngine.computeCarryForwardPaise(priorNet, priorPaid)
            val paidThis = paymentsByInvoice[inv.id].orEmpty().sumOf { it.amountPaise }
            val net = (inv.amountPaise - inv.discountPaise).coerceAtLeast(0L)
            val totalDue = net + carry - paidThis
            val status = InvoiceEngine.resolveStatus(net, carry, paidThis)
            val g = primaryGuardianByStudent[st.id]
            val mode = if (st.billingCycle.isNotBlank()) BillingCycleMode.fromCode(st.billingCycle) else userPrefs.effectiveBillingModeFor(st.id)
            val cycle = InvoiceEngine.computeBillingCycle(month, st.joinDate, mode, st.dueDay)
            val pStart = inv.periodStart?.takeIf { it.isNotBlank() } ?: cycle.startDate.toString()
            val pEnd = inv.periodEnd?.takeIf { it.isNotBlank() } ?: cycle.endDate.toString()
            val dueDt = inv.dueDate?.takeIf { it.isNotBlank() } ?: cycle.dueDate.toString()
            val overdue = InvoiceEngine.isInvoiceOverdue(totalDue, dueDt)
            val cycleLabel = if (!inv.periodStart.isNullOrBlank() && !inv.periodEnd.isNullOrBlank()) {
                val fmt = java.time.format.DateTimeFormatter.ofPattern("dd MMM")
                val sDate = runCatching { LocalDate.parse(inv.periodStart).format(fmt) }.getOrNull()
                val eDate = runCatching { LocalDate.parse(inv.periodEnd).format(fmt) }.getOrNull()
                if (sDate != null && eDate != null) "$sDate – $eDate" else cycle.label
            } else cycle.label
            InvoiceLedgerRow(
                invoiceId = inv.id,
                studentId = st.id,
                studentName = st.name,
                studentClass = st.studentClass,
                schoolName = schoolMap[st.schoolId]?.name.orEmpty(),
                month = month,
                baseAmountPaise = inv.amountPaise,
                discountPaise = inv.discountPaise,
                netAmountPaise = net,
                carryForwardPaise = carry,
                paidThisMonthPaise = paidThis,
                totalDuePaise = totalDue,
                status = status,
                primaryParentName = g?.name.orEmpty(),
                primaryParentPhone = g?.phone.orEmpty(),
                primaryWhatsapp = g?.whatsappNumber?.ifBlank { g.phone }.orEmpty(),
                lastRemindedAtMs = lastReminderByStudent[st.id],
                dueDay = cycle.dueDay,
                billingMode = mode,
                billingCycleLabel = cycleLabel,
                periodStart = pStart,
                periodEnd = pEnd,
                dueDate = dueDt,
                isOverdue = overdue
            )
        }.sortedBy { it.studentName.lowercase() }
    }

    // --- Observers for detail screens ---
    fun observeStudentAttendance(studentId: String, monthIso: String) =
        prefs.value.driverId?.let { repo.observeStudentAttendanceForMonth(it, studentId, monthIso) }
            ?: flowOf(emptyList())

    fun observeAllStudentAttendance(studentId: String) =
        prefs.value.driverId?.let { repo.observeAllStudentAttendance(it, studentId) }
            ?: flowOf(emptyList())

    fun observeStudentInvoices(studentId: String) =
        prefs.value.driverId?.let { repo.observeInvoicesForStudent(it, studentId) }
            ?: flowOf(emptyList())

    fun observeStudentGuardians(studentId: String) = repo.observeGuardiansForStudent(studentId)

    fun markStudentAttendanceForTrip(
        student: StudentEntity,
        dateIso: String,
        trip: TripType,
        status: AttendanceStatus
    ) {
        if (!checkWritable()) return
        val driverId = prefs.value.driverId ?: return
        viewModelScope.launch {
            repo.markAttendance(driverId, student.id, dateIso, trip, status)
            SyncWorker.enqueueImmediate(app)
            SoundEffectsManager.playTap(prefs.value.soundEffectsEnabled)
            toast("${student.name}: ${trip.name.lowercase().replaceFirstChar { it.uppercase() }} marked ${status.name.lowercase().replaceFirstChar { it.uppercase() }}")
        }
    }

    // --- Auth & PIN ---
    fun clearAuthError() {
        _authError.value = null
    }

    fun signIn(email: String, password: String) {
        if (!MoneyAndDates.isValidEmail(email)) {
            _authError.value = "Enter a valid email address"
            return
        }
        if (password.length < 6) {
            _authError.value = "Password must be at least 6 characters"
            return
        }
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            syncRepo.signIn(email, password)
                .onSuccess {
                    _pinUnlocked.value = true
                    ensureLiveSyncRunning()
                    SyncWorker.enqueueImmediate(app)
                }
                .onFailure { _authError.value = it.message ?: "Sign-in failed" }
            _authBusy.value = false
        }
    }

    fun signUp(
        name: String,
        email: String,
        password: String,
        phone: String = "",
        vehicleNo: String = "",
        upiId: String = "",
        languageCode: String = prefs.value.language.code
    ) {
        val cleanName = name.trim()
        val cleanPhone = com.example.domain.PhoneNumberHelper.normalizeTo10Digits(phone)
        val cleanVehicle = vehicleNo.trim().uppercase()
        val cleanUpi = upiId.trim()
        if (cleanName.length < 2) {
            _authError.value = "Enter driver name"
            return
        }
        if (!MoneyAndDates.isValidEmail(email)) {
            _authError.value = "Enter a valid email address"
            return
        }
        if (cleanPhone.length != 10) {
            _authError.value = "Enter a valid 10-digit mobile number"
            return
        }
        if (cleanVehicle.length < 4) {
            _authError.value = "Enter a valid vehicle number (e.g. OD-02-AB-1234)"
            return
        }
        if (cleanUpi.isNotEmpty() && !Regex("^[a-zA-Z0-9._-]{2,}@[a-zA-Z]{2,}$").matches(cleanUpi)) {
            _authError.value = "Enter a valid UPI ID (e.g. name@upi) or leave it blank"
            return
        }
        if (password.length < 6) {
            _authError.value = "Password must be at least 6 characters"
            return
        }
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            syncRepo.signUp(
                nameInput = cleanName,
                emailInput = email,
                passwordInput = password,
                phoneInput = cleanPhone,
                vehicleNoInput = cleanVehicle,
                upiIdInput = cleanUpi,
                languageCode = languageCode
            )
                .onSuccess {
                    _pinUnlocked.value = true
                    ensureLiveSyncRunning()
                    SyncWorker.enqueueImmediate(app)
                }
                .onFailure { _authError.value = it.message ?: "Sign-up failed" }
            _authBusy.value = false
        }
    }

    // --- Phone OTP Auth ---
    fun clearPhoneAuthError() {
        phoneAuthError.value = null
        phoneAuthSuccessNotice.value = null
        phoneAuthNotRegistered.value = false
    }

    fun setPhoneAuthStep(step: PhoneAuthStep) {
        phoneAuthStep.value = step
        phoneAuthError.value = null
        phoneAuthSuccessNotice.value = null
        phoneAuthNotRegistered.value = false
    }

    fun requestWhatsAppOtp(phoneNumber: String, driverName: String = "") {
        val clean = com.example.domain.PhoneNumberHelper.normalizeTo10Digits(phoneNumber)
        if (clean.length != 10) {
            phoneAuthError.value = "Enter a valid 10-digit mobile number."
            return
        }
        if (phoneAuthBusy.value) return

        phoneAuthBusy.value = true
        phoneAuthError.value = null
        phoneAuthSuccessNotice.value = null
        phoneAuthNotRegistered.value = false

        viewModelScope.launch {
            try {
                when (val eligibility = syncRepo.checkDriverEligibility(clean)) {
                    is com.example.data.remote.DriverEligibility.NotRegistered -> {
                        phoneAuthNotRegistered.value = true
                        phoneAuthError.value = "No account found for this number. Register to continue."
                    }
                    is com.example.data.remote.DriverEligibility.NotApproved -> {
                        phoneAuthNotRegistered.value = false
                        phoneAuthError.value = eligibility.message
                    }
                    is com.example.data.remote.DriverEligibility.NetworkError -> {
                        phoneAuthError.value = eligibility.message
                    }
                    is com.example.data.remote.DriverEligibility.Approved -> {
                        val resolvedName = eligibility.driverName.ifBlank { driverName.trim() }
                        val generatedOtp = com.example.domain.SecurityUtils.generateSecureOtp()

                        val result = com.example.data.remote.WhatsAppGatewayService.sendOtp(
                            rawPhoneNumber = clean,
                            otpCode = generatedOtp,
                            brand = "AutoSaathi"
                        )

                        when (result) {
                            is com.example.data.remote.WhatsAppOtpResult.Success -> {
                                currentActiveOtp = generatedOtp
                                otpExpiresAtMs = System.currentTimeMillis() + 10 * 60 * 1000L
                                pendingPhone.value = clean
                                pendingDriverName.value = resolvedName
                                phoneAuthStep.value = PhoneAuthStep.VERIFY_OTP
                                startOtpCooldown(45)
                                phoneAuthSuccessNotice.value = "Verification code sent to +91 $clean."
                            }
                            is com.example.data.remote.WhatsAppOtpResult.Error -> {
                                phoneAuthError.value = result.message
                            }
                        }
                    }
                }
            } catch (t: Throwable) {
                phoneAuthError.value = "Unable to send verification code. Please try again."
            } finally {
                phoneAuthBusy.value = false
            }
        }
    }

    fun registerDriverAccount(
        name: String,
        phoneNumber: String,
        vehicleNo: String,
        upiId: String = "",
        languageCode: String = prefs.value.language.code
    ) {
        val clean = com.example.domain.PhoneNumberHelper.normalizeTo10Digits(phoneNumber)
        val cleanName = name.trim()
        val cleanVehicle = vehicleNo.trim().uppercase()
        val cleanUpi = upiId.trim()
        if (cleanName.length < 2) {
            phoneAuthError.value = "Enter your full name."
            return
        }
        if (clean.length != 10) {
            phoneAuthError.value = "Enter a valid 10-digit mobile number."
            return
        }
        if (cleanVehicle.length < 4) {
            phoneAuthError.value = "Enter a valid vehicle number (e.g. OD-02-AB-1234)."
            return
        }
        if (cleanUpi.isNotEmpty() && !Regex("^[a-zA-Z0-9._-]{2,}@[a-zA-Z]{2,}$").matches(cleanUpi)) {
            phoneAuthError.value = "Enter a valid UPI ID (e.g. name@upi) or leave it blank."
            return
        }
        if (phoneAuthBusy.value) return

        phoneAuthBusy.value = true
        phoneAuthError.value = null
        phoneAuthSuccessNotice.value = null

        viewModelScope.launch {
            try {
                syncRepo.registerDriverWithPhone(
                    name = cleanName,
                    phoneNumber = clean,
                    vehicleNo = cleanVehicle,
                    upiId = cleanUpi,
                    languageCode = languageCode
                )
                    .onSuccess {
                        phoneAuthStep.value = PhoneAuthStep.ENTER_PHONE
                        phoneAuthNotRegistered.value = false
                        pendingPhone.value = clean
                        pendingDriverName.value = cleanName
                        phoneAuthSuccessNotice.value = "Account created for +91 $clean. Tap Continue to verify and sign in."
                        phoneRegistrationTick.value += 1
                    }
                    .onFailure {
                        phoneAuthError.value = it.message ?: "Registration failed. Please try again."
                    }
            } finally {
                phoneAuthBusy.value = false
            }
        }
    }

    fun verifyWhatsAppOtp(enteredCode: String) {
        val cleanCode = enteredCode.filter(Char::isDigit)
        if (cleanCode.length != 6) {
            phoneAuthError.value = "Enter the 6-digit verification code."
            return
        }
        val active = currentActiveOtp
        val expiry = otpExpiresAtMs
        val now = System.currentTimeMillis()

        if (active == null || now > expiry) {
            phoneAuthError.value = "Code expired. Request a new code to continue."
            return
        }

        if (cleanCode != active) {
            phoneAuthError.value = "Incorrect verification code. Please try again."
            return
        }

        if (phoneAuthBusy.value) return
        phoneAuthBusy.value = true
        phoneAuthError.value = null

        viewModelScope.launch {
            try {
                val phone = pendingPhone.value
                val name = pendingDriverName.value
                syncRepo.signInWithPhone(phone, name)
                    .onSuccess {
                        _pinUnlocked.value = true
                        phoneAuthStep.value = PhoneAuthStep.ENTER_PHONE
                        currentActiveOtp = null
                        otpCooldownJob?.cancel()
                        otpCooldownSeconds.value = 0
                        ensureLiveSyncRunning()
                        SyncWorker.enqueueImmediate(app)
                    }
                    .onFailure {
                        phoneAuthError.value = it.message ?: "Sign-in failed. Please try again."
                    }
            } finally {
                phoneAuthBusy.value = false
            }
        }
    }

    fun resendWhatsAppOtp() {
        if (otpCooldownSeconds.value > 0 || phoneAuthBusy.value) return
        val phone = pendingPhone.value
        if (phone.isNotBlank()) {
            requestWhatsAppOtp(phone, pendingDriverName.value)
        }
    }

    private fun startOtpCooldown(seconds: Int) {
        otpCooldownJob?.cancel()
        otpCooldownJob = viewModelScope.launch {
            for (i in seconds downTo 0) {
                otpCooldownSeconds.value = i
                if (i > 0) delay(1000L)
            }
        }
    }

    fun logout(clearLocal: Boolean = false) {
        liveSyncJob?.cancel()
        liveSyncJob = null
        otpCooldownJob?.cancel()
        otpCooldownJob = null
        viewModelScope.launch {
            _isSyncing.value = false
            _authBusy.value = false
            _authError.value = null
            phoneAuthStep.value = PhoneAuthStep.ENTER_PHONE
            pendingPhone.value = ""
            pendingDriverName.value = ""
            phoneAuthBusy.value = false
            phoneAuthError.value = null
            phoneAuthSuccessNotice.value = null
            phoneAuthNotRegistered.value = false
            otpCooldownSeconds.value = 0
            currentActiveOtp = null
            otpExpiresAtMs = 0L
            _pinUnlocked.value = false
            _paymentOutcome.value = null
            activeCheckoutAttempt = null
            activeEdgePaymentId = null
            pendingRazorpayOrderId = null
            _razorpayBusy.value = false
            _razorpayProcessingPaymentId.value = null
            _razorpayError.value = null
            _razorpayStatusText.value = null
            _razorpaySuccessMessage.value = null
            _checkoutNotice.value = null
            _referralInfo.value = ReferralInfo()
            _walletTransactions.value = emptyList()
            knownPaymentStatuses.clear()
            hasSeededPaymentStatuses = false
            syncRepo.signOut(clearLocal)
            toast("Signed out")
        }
    }

    fun unlockWithPin(pin: String): Boolean {
        val hash = prefs.value.pinHash ?: return true
        val ok = SecurityUtils.verifyPin(pin, hash)
        if (ok) _pinUnlocked.value = true
        return ok
    }

    fun unlockWithBiometric() {
        _pinUnlocked.value = true
    }

    fun verifyCurrentPin(pin: String): Boolean {
        val hash = prefs.value.pinHash ?: return true
        return SecurityUtils.verifyPin(pin, hash)
    }

    fun setPin(pin: String?) {
        viewModelScope.launch {
            prefsStore.setPinHash(pin?.takeIf { it.length == 4 }?.let { SecurityUtils.hashPin(it) })
            if (pin == null) prefsStore.setBiometricEnabled(false)
            _pinUnlocked.value = true
            toast(if (pin == null) "PIN lock disabled" else "PIN lock enabled")
        }
    }

    fun changePassword(newPassword: String, onResult: (Boolean, String) -> Unit) {
        if (newPassword.length < 6) {
            onResult(false, "Password must be at least 6 characters")
            return
        }
        if (!syncRepo.isNetworkAvailable()) {
            onResult(false, "Internet connection required to change password")
            return
        }
        viewModelScope.launch {
            syncRepo.updatePassword(newPassword)
                .onSuccess {
                    toast("Password updated successfully")
                    onResult(true, "Password updated successfully")
                }
                .onFailure { err ->
                    val msg = err.message ?: "Could not update password"
                    toast(msg)
                    onResult(false, msg)
                }
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setBiometricEnabled(enabled)
            toast(if (enabled) "Fingerprint unlock enabled" else "Fingerprint unlock off")
        }
    }

    // --- Settings ---
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefsStore.setLanguage(language) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsStore.setThemeMode(mode) }
    }

    fun setCustomAppName(name: String) {
        viewModelScope.launch { prefsStore.setCustomAppName(name) }
    }

    fun setThemeStyle(style: AppThemeStyle) {
        viewModelScope.launch { prefsStore.setThemeStyle(style) }
    }

    fun setCardStyle(style: CardStyle) {
        viewModelScope.launch { prefsStore.setCardStyle(style) }
    }

    fun setBillingCycleMode(mode: BillingCycleMode) {
        viewModelScope.launch {
            prefsStore.setBillingCycleMode(mode)
            toast(
                if (mode == BillingCycleMode.REGISTRATION_DATE) "Billing: From Join Date"
                else "Billing: Monthly (1st–End)"
            )
        }
    }

    fun setSoundEffectsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setSoundEffectsEnabled(enabled) }
    }

    fun setReducedMotion(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setReducedMotion(enabled) }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch {
            val existing = AppUpdateManager.effectiveRepoSlug(prefs.value.githubRepo)
            prefsStore.setGithubUpdateConfig(existing, enabled)
        }
    }

    fun setHasSeenWalkthrough(seen: Boolean) {
        viewModelScope.launch { prefsStore.setHasSeenWalkthrough(seen) }
    }

    fun saveStopCoord(key: String, lat: Double, lng: Double) {
        viewModelScope.launch {
            prefsStore.setStopCoord(key, lat, lng)
            SoundEffectsManager.playSave(prefs.value.soundEffectsEnabled)
        }
    }

    fun removeStopCoord(key: String) {
        viewModelScope.launch {
            prefsStore.removeStopCoord(key)
        }
    }

    // --- Gemini AI (User-provided free API key + Persistent Chat History) ---
    private val _activeAiSessionId = MutableStateFlow<String?>(null)
    val activeAiSessionId: StateFlow<String?> = _activeAiSessionId.asStateFlow()

    private val _aiMessages = MutableStateFlow<List<com.example.data.remote.AiChatMessage>>(emptyList())
    val aiMessages: StateFlow<List<com.example.data.remote.AiChatMessage>> = _aiMessages.asStateFlow()

    private val _aiBusy = MutableStateFlow(false)
    val aiBusy: StateFlow<Boolean> = _aiBusy.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val _aiQuickInsight = MutableStateFlow<String?>(null)
    val aiQuickInsight: StateFlow<String?> = _aiQuickInsight.asStateFlow()

    private val _aiInsightBusy = MutableStateFlow(false)
    val aiInsightBusy: StateFlow<Boolean> = _aiInsightBusy.asStateFlow()

    fun setAiMenuEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setAiMenuEnabled(enabled)
            SoundEffectsManager.playTap(prefs.value.soundEffectsEnabled)
            toast(if (enabled) "AI Assistant menu activated" else "AI Assistant menu turned off")
        }
    }

    fun startNewAiChat() {
        _activeAiSessionId.value = null
        _aiMessages.value = emptyList()
        _aiError.value = null
    }

    fun selectAiSession(sessionId: String) {
        val found = prefs.value.aiChatSessions.firstOrNull { it.id == sessionId } ?: return
        _activeAiSessionId.value = found.id
        _aiMessages.value = found.messages.map {
            com.example.data.remote.AiChatMessage(
                id = it.id,
                isUser = it.isUser,
                text = it.text,
                timestampMs = it.timestampMs
            )
        }
        _aiError.value = null
    }

    fun deleteAiSession(sessionId: String) {
        viewModelScope.launch {
            val remaining = prefs.value.aiChatSessions.filterNot { it.id == sessionId }
            prefsStore.saveAiChatSessions(remaining)
            if (_activeAiSessionId.value == sessionId) {
                _activeAiSessionId.value = null
                _aiMessages.value = emptyList()
                _aiError.value = null
            }
            toast("Chat deleted")
        }
    }

    fun clearAllAiHistory() {
        viewModelScope.launch {
            prefsStore.saveAiChatSessions(emptyList())
            _activeAiSessionId.value = null
            _aiMessages.value = emptyList()
            _aiError.value = null
            toast("Chat history cleared")
        }
    }

    private suspend fun persistAiSession(
        sessionId: String,
        messages: List<com.example.data.remote.AiChatMessage>,
        screen: com.example.data.remote.AiScreenContext
    ) {
        val current = prefs.value.aiChatSessions.toMutableList()
        val existingIdx = current.indexOfFirst { it.id == sessionId }
        val firstUserText = messages.firstOrNull { it.isUser }?.text.orEmpty()
            .replace("\n", " ")
            .trim()
        val autoTitle = if (firstUserText.length > 44) firstUserText.take(44).trim() + "…" else firstUserText.ifBlank { "New Chat" }
        val record = com.example.data.local.AiChatSessionRecord(
            id = sessionId,
            title = if (existingIdx >= 0 && current[existingIdx].title.isNotBlank() && current[existingIdx].title != "New Chat") {
                current[existingIdx].title
            } else autoTitle,
            screenContext = screen.name,
            updatedAtMs = MoneyAndDates.nowMs(),
            messages = messages.map {
                com.example.data.local.AiChatMessageRecord(
                    id = it.id,
                    isUser = it.isUser,
                    text = it.text,
                    timestampMs = it.timestampMs
                )
            }
        )
        if (existingIdx >= 0) current[existingIdx] = record else current.add(0, record)
        prefsStore.saveAiChatSessions(current)
    }

    fun saveGeminiConfig(apiKey: String, model: String, isManualOverride: Boolean = true) {
        viewModelScope.launch {
            prefsStore.setGeminiConfig(apiKey, model, isManualOverride)
            _aiError.value = null
            SoundEffectsManager.playSave(prefs.value.soundEffectsEnabled)
            toast(if (apiKey.trim().isEmpty()) "Gemini API key cleared" else "Gemini AI settings saved")
        }
    }

    fun addDriverCustomModel(modelId: String) {
        val clean = modelId.trim().removePrefix("models/")
        if (clean.isEmpty()) {
            toast("Enter a model name (e.g. gemini-3.8-flash)")
            return
        }
        viewModelScope.launch {
            prefsStore.addDriverCustomModel(clean)
            _aiError.value = null
            SoundEffectsManager.playSave(prefs.value.soundEffectsEnabled)
            toast("Added & selected model: $clean")
        }
    }

    fun useAdminDefaultModel() {
        viewModelScope.launch {
            val defaultModel = prefs.value.adminAiModels.firstOrNull { it.isDefault }?.modelId
                ?: com.example.data.remote.GeminiAssistantService.DEFAULT_MODEL
            prefsStore.setGeminiConfig(prefs.value.geminiApiKey, defaultModel, isManualOverride = false)
            _aiError.value = null
            toast("Using admin default: $defaultModel")
        }
    }

    fun addDriverCustomClass(className: String) {
        val clean = className.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            prefsStore.addDriverCustomClass(clean)
            toast("Class saved: $clean")
        }
    }

    fun addDriverCustomLocation(locationName: String) {
        val clean = locationName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            prefsStore.addDriverCustomLocation(clean)
            toast("Location saved: $clean")
        }
    }

    fun clearAiChat() {
        startNewAiChat()
    }

    private fun buildRichAiContext(screen: com.example.data.remote.AiScreenContext): String {
        val pinnedCount = students.value.count { prefs.value.stopCoords.containsKey("student:${it.id}") } +
            schools.value.count { prefs.value.stopCoords.containsKey("school:${it.id}") }
        return com.example.data.remote.GeminiAssistantService.buildDriverContext(
            driver = driver.value,
            language = prefs.value.language,
            screen = screen,
            students = students.value,
            schools = schools.value,
            todayAttendance = todayAllAttendance.value,
            currentMonthLedger = currentMonthLedger.value,
            expenses = expenses.value,
            pinnedStopsCount = pinnedCount,
            subEval = subscriptionEval.value,
            driverEmail = prefs.value.driverEmail.orEmpty(),
            activePlanName = planEntitlements.value.planName,
            billingCycleMode = prefs.value.billingCycleMode,
            payments = allPayments.value,
            invoices = allInvoices.value,
            recentAttendance = recent7DaysAttendance.value,
            guardians = guardians.value
        )
    }

    fun askGemini(prompt: String, screen: com.example.data.remote.AiScreenContext) {
        val clean = prompt.trim()
        if (clean.isEmpty() || _aiBusy.value) return
        val key = prefs.value.geminiApiKey.trim()
        if (key.isEmpty()) {
            _aiError.value = "Add your free Gemini API key to start."
            return
        }
        val sessionId = _activeAiSessionId.value ?: MoneyAndDates.newId().also {
            _activeAiSessionId.value = it
        }
        val historySnapshot = _aiMessages.value
        val withUser = historySnapshot + com.example.data.remote.AiChatMessage(isUser = true, text = clean)
        _aiMessages.value = withUser
        _aiError.value = null
        viewModelScope.launch {
            _aiBusy.value = true
            persistAiSession(sessionId, withUser, screen)
            val sysCtx = buildRichAiContext(screen)
            com.example.data.remote.GeminiAssistantService.generateReply(
                apiKey = key,
                model = prefs.value.geminiModel,
                systemContext = sysCtx,
                userPrompt = clean,
                history = historySnapshot
            ).onSuccess { reply ->
                val updated = _aiMessages.value + com.example.data.remote.AiChatMessage(isUser = false, text = reply)
                _aiMessages.value = updated
                persistAiSession(sessionId, updated, screen)
            }.onFailure { err ->
                _aiError.value = err.message ?: "Gemini request failed"
            }
            _aiBusy.value = false
        }
    }

    fun refreshQuickAiInsight(screen: com.example.data.remote.AiScreenContext = com.example.data.remote.AiScreenContext.HOME) {
        val key = prefs.value.geminiApiKey.trim()
        if (key.isEmpty() || _aiInsightBusy.value) return
        viewModelScope.launch {
            _aiInsightBusy.value = true
            val sysCtx = buildRichAiContext(screen)
            val prompt = "Give ONE short 2-sentence actionable insight or reminder for the driver right now based on this screen (${screen.label})."
            com.example.data.remote.GeminiAssistantService.generateReply(
                apiKey = key,
                model = prefs.value.geminiModel,
                systemContext = sysCtx,
                userPrompt = prompt
            ).onSuccess { reply ->
                _aiQuickInsight.value = reply
            }.onFailure { err ->
                toast(err.message ?: "Could not load AI insight")
            }
            _aiInsightBusy.value = false
        }
    }

    fun testGeminiKey(apiKey: String, model: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            com.example.data.remote.GeminiAssistantService.testApiKey(apiKey, model)
                .onSuccess { onResult(true, "Connected successfully!") }
                .onFailure { onResult(false, it.message ?: "Connection failed") }
        }
    }

    fun saveReminderSettings(enabled: Boolean, mH: Int, mM: Int, rH: Int, rM: Int, feeDay: Int) {
        viewModelScope.launch {
            prefsStore.setReminderSettings(enabled, mH, mM, rH, rM, feeDay)
            toast("Reminder schedule saved")
        }
    }

    fun saveDriverProfile(name: String, phone: String, vehicleNo: String, upiId: String, silent: Boolean = false) {
        val driverId = prefs.value.driverId ?: return
        if (!MoneyAndDates.isValidUpiId(upiId)) {
            if (!silent) toast("Invalid UPI ID format (e.g. name@bank)")
            return
        }
        viewModelScope.launch {
            repo.saveDriverProfile(driverId, name, phone, vehicleNo, upiId, prefs.value.language)
            SyncWorker.enqueueImmediate(app)
            if (!silent) {
                SoundEffectsManager.playSave(prefs.value.soundEffectsEnabled)
                toast("Profile saved")
            }
        }
    }

    // --- Date / Trip / Month selectors ---
    fun selectDate(dateIso: String) { _selectedDate.value = dateIso }
    fun selectTrip(trip: TripType) { _selectedTrip.value = trip }
    fun selectMonth(monthIso: String) { _selectedMonth.value = monthIso }

    fun refreshSubscriptionPlans(silent: Boolean = true) {
        if (!syncRepo.isNetworkAvailable()) {
            val msg = "Offline — connect to internet to load live plans"
            if (prefs.value.subscriptionPlans.isEmpty()) _plansError.value = msg
            if (!silent) toast(msg)
            return
        }
        if (_plansLoading.value) return
        viewModelScope.launch {
            _plansLoading.value = true
            _plansError.value = null
            syncRepo.refreshSubscriptionPlansNow()
                .onSuccess { plans ->
                    _plansError.value = null
                    if (!silent) {
                        toast(if (plans.isNotEmpty()) "Loaded ${plans.size} plan(s) from database" else "No active plans found in database")
                    }
                }
                .onFailure { err ->
                    val friendly = err.message?.lines()?.firstOrNull()?.take(140) ?: "Check internet connection"
                    _plansError.value = friendly
                    if (!silent) toast("Could not load plans: $friendly")
                }
            _plansLoading.value = false
        }
    }

    // --- Sync & Conflicts ---
    fun syncNow(silent: Boolean = false) {
        val driverId = prefs.value.driverId ?: return
        if (_isSyncing.value) return
        if (!syncRepo.isNetworkAvailable()) {
            _isOnline.value = false
            if (!silent) toast("Offline — saved safely on phone")
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            syncRepo.syncAll(driverId, silent = silent)
                .onSuccess { if (!silent) toast("Synced successfully") }
                .onFailure { if (!silent) toast("Could not sync right now — data is safe on this phone") }
            _isSyncing.value = false
        }
    }

    /**
     * Triggered exclusively by manual pull-to-refresh gestures.
     * Never driven by background sync ticks so scrolling stays calm and uninterrupted.
     */
    fun refreshFromPull() {
        val driverId = prefs.value.driverId ?: return
        if (_isPullRefreshing.value) return
        viewModelScope.launch {
            _isPullRefreshing.value = true
            val startedAt = SystemClock.elapsedRealtime()
            try {
                if (!syncRepo.isNetworkAvailable()) {
                    _isOnline.value = false
                    toast("Offline — showing saved data")
                    return@launch
                }
                if (!_isSyncing.value) {
                    _isSyncing.value = true
                    try {
                        val result = kotlinx.coroutines.withTimeoutOrNull(12_000L) {
                            val syncRes = syncRepo.syncAll(driverId, silent = true)
                            refreshReferralAndWallet(silent = true)
                            syncRes
                        }
                        if (result == null || result.isFailure) {
                            toast("Couldn't refresh right now")
                        }
                    } finally {
                        _isSyncing.value = false
                    }
                }
            } finally {
                val elapsed = SystemClock.elapsedRealtime() - startedAt
                if (elapsed < 450L) {
                    delay(450L - elapsed)
                }
                _isPullRefreshing.value = false
            }
        }
    }

    fun clearLastSyncError() {
        viewModelScope.launch {
            prefsStore.clearLastSyncError()
        }
    }

    fun resolveConflictKeepLocal(conflict: SyncConflictEntity) {
        viewModelScope.launch {
            repo.resolveConflictKeepLocal(conflict)
            SyncWorker.enqueueImmediate(app)
            toast("Kept local copy")
        }
    }

    fun resolveConflictKeepServer(conflict: SyncConflictEntity) {
        viewModelScope.launch {
            repo.resolveConflictKeepServer(conflict)
            toast("Kept cloud copy")
        }
    }

    // --- Schools ---
    fun saveSchool(
        name: String,
        address: String,
        existing: SchoolEntity? = null,
        lat: Double? = null,
        lng: Double? = null
    ) {
        if (!checkWritable()) return
        val driverId = prefs.value.driverId ?: return
        if (name.isBlank()) { toast("Enter school name"); return }
        viewModelScope.launch {
            val saved = repo.saveSchool(driverId, name, address, existing)
            if (lat != null && lng != null) {
                prefsStore.setStopCoord("school:${saved.id}", lat, lng)
            }
            SyncWorker.enqueueImmediate(app)
            toast("School saved")
        }
    }

    fun saveSchoolAndReturn(name: String, address: String, onCreated: (SchoolEntity) -> Unit) {
        if (!checkWritable()) return
        val driverId = prefs.value.driverId ?: return
        if (name.isBlank()) { toast("Enter school name"); return }
        viewModelScope.launch {
            val saved = repo.saveSchool(driverId, name, address, null)
            SyncWorker.enqueueImmediate(app)
            onCreated(saved)
            toast("School added")
        }
    }

    fun deleteSchool(school: SchoolEntity) {
        if (!checkWritable()) return
        viewModelScope.launch {
            repo.deleteSchool(school)
            prefsStore.removeStopCoord("school:${school.id}")
            SyncWorker.enqueueImmediate(app)
        }
    }

    // --- Students ---
    fun saveStudent(
        existing: StudentEntity?,
        name: String,
        studentClass: String,
        schoolId: String?,
        photoPath: String?,
        pickupPoint: String,
        dropPoint: String,
        routeOrder: Int,
        monthlyFeePaise: Long,
        dueDay: Int,
        joinDate: String,
        leaveDate: String?,
        notes: String,
        guardianName: String,
        guardianRelation: String,
        guardianPhone: String,
        guardianWhatsapp: String,
        pickupLat: Double? = null,
        pickupLng: Double? = null,
        billingMode: BillingCycleMode? = null,
        onDone: () -> Unit = {}
    ) {
        if (!checkWritable()) return
        val driverId = prefs.value.driverId ?: return
        if (name.isBlank()) { toast("Enter student name"); return }
        if (existing == null) {
            val activeCount = students.value.count { it.active }
            val ent = planEntitlements.value
            if (!ent.canAddStudent(activeCount)) {
                toast("Plan limit reached (${ent.maxStudents} students). Upgrade to Premium for unlimited!")
                return
            }
        }
        if (guardianPhone.isNotBlank() && MoneyAndDates.normalizeIndianPhone10(guardianPhone) == null) {
            toast("Enter valid 10-digit Indian phone number")
            return
        }
        viewModelScope.launch {
            val effectiveBillingMode = billingMode
                ?: existing?.billingCycle?.takeIf { it.isNotBlank() }?.let { BillingCycleMode.fromCode(it) }
                ?: prefs.value.billingCycleMode
            val saved = repo.saveStudentWithPrimaryGuardian(
                driverId, existing, name, studentClass, schoolId, photoPath,
                pickupPoint, dropPoint, routeOrder, monthlyFeePaise, dueDay,
                joinDate, leaveDate, notes, guardianName, guardianRelation,
                guardianPhone, guardianWhatsapp, effectiveBillingMode
            )
            if (pickupLat != null && pickupLng != null) {
                prefsStore.setStopCoord("student:${saved.id}", pickupLat, pickupLng)
            } else if (existing != null) {
                prefsStore.removeStopCoord("student:${saved.id}")
            }
            prefsStore.setStudentBillingMode(saved.id, effectiveBillingMode)
            SyncWorker.enqueueImmediate(app)
            toast("Student saved")
            onDone()
        }
    }

    fun setStudentActive(student: StudentEntity, active: Boolean) {
        if (!checkWritable()) return
        viewModelScope.launch {
            repo.setStudentActive(student, active)
            SyncWorker.enqueueImmediate(app)
            toast(if (active) "Student restored" else "Student deactivated")
        }
    }

    fun deleteStudent(student: StudentEntity) {
        if (!checkWritable()) return
        viewModelScope.launch {
            repo.softDeleteStudent(student)
            SyncWorker.enqueueImmediate(app)
            toast("Student deleted")
        }
    }

    fun saveGuardian(
        studentId: String,
        name: String,
        relation: String,
        phone: String,
        whatsappNumber: String,
        isPrimary: Boolean = false,
        existing: GuardianEntity? = null
    ) {
        if (!checkWritable()) return
        val driverId = prefs.value.driverId ?: return
        if (phone.isBlank() && name.isBlank()) {
            toast("Enter guardian name or phone")
            return
        }
        viewModelScope.launch {
            repo.saveGuardian(driverId, studentId, name, relation, phone, whatsappNumber, isPrimary, existing)
            SyncWorker.enqueueImmediate(app)
            SoundEffectsManager.playSave(prefs.value.soundEffectsEnabled)
            toast(if (existing == null) "Guardian added" else "Guardian updated")
        }
    }

    fun deleteGuardian(guardian: GuardianEntity) {
        if (!checkWritable()) return
        viewModelScope.launch {
            repo.softDeleteGuardian(guardian)
            SyncWorker.enqueueImmediate(app)
            toast("Guardian deleted")
        }
    }

    // --- Attendance & Holidays ---
    fun markAttendance(student: StudentEntity, status: AttendanceStatus) {
        if (!checkWritable()) return
        val driverId = prefs.value.driverId ?: return
        val date = _selectedDate.value
        val trip = _selectedTrip.value
        viewModelScope.launch {
            val prev = repo.markAttendance(driverId, student.id, date, trip, status)
            _lastUndoAttendance.value = UndoAttendanceAction(prev, driverId, student.id, student.name, date, trip)
            undoDismissJob?.cancel()
            undoDismissJob = viewModelScope.launch {
                kotlinx.coroutines.delay(3500L)
                _lastUndoAttendance.value = null
            }
            SyncWorker.enqueueImmediate(app)
        }
    }

    fun dismissUndoAttendance() {
        undoDismissJob?.cancel()
        _lastUndoAttendance.value = null
    }

    fun undoLastAttendance() {
        val action = _lastUndoAttendance.value ?: return
        undoDismissJob?.cancel()
        viewModelScope.launch {
            repo.restoreAttendanceSnapshot(action.snapshot, action.driverId, action.studentId, action.date, action.trip)
            _lastUndoAttendance.value = null
            SyncWorker.enqueueImmediate(app)
        }
    }

    fun markAllPresent() {
        if (!checkWritable()) return
        val driverId = prefs.value.driverId ?: return
        val activeIds = students.value.filter { it.active }.map { it.id }
        if (activeIds.isEmpty()) return
        viewModelScope.launch {
            val count = repo.markAllPresent(driverId, activeIds, _selectedDate.value, _selectedTrip.value)
            SyncWorker.enqueueImmediate(app)
            toast("Marked $count students present")
        }
    }

    fun markTodayAttendance(student: StudentEntity, trip: TripType, status: AttendanceStatus) {
        if (!checkWritable()) return
        val driverId = prefs.value.driverId ?: return
        val today = MoneyAndDates.todayIso()
        viewModelScope.launch {
            val prev = repo.markAttendance(driverId, student.id, today, trip, status)
            _lastUndoAttendance.value = UndoAttendanceAction(prev, driverId, student.id, student.name, today, trip)
            undoDismissJob?.cancel()
            undoDismissJob = viewModelScope.launch {
                kotlinx.coroutines.delay(3500L)
                _lastUndoAttendance.value = null
            }
            SyncWorker.enqueueImmediate(app)
        }
    }

    fun markTodayAllPresent(trip: TripType) {
        if (!checkWritable()) return
        val driverId = prefs.value.driverId ?: return
        val activeIds = students.value.filter { it.active }.map { it.id }
        if (activeIds.isEmpty()) return
        viewModelScope.launch {
            val count = repo.markAllPresent(driverId, activeIds, MoneyAndDates.todayIso(), trip)
            SyncWorker.enqueueImmediate(app)
            SoundEffectsManager.playSave(prefs.value.soundEffectsEnabled)
            toast("All $count students marked present")
        }
    }

    fun addHoliday(date: String, reason: String, schoolId: String?) {
        if (!checkWritable()) return
        val driverId = prefs.value.driverId ?: return
        viewModelScope.launch {
            repo.addHoliday(driverId, date, reason.ifBlank { "Holiday" }, schoolId)
            SyncWorker.enqueueImmediate(app)
            toast("Holiday saved")
        }
    }

    fun removeHoliday(holiday: HolidayEntity) {
        if (!checkWritable()) return
        viewModelScope.launch {
            repo.removeHoliday(holiday)
            SyncWorker.enqueueImmediate(app)
        }
    }

    // --- Invoices & Payments ---
    fun generateInvoicesForMonth(monthIso: String = _selectedMonth.value) {
        if (!checkWritable()) return
        val driverId = prefs.value.driverId ?: return
        viewModelScope.launch {
            val created = repo.generateMonthlyInvoices(
                driverId = driverId,
                monthIso = monthIso,
                billingModeResolver = { id ->
                    val st = students.value.firstOrNull { it.id == id }
                    if (st != null && st.billingCycle.isNotBlank()) BillingCycleMode.fromCode(st.billingCycle)
                    else prefs.value.effectiveBillingModeFor(id)
                }
            )
            SyncWorker.enqueueImmediate(app)
            toast(if (created > 0) "Generated $created invoice(s)" else "All invoices already exist for ${MoneyAndDates.formatMonthLabel(monthIso)}")
        }
    }

    fun updateInvoiceOverride(invoice: FeeInvoiceEntity, amountPaise: Long, discountPaise: Long, note: String) {
        if (!checkWritable()) return
        viewModelScope.launch {
            repo.updateInvoiceOverride(invoice, amountPaise, discountPaise, note)
            SyncWorker.enqueueImmediate(app)
            toast("Invoice updated")
        }
    }

    fun recordPayment(
        invoiceId: String,
        monthIso: String,
        amountPaise: Long,
        mode: PaymentMode,
        paidOn: String,
        note: String,
        existingPayment: PaymentEntity? = null,
        onSaved: (PaymentEntity) -> Unit = {}
    ) {
        if (!checkWritable()) return
        val driverId = prefs.value.driverId ?: return
        if (amountPaise <= 0L) { toast("Enter valid amount"); return }
        viewModelScope.launch {
            val p = repo.recordPayment(driverId, invoiceId, monthIso, amountPaise, mode, paidOn, note, existingPayment)
            SyncWorker.enqueueImmediate(app)
            toast("Payment saved • ${p.receiptNo}")
            onSaved(p)
        }
    }

    fun deletePayment(payment: PaymentEntity) {
        if (!checkWritable()) return
        viewModelScope.launch {
            repo.softDeletePayment(payment)
            SyncWorker.enqueueImmediate(app)
            toast("Payment deleted")
        }
    }

    fun deleteInvoice(invoice: FeeInvoiceEntity) {
        if (!checkWritable()) return
        viewModelScope.launch {
            repo.softDeleteInvoice(invoice)
            SyncWorker.enqueueImmediate(app)
            toast("Invoice deleted")
        }
    }

    // --- Expenses ---
    fun saveExpense(date: String, category: ExpenseCategory, amountPaise: Long, note: String, existing: ExpenseEntity? = null) {
        if (!checkWritable()) return
        val driverId = prefs.value.driverId ?: return
        if (amountPaise <= 0L) { toast("Enter valid amount"); return }
        viewModelScope.launch {
            repo.saveExpense(driverId, date, category, amountPaise, note, existing)
            SyncWorker.enqueueImmediate(app)
            toast("Expense saved")
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        if (!checkWritable()) return
        viewModelScope.launch {
            repo.softDeleteExpense(expense)
            SyncWorker.enqueueImmediate(app)
        }
    }

    // --- Templates & Message Logging ---
    suspend fun getTemplateBody(type: TemplateType, language: AppLanguage): String {
        val driverId = prefs.value.driverId ?: return com.example.domain.TemplateFormatter.defaultTemplate(type, language)
        return repo.getTemplateText(driverId, type, language)
    }

    fun saveTemplate(type: TemplateType, language: AppLanguage, body: String) {
        if (!checkWritable()) return
        val driverId = prefs.value.driverId ?: return
        viewModelScope.launch {
            repo.saveTemplate(driverId, type, language, body)
            SyncWorker.enqueueImmediate(app)
            toast("Template saved")
        }
    }

    fun logMessageOpened(studentId: String, type: TemplateType, channel: MessageChannel, text: String) {
        if (!checkWritable()) return
        val driverId = prefs.value.driverId ?: return
        viewModelScope.launch {
            repo.logOpenedMessage(driverId, studentId, type, channel, text)
            SyncWorker.enqueueImmediate(app)
        }
    }

    fun deleteMessageLog(log: MessageLogEntity) {
        if (!checkWritable()) return
        viewModelScope.launch {
            repo.softDeleteMessageLog(log)
            SyncWorker.enqueueImmediate(app)
            toast("Message log deleted")
        }
    }

    fun deleteTemplate(template: MessageTemplateEntity) {
        if (!checkWritable()) return
        viewModelScope.launch {
            repo.softDeleteTemplate(template)
            SyncWorker.enqueueImmediate(app)
            toast("Template reset")
        }
    }

    // --- Subscription UTR + Receipt Upload ---
    fun submitSubscriptionUtr(
        utr: String,
        amountPaise: Long = planConfig.value.monthlyPricePaise,
        planMonths: Int = 1,
        planCode: String = "premium",
        receiptUri: Uri? = null,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val driverId = prefs.value.driverId ?: run {
            onError("Please sign in first")
            return
        }
        viewModelScope.launch {
            syncRepo.submitSubscriptionUtr(
                driverId = driverId,
                amountPaise = amountPaise,
                utr = utr,
                planMonths = planMonths,
                planCode = planCode,
                receiptUri = receiptUri
            )
                .onSuccess {
                    toast("Receipt & UTR submitted — pending verification")
                    onSuccess()
                }
                .onFailure {
                    val msg = it.message ?: "Failed to submit payment reference"
                    toast(msg)
                    onError(msg)
                }
        }
    }

    // --- Referral, Read-Only Wallet & Edge Function (`autosaathi-pay`) Checkout ---
    fun clearRazorpayError() {
        _razorpayError.value = null
        _checkoutNotice.value = null
    }

    fun clearRazorpaySuccess() {
        _razorpaySuccessMessage.value = null
    }

    fun onCheckoutSheetLaunched() {
        _razorpayStatusText.value = null
        _razorpayBusy.value = false
    }

    fun clearReferralFeedback() {
        _applyReferralFeedback.value = null
    }

    fun refreshReferralAndWallet(silent: Boolean = true) {
        if (prefs.value.driverId == null) return
        if (!syncRepo.isNetworkAvailable()) {
            if (!silent) {
                val msg = "Offline — connect to internet to view referrals & wallet"
                _referralError.value = msg
                toast(msg)
            }
            return
        }
        if (_referralLoading.value) return
        viewModelScope.launch {
            _referralLoading.value = true
            _walletLoading.value = true
            if (!silent) _referralError.value = null
            if (!syncRepo.ensureActiveSession()) {
                _referralLoading.value = false
                _walletLoading.value = false
                if (!silent) _referralError.value = "Session expired. Please sign in again."
                return@launch
            }
            // Guarantee driver row exists in autosaathi.drivers before calling get_my_referral()
            runCatching { syncRepo.ensureDriverRowSynced(forceCheck = false) }
            var result = ReferralWalletService.fetchMyReferral()
            if (result.isFailure && ReferralWalletService.isNotADriverError(result.exceptionOrNull())) {
                runCatching { syncRepo.ensureDriverRowSynced(forceCheck = true) }
                result = ReferralWalletService.fetchMyReferral()
            }
            result
                .onSuccess { info ->
                    _referralInfo.value = info
                    _referralError.value = null
                    prefsStore.saveCachedReferral(
                        code = info.code,
                        hasReferrer = info.hasReferrer,
                        balancePaise = info.balancePaise,
                        directReferrals = info.directReferrals
                    )
                }
                .onFailure { err ->
                    if (!silent) {
                        _referralError.value = ReferralWalletService.formatReferralError(err)
                    }
                }
            _referralLoading.value = false

            ReferralWalletService.fetchWalletTransactions()
                .onSuccess { rows -> _walletTransactions.value = rows }
            _walletLoading.value = false
        }
    }

    fun applyReferralCode(rawCode: String) {
        if (_applyReferralBusy.value) return
        val clean = ReferralWalletService.sanitizeReferralInput(rawCode)
        if (!ReferralWalletService.isValidReferralCode(clean)) {
            _applyReferralFeedback.value = false to "Enter a valid 8-character code (0-9 and A-F)."
            return
        }
        if (!syncRepo.isNetworkAvailable()) {
            _applyReferralFeedback.value = false to "No internet connection. Connect online to apply a referral code."
            return
        }
        _applyReferralBusy.value = true
        _applyReferralFeedback.value = null
        viewModelScope.launch {
            if (!syncRepo.ensureActiveSession()) {
                _applyReferralBusy.value = false
                _applyReferralFeedback.value = false to "Session expired. Please sign in again."
                return@launch
            }
            runCatching { syncRepo.ensureDriverRowSynced(forceCheck = false) }
            var result = ReferralWalletService.applyReferralCode(clean)
            val needsDriverRetry = (result.isFailure && ReferralWalletService.isNotADriverError(result.exceptionOrNull())) ||
                (result.getOrNull() == com.example.data.remote.ApplyReferralStatus.NOT_A_DRIVER)
            if (needsDriverRetry) {
                runCatching { syncRepo.ensureDriverRowSynced(forceCheck = true) }
                result = ReferralWalletService.applyReferralCode(clean)
            }
            result
                .onSuccess { status ->
                    _applyReferralFeedback.value = status.isSuccess to status.userMessage
                    if (status.isSuccess) {
                        SoundEffectsManager.playSave(prefs.value.soundEffectsEnabled)
                        toast("Referral code applied!")
                        refreshReferralAndWallet(silent = true)
                    } else {
                        SoundEffectsManager.playError(prefs.value.soundEffectsEnabled)
                    }
                }
                .onFailure { err ->
                    SoundEffectsManager.playError(prefs.value.soundEffectsEnabled)
                    _applyReferralFeedback.value = false to ReferralWalletService.formatReferralError(err)
                }
            _applyReferralBusy.value = false
        }
    }

    /**
     * Checks saved pending `payment_id` on app startup. Discards after 24 hours;
     * otherwise verifies via `autosaathi-pay` until approved or resolved.
     */
    fun verifyPendingPaymentIfPresent(silent: Boolean = true) {
        viewModelScope.launch {
            val currentPrefs = prefsStore.current()
            val savedId = currentPrefs.pendingPaymentId
            if (savedId.isBlank()) {
                _razorpayProcessingPaymentId.value = null
                return@launch
            }
            val ageMs = System.currentTimeMillis() - currentPrefs.pendingPaymentSavedAtMs
            if (currentPrefs.pendingPaymentSavedAtMs <= 0L || ageMs > ReferralWalletService.PENDING_PAYMENT_MAX_AGE_MS) {
                prefsStore.clearPendingPayment()
                activeEdgePaymentId = null
                _razorpayProcessingPaymentId.value = null
                return@launch
            }
            if (!syncRepo.isNetworkAvailable()) {
                _razorpayProcessingPaymentId.value = savedId
                return@launch
            }
            verifyEdgePayment(paymentId = savedId, silent = silent, source = "startup")
        }
    }

    fun retryVerifyPendingPayment() {
        val paymentId = activeEdgePaymentId?.takeIf { it.isNotBlank() }
            ?: _razorpayProcessingPaymentId.value?.takeIf { it.isNotBlank() }
            ?: prefs.value.pendingPaymentId.takeIf { it.isNotBlank() }
        if (paymentId.isNullOrBlank()) {
            _razorpayError.value = "No pending payment to verify."
            return
        }
        if (_razorpayBusy.value) return
        verifyEdgePayment(paymentId = paymentId, silent = false, source = "retry")
    }

    fun dismissPaymentOutcome() {
        _paymentOutcome.value = null
    }

    fun retryFromPaymentOutcome() {
        val current = _paymentOutcome.value ?: return
        val planCode = current.planCode.ifBlank {
            prefs.value.subscriptionPlans.firstOrNull()?.code.orEmpty()
        }
        val useWallet = current.useWallet
        _paymentOutcome.value = null
        _razorpayError.value = null
        _checkoutNotice.value = null
        if (planCode.isNotBlank()) {
            startRazorpayPayment(planCode = planCode, useWallet = useWallet)
        }
    }

    private fun resolvePlanFeatures(plan: com.example.data.local.SubscriptionPlanConfig?): List<String> {
        if (plan == null) {
            return listOf("Unlimited Students", "Live Route Map", "PDF/CSV Reports", "Cloud Backup", "AI Assistant")
        }
        if (plan.features.isNotEmpty()) return plan.features
        return buildList {
            add(if (plan.maxStudents <= 0 || plan.maxStudents >= 999) "Unlimited Students" else "Up to ${plan.maxStudents} Students")
            if (plan.allowRouteMap) add("Live Route Map")
            if (plan.allowQrShare) add("WhatsApp QR Share")
            if (plan.allowReports) add("PDF/CSV Reports")
            if (plan.allowBackup) add("Cloud Backup")
            if (plan.allowAi) add("AI Assistant")
        }
    }

    private fun buildAttemptForPlan(planCode: String, useWallet: Boolean): ActiveCheckoutAttempt {
        val cleanCode = planCode.trim().lowercase()
        val planObj = prefs.value.subscriptionPlans.firstOrNull { it.code.equals(cleanCode, ignoreCase = true) }
        val planName = planObj?.name
            ?: cleanCode.replace('_', ' ').replaceFirstChar { it.uppercase() }.ifBlank { "Pro" }
        val durationDays = (planObj?.durationDays ?: 30).coerceAtLeast(1)
        val breakdown = com.example.domain.SubscriptionBilling.calculateBreakdown(
            basePricePaise = planObj?.pricePaise ?: 0L,
            gstPercent = planConfig.value.gstPercent,
            durationDays = durationDays,
            referralBonusDays = planConfig.value.referralBonusDays
        )
        val totalPaise = breakdown.totalPaise
        val availableWallet = _referralInfo.value.balancePaise.coerceAtLeast(0L)
        val walletApplied = if (useWallet && availableWallet > 0L) minOf(availableWallet, totalPaise) else 0L
        val payable = (totalPaise - walletApplied).coerceAtLeast(0L)
        return ActiveCheckoutAttempt(
            planCode = cleanCode,
            planName = planName,
            durationDays = durationDays,
            totalBillPaise = totalPaise,
            payablePaise = payable,
            walletUsedPaise = walletApplied,
            useWallet = useWallet,
            features = resolvePlanFeatures(planObj)
        )
    }

    private fun emitFailureOutcome(
        message: String,
        paymentId: String = "",
        headline: String = "Payment Failed"
    ) {
        val attempt = activeCheckoutAttempt
        val fallbackPlan = prefs.value.subscriptionPlans.firstOrNull {
            it.code.equals(attempt?.planCode ?: prefs.value.pendingPaymentPlanCode, ignoreCase = true)
        }
        val cleanPlanCode = attempt?.planCode?.ifBlank { null }
            ?: prefs.value.pendingPaymentPlanCode.ifBlank { null }
            ?: fallbackPlan?.code.orEmpty()
        val cleanPlanName = attempt?.planName?.ifBlank { null }
            ?: fallbackPlan?.name
            ?: cleanPlanCode.replace('_', ' ').replaceFirstChar { it.uppercase() }.ifBlank { "Subscription" }
        SoundEffectsManager.playError(prefs.value.soundEffectsEnabled)
        _paymentOutcome.value = PaymentOutcomeState(
            kind = PaymentOutcomeKind.FAILED,
            paymentId = paymentId.ifBlank { attempt?.paymentId.orEmpty() },
            gatewayOrderId = attempt?.gatewayOrderId.orEmpty(),
            planCode = cleanPlanCode,
            planName = cleanPlanName,
            durationDays = attempt?.durationDays ?: fallbackPlan?.durationDays ?: 30,
            amountPaidPaise = attempt?.payablePaise ?: fallbackPlan?.pricePaise ?: 0L,
            walletUsedPaise = attempt?.walletUsedPaise ?: 0L,
            totalPlanValuePaise = attempt?.totalBillPaise ?: fallbackPlan?.pricePaise ?: 0L,
            features = attempt?.features ?: resolvePlanFeatures(fallbackPlan),
            driverName = driver.value?.name.orEmpty(),
            useWallet = attempt?.useWallet ?: false,
            headline = headline,
            message = message
        )
    }

    private suspend fun handlePaymentApproved(
        paymentId: String,
        result: com.example.data.remote.EdgePayResult,
        gatewayPaymentId: String = ""
    ) {
        val attempt = activeCheckoutAttempt
        val resolvedPlanCode = result.planCode.ifBlank { attempt?.planCode.orEmpty() }
            .ifBlank { prefs.value.pendingPaymentPlanCode }
            .ifBlank { prefs.value.activePlanCode }
            .ifBlank { "premium" }
            .trim()
            .lowercase()

        prefsStore.clearPendingPayment()
        prefsStore.setActivePlanCode(resolvedPlanCode)

        val driverId = prefs.value.driverId
        if (!driverId.isNullOrBlank()) {
            runCatching { syncRepo.refreshSubscriptionAndServerTime(driverId) }
        }

        val planObj = prefs.value.subscriptionPlans.firstOrNull { it.code.equals(resolvedPlanCode, ignoreCase = true) }
        val resolvedPlanName = planObj?.name
            ?: attempt?.planName?.takeIf { it.isNotBlank() }
            ?: resolvedPlanCode.replace('_', ' ').replaceFirstChar { it.uppercase() }.ifBlank { "Pro" }
        val durationDays = (planObj?.durationDays ?: attempt?.durationDays ?: 30).coerceAtLeast(1)
        val walletUsed = result.walletUsedPaise.takeIf { it > 0L } ?: attempt?.walletUsedPaise ?: 0L
        val amountPaid = when {
            result.amountPaise > 0L -> result.amountPaise
            attempt != null -> attempt.payablePaise
            else -> (planObj?.pricePaise ?: 0L)
        }
        val totalValue = (amountPaid + walletUsed).takeIf { it > 0L }
            ?: attempt?.totalBillPaise
            ?: planObj?.pricePaise
            ?: 0L
        val latestSub = if (!driverId.isNullOrBlank()) repo.getSubscription(driverId) else subscription.value
        val validUntilMs = latestSub?.paidUntilMs
            ?.takeIf { it > System.currentTimeMillis() }
            ?: (System.currentTimeMillis() + durationDays * 86_400_000L)

        activeEdgePaymentId = null
        pendingRazorpayOrderId = null
        activeCheckoutAttempt = null
        _razorpayProcessingPaymentId.value = null
        _razorpayBusy.value = false
        _razorpayStatusText.value = null
        _razorpayError.value = null
        _checkoutNotice.value = null

        val dName = driver.value?.name?.trim().orEmpty()
        val successMsg = if (walletUsed > 0L && amountPaid == 0L) {
            "Welcome to AutoSaathi $resolvedPlanName! Activated using wallet balance."
        } else {
            "Congratulations! Your $resolvedPlanName plan is permanently active."
        }
        _razorpaySuccessMessage.value = successMsg
        SoundEffectsManager.playPayment(prefs.value.soundEffectsEnabled)

        _paymentOutcome.value = PaymentOutcomeState(
            kind = PaymentOutcomeKind.SUCCESS,
            paymentId = paymentId.ifBlank { result.paymentId },
            gatewayOrderId = result.orderId.ifBlank { attempt?.gatewayOrderId.orEmpty() },
            gatewayPaymentId = gatewayPaymentId,
            planCode = resolvedPlanCode,
            planName = resolvedPlanName,
            durationDays = durationDays,
            amountPaidPaise = amountPaid,
            walletUsedPaise = walletUsed,
            totalPlanValuePaise = totalValue,
            validUntilMs = validUntilMs,
            features = resolvePlanFeatures(planObj).ifEmpty { attempt?.features.orEmpty() },
            driverName = dName,
            useWallet = attempt?.useWallet ?: (walletUsed > 0L),
            headline = if (dName.isNotBlank()) "Congratulations, $dName!" else "Congratulations!",
            message = "Welcome to AutoSaathi $resolvedPlanName! Your permanent upgrade is unlocked with all features ready for your daily trips."
        )

        syncNow(silent = true)
        refreshReferralAndWallet(silent = true)
    }

    fun startRazorpayPayment(planCode: String, useWallet: Boolean = false) {
        if (_razorpayBusy.value) return
        if (!com.example.security.AppIntegrityGuard.verify(app, forceRefresh = true).isTrusted) {
            val msg = "App integrity verification failed. Please install the official AutoSaathi build."
            _razorpayError.value = msg
            emitFailureOutcome(message = msg)
            return
        }
        val driverId = prefs.value.driverId
        if (driverId == null) {
            _razorpayError.value = "Please sign in first to purchase a subscription."
            return
        }
        val cleanPlanCode = planCode.trim().lowercase()
        if (cleanPlanCode.isBlank()) {
            _razorpayError.value = "Please select a subscription plan first."
            return
        }
        val attempt = buildAttemptForPlan(cleanPlanCode, useWallet)
        activeCheckoutAttempt = attempt

        if (!syncRepo.isNetworkAvailable()) {
            val msg = "Online only — connect to internet to complete subscription payment."
            _razorpayError.value = msg
            emitFailureOutcome(message = msg)
            return
        }

        _razorpayBusy.value = true
        _razorpayError.value = null
        _checkoutNotice.value = null
        _razorpaySuccessMessage.value = null
        _razorpayProcessingPaymentId.value = null
        _paymentOutcome.value = null
        _razorpayStatusText.value = "Preparing secure checkout..."

        viewModelScope.launch {
            val token = syncRepo.getValidAccessToken()
            if (token.isNullOrBlank()) {
                _razorpayBusy.value = false
                _razorpayStatusText.value = null
                val msg = "Session expired. Please sign in again to pay."
                _razorpayError.value = msg
                emitFailureOutcome(message = msg)
                return@launch
            }

            runCatching { syncRepo.ensureDriverRowSynced(forceCheck = false) }
            var orderResult = ReferralWalletService.createSubscriptionOrder(
                accessToken = token,
                planCode = cleanPlanCode,
                useWallet = useWallet
            )
            val orderNeedsDriverRetry = (orderResult.isFailure && ReferralWalletService.isNotADriverError(orderResult.exceptionOrNull())) ||
                orderResult.getOrNull()?.errorCode?.contains("NOT_A_DRIVER", ignoreCase = true) == true
            if (orderNeedsDriverRetry) {
                runCatching { syncRepo.ensureDriverRowSynced(forceCheck = true) }
                orderResult = ReferralWalletService.createSubscriptionOrder(
                    accessToken = token,
                    planCode = cleanPlanCode,
                    useWallet = useWallet
                )
            }
            orderResult.onSuccess { result ->
                when (result.status) {
                    "approved" -> {
                        handlePaymentApproved(paymentId = result.paymentId, result = result)
                    }
                    "pending" -> {
                        if (result.paymentId.isBlank() || result.keyId.isBlank() || result.orderId.isBlank() || result.amountPaise <= 0L) {
                            _razorpayBusy.value = false
                            _razorpayStatusText.value = null
                            val msg = "Incomplete order returned by payment server. Please try again."
                            _razorpayError.value = msg
                            emitFailureOutcome(message = msg, paymentId = result.paymentId)
                            return@onSuccess
                        }
                        // Persist payment_id for crash recovery only; keep UI processing card hidden until payment returns
                        activeEdgePaymentId = result.paymentId
                        pendingRazorpayOrderId = result.orderId
                        activeCheckoutAttempt = attempt.copy(
                            paymentId = result.paymentId,
                            gatewayOrderId = result.orderId,
                            payablePaise = result.amountPaise,
                            walletUsedPaise = result.walletUsedPaise.takeIf { it > 0L } ?: attempt.walletUsedPaise
                        )
                        prefsStore.savePendingPayment(
                            paymentId = result.paymentId,
                            planCode = cleanPlanCode,
                            savedAtMs = System.currentTimeMillis()
                        )
                        val selectedPlanName = attempt.planName
                        val currentDriver = driver.value
                        _razorpayStatusText.value = "Opening online checkout..."
                        _razorpayBusy.value = false
                        val launched = _razorpayLaunchEvent.tryEmit(
                            RazorpayOrderResponse(
                                paymentId = result.paymentId,
                                keyId = result.keyId,
                                orderId = result.orderId,
                                amountPaise = result.amountPaise,
                                currency = result.currency.ifBlank { "INR" },
                                planCode = cleanPlanCode,
                                planName = selectedPlanName,
                                merchantName = planConfig.value.ownerName.ifBlank { "AutoSaathi" },
                                description = "$selectedPlanName Plan",
                                driverName = currentDriver?.name.orEmpty(),
                                driverEmail = prefs.value.driverEmail.orEmpty(),
                                driverPhone = currentDriver?.phone.orEmpty()
                            )
                        )
                        if (!launched) {
                            _razorpayStatusText.value = null
                            val msg = "Unable to open checkout. Please tap Retry."
                            _razorpayError.value = msg
                            emitFailureOutcome(message = msg, paymentId = result.paymentId)
                        }
                    }
                    else -> {
                        _razorpayBusy.value = false
                        _razorpayStatusText.value = null
                        val msg = ReferralWalletService.mapEdgePayError(result.errorCode, result.message)
                        _razorpayError.value = msg
                        emitFailureOutcome(message = msg, paymentId = result.paymentId)
                    }
                }
            }.onFailure { err ->
                _razorpayBusy.value = false
                _razorpayStatusText.value = null
                val msg = ReferralWalletService.sanitizeGatewayErrorText(err.message)
                    .ifBlank { "Could not start checkout. Please try again." }
                _razorpayError.value = msg
                emitFailureOutcome(message = msg)
            }
        }
    }

    fun onRazorpaySdkSuccess(orderId: String?, paymentId: String?, signature: String?) {
        val savedEdgePaymentId = activeEdgePaymentId?.takeIf { it.isNotBlank() }
            ?: _razorpayProcessingPaymentId.value?.takeIf { it.isNotBlank() }
            ?: prefs.value.pendingPaymentId.takeIf { it.isNotBlank() }
        if (savedEdgePaymentId.isNullOrBlank()) {
            _razorpayBusy.value = false
            _razorpayStatusText.value = null
            val msg = "Could not locate payment reference. Please refresh plan status."
            _razorpayError.value = msg
            emitFailureOutcome(message = msg)
            return
        }
        verifyEdgePayment(
            paymentId = savedEdgePaymentId,
            silent = false,
            source = "sdk_success",
            gatewayPaymentId = paymentId.orEmpty()
        )
    }

    fun onRazorpaySdkError(code: Int, description: String?) {
        val savedEdgePaymentId = activeEdgePaymentId?.takeIf { it.isNotBlank() }
            ?: _razorpayProcessingPaymentId.value?.takeIf { it.isNotBlank() }
            ?: prefs.value.pendingPaymentId.takeIf { it.isNotBlank() }
        val rawDesc = description?.trim().orEmpty()
        val parsedDesc = ReferralWalletService.sanitizeGatewayErrorText(rawDesc)
        val isCancel = code == 0 ||
            rawDesc.contains("cancel", ignoreCase = true) ||
            parsedDesc.contains("cancel", ignoreCase = true) ||
            rawDesc.contains("dismiss", ignoreCase = true) ||
            parsedDesc.contains("dismiss", ignoreCase = true)

        if (isCancel) {
            // Immediately clear any pending badge/card on user cancellation so "Payment pending" never appears.
            _razorpayBusy.value = false
            _razorpayStatusText.value = null
            _razorpayError.value = null
            _razorpayProcessingPaymentId.value = null
            _checkoutNotice.value = "Payment cancelled. No amount was charged."

            val attempt = activeCheckoutAttempt
            val fallbackPlan = prefs.value.subscriptionPlans.firstOrNull {
                it.code.equals(attempt?.planCode ?: prefs.value.pendingPaymentPlanCode, ignoreCase = true)
            }
            val cleanPlanCode = attempt?.planCode?.ifBlank { null }
                ?: prefs.value.pendingPaymentPlanCode.ifBlank { null }
                ?: fallbackPlan?.code.orEmpty()
            val cleanPlanName = attempt?.planName?.ifBlank { null }
                ?: fallbackPlan?.name
                ?: cleanPlanCode.replace('_', ' ').replaceFirstChar { it.uppercase() }.ifBlank { "Subscription" }
            _paymentOutcome.value = PaymentOutcomeState(
                kind = PaymentOutcomeKind.CANCELLED,
                paymentId = savedEdgePaymentId.orEmpty(),
                gatewayOrderId = attempt?.gatewayOrderId.orEmpty(),
                planCode = cleanPlanCode,
                planName = cleanPlanName,
                durationDays = attempt?.durationDays ?: fallbackPlan?.durationDays ?: 30,
                amountPaidPaise = attempt?.payablePaise ?: fallbackPlan?.pricePaise ?: 0L,
                walletUsedPaise = attempt?.walletUsedPaise ?: 0L,
                totalPlanValuePaise = attempt?.totalBillPaise ?: fallbackPlan?.pricePaise ?: 0L,
                features = attempt?.features ?: resolvePlanFeatures(fallbackPlan),
                driverName = driver.value?.name.orEmpty(),
                useWallet = attempt?.useWallet ?: false,
                headline = "Payment Cancelled",
                message = "You cancelled checkout before completing the payment. No money was charged from your account or wallet."
            )

            if (!savedEdgePaymentId.isNullOrBlank() && syncRepo.isNetworkAvailable()) {
                // Quietly confirm in background only in case UPI succeeded right before closing
                verifyEdgePayment(paymentId = savedEdgePaymentId, silent = true, source = "sdk_cancel")
            } else {
                viewModelScope.launch {
                    prefsStore.clearPendingPayment()
                    activeEdgePaymentId = null
                    pendingRazorpayOrderId = null
                }
            }
            return
        }

        val friendly = when {
            code == 2 -> "Network error during checkout. Please check your connection and tap Retry."
            parsedDesc.isNotBlank() -> parsedDesc
            else -> "Payment could not be completed. Please try again."
        }

        if (!savedEdgePaymentId.isNullOrBlank() && syncRepo.isNetworkAvailable()) {
            verifyEdgePayment(
                paymentId = savedEdgePaymentId,
                silent = false,
                source = if (code == 2) "sdk_network_error" else "sdk_error",
                fallbackError = friendly
            )
            return
        }

        _razorpayBusy.value = false
        _razorpayStatusText.value = null
        if (code != 2) {
            viewModelScope.launch {
                prefsStore.clearPendingPayment()
                activeEdgePaymentId = null
                pendingRazorpayOrderId = null
            }
            _razorpayProcessingPaymentId.value = null
        } else if (!savedEdgePaymentId.isNullOrBlank()) {
            _razorpayProcessingPaymentId.value = savedEdgePaymentId
        }
        _razorpayError.value = friendly
        emitFailureOutcome(message = friendly, paymentId = savedEdgePaymentId.orEmpty())
    }

    private fun verifyEdgePayment(
        paymentId: String,
        silent: Boolean,
        source: String,
        fallbackError: String? = null,
        gatewayPaymentId: String = ""
    ) {
        if (!syncRepo.isNetworkAvailable()) {
            _razorpayBusy.value = false
            _razorpayStatusText.value = null
            if (source != "sdk_cancel") {
                _razorpayProcessingPaymentId.value = paymentId
            }
            if (!silent) {
                val msg = "Offline — reconnect to internet and tap Retry to verify payment."
                _razorpayError.value = msg
                emitFailureOutcome(message = msg, paymentId = paymentId)
            }
            return
        }
        if (!silent) {
            _razorpayBusy.value = true
            _razorpayError.value = null
            _checkoutNotice.value = null
            _razorpayStatusText.value = "Confirming payment..."
        }
        viewModelScope.launch {
            val token = syncRepo.getValidAccessToken()
            if (token.isNullOrBlank()) {
                _razorpayBusy.value = false
                _razorpayStatusText.value = null
                if (!silent) {
                    val msg = "Session expired while verifying. Please sign in again and tap Retry."
                    _razorpayError.value = msg
                    emitFailureOutcome(message = msg, paymentId = paymentId)
                }
                return@launch
            }
            var verifyRes = ReferralWalletService.verifySubscriptionPayment(
                accessToken = token,
                paymentId = paymentId
            )
            // When returning immediately from SDK success, give backend/gateway a short settle window before marking pending
            if (source == "sdk_success" && verifyRes.getOrNull()?.status == "pending") {
                delay(1500L)
                verifyRes = ReferralWalletService.verifySubscriptionPayment(
                    accessToken = token,
                    paymentId = paymentId
                )
            }
            verifyRes.onSuccess { result ->
                _razorpayBusy.value = false
                _razorpayStatusText.value = null
                when (result.status) {
                    "approved" -> {
                        handlePaymentApproved(
                            paymentId = paymentId,
                            result = result,
                            gatewayPaymentId = gatewayPaymentId
                        )
                    }
                    "pending" -> {
                        when (source) {
                            "sdk_cancel", "sdk_error" -> {
                                // User cancelled or gateway declined before payment captured -> NEVER show "Payment pending"
                                prefsStore.clearPendingPayment()
                                activeEdgePaymentId = null
                                pendingRazorpayOrderId = null
                                _razorpayProcessingPaymentId.value = null
                                if (source == "sdk_error" && !silent) {
                                    val msg = fallbackError ?: "Payment was not completed. Please try again."
                                    _razorpayError.value = msg
                                    emitFailureOutcome(message = msg, paymentId = paymentId)
                                }
                            }
                            else -> {
                                // Genuine in-flight / network-interrupted / startup verification awaiting bank confirmation
                                _razorpayProcessingPaymentId.value = paymentId
                                if (!silent) {
                                    _razorpayError.value = null
                                    toast("Payment is still confirming — tap Retry in a moment.")
                                }
                            }
                        }
                    }
                    else -> {
                        prefsStore.clearPendingPayment()
                        activeEdgePaymentId = null
                        pendingRazorpayOrderId = null
                        _razorpayProcessingPaymentId.value = null
                        if (!silent && source != "sdk_cancel") {
                            val msg = fallbackError ?: ReferralWalletService.mapEdgePayError(
                                result.errorCode,
                                result.message.ifBlank { "Payment was not completed." }
                            )
                            _razorpayError.value = msg
                            emitFailureOutcome(message = msg, paymentId = paymentId)
                        }
                    }
                }
            }.onFailure { err ->
                _razorpayBusy.value = false
                _razorpayStatusText.value = null
                if (source == "sdk_cancel") {
                    prefsStore.clearPendingPayment()
                    activeEdgePaymentId = null
                    pendingRazorpayOrderId = null
                    _razorpayProcessingPaymentId.value = null
                } else if (!silent) {
                    val msg = ReferralWalletService.sanitizeGatewayErrorText(err.message)
                        .ifBlank { fallbackError ?: "Could not verify payment. Please try again." }
                    _razorpayError.value = msg
                    emitFailureOutcome(message = msg, paymentId = paymentId)
                }
            }
        }
    }

    // --- Backup & Account Data ---
    suspend fun buildBackupJson(): String? {
        val driverId = prefs.value.driverId ?: return null
        return repo.exportBackupJson(driverId)
    }

    fun restoreFromBackupUri(uri: Uri) {
        val driverId = prefs.value.driverId ?: return
        viewModelScope.launch {
            val raw = runCatching {
                app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (raw.isNullOrBlank()) {
                toast("Could not read backup file")
                return@launch
            }
            repo.importBackupJson(driverId, raw)
                .onSuccess { count ->
                    SyncWorker.enqueueImmediate(app)
                    toast("Restored $count records")
                }
                .onFailure { toast("Invalid backup file") }
        }
    }

    fun deleteAllAccountData() {
        val driverId = prefs.value.driverId ?: return
        viewModelScope.launch {
            repo.clearAllDriverData(driverId)
            syncRepo.signOut(clearLocal = false)
            _pinUnlocked.value = false
            toast("Local account data cleared")
        }
    }

    private fun checkWritable(): Boolean {
        if (subscriptionEval.value.isReadOnly) {
            toast("Read-only mode: renew subscription to make changes")
            return false
        }
        return true
    }

    // --- App Auto-Update ---
    fun saveGithubUpdateConfig(repoSlug: String, autoCheck: Boolean) {
        val normalized = AppUpdateConfig.normalizeRepoSlug(repoSlug)
        if (normalized.isNotBlank() && !AppUpdateConfig.isValidRepoSlug(normalized)) {
            toast("Could not save update settings")
            return
        }
        viewModelScope.launch {
            prefsStore.setGithubUpdateConfig(normalized, autoCheck)
            toast("Update settings saved")
        }
    }

    fun checkForUpdates(manual: Boolean = false) {
        val currentState = _updateState.value
        if (currentState is UpdateUiState.Checking || currentState is UpdateUiState.Downloading) return
        val repoSlug = AppUpdateManager.effectiveRepoSlug(prefs.value.githubRepo)
        if (repoSlug.isBlank()) {
            if (manual) toast("Updates are currently managed automatically")
            return
        }
        if (!syncRepo.isNetworkAvailable()) {
            if (manual) toast("No internet connection")
            return
        }
        viewModelScope.launch {
            _updateState.value = UpdateUiState.Checking
            val result = AppUpdateManager.checkForUpdate(
                rawRepoSlug = repoSlug,
                currentVersionCode = BuildConfig.VERSION_CODE,
                currentVersionName = BuildConfig.VERSION_NAME
            )
            prefsStore.recordUpdateCheck(System.currentTimeMillis())
            when (result) {
                UpdateCheckResult.NotConfigured -> {
                    _updateState.value = UpdateUiState.Idle
                    if (manual) toast("Updates not configured yet")
                }
                is UpdateCheckResult.UpToDate -> {
                    _updateState.value = UpdateUiState.UpToDate(result.currentVersionName, result.currentVersionCode)
                    if (manual) toast("You are on the latest version (v${result.currentVersionName})")
                }
                is UpdateCheckResult.Available -> {
                    if (!manual && result.info.versionCode == prefs.value.skippedVersionCode) {
                        _updateState.value = UpdateUiState.Idle
                    } else {
                        _updateState.value = UpdateUiState.Available(result.info)
                    }
                }
                is UpdateCheckResult.Error -> {
                    _updateState.value = if (manual) UpdateUiState.Error(result.message) else UpdateUiState.Idle
                    if (manual) toast(result.message)
                }
            }
        }
    }

    fun downloadAndInstallUpdate(info: AppUpdateInfo) {
        if (_updateState.value is UpdateUiState.Downloading) return
        viewModelScope.launch {
            _updateState.value = UpdateUiState.Downloading(info, 0)
            AppUpdateManager.downloadAndVerifyApk(app, info) { percent ->
                _updateState.value = UpdateUiState.Downloading(info, percent)
            }.onSuccess { apkFile ->
                _updateState.value = UpdateUiState.ReadyToInstall(info, apkFile)
                runCatching {
                    val launched = AppUpdateManager.launchApkInstaller(app, apkFile)
                    if (!launched) {
                        toast("Allow installs from AutoSaathi, then tap Install Now")
                    }
                }.onFailure {
                    toast("Tap Install Now to finish updating")
                }
            }.onFailure { err ->
                _updateState.value = UpdateUiState.Error(err.message ?: "Download failed")
                toast(err.message ?: "Update download failed")
            }
        }
    }

    fun installDownloadedApk(apkFile: File) {
        runCatching {
            val launched = AppUpdateManager.launchApkInstaller(app, apkFile)
            if (!launched) {
                toast("Allow installs from AutoSaathi, then tap Install Now")
            }
        }.onFailure {
            toast("Could not open Android installer: ${it.message}")
        }
    }

    fun skipUpdateVersion(versionCode: Int) {
        viewModelScope.launch {
            prefsStore.setSkippedVersionCode(versionCode)
            _updateState.value = UpdateUiState.Idle
        }
    }

    fun dismissUpdatePrompt() {
        val state = _updateState.value
        if (state !is UpdateUiState.Downloading) {
            _updateState.value = UpdateUiState.Idle
        }
    }

    fun toast(message: String) {
        _toastEvent.tryEmit(message)
    }
}
