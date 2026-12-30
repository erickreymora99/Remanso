package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.RuntimeShader
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.RemansoSettings
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CreamText
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MidnightDeep
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MidnightSurfaceHigh
import com.example.ui.theme.MistText
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SagePrimary
import com.example.ui.theme.SubtleOutline
import com.example.ui.theme.WarmCare
import com.example.ui.theme.WarmCareContainer
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Chladni / acoustic chamber ripple AGSL shader (Android 13+).
 * Responds organically to the physiological sigh expansion scalar.
 */
private const val SIGH_RESONANCE_AGSL = """
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iBreath;

    half4 main(float2 fragCoord) {
        float2 uv = (fragCoord - 0.5 * iResolution) / min(iResolution.x, iResolution.y);
        float d = length(uv);
        float angle = atan(uv.y, uv.x);

        // Subtle Chladni-like harmonic modulation (inspired by acoustic spruce soundboards)
        float harmonic = sin(angle * 3.0 + iTime * 0.25) * 0.018 * iBreath;
        float radius = 0.16 + 0.26 * iBreath + harmonic;

        float core = smoothstep(radius + 0.04, radius * 0.35, d);
        float ripple1 = smoothstep(0.024, 0.0, abs(d - (radius + 0.035 + 0.02 * sin(iTime * 0.9))));
        float ripple2 = smoothstep(0.032, 0.0, abs(d - (radius + 0.105)));
        float halo = smoothstep(0.50, 0.08, d) * 0.30 * (0.65 + 0.35 * iBreath);

        float3 sage = float3(0.541, 0.722, 0.627);
        float3 amber = float3(0.886, 0.690, 0.420);
        float3 base = float3(0.055, 0.102, 0.169);

        float3 col = mix(sage, amber, smoothstep(0.32, 0.0, d) * 0.55);
        float alpha = clamp(core * 0.62 + ripple1 * 0.32 + ripple2 * 0.14 + halo, 0.0, 1.0);
        float3 outCol = mix(base, col, alpha);
        return half4(half3(outCol * alpha), half(alpha));
    }
"""

