package com.pospulse.feature.settings

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pospulse.core.domain.model.StaffMember
import com.pospulse.core.ui.theme.*

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val state   by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var tab     by remember { mutableIntStateOf(0) }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(Sp.lg)
            ) {
                Text("Settings", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(Sp.md))
                TabRow(
                    selectedTabIndex = tab,
                    containerColor   = Color.Transparent,
                    contentColor     = PulseColors.Indigo400
                ) {
                    listOf("🏪 Store", "👥 Staff", "🧾 Receipt").forEachIndexed { i, label ->
                        Tab(
                            selected = tab == i,
                            onClick  = { tab = i },
                            text     = { Text(label, style = MaterialTheme.typography.labelLarge) }
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(Sp.lg)
            ) {
                when (tab) {
                    0 -> StoreTab(state, viewModel::saveStore)
                    1 -> StaffTab(state, viewModel::addStaff, viewModel::deactivateStaff)
                    2 -> ReceiptTab(state, viewModel::saveStore)
                }
            }
        }
    }
}

// ─── Store tab ────────────────────────────────────────────────────────────────

@Composable
private fun StoreTab(
    state  : SettingsUiState,
    onSave : (String, String, String, Double, String) -> Unit
) {
    var name    by remember(state.storeName)    { mutableStateOf(state.storeName) }
    var currency by remember(state.currency)   { mutableStateOf(state.currency) }
    var symbol  by remember(state.symbol)       { mutableStateOf(state.symbol) }
    var taxStr  by remember(state.taxRates)     {
        mutableStateOf(
            ((state.taxRates.firstOrNull()?.rate ?: 0.10) * 100).toInt().toString()
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(Sp.lg)) {
        Surface(shape = RoundedCornerShape(Rd.xl), color = MaterialTheme.colorScheme.surfaceVariant) {
            Column(Modifier.padding(Sp.lg), verticalArrangement = Arrangement.spacedBy(Sp.md)) {
                Text("Store Identity", style = MaterialTheme.typography.titleLarge)

                SettingsField("Store Name", name, { name = it },
                    leadingIcon = { Icon(Icons.Default.Store, null, Modifier.size(20.dp)) })

                Row(horizontalArrangement = Arrangement.spacedBy(Sp.md)) {
                    SettingsField(
                        "Currency Code",
                        currency,
                        { currency = it.uppercase() },
                        modifier = Modifier.weight(1f)
                    )
                    SettingsField(
                        "Symbol",
                        symbol,
                        { symbol = it },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Sp.sm)
                ) {
                    OutlinedTextField(
                        value           = taxStr,
                        onValueChange   = { taxStr = it },
                        modifier        = Modifier.width(90.dp),
                        label           = { Text("Tax %") },
                        singleLine      = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape           = RoundedCornerShape(Rd.md),
                        colors          = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PulseColors.Indigo500
                        )
                    )
                    Text(
                        "% applied to all sales",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Button(
            onClick  = {
                onSave(
                    name.trim(),
                    currency.trim(),
                    symbol.trim(),
                    (taxStr.toDoubleOrNull() ?: 10.0) / 100.0,
                    state.receiptFooter
                )
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape    = RoundedCornerShape(Rd.lg),
            colors   = ButtonDefaults.buttonColors(containerColor = PulseColors.Indigo500)
        ) {
            Icon(Icons.Default.Save, null, Modifier.size(18.dp))
            Spacer(Modifier.width(Sp.sm))
            Text("Save Settings", style = MaterialTheme.typography.labelLarge)
        }
    }
}

// ─── Staff tab ────────────────────────────────────────────────────────────────

@Composable
private fun StaffTab(
    state       : SettingsUiState,
    onAdd       : (String, String, String) -> Unit,
    onDeactivate: (Long) -> Unit
) {
    var newName  by remember { mutableStateOf("") }
    var newRole  by remember { mutableStateOf("Cashier") }
    var newPin   by remember { mutableStateOf("") }
    var pinConf  by remember { mutableStateOf("") }
    var pinVis   by remember { mutableStateOf(false) }

    val pinMismatch = newPin.isNotEmpty() && pinConf.isNotEmpty() && newPin != pinConf

    Column(verticalArrangement = Arrangement.spacedBy(Sp.md)) {
        // Existing staff
        if (state.staff.isEmpty() && !state.isLoading) {
            Box(
                modifier         = Modifier.fillMaxWidth().padding(Sp.xl),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No staff members yet. Add one below.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        state.staff.forEach { s -> StaffCard(s, onDeactivate) }

        // Add form
        Surface(shape = RoundedCornerShape(Rd.xl), color = MaterialTheme.colorScheme.surfaceVariant) {
            Column(
                modifier            = Modifier.padding(Sp.lg),
                verticalArrangement = Arrangement.spacedBy(Sp.md)
            ) {
                Text("Add Staff Member", style = MaterialTheme.typography.titleLarge)

                SettingsField(
                    "Full Name", newName, { newName = it },
                    leadingIcon = { Icon(Icons.Default.Person, null, Modifier.size(20.dp)) }
                )

                // Role
                Row(horizontalArrangement = Arrangement.spacedBy(Sp.sm)) {
                    listOf("Cashier", "Manager").forEach { r ->
                        FilterChip(
                            selected = newRole == r,
                            onClick  = { newRole = r },
                            label    = { Text(r) },
                            colors   = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PulseColors.Indigo500,
                                selectedLabelColor     = Color.White
                            )
                        )
                    }
                }

                // PIN
                OutlinedTextField(
                    value           = newPin,
                    onValueChange   = { if (it.length <= 6 && it.all(Char::isDigit)) newPin = it },
                    modifier        = Modifier.fillMaxWidth(),
                    label           = { Text("PIN (4–6 digits)") },
                    singleLine      = true,
                    visualTransformation = if (pinVis) VisualTransformation.None
                                          else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    trailingIcon    = {
                        IconButton(onClick = { pinVis = !pinVis }) {
                            Icon(
                                if (pinVis) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                null
                            )
                        }
                    },
                    shape  = RoundedCornerShape(Rd.md),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PulseColors.Indigo500)
                )
                OutlinedTextField(
                    value           = pinConf,
                    onValueChange   = { if (it.length <= 6 && it.all(Char::isDigit)) pinConf = it },
                    modifier        = Modifier.fillMaxWidth(),
                    label           = { Text("Confirm PIN") },
                    singleLine      = true,
                    isError         = pinMismatch,
                    supportingText  = if (pinMismatch) {
                        { Text("PINs don't match", color = PulseColors.Rose400) }
                    } else null,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape           = RoundedCornerShape(Rd.md),
                    colors          = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PulseColors.Indigo500,
                        errorBorderColor   = PulseColors.Rose400
                    )
                )

                Button(
                    onClick  = {
                        onAdd(newName.trim(), newRole, newPin)
                        newName = ""; newPin = ""; pinConf = ""
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    enabled  = newName.isNotBlank() && newPin.length >= 4 && !pinMismatch,
                    shape    = RoundedCornerShape(Rd.lg),
                    colors   = ButtonDefaults.buttonColors(containerColor = PulseColors.Indigo500)
                ) {
                    Icon(Icons.Default.PersonAdd, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(Sp.sm))
                    Text("Add Staff Member")
                }
            }
        }
    }
}

@Composable
private fun StaffCard(staff: StaffMember, onDeactivate: (Long) -> Unit) {
    Surface(
        shape    = RoundedCornerShape(Rd.xl),
        color    = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier              = Modifier.padding(Sp.lg),
            horizontalArrangement = Arrangement.spacedBy(Sp.lg),
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Box(
                modifier         = Modifier
                    .size(50.dp)
                    .then(Modifier.background(Color(staff.avatarColor).copy(0.25f),
                        CircleShape)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    staff.name.first().toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color(staff.avatarColor)
                )
            }
            Column(Modifier.weight(1f)) {
                Text(staff.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    staff.role,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(Rd.full),
                color = if (staff.role == "Manager") PulseColors.IndigoGlow else PulseColors.EmeraldGlow
            ) {
                Text(
                    staff.role,
                    modifier = Modifier.padding(horizontal = Sp.sm, vertical = 3.dp),
                    style    = MaterialTheme.typography.labelSmall,
                    color    = if (staff.role == "Manager") PulseColors.Indigo400 else PulseColors.Emerald400
                )
            }
            IconButton(onClick = { onDeactivate(staff.id) }) {
                Icon(Icons.Default.PersonOff, null, tint = PulseColors.Rose400, modifier = Modifier.size(20.dp))
            }
        }
    }
}

// ─── Receipt tab ──────────────────────────────────────────────────────────────

@Composable
private fun ReceiptTab(
    state  : SettingsUiState,
    onSave : (String, String, String, Double, String) -> Unit
) {
    var footer by remember(state.receiptFooter) { mutableStateOf(state.receiptFooter) }
    val taxRate = state.taxRates.firstOrNull()?.rate ?: 0.10

    Column(verticalArrangement = Arrangement.spacedBy(Sp.lg)) {
        Surface(shape = RoundedCornerShape(Rd.xl), color = MaterialTheme.colorScheme.surfaceVariant) {
            Column(Modifier.padding(Sp.lg), verticalArrangement = Arrangement.spacedBy(Sp.md)) {
                Text("Receipt Footer", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value         = footer,
                    onValueChange = { footer = it },
                    modifier      = Modifier.fillMaxWidth(),
                    label         = { Text("Footer message") },
                    minLines      = 2,
                    maxLines      = 4,
                    shape         = RoundedCornerShape(Rd.md),
                    colors        = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PulseColors.Indigo500
                    )
                )
            }
        }

        // Receipt preview
        Text("Preview", style = MaterialTheme.typography.titleMedium)
        Surface(shape = RoundedCornerShape(Rd.xl), color = Color.White) {
            Column(
                modifier            = Modifier.padding(Sp.xl).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val monoStyle = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    color      = Color.DarkGray
                )
                Text(state.storeName,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                    color = Color.Black)
                Text("Powered by PosPulse",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = Color.Gray)
                Text("- - - - - - - - - - - - - - -", style = monoStyle, color = Color.LightGray)
                ReceiptLine("2× Espresso",    "\$7.00",  monoStyle)
                ReceiptLine("1× Croissant",   "\$3.50",  monoStyle)
                Text("- - - - - - - - - - - - - - -", style = monoStyle, color = Color.LightGray)
                ReceiptLine("Subtotal",       "\$10.50", monoStyle)
                ReceiptLine("Tax (${(taxRate*100).toInt()}%)",
                    "\$${String.format("%.2f", 10.50 * taxRate)}", monoStyle)
                Text("- - - - - - - - - - - - - - -", style = monoStyle, color = Color.LightGray)
                ReceiptLine("TOTAL",
                    "\$${String.format("%.2f", 10.50 * (1 + taxRate))}",
                    MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace, color = Color.Black))
                Text("- - - - - - - - - - - - - - -", style = monoStyle, color = Color.LightGray)
                Text(footer, style = monoStyle, textAlign = TextAlign.Center, color = Color.Gray)
            }
        }

        Button(
            onClick  = {
                onSave(state.storeName, state.currency, state.symbol, taxRate, footer)
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape    = RoundedCornerShape(Rd.lg),
            colors   = ButtonDefaults.buttonColors(containerColor = PulseColors.Indigo500)
        ) {
            Icon(Icons.Default.Save, null, Modifier.size(18.dp))
            Spacer(Modifier.width(Sp.sm))
            Text("Save Receipt Settings")
        }
    }
}

@Composable
private fun ReceiptLine(label: String, value: String, style: androidx.compose.ui.text.TextStyle) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        Text(label, style = style)
        Text(value, style = style)
    }
}

// ─── Shared field component ───────────────────────────────────────────────────

@Composable
private fun SettingsField(
    label       : String,
    value       : String,
    onChange    : (String) -> Unit,
    modifier    : Modifier = Modifier,
    leadingIcon : (@Composable () -> Unit)? = null
) {
    OutlinedTextField(
        value         = value,
        onValueChange = onChange,
        modifier      = modifier.fillMaxWidth(),
        label         = { Text(label) },
        singleLine    = true,
        leadingIcon   = leadingIcon,
        shape         = RoundedCornerShape(Rd.md),
        colors        = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PulseColors.Indigo500
        )
    )
}
