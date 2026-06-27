package com.pospulse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.pospulse.app.navigation.PosPulseNavHost
import com.pospulse.core.ui.theme.*
import com.pospulse.feature.staff.StaffPinScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val appViewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val state by appViewModel.state.collectAsStateWithLifecycle()

            PosPulseTheme {
                val windowSizeClass = WindowSizeClass.compute(
                    dpWidth  = resources.configuration.screenWidthDp.toFloat(),
                    dpHeight = resources.configuration.screenHeightDp.toFloat()
                )

                when (val auth = state.authState) {
                    // ── Locked → show PIN screen ────────────────────────────
                    is AuthState.Locked -> {
                        StaffPinScreen(
                            staffList       = state.staffList,
                            onAuthenticated = { appViewModel.authenticate(it) },
                            onVerifyPin     = { id, pin -> appViewModel.verifyPin(id, pin) }
                        )
                    }

                    // ── Authenticated → show main app ───────────────────────
                    is AuthState.Authenticated -> {
                        Scaffold(
                            topBar = {
                                Surface(shadowElevation = 1.dp) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .statusBarsPadding()
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment     = Alignment.CenterVertically
                                    ) {
                                        // App name
                                        Text(
                                            text  = "PosPulse",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = PulseColors.Indigo400
                                        )

                                        // Staff pill + lock
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(Sp.sm)
                                        ) {
                                            Surface(
                                                shape = MaterialTheme.shapes.small,
                                                color = MaterialTheme.colorScheme.surfaceVariant
                                            ) {
                                                Text(
                                                    text     = "${auth.staff.name} · ${auth.staff.role}",
                                                    style    = MaterialTheme.typography.labelMedium,
                                                    modifier = Modifier.padding(
                                                        horizontal = 10.dp,
                                                        vertical   = 4.dp
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { appViewModel.lock() }) {
                                                Icon(
                                                    Icons.Default.Lock,
                                                    contentDescription = "Lock register",
                                                    tint = PulseColors.Rose400
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Box(modifier = Modifier.padding(innerPadding)) {
                                PosPulseNavHost(
                                    windowSizeClass = windowSizeClass,
                                    currentStaff    = auth.staff,
                                    lowStockCount   = state.lowStockCount
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
