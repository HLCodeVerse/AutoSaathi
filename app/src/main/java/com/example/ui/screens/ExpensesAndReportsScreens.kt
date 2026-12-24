package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AttendanceEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.StudentEntity
import com.example.domain.AttendanceStatus
import com.example.domain.ExpenseCategory
import com.example.domain.IntentHelpers
import com.example.domain.InvoiceLedgerRow
import com.example.domain.InvoiceStatus
import com.example.domain.MoneyAndDates
import com.example.domain.ReportExporter
import com.example.domain.SoundEffectsManager
import com.example.domain.SubscriptionEvaluation
import com.example.ui.components.AnimatedMoneyText
import com.example.ui.components.AttendanceTrendChart
import com.example.ui.components.BigPrimaryButton
import com.example.ui.components.BouncyCard
import com.example.ui.components.ChartSlice
import com.example.ui.components.DayBarPoint
import com.example.ui.components.DonutBreakdownChart
import com.example.ui.components.EditorialTopBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IncomeExpenseBarChart
import com.example.ui.components.StaggeredReveal
import com.example.ui.components.SubscriptionReadOnlyBanner
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalSoundEnabled
import com.example.ui.theme.LocalStrings
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private fun expenseCategoryMeta(cat: ExpenseCategory): Triple<String, ImageVector, Color> = when (cat) {
    ExpenseCategory.FUEL -> Triple("Fuel", Icons.Rounded.LocalGasStation, Color(0xFFEA580C))
    ExpenseCategory.REPAIR -> Triple("Repair", Icons.Rounded.Build, Color(0xFF2563EB))
    ExpenseCategory.INSURANCE -> Triple("Insurance", Icons.Rounded.Shield, Color(0xFF7C3AED))
    ExpenseCategory.PERMIT -> Triple("Permit", Icons.Rounded.ConfirmationNumber, Color(0xFF0D9488))
    ExpenseCategory.OTHER -> Triple("Other", Icons.Rounded.MoreHoriz, Color(0xFF64748B))
}

