package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import android.os.CancellationSignal
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.example.security.BiometricHelper
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CreamText
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MidnightGlass
import com.example.ui.theme.MistText
import com.example.ui.theme.SagePrimary
import com.example.ui.theme.WarmCare

@Composable
fun PinLockScreen(
    statusMessage: String? = null,
    biometricEnabled: Boolean = false,
    onBiometricUnlock: () -> Unit = {},
    onVerifyPin: suspend (String) -> Boolean
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var entered by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf(false) }
    var bioError by remember { mutableStateOf<String?>(null) }
    var verifying by remember { mutableStateOf(false) }
    var activePrompt by remember { mutableStateOf<CancellationSignal?>(null) }
    val canUseBiometric = remember(context, biometricEnabled) {
        biometricEnabled && BiometricHelper.canAuthenticateBiometric(context)
    }
    val shakeX = remember { Animatable(0f) }

    fun triggerBiometric() {
        if (!canUseBiometric) return
        bioError = null
        activePrompt?.cancel()
        activePrompt = BiometricHelper.showPrompt(
            context = context,
            onSuccess = {
                activePrompt = null
                onBiometricUnlock()
            },
            onError = { message ->
                activePrompt = null
                bioError = message
            }
        )
    }

    LaunchedEffect(canUseBiometric) {
        if (canUseBiometric) {
            triggerBiometric()
        }
    }

    DisposableEffect(Unit) {
        onDispose { activePrompt?.cancel() }
    }

    fun pushDigit(digit: String) {
        if (verifying || entered.length >= 4) return
        errorMsg = false
        val next = entered + digit
        entered = next
        if (next.length == 4) {
            verifying = true
            scope.launch {
                val ok = onVerifyPin(next)
                if (!ok) {
                    errorMsg = true
                    RemansoHaptics.compassTick(context, true)
                    entered = ""
                    listOf(-14f, 12f, -8f, 4f, 0f).forEach { target ->
                        shakeX.animateTo(target, tween(durationMillis = 52))
                    }
                }
                verifying = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            AmberAccent.copy(alpha = 0.22f),
                            AmberAccent.copy(alpha = 0.05f),
                            Color.Transparent
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            SanctuaryArchLockGlyph(
                color = CreamText,
                accent = AmberAccent,
                modifier = Modifier.semantics {
                    contentDescription = "Espacio cerrado"
                }
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Remanso",
            style = MaterialTheme.typography.displaySmall,
            color = CreamText
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Tu espacio está cerrado",
            style = MaterialTheme.typography.bodyMedium,
            color = MistText
        )
        Spacer(modifier = Modifier.height(26.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .graphicsLayer { translationX = shakeX.value }
                .semantics {
                    contentDescription = "PIN: ${entered.length} de 4 dígitos"
                }
        ) {
            repeat(4) { idx ->
                val filled = idx < entered.length
                val dotScale by animateFloatAsState(
                    targetValue = if (filled) 1.12f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                    label = "pin_dot_scale_$idx"
                )
                val dotColor by animateColorAsState(
                    targetValue = if (filled) SagePrimary else MidnightGlass,
                    label = "pin_dot_color_$idx"
                )
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .graphicsLayer {
                            scaleX = dotScale
                            scaleY = dotScale
                        }
                        .clip(CircleShape)
                        .background(dotColor)
                        .border(1.dp, if (filled) SagePrimary else MistText.copy(alpha = 0.45f), CircleShape)
                )
            }
        }

        AnimatedVisibility(visible = errorMsg || !statusMessage.isNullOrBlank() || !bioError.isNullOrBlank()) {
            Text(
                text = bioError ?: statusMessage ?: "No coincidió, inténtalo despacio.",
                style = MaterialTheme.typography.bodySmall,
                color = WarmCare,
                modifier = Modifier.padding(top = 12.dp)
            )
        }

            Spacer(modifier = Modifier.height(34.dp))

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("", "0", "del")
            )
            Column(
                modifier = Modifier.widthIn(max = 280.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                rows.forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        row.forEach { key ->
                            when (key) {
                                "" -> if (canUseBiometric) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .clickable { triggerBiometric() }
                                            .testTag("pin_biometric_btn"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Fingerprint,
                                            contentDescription = "Abrir con huella o rostro",
                                            tint = SagePrimary.copy(alpha = 0.92f),
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.size(64.dp))
                                }
                                "del" -> Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            errorMsg = false
                                            entered = entered.dropLast(1)
                                        }
                                        .testTag("pin_backspace"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                        contentDescription = "Borrar dígito",
                                        tint = MistText,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                else -> {
                                    val interactionSource = remember(key) { MutableInteractionSource() }
                                    val pressed by interactionSource.collectIsPressedAsState()
                                    val keyScale by animateFloatAsState(
                                        targetValue = if (pressed) 0.93f else 1f,
                                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                                        label = "pin_key_scale_$key"
                                    )
                                    val keyBorder by animateColorAsState(
                                        targetValue = if (pressed) AmberAccent.copy(alpha = 0.62f) else MistText.copy(alpha = 0.16f),
                                        label = "pin_key_border_$key"
                                    )
                                    val keyBg by animateColorAsState(
                                        targetValue = if (pressed) AmberAccent.copy(alpha = 0.16f) else MidnightGlass.copy(alpha = 0.24f),
                                        label = "pin_key_bg_$key"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(68.dp)
                                            .graphicsLayer {
                                                scaleX = keyScale
                                                scaleY = keyScale
                                            }
                                            .clip(CircleShape)
                                            .background(keyBg)
                                            .border(0.75.dp, keyBorder, CircleShape)
                                            .clickable(
                                                interactionSource = interactionSource,
                                                indication = null
                                            ) { pushDigit(key) }
                                            .testTag("pin_key_$key"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = key,
                                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = LoraFontFamily),
                                            color = CreamText.copy(alpha = 0.94f)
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
