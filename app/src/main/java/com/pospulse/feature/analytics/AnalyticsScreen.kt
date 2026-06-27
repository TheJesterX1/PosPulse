package com.pospulse.feature.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospulse.core.data.repository.SaleRepository
import com.pospulse.core.domain.model.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

// ─── ViewModel ────────────────────────────────────────────────────────────────

data class AnalyticsUiState(
    val dailySummaries : List<DailySummary> = emptyList(),
    val todaySummary   : DailySummary?      = null,
    val topProducts    : List<TopProduct>   = emptyList(),
    val selectedDate   : LocalDate?         = null,
    val selectedRecords: List<SaleRecord>   = emptyList(),
    val isLoading      : Boolean            = true
)

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val saleRepo: SaleRepository
) : ViewModel() {

    private val _state = MutableStateFlow(AnalyticsUiState())
    val state: StateFlow<AnalyticsUiState> = _state.asStateFlow()

    private val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val today = LocalDate.now().format(fmt)

    init {
        viewModelScope.launch {
            saleRepo.observeDailySummaries().collect { summaries ->
                val todayS = summaries.find { it.date == today }
                _state.update { it.copy(dailySummaries = summaries, todaySummary = todayS, isLoading = false) }
            }
        }
        loadTodayTopProducts()
    }

    private fun loadTodayTopProducts() = viewModelScope.launch {
        val top = saleRepo.getTopProductsForDate(today)
        _state.update { it.copy(topProducts = top) }
    }

    fun selectDate(date: LocalDate) {
        _state.update { it.copy(selectedDate = date) }
        viewModelScope.launch {
            saleRepo.observeByDate(date.format(fmt)).first().let { records ->
                _state.update { it.copy(selectedRecords = records) }
            }
        }
    }

    fun clearSelection() = _state.update { it.copy(selectedDate = null, selectedRecords = emptyList()) }
}

// ─── Screen ───────────────────────────────────────────────────────────────────

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pospulse.core.ui.theme.*
import java.time.YearMonth
import java.time.format.TextStyle as JTextStyle
import java.util.Locale

