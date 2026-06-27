package com.pospulse.feature.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospulse.core.data.db.CategoryEntity
import com.pospulse.core.data.db.ProductEntity
import com.pospulse.core.data.repository.ProductRepository
import com.pospulse.core.domain.model.Category
import com.pospulse.core.domain.model.Product
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import javax.inject.Inject

// ─── ViewModel ────────────────────────────────────────────────────────────────

data class InventoryUiState(
    val products    : List<Product>  = emptyList(),
    val categories  : List<Category> = emptyList(),
    val lowStock    : List<Product>  = emptyList(),
    val searchQuery : String         = "",
    val sortBy      : InventorySort  = InventorySort.NAME,
    val isLoading   : Boolean        = true,
    val message     : String?        = null
) {
    val filtered: List<Product> get() {
        var list = products
        if (searchQuery.isNotBlank())
            list = list.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                it.sku.contains(searchQuery, ignoreCase = true)
            }
        return when (sortBy) {
            InventorySort.NAME        -> list.sortedBy { it.name }
            InventorySort.PRICE_ASC   -> list.sortedBy { it.price }
            InventorySort.PRICE_DESC  -> list.sortedByDescending { it.price }
            InventorySort.STOCK_LOW   -> list.sortedBy { it.stockQty }
            InventorySort.LOW_FIRST   -> list.sortedByDescending { it.isLowStock }
            InventorySort.MARGIN_HIGH -> list.sortedByDescending { it.grossMargin }
        }
    }
}

enum class InventorySort { NAME, PRICE_ASC, PRICE_DESC, STOCK_LOW, LOW_FIRST, MARGIN_HIGH }

@HiltViewModel
class InventoryViewModel @Inject constructor(
    private val productRepo: ProductRepository
) : ViewModel() {

    private val _state = MutableStateFlow(InventoryUiState())
    val state: StateFlow<InventoryUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                productRepo.observeAll(),
                productRepo.observeCategories(),
                productRepo.observeLowStock()
            ) { products, cats, low ->
                _state.value.copy(
                    products   = products,
                    categories = cats,
                    lowStock   = low,
                    isLoading  = false
                )
            }.collect { _state.value = it }
        }
    }

    fun search(query: String) = _state.update { it.copy(searchQuery = query) }
    fun sort(by: InventorySort) = _state.update { it.copy(sortBy = by) }

    fun upsertProduct(draft: ProductDraft, existingId: Long? = null) = viewModelScope.launch {
        val entity = ProductEntity(
            id                  = existingId ?: 0,
            name                = draft.name.trim(),
            price               = draft.price,
            costOfGoods         = draft.cost,
            sku                 = draft.sku.trim(),
            barcode             = draft.barcode.trim(),
            categoryId          = draft.categoryId,
            stockQty            = draft.stock,
            stockAlertThreshold = draft.alertThreshold,
            updatedAt           = LocalDateTime.now()
        )
        productRepo.upsert(entity)
        _state.update { it.copy(message = if (existingId != null) "Product updated" else "Product added") }
    }

    fun deleteProduct(id: Long) = viewModelScope.launch {
        productRepo.softDelete(id)
        _state.update { it.copy(message = "Product deleted") }
    }

    fun adjustStock(id: Long, delta: Int) = viewModelScope.launch {
        if (delta > 0) productRepo.incrementStock(id, delta)
        else if (delta < 0) productRepo.decrementStock(id, -delta)
        _state.update { it.copy(message = "Stock updated") }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
}

data class ProductDraft(
    val name          : String,
    val price         : Double,
    val cost          : Double,
    val sku           : String,
    val barcode       : String,
    val categoryId    : Long?,
    val stock         : Int,
    val alertThreshold: Int
)

// ─── Screen ───────────────────────────────────────────────────────────────────

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pospulse.core.ui.components.LowStockGlow
import com.pospulse.core.ui.theme.*

