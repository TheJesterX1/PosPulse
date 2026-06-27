package com.pospulse.feature.register

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.hapticfeedback.*
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.pospulse.core.data.db.PaymentType
import com.pospulse.core.domain.model.*
import com.pospulse.core.ui.components.*
import com.pospulse.core.ui.theme.*

// ─── Entry point ──────────────────────────────────────────────────────────────

@Composable
fun RegisterScreen(
    windowSizeClass : WindowSizeClass,
    currentStaff    : StaffMember?,
    viewModel       : RegisterViewModel = hiltViewModel()
) {
    val uiState  by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic   = LocalHapticFeedback.current
    val flyState = rememberFlyItemState()
    var confetti by remember { mutableStateOf(false) }

    // Wire staff into VM
    LaunchedEffect(currentStaff) { viewModel.setStaff(currentStaff) }

    // Collect one-shot effects
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                RegisterEffect.HapticLight   -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                RegisterEffect.HapticSuccess -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                RegisterEffect.HapticError   -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                RegisterEffect.TriggerConfetti -> { confetti = true }
                is RegisterEffect.ShowSnack  -> { /* handled by scaffold */ }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBackground(Modifier.fillMaxSize())

        val isWide = windowSizeClass.windowWidthSizeClass !=
            androidx.window.core.layout.WindowWidthSizeClass.COMPACT

        if (isWide) {
            WideLayout(uiState, flyState, viewModel::onIntent)
        } else {
            CompactLayout(uiState, flyState, viewModel::onIntent)
        }

        FlyItemOverlay(flyState)
        ConfettiOverlay(confetti)

        SaleSuccessOverlay(
            visible   = uiState.showSuccess,
            total     = uiState.checkoutSummary?.let {
                "${it.currencySymbol}${String.format("%.2f", it.finalTotal)}"
            } ?: "",
            onDismiss = {
                confetti = false
                viewModel.onIntent(RegisterIntent.DismissSuccess)
            }
        )

        if (uiState.isCheckoutOpen && uiState.checkoutSummary != null) {
            CheckoutSheet(
                summary   = uiState.checkoutSummary!!,
                onDismiss = { viewModel.onIntent(RegisterIntent.CloseCheckout) },
                onConfirm = { pt, cash -> viewModel.onIntent(RegisterIntent.CompleteSale(pt, cash)) }
            )
        }
    }
}

// ─── Wide layout (tablet / landscape) ────────────────────────────────────────

@Composable
private fun WideLayout(
    uiState : RegisterUiState,
    flyState: FlyItemState,
    onIntent: (RegisterIntent) -> Unit
) {
    Row(Modifier.fillMaxSize()) {
        ProductCatalog(
            uiState  = uiState,
            flyState = flyState,
            onIntent = onIntent,
            modifier = Modifier.weight(0.60f).fillMaxHeight()
        )
        VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(0.3f))
        BasketPanel(
            uiState  = uiState,
            onIntent = onIntent,
            modifier = Modifier.weight(0.40f).fillMaxHeight()
        )
    }
}

// ─── Compact layout (phone) ───────────────────────────────────────────────────