@Composable
fun AnalyticsScreen(viewModel: AnalyticsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LazyColumn(
        modifier        = Modifier.fillMaxSize(),
        contentPadding  = PaddingValues(Sp.lg),
        verticalArrangement = Arrangement.spacedBy(Sp.xl)
    ) {
        item {
            Text("Analytics", style = MaterialTheme.typography.headlineMedium)
        }

        // Today KPI row
        item {
            val s = state.todaySummary
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Sp.md)
            ) {
                KpiCard(
                    title    = "Revenue",
                    value    = "\$${String.format("%.2f", s?.grossRevenue ?: 0.0)}",
                    icon     = "💰",
                    gradient = Brush.linearGradient(listOf(PulseColors.Indigo600, PulseColors.Indigo400)),
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title    = "Profit",
                    value    = "\$${String.format("%.2f", s?.netRevenue ?: 0.0)}",
                    icon     = "📈",
                    gradient = Brush.linearGradient(listOf(Color(0xFF059669), PulseColors.Emerald400)),
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            val s = state.todaySummary
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Sp.md)
            ) {
                KpiCard(
                    title    = "Orders",
                    value    = "${s?.orderCount ?: 0}",
                    icon     = "🧾",
                    gradient = Brush.linearGradient(listOf(PulseColors.Cyan500, PulseColors.Cyan400)),
                    modifier = Modifier.weight(1f)
                )
                val avg = if ((s?.orderCount ?: 0) > 0)
                    "\$${String.format("%.2f", (s?.grossRevenue ?: 0.0) / s!!.orderCount)}"
                else "—"
                KpiCard(
                    title    = "Avg Order",
                    value    = avg,
                    icon     = "📊",
                    gradient = Brush.linearGradient(listOf(Color(0xFF7C3AED), PulseColors.Indigo400)),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Top products
        if (state.topProducts.isNotEmpty()) {
            item {
                TopProductsCard(state.topProducts)
            }
        }

        // Revenue calendar
        item {
            RevenueCalendar(
                summaries      = state.dailySummaries,
                selectedDate   = state.selectedDate,
                onDateSelected = viewModel::selectDate
            )
        }

        // Selected date records
        if (state.selectedDate != null && state.selectedRecords.isNotEmpty()) {
            item {
                Text(
                    "Sales on ${state.selectedDate}",
                    style = MaterialTheme.typography.titleLarge
                )
            }
            items(state.selectedRecords) { record ->
                SaleRecordCard(record)
            }
        }
    }
}

@Composable
private fun KpiCard(
    title   : String,
    value   : String,
    icon    : String,
    gradient: Brush,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(value) {
        progress.animateTo(1f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessLow))
    }
    Box(
        modifier = modifier
            .height(110.dp)
            .clip(RoundedCornerShape(Rd.xl))
            .background(gradient)
            .padding(Sp.lg)
    ) {
        Text(icon, fontSize = 22.sp, modifier = Modifier.align(Alignment.TopEnd))
        Column(modifier = Modifier.align(Alignment.BottomStart)) {
            Text(title,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(0.75f))
            Text(value,
                style      = MaterialTheme.typography.headlineSmall,
                color      = Color.White,
                fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun TopProductsCard(products: List<TopProduct>) {
    val maxRevenue = products.maxOfOrNull { it.totalRevenue } ?: 1.0
    Surface(
        shape    = RoundedCornerShape(Rd.xl),
        color    = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(modifier = Modifier.padding(Sp.lg), verticalArrangement = Arrangement.spacedBy(Sp.md)) {
            Text("Top Sellers Today", style = MaterialTheme.typography.titleLarge)
            products.forEachIndexed { idx, p ->
                val prog = remember { Animatable(0f) }
                LaunchedEffect(p.name) {
                    prog.animateTo(
                        (p.totalRevenue / maxRevenue).toFloat(),
                        tween(500, delayMillis = idx * 80, easing = FastOutSlowInEasing)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(Sp.xs)) {
                    Row(
                        modifier              = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(Sp.sm)) {
                            Text("#${idx+1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PulseColors.Indigo400,
                                modifier = Modifier.width(20.dp))
                            Text(p.name, style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(Sp.sm)) {
                            Text("×${p.totalQty}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("\$${String.format("%.0f", p.totalRevenue)}",
                                style      = MaterialTheme.typography.labelLarge,
                                color      = PulseColors.Indigo400,
                                fontFamily = FontFamily.Monospace)
                        }
                    }
                    Box(
                        modifier = Modifier.fillMaxWidth().height(6.dp)
                            .clip(RoundedCornerShape(Rd.full))
                            .background(MaterialTheme.colorScheme.outline.copy(0.2f))
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth(prog.value).height(6.dp)
                                .clip(RoundedCornerShape(Rd.full))
                                .background(Brush.horizontalGradient(
                                    listOf(PulseColors.Indigo500, PulseColors.Cyan400)
                                ))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RevenueCalendar(
    summaries    : List<DailySummary>,
    selectedDate : LocalDate?,
    onDateSelected: (LocalDate) -> Unit
) {
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    val summaryMap = remember(summaries) {
        summaries.associateBy { LocalDate.parse(it.date, fmt) }
    }
    val maxRev = remember(summaries, currentMonth) {
        summaries
            .filter { YearMonth.from(LocalDate.parse(it.date, fmt)) == currentMonth }
            .maxOfOrNull { it.grossRevenue } ?: 1.0
    }

    Surface(shape = RoundedCornerShape(Rd.xl), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(modifier = Modifier.padding(Sp.lg), verticalArrangement = Arrangement.spacedBy(Sp.md)) {
            // Month navigation
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                    Icon(Icons.Default.ChevronLeft, "Prev")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        currentMonth.month.getDisplayName(JTextStyle.FULL, Locale.getDefault()),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text("${currentMonth.year}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(
                    onClick  = { currentMonth = currentMonth.plusMonths(1) },
                    enabled  = currentMonth < YearMonth.now()
                ) {
                    Icon(Icons.Default.ChevronRight, "Next")
                }
            }

            // Day-of-week headers
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("M","T","W","T","F","S","S").forEach { d ->
                    Text(d,
                        modifier  = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style     = MaterialTheme.typography.labelSmall,
                        color     = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Calendar grid
            val first    = currentMonth.atDay(1)
            val offset   = (first.dayOfWeek.value - 1) // Mon=0
            val days     = currentMonth.lengthOfMonth()
            val today    = LocalDate.now()

            Column(verticalArrangement = Arrangement.spacedBy(Sp.xs)) {
                var day = 1
                while (day <= days) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (col in 0..6) {
                            val cellDay = (day + col - (if (day == 1) offset else 0))
                            if ((day == 1 && col < offset) || cellDay > days) {
                                Spacer(Modifier.weight(1f))
                            } else {
                                val date     = currentMonth.atDay(cellDay)
                                val summary  = summaryMap[date]
                                val isFuture = date > today
                                val isSel    = date == selectedDate
                                val isToday  = date == today
                                val intensity = if (summary != null && maxRev > 0)
                                    (summary.grossRevenue / maxRev * 0.75f + 0.1f).toFloat()
                                        .coerceIn(0f, 0.9f)
                                else 0f

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(2.dp)
                                        .clip(RoundedCornerShape(Rd.sm))
                                        .background(when {
                                            isSel   -> PulseColors.Indigo500
                                            isToday -> PulseColors.IndigoGlow
                                            summary != null ->
                                                PulseColors.Indigo500.copy(alpha = intensity)
                                            else -> Color.Transparent
                                        })
                                        .then(if (isToday && !isSel)
                                            Modifier.border(1.dp, PulseColors.Indigo400.copy(0.6f), RoundedCornerShape(Rd.sm))
                                        else Modifier)
                                        .clickable(enabled = !isFuture) { onDateSelected(date) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            "$cellDay",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when {
                                                isSel   -> Color.White
                                                isToday -> PulseColors.Indigo400
                                                isFuture -> MaterialTheme.colorScheme.onSurface.copy(0.25f)
                                                else    -> MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        if (summary != null) {
                                            Box(
                                                Modifier.size(4.dp).clip(CircleShape)
                                                    .background(
                                                        if (isSel) Color.White
                                                        else PulseColors.Indigo400
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    day += 7 - (if (day == 1) offset else 0)
                }
            }

            // Selected date detail
            selectedDate?.let { date ->
                val s = summaryMap[date]
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(0.3f))
                Column(verticalArrangement = Arrangement.spacedBy(Sp.sm)) {
                    Text(date.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy")),
                        style = MaterialTheme.typography.titleMedium)
                    if (s != null && s.grossRevenue > 0) {
                        Row(horizontalArrangement = Arrangement.spacedBy(Sp.xl)) {
                            StatItem("Revenue", "\$${String.format("%.2f", s.grossRevenue)}")
                            StatItem("Orders", "${s.orderCount}")
                            StatItem("Avg", "\$${if (s.orderCount > 0) String.format("%.2f", s.grossRevenue / s.orderCount) else "—"}")
                            StatItem("Dine-in", "${s.dineInCount}")
                        }
                    } else {
                        Text("No sales on this day.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatItem(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium,
            color = PulseColors.Indigo400, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun SaleRecordCard(record: SaleRecord) {
    Surface(shape = RoundedCornerShape(Rd.lg), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(modifier = Modifier.padding(Sp.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        "#${String.format("%04d", record.id)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = PulseColors.Indigo400
                    )
                    Text(
                        record.timestamp.format(DateTimeFormatter.ofPattern("HH:mm")),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    "\$${String.format("%.2f", record.total)}",
                    style      = MaterialTheme.typography.titleLarge,
                    color      = PulseColors.Indigo400,
                    fontFamily = FontFamily.Monospace
                )
            }
            Spacer(Modifier.height(Sp.xs))
            Text(
                record.items.joinToString(", ") { "${it.productName}×${it.quantity}" },
                style    = MaterialTheme.typography.bodySmall,
                color    = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}
