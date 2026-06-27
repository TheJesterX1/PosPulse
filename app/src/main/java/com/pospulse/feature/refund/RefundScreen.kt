package com.pospulse.feature.refund

import androidx.compose.animation.animateItem
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pospulse.core.domain.model.SaleRecord
import com.pospulse.core.ui.theme.*
import java.time.format.DateTimeFormatter

@Composable
fun RefundScreen(viewModel: RefundViewModel = hiltViewModel()) {
    val state    by viewModel.state.collectAsStateWithLifecycle()
    var selected by remember { mutableStateOf<SaleRecord?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val dtFmt    = DateTimeFormatter.ofPattern("MMM d, HH:mm")

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {

            // Header + search
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(Sp.lg),
                verticalArrangement = Arrangement.spacedBy(Sp.md)
            ) {
                Text("Refunds & Voids", style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(
                    value         = state.search,
                    onValueChange = viewModel::search,
                    modifier      = Modifier.fillMaxWidth(),
                    placeholder   = { Text("Search by receipt # or item name…") },
                    leadingIcon   = { Icon(Icons.Default.Search, null) },
                    trailingIcon  = if (state.search.isNotEmpty()) {
                        { IconButton(onClick = { viewModel.search("") }) {
                            Icon(Icons.Default.Close, null)
                        }}
                    } else null,
                    singleLine    = true,
                    shape         = RoundedCornerShape(Rd.full),
                    colors        = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PulseColors.Indigo500
                    )
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(0.3f))

            if (state.isLoading) {
                Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = PulseColors.Indigo500)
                }
            } else {
                LazyColumn(
                    contentPadding      = PaddingValues(Sp.lg),
                    verticalArrangement = Arrangement.spacedBy(Sp.sm)
                ) {
                    items(state.filtered, key = { it.id }) { sale ->
                        val isSel = selected?.id == sale.id

                        Surface(
                            onClick  = { selected = if (isSel) null else sale },
                            shape    = RoundedCornerShape(Rd.lg),
                            color    = if (isSel) PulseColors.IndigoBg
                                       else MaterialTheme.colorScheme.surfaceVariant,
                            border   = if (isSel)
                                BorderStroke(1.dp, PulseColors.Indigo500.copy(0.5f))
                                else null,
                            modifier = Modifier.fillMaxWidth().animateItem()
                        ) {
                            Column(
                                modifier            = Modifier.padding(Sp.md),
                                verticalArrangement = Arrangement.spacedBy(Sp.xs)
                            ) {
                                // Top row
                                Row(
                                    modifier              = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment     = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(Sp.sm),
                                        verticalAlignment     = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "#${String.format("%04d", sale.id)}",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        StatusChip(sale.status)
                                    }
                                    Text(
                                        "\$${String.format("%.2f", sale.total)}",
                                        style      = MaterialTheme.typography.titleLarge,
                                        color      = when (sale.status) {
                                            "VOIDED"             -> PulseColors.Rose400
                                            "FULLY_REFUNDED"     -> PulseColors.Rose400
                                            "PARTIALLY_REFUNDED" -> PulseColors.Amber400
                                            else                 -> PulseColors.Indigo400
                                        },
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                // Date + staff
                                Text(
                                    "${sale.timestamp.format(dtFmt)}" +
                                    (sale.staffName?.let { " · $it" } ?: "") +
                                    " · ${sale.paymentType}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                // Items summary
                                Text(
                                    sale.items.joinToString(", ") {
                                        "${it.productName}×${it.quantity}"
                                    },
                                    style    = MaterialTheme.typography.bodySmall,
                                    color    = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                // Action buttons when selected
                                if (isSel && sale.status == "COMPLETED") {
                                    Spacer(Modifier.height(Sp.sm))
                                    Row(horizontalArrangement = Arrangement.spacedBy(Sp.sm)) {
                                        OutlinedButton(
                                            onClick  = {
                                                viewModel.voidSale(sale.id)
                                                selected = null
                                            },
                                            modifier = Modifier.weight(1f),
                                            colors   = ButtonDefaults.outlinedButtonColors(
                                                contentColor = PulseColors.Rose400
                                            ),
                                            border   = BorderStroke(1.dp, PulseColors.Rose400.copy(0.4f))
                                        ) {
                                            Icon(Icons.Default.Cancel, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(Sp.xs))
                                            Text("Void Sale")
                                        }
                                        Button(
                                            onClick  = {
                                                viewModel.processRefund(sale.id)
                                                selected = null
                                            },
                                            modifier = Modifier.weight(1f),
                                            colors   = ButtonDefaults.buttonColors(
                                                containerColor = PulseColors.Rose500
                                            )
                                        ) {
                                            Icon(Icons.Default.AssignmentReturn, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(Sp.xs))
                                            Text("Full Refund")
                                        }
                                    }
                                    Text(
                                        "Stock will be restored automatically",
                                        style  = MaterialTheme.typography.labelSmall,
                                        color  = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (state.filtered.isEmpty()) {
                        item {
                            Box(
                                modifier         = Modifier.fillParentMaxWidth().padding(Sp.xxxl),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("↩️", fontSize = 48.sp)
                                    Spacer(Modifier.height(Sp.md))
                                    Text(
                                        "No sales found",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

@Composable
private fun StatusChip(status: String) {
    val (label, color, bg) = when (status) {
        "COMPLETED"          -> Triple("Completed",        PulseColors.Emerald400, PulseColors.EmeraldGlow)
        "VOIDED"             -> Triple("Voided",           PulseColors.Rose400,    PulseColors.RoseGlow)
        "FULLY_REFUNDED"     -> Triple("Refunded",         PulseColors.Rose400,    PulseColors.RoseGlow)
        "PARTIALLY_REFUNDED" -> Triple("Part. Refunded",   PulseColors.Amber400,   PulseColors.AmberGlow)
        else                 -> Triple(status,             PulseColors.TextMuted,  MaterialTheme.colorScheme.surfaceVariant)
    }
    Surface(shape = RoundedCornerShape(Rd.full), color = bg) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = Sp.sm, vertical = 2.dp),
            style    = MaterialTheme.typography.labelSmall,
            color    = color
        )
    }
}
