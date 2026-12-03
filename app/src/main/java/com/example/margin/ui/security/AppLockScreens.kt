package com.example.margin.ui.security

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.margin.domain.security.BiometricCapability
import com.example.margin.domain.security.BiometricHelper
import com.example.margin.domain.security.PinHasher
import com.example.margin.ui.theme.MarginThemeTokens
import com.example.margin.ui.theme.tabular

@Composable
fun AppLockOverlay(
    biometricEnabled: Boolean,
    hasPinSet: Boolean,
    storedPinHash: String?,
    onUnlocked: () -> Unit,
) {
    val colors = MarginThemeTokens.colors
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val capability = remember { BiometricHelper.checkCapability(context) }
    val canUseBiometrics = biometricEnabled && capability == BiometricCapability.AVAILABLE && activity != null

    var enteredPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun launchBiometrics() {
        if (activity == null) return
        BiometricHelper.authenticate(
            activity = activity,
            negativeButtonText = if (hasPinSet) "Use PIN" else "Cancel",
            onSuccess = onUnlocked,
            onError = { msg -> errorText = msg },
        )
    }

    LaunchedEffect(canUseBiometrics) {
        if (canUseBiometrics) {
            launchBiometrics()
        }
    }

    fun onDigitPressed(digit: Char) {
        if (enteredPin.length >= 4) return
        errorText = null
        val updated = enteredPin + digit
        enteredPin = updated
        if (updated.length == 4) {
            if (PinHasher.verifyPin(updated, storedPinHash)) {
                onUnlocked()
            } else {
                errorText = "Incorrect PIN. Try again."
                enteredPin = ""
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(top = 24.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colors.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (canUseBiometrics && !hasPinSet) Icons.Rounded.Fingerprint else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text("Margin", style = MaterialTheme.typography.displayMedium, color = colors.textPrimary)
            Text(
                text = if (hasPinSet) "Enter your 4-digit PIN" else "Unlock with your fingerprint",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )

            if (hasPinSet) {
                Spacer(Modifier.height(14.dp))
                PinDotsIndicator(filledCount = enteredPin.length)
            }

            errorText?.let { err ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.coral,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (hasPinSet) {
                PinPad(
                    onDigit = ::onDigitPressed,
                    onBackspace = {
                        if (enteredPin.isNotEmpty()) {
                            enteredPin = enteredPin.dropLast(1)
                        }
                    },
                    extraAction = if (canUseBiometrics) {
                        {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(colors.primary.copy(alpha = 0.14f))
                                    .clickable { launchBiometrics() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fingerprint,
                                    contentDescription = "Use fingerprint",
                                    tint = colors.primary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                    } else null,
                )
            } else {
                if (canUseBiometrics) {
                    Button(
                        onClick = ::launchBiometrics,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                    ) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Unlock with Fingerprint")
                    }
                } else {
                    // Fallback if biometrics were removed from phone settings with no PIN set
                    Text(
                        text = "Biometrics are no longer enrolled on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.warning,
                        textAlign = TextAlign.Center,
                    )
                    Button(
                        onClick = onUnlocked,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) {
                        Text("Continue to Margin")
                    }
                }
            }
        }
    }
}

@Composable
fun FirstLaunchLockPromptDialog(
    capability: BiometricCapability,
    onUseBiometrics: () -> Unit,
    onUsePin: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MarginThemeTokens.colors
    val hasBiometrics = capability == BiometricCapability.AVAILABLE

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        icon = {
            Icon(
                imageVector = if (hasBiometrics) Icons.Rounded.Fingerprint else Icons.Rounded.Lock,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(32.dp),
            )
        },
        title = {
            Text(
                text = "Protect your financial data",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Text(
                text = if (hasBiometrics) {
                    "Use your phone's fingerprint unlock or set a 4-digit PIN to keep your wallets and expenses private. You can also set this up later in Settings."
                } else {
                    "No fingerprint is enrolled on this device yet. Set a 4-digit PIN to protect your expenses—you can switch to fingerprint later once enrolled in phone Settings."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary,
            )
        },
        confirmButton = {
            if (hasBiometrics) {
                Button(
                    onClick = onUseBiometrics,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                ) {
                    Text("Use Fingerprint")
                }
            } else {
                Button(
                    onClick = onUsePin,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                ) {
                    Text("Set 4-digit PIN")
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onDismiss) {
                    Text("Not now", color = colors.textSecondary)
                }
                if (hasBiometrics) {
                    TextButton(onClick = onUsePin) {
                        Text("Use PIN", color = colors.primary)
                    }
                }
            }
        },
    )
}

@Composable
fun PinSetupDialog(
    title: String = "Set 4-digit PIN",
    onDismiss: () -> Unit,
    onPinConfirmed: (pinHash: String) -> Unit,
) {
    val colors = MarginThemeTokens.colors
    var firstPin by remember { mutableStateOf<String?>(null) }
    var currentInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun onDigit(ch: Char) {
        if (currentInput.length >= 4) return
        errorText = null
        val updated = currentInput + ch
        currentInput = updated
        if (updated.length == 4) {
            val savedFirst = firstPin
            if (savedFirst == null) {
                firstPin = updated
                currentInput = ""
            } else if (savedFirst == updated) {
                onPinConfirmed(PinHasher.hashPin(updated))
            } else {
                errorText = "PINs didn't match. Try again."
                firstPin = null
                currentInput = ""
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text(
                text = if (firstPin == null) title else "Confirm your 4-digit PIN",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                PinDotsIndicator(filledCount = currentInput.length)
                errorText?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.coral)
                }
                PinPad(
                    onDigit = ::onDigit,
                    onBackspace = {
                        if (currentInput.isNotEmpty()) currentInput = currentInput.dropLast(1)
                    },
                    extraAction = null,
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        },
    )
}

@Composable
private fun PinDotsIndicator(filledCount: Int) {
    val colors = MarginThemeTokens.colors
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        repeat(4) { index ->
            val filled = index < filledCount
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(if (filled) colors.primary else colors.surfaceElevated)
                    .border(1.dp, if (filled) colors.primary else colors.divider, CircleShape),
            )
        }
    }
}

@Composable
private fun PinPad(
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    extraAction: (@Composable () -> Unit)?,
) {
    val colors = MarginThemeTokens.colors
    val haptic = LocalHapticFeedback.current
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("EXTRA", "0", "BACK"),
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { key ->
                    when (key) {
                        "EXTRA" -> {
                            Box(modifier = Modifier.weight(1f)) {
                                if (extraAction != null) {
                                    extraAction()
                                } else {
                                    Spacer(Modifier.height(58.dp))
                                }
                            }
                        }
                        "BACK" -> {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(colors.surfaceElevated)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onBackspace()
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "Backspace",
                                    tint = colors.textPrimary,
                                )
                            }
                        }
                        else -> {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(colors.surfaceElevated)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onDigit(key[0])
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.titleLarge.tabular().copy(fontWeight = FontWeight.Medium),
                                    color = colors.textPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