@Composable
fun InventoryScreen(viewModel: InventoryViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showForm    by remember { mutableStateOf(false) }
    var editProduct by remember { mutableStateOf<Product?>(null) }
    val snackbar    = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(it); viewModel.clearMessage() }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick        = { editProduct = null; showForm = true },
                containerColor = PulseColors.Indigo500,
                contentColor   = Color.White,
                icon           = { Icon(Icons.Default.Add, null) },
                text           = { Text("Add Product") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(Sp.lg)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Inventory", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "${state.products.size} products · ${state.lowStock.size} low stock",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SortMenu(state.sortBy, viewModel::sort)
                }

                Spacer(Modifier.height(Sp.md))

                OutlinedTextField(
                    value         = state.searchQuery,
                    onValueChange = viewModel::search,
                    modifier      = Modifier.fillMaxWidth(),
                    placeholder   = { Text("Search by name or SKU…") },
                    leadingIcon   = { Icon(Icons.Default.Search, null) },
                    trailingIcon  = if (state.searchQuery.isNotEmpty()) {
                        { IconButton(onClick = { viewModel.search("") }) {
                            Icon(Icons.Default.Close, null)
                        } }
                    } else null,
                    singleLine    = true,
                    shape         = RoundedCornerShape(Rd.full),
                    colors        = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PulseColors.Indigo500
                    )
                )
            }

            // Low stock banner
            AnimatedVisibility(state.lowStock.isNotEmpty()) {
                Surface(
                    color    = PulseColors.AmberGlow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Sp.lg, vertical = Sp.md),
                        horizontalArrangement = Arrangement.spacedBy(Sp.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("⚠️", fontSize = 18.sp)
                        Column {
                            Text(
                                "${state.lowStock.size} items running low",
                                style = MaterialTheme.typography.labelLarge,
                                color = PulseColors.Amber400
                            )
                            Text(
                                state.lowStock.take(4).joinToString(", ") { it.name },
                                style    = MaterialTheme.typography.bodySmall,
                                color    = PulseColors.Amber400.copy(0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(0.3f))

            // Product list
            if (state.isLoading) {
                Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = PulseColors.Indigo500)
                }
            } else {
                LazyColumn(
                    contentPadding      = PaddingValues(Sp.lg),
                    verticalArrangement = Arrangement.spacedBy(Sp.sm)
                ) {
                    items(state.filtered, key = { it.id }) { product ->
                        ProductRow(
                            product = product,
                            onEdit  = { editProduct = product; showForm = true },
                            onDelete = { viewModel.deleteProduct(product.id) },
                            onAdjust = { delta -> viewModel.adjustStock(product.id, delta) },
                            modifier = Modifier.animateItem()
                        )
                    }
                    if (state.filtered.isEmpty()) {
                        item {
                            Box(
                                modifier         = Modifier.fillParentMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("📦", fontSize = 48.sp)
                                    Spacer(Modifier.height(Sp.md))
                                    Text("No products found",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        ProductFormSheet(
            existing   = editProduct,
            categories = state.categories,
            onSave     = { draft ->
                viewModel.upsertProduct(draft, editProduct?.id)
                showForm = false; editProduct = null
            },
            onDismiss  = { showForm = false; editProduct = null }
        )
    }
}

@Composable
private fun ProductRow(
    product : Product,
    onEdit  : () -> Unit,
    onDelete: () -> Unit,
    onAdjust: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAdjust by remember { mutableStateOf(false) }
    var deltaInput  by remember { mutableStateOf("") }

    val row: @Composable () -> Unit = {
        Surface(
            shape    = RoundedCornerShape(Rd.lg),
            color    = MaterialTheme.colorScheme.surfaceVariant,
            modifier = modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier              = Modifier.fillMaxWidth().padding(Sp.md),
                    horizontalArrangement = Arrangement.spacedBy(Sp.md),
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(Rd.md))
                            .background(Color(product.categoryColor).copy(0.2f)),
                        contentAlignment = Alignment.Center
                    ) { Text(product.categoryIcon, fontSize = 22.sp) }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(product.name,
                            style    = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                        Text(product.sku.ifEmpty { "No SKU" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(Sp.sm)) {
                            Text(
                                "\$${String.format("%.2f", product.price)}",
                                style      = MaterialTheme.typography.labelLarge,
                                color      = PulseColors.Indigo400,
                                fontFamily = FontFamily.Monospace
                            )
                            Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "${product.grossMargin.toInt()}% margin",
                                style = MaterialTheme.typography.labelMedium,
                                color = when {
                                    product.grossMargin >= 50 -> PulseColors.Emerald400
                                    product.grossMargin >= 25 -> PulseColors.Amber400
                                    else                      -> PulseColors.Rose400
                                }
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Surface(
                            shape = RoundedCornerShape(Rd.full),
                            color = if (product.isLowStock) PulseColors.AmberGlow else PulseColors.EmeraldGlow
                        ) {
                            Text(
                                "${product.stockQty} in stock",
                                modifier = Modifier.padding(horizontal = Sp.sm, vertical = 2.dp),
                                style    = MaterialTheme.typography.labelSmall,
                                color    = if (product.isLowStock) PulseColors.Amber400 else PulseColors.Emerald400
                            )
                        }
                        Row {
                            IconButton(onClick = { showAdjust = !showAdjust }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.Inventory2, null,
                                    tint     = PulseColors.Cyan400,
                                    modifier = Modifier.size(17.dp))
                            }
                            IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.Edit, null,
                                    tint     = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp))
                            }
                            IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.Delete, null,
                                    tint     = PulseColors.Rose400,
                                    modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }

                AnimatedVisibility(showAdjust) {
                    Row(
                        modifier = Modifier.padding(start = Sp.md, end = Sp.md, bottom = Sp.md),
                        horizontalArrangement = Arrangement.spacedBy(Sp.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Adjust:", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedTextField(
                            value         = deltaInput,
                            onValueChange = { deltaInput = it },
                            modifier      = Modifier.width(90.dp),
                            placeholder   = { Text("±qty") },
                            singleLine    = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape         = RoundedCornerShape(Rd.md)
                        )
                        val delta = deltaInput.toIntOrNull()
                        Button(
                            onClick  = {
                                delta?.let { onAdjust(it) }
                                deltaInput = ""; showAdjust = false
                            },
                            enabled  = delta != null,
                            modifier = Modifier.height(40.dp)
                        ) { Text("Apply") }
                        if (delta != null) {
                            Text("→ ${product.stockQty + delta}",
                                style = MaterialTheme.typography.labelMedium,
                                color = PulseColors.Indigo400)
                        }
                    }
                }
            }
        }
    }

    if (product.isLowStock) LowStockGlow { row() } else row()
}

@Composable
private fun SortMenu(current: InventorySort, onSelect: (InventorySort) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Default.Sort, "Sort")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            InventorySort.entries.forEach { sort ->
                DropdownMenuItem(
                    text         = { Text(sort.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }) },
                    onClick      = { onSelect(sort); expanded = false },
                    leadingIcon  = if (sort == current) {
                        { Icon(Icons.Default.Check, null, tint = PulseColors.Indigo500) }
                    } else null
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductFormSheet(
    existing  : Product?,
    categories: List<Category>,
    onSave    : (ProductDraft) -> Unit,
    onDismiss : () -> Unit
) {
    var name   by remember { mutableStateOf(existing?.name ?: "") }
    var price  by remember { mutableStateOf(existing?.price?.toString() ?: "") }
    var cost   by remember { mutableStateOf(existing?.costOfGoods?.toString() ?: "") }
    var sku    by remember { mutableStateOf(existing?.sku ?: "") }
    var barcode by remember { mutableStateOf(existing?.barcode ?: "") }
    var catId  by remember { mutableStateOf(existing?.categoryId ?: categories.firstOrNull()?.id) }
    var stock  by remember { mutableStateOf(existing?.stockQty?.toString() ?: "0") }
    var alert  by remember { mutableStateOf(existing?.stockAlertThreshold?.toString() ?: "5") }

    val priceVal = price.toDoubleOrNull() ?: 0.0
    val costVal  = cost.toDoubleOrNull() ?: 0.0
    val margin   = if (priceVal > 0 && costVal > 0) ((priceVal - costVal) / priceVal * 100).toInt() else null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor   = MaterialTheme.colorScheme.surface,
        shape            = RoundedCornerShape(topStart = Rd.xxl, topEnd = Rd.xxl)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(Sp.xl)
                .padding(bottom = Sp.xxxl),
            verticalArrangement = Arrangement.spacedBy(Sp.lg)
        ) {
            Text(
                if (existing != null) "Edit Product" else "New Product",
                style = MaterialTheme.typography.headlineMedium
            )

            FormField("Product Name *", name, { name = it })
            Row(horizontalArrangement = Arrangement.spacedBy(Sp.md)) {
                FormField("Price *", price, { price = it }, Modifier.weight(1f), KeyboardType.Decimal, prefix = "$")
                FormField("Cost (COGS)", cost, { cost = it }, Modifier.weight(1f), KeyboardType.Decimal, prefix = "$")
            }

            margin?.let {
                Surface(color = PulseColors.EmeraldGlow, shape = RoundedCornerShape(Rd.md)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(Sp.md),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Gross margin", color = PulseColors.Emerald400,
                            style = MaterialTheme.typography.labelMedium)
                        Text("$it%  ·  \$${String.format("%.2f", priceVal - costVal)} profit",
                            color = PulseColors.Emerald400, style = MaterialTheme.typography.labelLarge,
                            fontFamily = FontFamily.Monospace)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(Sp.md)) {
                FormField("SKU", sku, { sku = it }, Modifier.weight(1f))
                FormField("Barcode", barcode, { barcode = it }, Modifier.weight(1f))
            }

            if (categories.isNotEmpty()) {
                Column {
                    Text("Category", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(Sp.xs))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(Sp.sm)) {
                        items(categories) { cat ->
                            val sel = cat.id == catId
                            FilterChip(
                                selected = sel,
                                onClick  = { catId = cat.id },
                                label    = { Text("${cat.iconEmoji} ${cat.name}") },
                                colors   = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(cat.colorHex).copy(0.2f),
                                    selectedLabelColor     = Color(cat.colorHex)
                                )
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(Sp.md)) {
                FormField("Stock Qty", stock, { stock = it }, Modifier.weight(1f), KeyboardType.Number)
                FormField("Low Stock Alert", alert, { alert = it }, Modifier.weight(1f), KeyboardType.Number)
            }

            Button(
                onClick  = {
                    onSave(ProductDraft(
                        name           = name.trim(),
                        price          = priceVal,
                        cost           = costVal,
                        sku            = sku.trim(),
                        barcode        = barcode.trim(),
                        categoryId     = catId,
                        stock          = stock.toIntOrNull() ?: 0,
                        alertThreshold = alert.toIntOrNull() ?: 5
                    ))
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape    = RoundedCornerShape(Rd.lg),
                enabled  = name.isNotBlank() && priceVal > 0,
                colors   = ButtonDefaults.buttonColors(containerColor = PulseColors.Indigo500)
            ) {
                Icon(Icons.Default.Save, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Sp.sm))
                Text("Save Product", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun FormField(
    label   : String,
    value   : String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboard: KeyboardType = KeyboardType.Text,
    prefix  : String? = null
) {
    OutlinedTextField(
        value           = value,
        onValueChange   = onChange,
        modifier        = modifier.fillMaxWidth(),
        label           = { Text(label) },
        prefix          = prefix?.let { { Text(it) } },
        singleLine      = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        shape           = RoundedCornerShape(Rd.md),
        colors          = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PulseColors.Indigo500
        )
    )
}
