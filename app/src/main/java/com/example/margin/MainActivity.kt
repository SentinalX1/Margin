package com.example.margin

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.margin.domain.model.UserPreferences
import com.example.margin.domain.security.BiometricCapability
import com.example.margin.domain.security.BiometricHelper
import com.example.margin.ui.components.NamePromptDialog
import com.example.margin.ui.navigation.MarginAppRoot
import com.example.margin.ui.security.AppLockOverlay
import com.example.margin.ui.security.FirstLaunchLockPromptDialog
import com.example.margin.ui.security.PinSetupDialog
import com.example.margin.ui.theme.MarginTheme
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as MarginApplication).container

        setContent {
            val prefs by container.preferencesRepository.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = null)
            val resolvedPrefs = prefs ?: UserPreferences()
            val scope = rememberCoroutineScope()

            var isUnlocked by rememberSaveable { mutableStateOf(false) }
            var lastBackgroundMs by rememberSaveable { mutableLongStateOf(0L) }
            var showFirstLaunchPinSetup by remember { mutableStateOf(false) }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner, resolvedPrefs.appLockEnabled) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> {
                            if (resolvedPrefs.appLockEnabled) {
                                lastBackgroundMs = System.currentTimeMillis()
                            }
                        }
                        Lifecycle.Event.ON_START -> {
                            if (resolvedPrefs.appLockEnabled && lastBackgroundMs > 0L) {
                                val elapsed = System.currentTimeMillis() - lastBackgroundMs
                                if (elapsed > 5_000L) {
                                    isUnlocked = false
                                }
                                lastBackgroundMs = 0L
                            }
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            LaunchedEffect(prefs?.appLockEnabled) {
                if (prefs != null && !prefs!!.appLockEnabled) {
                    isUnlocked = true
                }
            }

            MarginTheme(themeMode = resolvedPrefs.themeMode) {
                val loadedPrefs = prefs
                if (loadedPrefs != null && loadedPrefs.appLockEnabled && !isUnlocked) {
                    AppLockOverlay(
                        biometricEnabled = loadedPrefs.biometricUnlockEnabled,
                        hasPinSet = loadedPrefs.hasPinSet,
                        storedPinHash = loadedPrefs.pinHash,
                        onUnlocked = { isUnlocked = true },
                    )
                } else {
                    MarginAppRoot(container = container)

                    val showNameOnboarding = loadedPrefs != null &&
                        !loadedPrefs.namePromptDismissed &&
                        loadedPrefs.userName.isBlank()

                    if (showNameOnboarding) {
                        NamePromptDialog(
                            initialName = "",
                            isOnboarding = true,
                            onDismiss = {
                                scope.launch { container.preferencesRepository.dismissNamePrompt() }
                            },
                            onSave = { name ->
                                scope.launch { container.preferencesRepository.setUserName(name) }
                            },
                        )
                    } else if (loadedPrefs != null && !loadedPrefs.lockPromptDismissed && !loadedPrefs.appLockEnabled) {
                        val capability = remember { BiometricHelper.checkCapability(this@MainActivity) }
                        FirstLaunchLockPromptDialog(
                            capability = capability,
                            onUseBiometrics = {
                                BiometricHelper.authenticate(
                                    activity = this@MainActivity,
                                    title = "Enable Fingerprint Unlock",
                                    subtitle = "Confirm your fingerprint to protect Margin",
                                    onSuccess = {
                                        scope.launch {
                                            container.preferencesRepository.enableBiometricOnlyLock()
                                            isUnlocked = true
                                        }
                                    },
                                    onError = {
                                        // If biometric enrollment/prompt fails, fall back cleanly to 4-digit PIN
                                        showFirstLaunchPinSetup = true
                                    },
                                )
                            },
                            onUsePin = {
                                showFirstLaunchPinSetup = true
                            },
                            onDismiss = {
                                scope.launch { container.preferencesRepository.dismissLockPrompt() }
                            },
                        )
                    }

                    if (showFirstLaunchPinSetup) {
                        val capability = remember { BiometricHelper.checkCapability(this@MainActivity) }
                        PinSetupDialog(
                            onDismiss = { showFirstLaunchPinSetup = false },
                            onPinConfirmed = { pinHash ->
                                scope.launch {
                                    container.preferencesRepository.enablePinLock(
                                        pinHash = pinHash,
                                        enableBiometrics = capability == BiometricCapability.AVAILABLE,
                                    )
                                    isUnlocked = true
                                    showFirstLaunchPinSetup = false
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