/**
 * Evidence-based Physiological Sigh (suspiro fisiológico):
 * 1. First gentle nasal inhale (~2.5s)
 * 2. Second short top-up nasal inhale (~1.0s)
 * 3. Long, slow unforced exhale (~5.5s)
 * Zero forced 7s breath-hold — safe against air-hunger anxiety.
 * Enhanced with AGSL acoustic resonance shader + VibrationEffect.Composition haptics.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhysiologicalSighSheet(
    settings: RemansoSettings,
    onToggleHaptics: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isRunning by remember { mutableStateOf(true) }
    var phaseLabel by remember { mutableStateOf("Listo cuando quieras") }
    var phaseHint by remember { mutableStateOf("Doble inhalación suave, exhalación larga sin retener.") }
    var completedCycles by remember { mutableIntStateOf(0) }
    var shaderTime by remember { mutableFloatStateOf(0f) }
    val orbScale = remember { Animatable(0.38f) }

    val agslShader = remember(settings.batterySaver) {
        if (!settings.batterySaver && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try { RuntimeShader(SIGH_RESONANCE_AGSL) } catch (_: Exception) { null }
        } else null
    }

    // Drive shader & particle ring time only when actively running (zero idle GPU burn)
    LaunchedEffect(isRunning, settings.batterySaver) {
        if (!isRunning || settings.batterySaver) return@LaunchedEffect
        val startNanos = withFrameNanos { it }
        while (isRunning) {
            withFrameNanos { now ->
                shaderTime = (now - startNanos) / 1_000_000_000f
            }
        }
    }

    LaunchedEffect(isRunning) {
        if (!isRunning) {
            phaseLabel = "En pausa"
            phaseHint = "Puedes retomar o quedarte solo respirando a tu ritmo."
            orbScale.animateTo(0.38f, tween(600, easing = FastOutSlowInEasing))
            return@LaunchedEffect
        }
        while (isRunning) {
            phaseLabel = "Inhala suave"
            phaseHint = "Por la nariz, sin llenar al máximo."
            if (settings.hapticBreathing) playComposedHaptic(context, isInhaleTopUp = false, isExhale = false)
            orbScale.animateTo(0.74f, tween(2500, easing = FastOutSlowInEasing))

            phaseLabel = "Un poquito más"
            phaseHint = "Segunda inhalación corta para soltar los pulmones."
            if (settings.hapticBreathing) playComposedHaptic(context, isInhaleTopUp = true, isExhale = false)
            orbScale.animateTo(0.98f, tween(1000, easing = FastOutSlowInEasing))

            delay(200L)

            phaseLabel = "Exhala despacio"
            phaseHint = "Por la boca, largo y blando, soltando los hombros."
            if (settings.hapticBreathing) playComposedHaptic(context, isInhaleTopUp = false, isExhale = true)
            orbScale.animateTo(0.34f, tween(5500, easing = FastOutSlowInEasing))

            completedCycles += 1
            delay(350L)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MidnightSurface,
        contentColor = CreamText,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Suspiro fisiológico", style = MaterialTheme.typography.headlineSmall, color = CreamText)
                    Text("Sin retenciones forzadas · Activa el tono vagal y la calma", style = MaterialTheme.typography.bodySmall, color = MistText)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("sigh_close_btn")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = MistText)
                }
            }

            // AGSL Resonance Shader (Android 13+) with graceful Canvas fallback
            Box(
                modifier = Modifier
                    .size(236.dp)
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(224.dp)) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && agslShader != null) {
                        agslShader.setFloatUniform("iResolution", size.width, size.height)
                        agslShader.setFloatUniform("iTime", shaderTime)
                        agslShader.setFloatUniform("iBreath", orbScale.value)
                        drawRect(brush = ShaderBrush(agslShader))
                    } else {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val r = (size.minDimension / 2f) * orbScale.value
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(SagePrimary.copy(alpha = 0.28f), SagePrimary.copy(alpha = 0.06f), Color.Transparent),
                                center = center,
                                radius = (r * 1.28f).coerceAtLeast(10f)
                            ),
                            radius = (r * 1.28f).coerceAtLeast(10f),
                            center = center
                        )
                        drawCircle(
                            color = AmberAccent.copy(alpha = 0.30f),
                            radius = (r * 1.06f).coerceAtLeast(8f),
                            center = center,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(AmberAccent.copy(alpha = 0.42f), SagePrimary.copy(alpha = 0.56f), MidnightDeep.copy(alpha = 0.2f)),
                                center = center,
                                radius = r.coerceAtLeast(8f)
                            ),
                            radius = r.coerceAtLeast(8f),
                            center = center
                        )
                    }
                    // Organic 18-particle breathing ring synced to the sigh expansion
                    if (!settings.batterySaver) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val breath = orbScale.value
                        val ringBase = (size.minDimension * 0.24f) + (size.minDimension * 0.22f * breath)
                        val particleCount = 18
                        for (i in 0 until particleCount) {
                            val baseAngle = (i.toFloat() / particleCount) * (2f * PI.toFloat())
                            val angle = baseAngle + shaderTime * 0.14f + sin(shaderTime * 0.5f + i * 0.7f) * 0.05f
                            val wobble = sin(shaderTime * 0.85f + i * 1.13f) * 4.dp.toPx() * (0.5f + 0.5f * breath)
                            val pr = ringBase + wobble
                            val px = center.x + cos(angle) * pr
                            val py = center.y + sin(angle) * pr
                            val shimmer = 0.45f + 0.55f * sin(shaderTime * 0.9f + i * 0.91f)
                            val dotColor = if (i % 3 == 0) AmberAccent else SagePrimary
                            val dotAlpha = (0.16f + 0.34f * shimmer) * (0.55f + 0.45f * breath)
                            val dotRadius = (1.6f + 1.4f * breath * shimmer).dp.toPx()
                            drawCircle(
                                color = dotColor.copy(alpha = dotAlpha * 0.34f),
                                radius = dotRadius * 2.4f,
                                center = Offset(px, py)
                            )
                            drawCircle(
                                color = dotColor.copy(alpha = dotAlpha),
                                radius = dotRadius,
                                center = Offset(px, py)
                            )
                        }
                    }
                }
                Text(
                    text = phaseLabel,
                    style = MaterialTheme.typography.titleLarge,
                    color = CreamText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }

            Text(
                text = phaseHint,
                style = MaterialTheme.typography.bodyMedium,
                color = MistText,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { isRunning = !isRunning },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRunning) MidnightSurfaceHigh else SageContainer,
                        contentColor = CreamText
                    ),
                    modifier = Modifier.height(48.dp).testTag("sigh_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = if (isRunning) AmberAccent else SagePrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isRunning) "Pausar" else "Retomar")
                }

                if (completedCycles > 0) {
                    Text(
                        text = if (completedCycles == 1) "·  1 suspiro" else "·  $completedCycles suspiros",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = LoraFontFamily),
                        color = AmberAccent.copy(alpha = 0.92f),
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }

            Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(MistText.copy(alpha = 0.14f)))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Vibration, contentDescription = null, tint = SagePrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Háptica orgánica al cambiar", style = MaterialTheme.typography.bodyMedium, color = CreamText)
                }
                Switch(
                    checked = settings.hapticBreathing,
                    onCheckedChange = onToggleHaptics,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = CreamText,
                        checkedTrackColor = SagePrimary.copy(alpha = 0.55f)
                    )
                )
            }

            Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(MistText.copy(alpha = 0.14f)))

            // Quiet editorial Section 14 care footer with delicate left WarmCare rail (zero enclosing box)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(WarmCare.copy(alpha = 0.72f))
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.FavoriteBorder, contentDescription = null, tint = WarmCare, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Si el peso es demasiado ahora",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = LoraFontFamily),
                            color = CreamText
                        )
                    }
                    Text(
                        text = "No tienes que sostenerlo solo. Puedes avisar o llamar a alguien de confianza, o pedir apoyo en tu centro de salud más cercano.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MistText
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (settings.trustedContactPhone.isNotBlank()) {
                            OutlinedButton(
                                onClick = { dialNumber(context, settings.trustedContactPhone) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("sigh_call_trusted_btn")
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, tint = WarmCare, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(settings.trustedContactName.ifBlank { "Confianza" }, color = CreamText, maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = { dialNumber(context, settings.emergencyNumber.ifBlank { "911" }) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("sigh_call_emergency_btn")
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Línea ${settings.emergencyNumber.ifBlank { "911" }}", color = CreamText, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

private fun playComposedHaptic(context: Context, isInhaleTopUp: Boolean, isExhale: Boolean) {
    try {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator == null || !vibrator.hasVibrator()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val comp = VibrationEffect.startComposition()
            when {
                isExhale -> {
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.42f, 0)
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.22f, 160)
                }
                isInhaleTopUp -> {
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.35f, 0)
                }
                else -> {
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.28f, 0)
                }
            }
            vibrator.vibrate(comp.compose())
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ms = if (isExhale) 55L else 20L
            val amp = if (isExhale) 75 else 45
            vibrator.vibrate(VibrationEffect.createOneShot(ms, amp))
        }
    } catch (_: Exception) {
    }
}

fun dialNumber(context: Context, phone: String) {
    val clean = phone.filter { it.isDigit() || it == '+' }
    if (clean.isEmpty()) return
    try {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")))
    } catch (_: Exception) {
    }
}