@Composable
private fun CompactLayout(
    uiState : RegisterUiState,
    flyState: FlyItemState,
    onIntent: (RegisterIntent) -> Unit
) {
    var showBasketSheet by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        Column {
            RegisterTopBar(uiState, onIntent)
            ProductCatalog(
                uiState  = uiState,
                flyState = flyState,
                onIntent = onIntent,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Floating basket FAB
        val basket = uiState.activeBasket
        if (!basket.isEmpty) {
            ExtendedFloatingActionButton(
                onClick         = { showBasketSheet = true },
                modifier        = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(Sp.xl)
                    .indigoGlow(),
                containerColor  = PulseColors.Indigo500,
                contentColor    = Color.White,
                icon            = { Icon(Icons.Default.ShoppingCart, null) },
                text            = {
                    Text(
                        "${basket.totalItems} items · ${uiState.currencySymbol}${
                            String.format("%.2f", basket.discounted)
                        }",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            )
        }

        if (showBasketSheet) {
            ModalBottomSheet(
                onDismissRequest = { showBasketSheet = false },
                containerColor   = MaterialTheme.colorScheme.surface,
                shape            = RoundedCornerShape(topStart = Rd.xxl, topEnd = Rd.xxl)
            ) {
                BasketPanel(
                    uiState  = uiState,
                    onIntent = {
                        if (it is RegisterIntent.OpenCheckout) showBasketSheet = false
                        onIntent(it)
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(max = 640.dp)
                )
            }
        }
    }
}

// ─── Top bar (compact) ────────────────────────────────────────────────────────

@Composable
private fun RegisterTopBar(uiState: RegisterUiState, onIntent: (RegisterIntent) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = Sp.lg, vertical = Sp.md)
    ) {
        // Basket tabs
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(Sp.sm),
            contentPadding        = PaddingValues(end = Sp.sm)
        ) {
            itemsIndexed(uiState.baskets) { idx, basket ->
                BasketTabChip(
                    label     = basket.label,
                    itemCount = basket.totalItems,
                    isActive  = idx == uiState.activeBasketIndex,
                    onClick   = { onIntent(RegisterIntent.SwitchBasket(idx)) }
                )
            }
            if (uiState.baskets.size < 5) {
                item {
                    Box(
                        modifier         = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            .clickable { onIntent(RegisterIntent.AddBasket) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Add, null,
                            tint     = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(Sp.md))

        // Search
        OutlinedTextField(
            value         = uiState.searchQuery,
            onValueChange = { onIntent(RegisterIntent.Search(it)) },
            modifier      = Modifier.fillMaxWidth(),
            placeholder   = { Text("Search items or scan barcode…") },
            leadingIcon   = { Icon(Icons.Default.Search, null) },
            trailingIcon  = if (uiState.searchQuery.isNotEmpty()) {
                { IconButton(onClick = { onIntent(RegisterIntent.Search("")) }) {
                    Icon(Icons.Default.Close, null)
                } }
            } else null,
            singleLine    = true,
            shape         = RoundedCornerShape(Rd.full),
            colors        = OutlinedTextFieldDefaults.colors(
                focusedBorderColor   = PulseColors.Indigo500,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
            )
        )
    }
}

// ─── Product catalog panel ────────────────────────────────────────────────────

@Composable
private fun ProductCatalog(
    uiState : RegisterUiState,
    flyState: FlyItemState,
    onIntent: (RegisterIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        // Search bar (wide layout only)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = Sp.lg, vertical = Sp.md)
        ) {
            // Basket tabs row (wide)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(Sp.sm),
                contentPadding        = PaddingValues(bottom = Sp.sm)
            ) {
                itemsIndexed(uiState.baskets) { idx, basket ->
                    BasketTabChip(
                        label     = basket.label,
                        itemCount = basket.totalItems,
                        isActive  = idx == uiState.activeBasketIndex,
                        onClick   = { onIntent(RegisterIntent.SwitchBasket(idx)) }
                    )
                }
                if (uiState.baskets.size < 5) {
                    item {
                        Box(
                            modifier         = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                .clickable { onIntent(RegisterIntent.AddBasket) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Add, null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Search
            OutlinedTextField(
                value         = uiState.searchQuery,
                onValueChange = { onIntent(RegisterIntent.Search(it)) },
                modifier      = Modifier.fillMaxWidth(),
                placeholder   = { Text("Search items or scan barcode…") },
                leadingIcon   = { Icon(Icons.Default.Search, null) },
                trailingIcon  = if (uiState.searchQuery.isNotEmpty()) {
                    { IconButton(onClick = { onIntent(RegisterIntent.Search("")) }) {
                        Icon(Icons.Default.Close, null)
                    } }
                } else null,
                singleLine    = true,
                shape         = RoundedCornerShape(Rd.full),
                colors        = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor   = PulseColors.Indigo500,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )

            Spacer(Modifier.height(Sp.md))

            // Category chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(Sp.sm)) {
                item {
                    CategoryChip(
                        label    = "All",
                        icon     = "🛒",
                        color    = PulseColors.Indigo500,
                        selected = uiState.selectedCategory == null,
                        onClick  = { onIntent(RegisterIntent.SelectCategory(null)) }
                    )
                }
                items(uiState.categories, key = { it.id }) { cat ->
                    CategoryChip(
                        label    = cat.name,
                        icon     = cat.iconEmoji,
                        color    = Color(cat.colorHex),
                        selected = cat.id == uiState.selectedCategory,
                        onClick  = { onIntent(RegisterIntent.SelectCategory(cat.id)) }
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(0.3f))

        // Grid
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize(), Alignment.Center) {
                CircularProgressIndicator(color = PulseColors.Indigo500)
            }
        } else {
            val products = uiState.filteredProducts
            if (products.isEmpty()) {
                Box(Modifier.fillMaxSize(), Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🔍", fontSize = 48.sp)
                        Spacer(Modifier.height(Sp.md))
                        Text("No items found",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns               = GridCells.Adaptive(minSize = 140.dp),
                    modifier              = Modifier.fillMaxSize(),
                    contentPadding        = PaddingValues(Sp.lg),
                    verticalArrangement   = Arrangement.spacedBy(Sp.md),
                    horizontalArrangement = Arrangement.spacedBy(Sp.md)
                ) {
                    items(products, key = { it.id }) { product ->
                        var cardCenter by remember { mutableStateOf(Offset.Zero) }
                        ProductCard(
                            product        = product,
                            currencySymbol = uiState.currencySymbol,
                            onTap          = { p, center ->
                                cardCenter = center
                                flyState.launch(
                                    FlyItem(
                                        id    = "${p.id}_${System.currentTimeMillis()}",
                                        start = center,
                                        end   = Offset(1000f, 300f), // approx cart position
                                        emoji = p.categoryIcon
                                    )
                                )
                                onIntent(RegisterIntent.AddProduct(p))
                            },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryChip(
    label   : String,
    icon    : String,
    color   : Color,
    selected: Boolean,
    onClick : () -> Unit
) {
    val bg by animateColorAsState(
        if (selected) color else color.copy(0.12f), label = "chipBg"
    )
    val fg by animateColorAsState(
        if (selected) Color.White else color, label = "chipFg"
    )
    Row(
        modifier              = Modifier
            .clip(RoundedCornerShape(Rd.full))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = Sp.md, vertical = Sp.sm),
        horizontalArrangement = Arrangement.spacedBy(Sp.xs),
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Text(icon, fontSize = 13.sp)
        Text(label, style = MaterialTheme.typography.labelMedium, color = fg)
    }
}

// ─── Basket panel ─────────────────────────────────────────────────────────────

@Composable
private fun BasketPanel(
    uiState : RegisterUiState,
    onIntent: (RegisterIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val basket = uiState.activeBasket
    val sym    = uiState.currencySymbol
    val taxRate = uiState.storeConfig?.primaryTaxRate ?: 0.10
    val tax     = basket.discounted * taxRate
    val total   = basket.discounted + tax

    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface)
            .padding(Sp.lg)
    ) {
        // Header
        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Column {
                Text(basket.label, style = MaterialTheme.typography.headlineSmall)
                OrderTypeBadge(basket.orderType, basket.tableNumber.ifBlank { null })
            }
            // Cart icon (fly animation target)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(PulseColors.IndigoGlow),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.ShoppingCart, null,
                    tint = PulseColors.Indigo400,
                    modifier = Modifier.size(22.dp))
                if (basket.totalItems > 0) {
                    Badge(
                        modifier       = Modifier.align(Alignment.TopEnd),
                        containerColor = PulseColors.Rose500
                    ) { Text("${basket.totalItems}") }
                }
            }
        }

        Spacer(Modifier.height(Sp.md))

        // Order type toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Rd.md))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            OrderType.entries.forEach { type ->
                val isSelected = basket.orderType == type
                val bg by animateColorAsState(
                    if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                    label = "otBg"
                )
                Row(
                    modifier              = Modifier
                        .weight(1f)
                        .padding(Sp.xs)
                        .clip(RoundedCornerShape(Rd.sm))
                        .background(bg)
                        .clickable { onIntent(RegisterIntent.SetOrderType(type)) }
                        .padding(vertical = Sp.sm),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    Text(
                        if (type == OrderType.DINE_IN) "🍽️ Dine-In" else "🥡 Takeout",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (basket.orderType == OrderType.DINE_IN) {
            Spacer(Modifier.height(Sp.sm))
            OutlinedTextField(
                value         = basket.tableNumber,
                onValueChange = { onIntent(RegisterIntent.SetTableNumber(it)) },
                modifier      = Modifier.fillMaxWidth(),
                label         = { Text("Table / Buzzer Number") },
                leadingIcon   = { Text("🪑", fontSize = 18.sp) },
                singleLine    = true,
                shape         = RoundedCornerShape(Rd.md),
                colors        = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PulseColors.Cyan500
                )
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = Sp.md),
            color    = MaterialTheme.colorScheme.outline.copy(0.3f)
        )

        // Items list
        if (basket.isEmpty) {
            Box(
                modifier         = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🛒", fontSize = 44.sp)
                    Spacer(Modifier.height(Sp.md))
                    Text("Basket is empty",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Tap items to add them",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.6f))
                }
            }
        } else {
            LazyColumn(
                modifier        = Modifier.weight(1f),
                contentPadding  = PaddingValues(bottom = Sp.sm)
            ) {
                items(basket.items, key = { it.id }) { item ->
                    BasketItemRow(
                        item           = item,
                        currencySymbol = sym,
                        onIncrement    = {
                            onIntent(RegisterIntent.UpdateQuantity(item.id, item.quantity + 1))
                        },
                        onDecrement    = {
                            onIntent(RegisterIntent.UpdateQuantity(item.id, item.quantity - 1))
                        },
                        onRemove       = { onIntent(RegisterIntent.RemoveItem(item.id)) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(0.12f))
                }
            }

            // Discount button
            TextButton(
                onClick  = { onIntent(RegisterIntent.ApplyBasketDiscount(0.0, 10.0)) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.LocalOffer, null,
                    modifier = Modifier.size(16.dp),
                    tint = PulseColors.Emerald400)
                Spacer(Modifier.width(Sp.xs))
                Text(
                    if (basket.discountAmt > 0) "Edit Discount"
                    else "Add 10% Discount",
                    color = PulseColors.Emerald400,
                    style = MaterialTheme.typography.labelMedium
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(0.3f))
            Spacer(Modifier.height(Sp.sm))

            // Totals
            if (basket.discountAmt > 0) {
                TotalLine("Subtotal", "$sym${String.format("%.2f", basket.subtotal)}")
                TotalLine("Discount", "−$sym${String.format("%.2f", basket.discountAmt)}",
                    color = PulseColors.Emerald400)
            }
            TotalLine("After Discount", "$sym${String.format("%.2f", basket.discounted)}")
            TotalLine("Tax (${(taxRate * 100).toInt()}%)", "$sym${String.format("%.2f", tax)}")

            Spacer(Modifier.height(Sp.sm))
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Text("Total", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "$sym${String.format("%.2f", total)}",
                    style      = MaterialTheme.typography.headlineMedium,
                    color      = PulseColors.Indigo400,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(Modifier.height(Sp.lg))

            Button(
                onClick  = { onIntent(RegisterIntent.OpenCheckout) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape    = RoundedCornerShape(Rd.lg),
                colors   = ButtonDefaults.buttonColors(containerColor = PulseColors.Indigo500),
                enabled  = !basket.isEmpty
            ) {
                Icon(Icons.Default.Payment, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Sp.sm))
                Text("Charge $sym${String.format("%.2f", total)}",
                    style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun TotalLine(label: String, value: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Row(
        modifier              = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = color)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = color,
            fontFamily = FontFamily.Monospace)
    }
}

// ─── Checkout bottom sheet ────────────────────────────────────────────────────

@Composable
private fun CheckoutSheet(
    summary  : CheckoutSummary,
    onDismiss: () -> Unit,
    onConfirm: (PaymentType, Double?) -> Unit
) {
    var selectedPayment by remember { mutableStateOf(PaymentType.CARD) }
    var cashInput       by remember { mutableStateOf("") }
    val sym             = summary.currencySymbol

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor   = MaterialTheme.colorScheme.surface,
        shape            = RoundedCornerShape(topStart = Rd.xxl, topEnd = Rd.xxl)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Sp.xl)
                .padding(bottom = Sp.xxxl),
            verticalArrangement = Arrangement.spacedBy(Sp.lg)
        ) {
            Text("Checkout", style = MaterialTheme.typography.headlineMedium)

            // Tax breakdown
            Surface(
                shape = RoundedCornerShape(Rd.lg),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(
                    modifier = Modifier.padding(Sp.lg),
                    verticalArrangement = Arrangement.spacedBy(Sp.sm)
                ) {
                    TotalLine("Subtotal", "$sym${String.format("%.2f", summary.basket.discounted)}")
                    summary.taxBreakdown.forEach { (label, amount) ->
                        TotalLine(label, "$sym${String.format("%.2f", amount)}")
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(0.3f))
                    Row(
                        modifier              = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment     = Alignment.CenterVertically
                    ) {
                        Text("Total", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "$sym${String.format("%.2f", summary.finalTotal)}",
                            style      = MaterialTheme.typography.headlineSmall,
                            color      = PulseColors.Indigo400,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // Payment method
            Text("Payment method", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(Sp.sm)) {
                listOf(
                    PaymentType.CASH       to "💵 Cash",
                    PaymentType.CARD       to "💳 Card",
                    PaymentType.MOBILE_PAY to "📱 Mobile"
                ).forEach { (type, label) ->
                    FilterChip(
                        selected = selectedPayment == type,
                        onClick  = { selectedPayment = type },
                        label    = { Text(label) },
                        colors   = FilterChipDefaults.filterChipColors(
                            selectedContainerColor     = PulseColors.Indigo500,
                            selectedLabelColor         = Color.White,
                            selectedLeadingIconColor   = Color.White
                        )
                    )
                }
            }

            // Cash tendered
            if (selectedPayment == PaymentType.CASH) {
                OutlinedTextField(
                    value         = cashInput,
                    onValueChange = { cashInput = it },
                    modifier      = Modifier.fillMaxWidth(),
                    label         = { Text("Cash Tendered") },
                    prefix        = { Text(sym) },
                    singleLine    = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape         = RoundedCornerShape(Rd.md),
                    colors        = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PulseColors.Indigo500
                    )
                )
                val tendered = cashInput.toDoubleOrNull() ?: 0.0
                if (tendered >= summary.finalTotal) {
                    Surface(color = PulseColors.EmeraldGlow, shape = RoundedCornerShape(Rd.md)) {
                        Row(
                            modifier              = Modifier.fillMaxWidth().padding(Sp.md),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Change", color = PulseColors.Emerald400,
                                style = MaterialTheme.typography.labelLarge)
                            Text(
                                "$sym${String.format("%.2f", tendered - summary.finalTotal)}",
                                color      = PulseColors.Emerald400,
                                style      = MaterialTheme.typography.titleMedium,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }

            Button(
                onClick  = {
                    onConfirm(selectedPayment, cashInput.toDoubleOrNull())
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape    = RoundedCornerShape(Rd.lg),
                colors   = ButtonDefaults.buttonColors(containerColor = PulseColors.Emerald500),
                enabled  = selectedPayment != PaymentType.CASH ||
                           (cashInput.toDoubleOrNull() ?: 0.0) >= summary.finalTotal
            ) {
                Icon(Icons.Default.Check, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Sp.sm))
                Text("Confirm Sale", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
