package com.pospulse.feature.staff

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.*
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.*
import com.pospulse.core.domain.model.StaffMember
import com.pospulse.core.ui.components.AmbientBackground
import com.pospulse.core.ui.theme.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun StaffPinScreen(
    staffList      : List<StaffMember>,
    onAuthenticated: (StaffMember) -> Unit,
    onVerifyPin    : suspend (Long, String) -> Boolean
) {
    var selected  by remember { mutableStateOf<StaffMember?>(null) }
    var pin       by remember { mutableStateOf("") }
    var shaking   by remember { mutableStateOf(false) }
    val haptic    = LocalHapticFeedback.current
    val shakeX    by animateFloatAsState(
        targetValue    = if (shaking) 1f else 0f,
        animationSpec  = spring(Spring.DampingRatioHighBouncy),
        label          = "shake"
    )

    fun tryPin(next: String) {
        if (next.length < 4) return
        val staff = selected ?: return
        CoroutineScope(Dispatchers.Main).launch {
            val ok = onVerifyPin(staff.id, next)
            if (ok) {
                onAuthenticated(staff)
            } else if (next.length >= 6) {
                shaking = true
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                delay(500)
                pin = ""
                shaking = false
            }
        }
    }

    fun onDigit(d: String) {
        if (pin.length >= 6) return
        val next = pin + d
        pin = next
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        tryPin(next)
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AmbientBackground(Modifier.fillMaxSize())

        Column(
            modifier            = Modifier.widthIn(max = 380.dp).padding(Sp.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Sp.xl)
        ) {
            Text("🛒", fontSize = 52.sp)
            Text(
                "PosPulse",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )

            AnimatedContent(targetState = selected, label = "pinContent") { staff ->
                if (staff == null) {
                    // Staff selector
                    Column(verticalArrangement = Arrangement.spacedBy(Sp.sm)) {
                        Text(
                            "Who's working today?",
                            style    = MaterialTheme.typography.titleMedium,
                            color    = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                        if (staffList.isEmpty()) {
                            Box(
                                modifier         = Modifier.fillMaxWidth().padding(Sp.xxxl),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = PulseColors.Indigo500)
                            }
                        } else {
                            staffList.forEach { s ->
                                Surface(
                                    onClick  = { selected = s; pin = "" },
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
                                                .clip(CircleShape)
                                                .background(Color(s.avatarColor).copy(0.25f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                s.name.first().toString(),
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = Color(s.avatarColor)
                                            )
                                        }
                                        Column {
                                            Text(s.name, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                s.role,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // PIN entry
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Sp.xl)
                    ) {
                        Text("Hi, ${staff.name} 👋", style = MaterialTheme.typography.headlineSmall)

                        // PIN dots
                        Row(
                            modifier              = Modifier.offset(x = (shakeX * 10).dp),
                            horizontalArrangement = Arrangement.spacedBy(Sp.md)
                        ) {
                            repeat(6) { idx ->
                                Box(
                                    Modifier
                                        .size(13.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                idx < pin.length -> if (shaking) PulseColors.Rose500 else PulseColors.Indigo500
                                                else -> MaterialTheme.colorScheme.outline
                                            }
                                        )
                                )
                            }
                        }

                        // Numpad
                        Column(verticalArrangement = Arrangement.spacedBy(Sp.sm)) {
                            listOf(
                                listOf("1","2","3"),
                                listOf("4","5","6"),
                                listOf("7","8","9"),
                                listOf("","0","⌫")
                            ).forEach { row ->
                                Row(
                                    modifier              = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Sp.sm)
                                ) {
                                    row.forEach { key ->
                                        if (key.isEmpty()) {
                                            Spacer(Modifier.weight(1f))
                                        } else {
                                            FilledTonalButton(
                                                onClick  = {
                                                    if (key == "⌫") { pin = pin.dropLast(1) }
                                                    else onDigit(key)
                                                },
                                                modifier = Modifier.weight(1f).height(58.dp),
                                                shape    = RoundedCornerShape(Rd.lg)
                                            ) {
                                                if (key == "⌫") {
                                                    Icon(Icons.Default.Backspace, null, modifier = Modifier.size(20.dp))
                                                } else {
                                                    Text(key, style = MaterialTheme.typography.headlineSmall)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        TextButton(onClick = { selected = null; pin = "" }) {
                            Text("← Switch profile")
                        }
                    }
                }
            }
        }
    }
}