@Composable
fun ExpensesScreen(
    expenses: List<ExpenseEntity>,
    payments: List<PaymentEntity>,
    selectedMonth: String,
    subscriptionEval: SubscriptionEvaluation,
    onSaveExpense: (date: String, category: ExpenseCategory, amountPaise: Long, note: String) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onOpenSubscription: () -> Unit,
    onBack: () -> Unit
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val soundOn = LocalSoundEnabled.current
    var showAdd by remember { mutableStateOf(false) }

    val monthExpenses = remember(expenses, selectedMonth) {
        expenses.filter { it.date.startsWith(selectedMonth) }
    }
    val monthCollectedPaise = remember(payments, selectedMonth) {
        payments.filter { it.paidOn.startsWith(selectedMonth) }.sumOf { it.amountPaise }
    }
    val monthExpensePaise = monthExpenses.sumOf { it.amountPaise }
    val profitPaise = monthCollectedPaise - monthExpensePaise
    val marginPct = if (monthCollectedPaise > 0L) {
        ((profitPaise.toFloat() / monthCollectedPaise.toFloat()) * 100f).toInt()
    } else 0

    val categorySlices = remember(monthExpenses) {
        ExpenseCategory.entries.mapNotNull { cat ->
            val sum = monthExpenses.filter { it.category.equals(cat.code, ignoreCase = true) }.sumOf { it.amountPaise }
            if (sum <= 0L) null else {
                val (label, _, col) = expenseCategoryMeta(cat)
                ChartSlice(label, sum.toFloat(), col, MoneyAndDates.formatPaise(sum))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        EditorialTopBar(
            title = s.expensesAndProfit,
            subtitle = MoneyAndDates.formatMonthLabel(selectedMonth),
            countBadge = "${monthExpenses.size}",
            onBack = onBack
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            item { SubscriptionReadOnlyBanner(eval = subscriptionEval, onOpenSubscription = onOpenSubscription) }

            // Animated Profit Hero Card
            item {
                StaggeredReveal(index = 0) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = if (profitPaise >= 0L) c.greenBg else c.redBg,
                        border = BorderStroke(1.dp, (if (profitPaise >= 0L) c.green else c.red).copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${s.netProfit} • ${MoneyAndDates.formatMonthLabel(selectedMonth)}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (profitPaise >= 0L) c.green else c.red
                                )
                                if (monthCollectedPaise > 0L) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = (if (profitPaise >= 0L) c.green else c.red).copy(alpha = 0.16f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Rounded.TrendingUp, contentDescription = null, modifier = Modifier.size(14.dp), tint = if (profitPaise >= 0L) c.green else c.red)
                                            Text(
                                                text = "$marginPct% saved",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (profitPaise >= 0L) c.green else c.red
                                            )
                                        }
                                    }
                                }
                            }
                            AnimatedMoneyText(
                                amountPaise = profitPaise,
                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (profitPaise >= 0L) c.green else c.red
                            )
                            Text(
                                "${s.collected}: ${MoneyAndDates.formatPaise(monthCollectedPaise)}  •  Expenses: ${MoneyAndDates.formatPaise(monthExpensePaise)}",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            if (!subscriptionEval.isReadOnly) {
                item {
                    BigPrimaryButton(
                        text = s.addExpense,
                        icon = Icons.Rounded.Add,
                        onClick = { showAdd = true },
                        modifier = Modifier.testTag("add_expense_button")
                    )
                }
            }

            if (categorySlices.isNotEmpty()) {
                item {
                    StaggeredReveal(index = 1) {
                        DonutBreakdownChart(
                            title = "Expense Breakdown",
                            centerLabel = "Total",
                            centerValue = MoneyAndDates.formatPaise(monthExpensePaise),
                            slices = categorySlices
                        )
                    }
                }
            }

            if (monthExpenses.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.LocalGasStation,
                        title = "No expenses logged",
                        subtitle = "Log fuel, repair, insurance, or permit costs for ${MoneyAndDates.formatMonthLabel(selectedMonth)}."
                    )
                }
            } else {
                itemsIndexed(monthExpenses, key = { _, exp -> exp.id }) { idx, exp ->
                    val catEnum = ExpenseCategory.fromCode(exp.category)
                    val (label, icon, col) = expenseCategoryMeta(catEnum)
                    StaggeredReveal(index = idx, baseDelayMs = 28) {
                        BouncyCard(
                            onClick = {},
                            shape = RoundedCornerShape(18.dp),
                            containerColor = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(col.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, contentDescription = null, tint = col, modifier = Modifier.size(22.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(label, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        listOfNotNull(
                                            MoneyAndDates.formatDateLabel(exp.date),
                                            exp.note.takeIf { it.isNotBlank() }
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    MoneyAndDates.formatPaise(exp.amountPaise),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = c.red
                                )
                                if (!subscriptionEval.isReadOnly) {
                                    IconButton(
                                        onClick = {
                                            SoundEffectsManager.playTap(soundOn)
                                            onDeleteExpense(exp)
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = s.delete, tint = c.red)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
        }
        }
    }

    if (showAdd) {
        ModernAddExpenseDialog(
            onDismiss = { showAdd = false },
            onSave = { date, cat, paise, note ->
                SoundEffectsManager.playSave(soundOn)
                onSaveExpense(date, cat, paise, note)
                showAdd = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun ModernAddExpenseDialog(
    onDismiss: () -> Unit,
    onSave: (date: String, category: ExpenseCategory, amountPaise: Long, note: String) -> Unit
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val soundOn = LocalSoundEnabled.current
    val reduced = LocalReducedMotion.current

    var cat by remember { mutableStateOf(ExpenseCategory.FUEL) }
    var amtText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val today = remember { MoneyAndDates.todayIso() }
    val yesterday = remember { LocalDate.now().minusDays(1).toString() }
    var selectedDate by remember { mutableStateOf(today) }

    val quickAmounts = listOf(100, 200, 500, 1000, 2000)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val (_, icon, col) = expenseCategoryMeta(cat)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(col.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = col)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.addExpense, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                    Text("Pick category & enter ₹ amount", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = c.cardBorder)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Big Visual Category Icon Tiles
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ExpenseCategory.entries.forEach { catItem ->
                        val (label, icon, col) = expenseCategoryMeta(catItem)
                        val selected = cat == catItem
                        val scale by animateFloatAsState(
                            targetValue = if (selected && !reduced) 1.05f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "catTileScale"
                        )
                        Surface(
                            onClick = {
                                SoundEffectsManager.playTap(soundOn)
                                cat = catItem
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) col.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) col else c.cardBorder),
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                }
                                .testTag("expense_cat_${catItem.code}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(icon, contentDescription = null, tint = if (selected) col else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium),
                                    color = if (selected) col else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Giant Rupee Amount Field
                OutlinedTextField(
                    value = amtText,
                    onValueChange = { input ->
                        amtText = input.filter { it.isDigit() || it == '.' }
                    },
                    label = { Text("Amount (₹)") },
                    prefix = {
                        Text(
                            "₹ ",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_amount_input")
                )

                // Quick Amount Chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickAmounts.forEach { amt ->
                        val active = amtText == amt.toString()
                        FilterChip(
                            selected = active,
                            onClick = {
                                SoundEffectsManager.playTap(soundOn)
                                amtText = amt.toString()
                            },
                            label = { Text("₹$amt", fontWeight = FontWeight.Bold) }
                        )
                    }
                }

                // Quick Date Chips (Today / Yesterday)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    FilterChip(
                        selected = selectedDate == today,
                        onClick = { selectedDate = today },
                        label = { Text("Today") }
                    )
                    FilterChip(
                        selected = selectedDate == yesterday,
                        onClick = { selectedDate = yesterday },
                        label = { Text("Yesterday") }
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (e.g. Petrol pump, puncture)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            HorizontalDivider(color = c.cardBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(0.4f)
                        .height(52.dp)
                ) {
                    Text(s.cancel, fontWeight = FontWeight.Bold)
                }
                BigPrimaryButton(
                    text = s.save,
                    onClick = {
                        val paise = MoneyAndDates.rupeesInputToPaise(amtText) ?: 0L
                        if (paise > 0L) {
                            onSave(selectedDate, cat, paise, note)
                        }
                    },
                    modifier = Modifier
                        .weight(0.6f)
                        .testTag("expense_save_button")
                )
            }
        }
    }
}

fun buildLast7DaysPoints(
    students: List<StudentEntity>,
    recentAttendance: List<AttendanceEntity>
): List<DayBarPoint> {
    val activeCount = students.count { it.active }.coerceAtLeast(1)
    val today = LocalDate.now()
    val byDate = recentAttendance.groupBy { it.date }
    return (6 downTo 0).map { daysAgo ->
        val d = today.minusDays(daysAgo.toLong())
        val iso = d.toString()
        val label = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).take(2)
        val dayRecs = byDate[iso].orEmpty()
        val uniquePresent = dayRecs.filter { it.status == AttendanceStatus.PRESENT.code }.map { it.studentId }.distinct().size
        val fraction = if (dayRecs.isEmpty()) 0f else (uniquePresent.toFloat() / activeCount.toFloat()).coerceIn(0f, 1f)
        DayBarPoint(
            label = label,
            fraction = fraction,
            displayText = if (dayRecs.isEmpty()) "-" else "${(fraction * 100).toInt()}%"
        )
    }
}

@Composable
fun ReportsScreen(
    selectedMonth: String,
    students: List<StudentEntity>,
    todayAttendance: List<AttendanceEntity>,
    recentAttendance: List<AttendanceEntity>,
    ledger: List<InvoiceLedgerRow>,
    payments: List<PaymentEntity>,
    expenses: List<ExpenseEntity>,
    onBack: () -> Unit,
    driverName: String = "",
    vehicleNo: String = "",
    customAppName: String = ""
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val context = LocalContext.current

    val monthLabel = MoneyAndDates.formatMonthLabel(selectedMonth)
    val monthCollected = payments.filter { it.paidOn.startsWith(selectedMonth) }.sumOf { it.amountPaise }
    val monthExpenses = expenses.filter { it.date.startsWith(selectedMonth) }.sumOf { it.amountPaise }
    val monthDue = ledger.sumOf { it.totalDuePaise.coerceAtLeast(0L) }

    val trendPoints = remember(students, recentAttendance) {
        buildLast7DaysPoints(students, recentAttendance)
    }
    val feeSlices = remember(ledger, c) {
        val paidCount = ledger.count { it.status == InvoiceStatus.PAID || it.status == InvoiceStatus.ADVANCE }
        val partialCount = ledger.count { it.status == InvoiceStatus.PARTIAL }
        val unpaidCount = ledger.count { it.status == InvoiceStatus.UNPAID }
        listOf(
            ChartSlice("Paid", paidCount.toFloat(), c.green, "$paidCount"),
            ChartSlice("Partial", partialCount.toFloat(), c.amber, "$partialCount"),
            ChartSlice("Unpaid", unpaidCount.toFloat(), c.red, "$unpaidCount")
        )
    }
    val expenseSlices = remember(expenses, selectedMonth) {
        val mExp = expenses.filter { it.date.startsWith(selectedMonth) }
        ExpenseCategory.entries.mapNotNull { cat ->
            val sum = mExp.filter { it.category.equals(cat.code, ignoreCase = true) }.sumOf { it.amountPaise }
            if (sum <= 0L) null else {
                val (label, _, col) = expenseCategoryMeta(cat)
                ChartSlice(label, sum.toFloat(), col, MoneyAndDates.formatPaise(sum))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        EditorialTopBar(
            title = s.reports,
            subtitle = "$monthLabel insights & exports",
            onBack = onBack
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

            // Visual Driver-Friendly Graphs
            item {
                StaggeredReveal(index = 0) {
                    IncomeExpenseBarChart(
                        incomePaise = monthCollected,
                        expensePaise = monthExpenses,
                        incomeLabel = s.collected,
                        expenseLabel = "Expense"
                    )
                }
            }
            item {
                StaggeredReveal(index = 1) {
                    AttendanceTrendChart(points = trendPoints, title = "7-Day Attendance Trend")
                }
            }
            if (ledger.isNotEmpty()) {
                item {
                    StaggeredReveal(index = 2) {
                        DonutBreakdownChart(
                            title = "Fee Status ($monthLabel)",
                            centerLabel = "Students",
                            centerValue = "${ledger.size}",
                            slices = feeSlices
                        )
                    }
                }
            }
            if (expenseSlices.isNotEmpty()) {
                item {
                    StaggeredReveal(index = 3) {
                        DonutBreakdownChart(
                            title = "Spending by Category ($monthLabel)",
                            centerLabel = "Total",
                            centerValue = MoneyAndDates.formatPaise(monthExpenses),
                            slices = expenseSlices
                        )
                    }
                }
            }

            item {
                Text("Export & Share", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(top = 6.dp))
            }

            item {
                ReportExportCard(
                    title = "Collection Report ($monthLabel)",
                    summary = "Collected: ${MoneyAndDates.formatPaise(monthCollected)} • ${payments.count { it.paidOn.startsWith(selectedMonth) }} payments",
                    onPdf = {
                        val rows = payments.filter { it.paidOn.startsWith(selectedMonth) }.map { p ->
                            listOf(p.paidOn, p.receiptNo, p.mode, MoneyAndDates.formatPaise(p.amountPaise))
                        }
                        ReportExporter.exportPdf(
                            context, "collection_$selectedMonth",
                            "Collection Report", monthLabel,
                            listOf("Date", "Receipt", "Mode", "Amount"), rows,
                            customBrandName = customAppName,
                            driverName = driverName,
                            vehicleNo = vehicleNo
                        )?.let { IntentHelpers.shareFile(context, it, "application/pdf", s.exportPdf) }
                    },
                    onCsv = {
                        val rows = payments.filter { it.paidOn.startsWith(selectedMonth) }.map { p ->
                            listOf(p.paidOn, p.receiptNo, p.mode, MoneyAndDates.paiseToPlainRupees(p.amountPaise), p.note)
                        }
                        ReportExporter.exportCsv(context, "collection_$selectedMonth", listOf("Date", "Receipt", "Mode", "AmountINR", "Note"), rows)
                            ?.let { IntentHelpers.shareFile(context, it, "text/csv", s.exportCsv) }
                    }
                )
            }
            item {
                ReportExportCard(
                    title = "Dues Report ($monthLabel)",
                    summary = "Pending: ${MoneyAndDates.formatPaise(monthDue)} • ${ledger.count { it.totalDuePaise > 0 }} defaulters",
                    onPdf = {
                        val rows = ledger.filter { it.totalDuePaise > 0 }.map { r ->
                            listOf(r.studentName, r.primaryParentPhone, r.status.name, MoneyAndDates.formatPaise(r.totalDuePaise))
                        }
                        ReportExporter.exportPdf(
                            context, "dues_$selectedMonth",
                            "Dues Report", monthLabel,
                            listOf("Student", "Phone", "Status", "Due"), rows,
                            customBrandName = customAppName,
                            driverName = driverName,
                            vehicleNo = vehicleNo
                        )?.let { IntentHelpers.shareFile(context, it, "application/pdf", s.exportPdf) }
                    },
                    onCsv = {
                        val rows = ledger.filter { it.totalDuePaise > 0 }.map { r ->
                            listOf(r.studentName, r.primaryParentName, r.primaryParentPhone, r.status.name, MoneyAndDates.paiseToPlainRupees(r.totalDuePaise))
                        }
                        ReportExporter.exportCsv(context, "dues_$selectedMonth", listOf("Student", "Parent", "Phone", "Status", "DueINR"), rows)
                            ?.let { IntentHelpers.shareFile(context, it, "text/csv", s.exportCsv) }
                    }
                )
            }
            item {
                ReportExportCard(
                    title = "Attendance Snapshot (Today)",
                    summary = "${todayAttendance.size} marked across ${students.count { it.active }} active students",
                    onPdf = {
                        val stMap = students.associateBy { it.id }
                        val rows = todayAttendance.map { a ->
                            listOf(a.date, stMap[a.studentId]?.name ?: "-", a.trip, a.status)
                        }
                        ReportExporter.exportPdf(
                            context, "attendance_${MoneyAndDates.todayIso()}",
                            "Attendance Snapshot", MoneyAndDates.todayIso(),
                            listOf("Date", "Student", "Trip", "Status"), rows,
                            customBrandName = customAppName,
                            driverName = driverName,
                            vehicleNo = vehicleNo
                        )?.let { IntentHelpers.shareFile(context, it, "application/pdf", s.exportPdf) }
                    },
                    onCsv = {
                        val stMap = students.associateBy { it.id }
                        val rows = todayAttendance.map { a ->
                            listOf(a.date, stMap[a.studentId]?.name ?: "-", a.trip, a.status)
                        }
                        ReportExporter.exportCsv(context, "attendance_${MoneyAndDates.todayIso()}", listOf("Date", "Student", "Trip", "Status"), rows)
                            ?.let { IntentHelpers.shareFile(context, it, "text/csv", s.exportCsv) }
                    }
                )
            }
            item {
                ReportExportCard(
                    title = "Profit Report ($monthLabel)",
                    summary = "Net Profit: ${MoneyAndDates.formatPaise(monthCollected - monthExpenses)}",
                    onPdf = {
                        val rows = listOf(
                            listOf("Collected", MoneyAndDates.formatPaise(monthCollected)),
                            listOf("Expenses", MoneyAndDates.formatPaise(monthExpenses)),
                            listOf("Net Profit", MoneyAndDates.formatPaise(monthCollected - monthExpenses))
                        )
                        ReportExporter.exportPdf(
                            context, "profit_$selectedMonth",
                            "Profit & Loss Report", monthLabel,
                            listOf("Item", "Amount"), rows,
                            customBrandName = customAppName,
                            driverName = driverName,
                            vehicleNo = vehicleNo
                        )?.let { IntentHelpers.shareFile(context, it, "application/pdf", s.exportPdf) }
                    },
                    onCsv = {
                        val rows = listOf(
                            listOf("Collected", MoneyAndDates.paiseToPlainRupees(monthCollected)),
                            listOf("Expenses", MoneyAndDates.paiseToPlainRupees(monthExpenses)),
                            listOf("NetProfit", MoneyAndDates.paiseToPlainRupees(monthCollected - monthExpenses))
                        )
                        ReportExporter.exportCsv(context, "profit_$selectedMonth", listOf("Item", "AmountINR"), rows)
                            ?.let { IntentHelpers.shareFile(context, it, "text/csv", s.exportCsv) }
                    }
                )
            }
            item { Spacer(Modifier.height(14.dp)) }
        }
        }
    }
}

@Composable
private fun ReportExportCard(
    title: String,
    summary: String,
    onPdf: () -> Unit,
    onCsv: () -> Unit
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Assessment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(summary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onPdf, modifier = Modifier.weight(1f).height(48.dp)) {
                    Icon(Icons.Rounded.PictureAsPdf, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.exportPdf)
                }
                OutlinedButton(onClick = onCsv, modifier = Modifier.weight(1f).height(48.dp)) {
                    Icon(Icons.Rounded.TableView, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.exportCsv)
                }
            }
        }
    }
}
