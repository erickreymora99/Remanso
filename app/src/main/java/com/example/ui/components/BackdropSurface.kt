package com.example.ui.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BackdropStyle
import com.example.ui.theme.MidnightDeep
import com.example.ui.theme.OledBlackNight
import com.example.ui.theme.RemansoTokens
import kotlinx.coroutines.delay
import java.util.Calendar

@Composable
fun BackdropSurface(
    style: BackdropStyle,
    batterySaver: Boolean,
    overrideResId: Int? = null,
    motionScale: Float = 1f,
    hourOverride: Int? = null,
    isOverlayOpen: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var liveHour by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }

    // Keep the phone's hour live every minute and immediately when returning to the app
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            liveHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        }
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                liveHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val hour = hourOverride ?: liveHour
    val resolvedStyle = remember(style, hour) {
        RemansoTokens.resolveBackdropForHour(style, hour)
    }
    val targetVeil = remember(hour, batterySaver) {
        RemansoTokens.circadianOverlayColor(hour, batterySaver)
    }
    val circadianVeil by animateColorAsState(
        targetValue = targetVeil,
        animationSpec = tween(durationMillis = 1500),
        label = "circadian_veil"
    )
    val effectiveMotionScale = if (batterySaver || overrideResId != null) 0f else motionScale
    val tiltOffset by rememberTiltParallax(enabled = effectiveMotionScale > 0f)
    val overlayBlurDp by animateDpAsState(
        targetValue = if (isOverlayOpen && !batterySaver) 14.dp else 0.dp,
        animationSpec = tween(durationMillis = 360),
        label = "backdrop_optical_blur"
    )

    Box(modifier = modifier.fillMaxSize().background(if (batterySaver) OledBlackNight else MidnightDeep)) {
        if (!batterySaver) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            renderEffect = if (overlayBlurDp.value > 0.2f) {
                                val px = overlayBlurDp.toPx()
                                RenderEffect.createBlurEffect(px, px, Shader.TileMode.CLAMP).asComposeRenderEffect()
                            } else {
                                null
                            }
                        }
                    }
            ) {
                Crossfade(
                    targetState = resolvedStyle,
                    animationSpec = tween(durationMillis = 1800),
                    label = "backdrop_crossfade"
                ) { scene ->
                    val imageRes = overrideResId ?: when (scene) {
                        BackdropStyle.NOCTURNO, BackdropStyle.AUTO -> R.drawable.img_bg_nocturno
                        BackdropStyle.AMANECER -> R.drawable.img_bg_amanecer
                        BackdropStyle.CALMA -> R.drawable.img_bg_calma
                        BackdropStyle.ATARDECER -> R.drawable.img_bg_atardecer
                        BackdropStyle.MADRUGADA -> R.drawable.img_bg_madrugada
                        BackdropStyle.SOLIDO -> null
                    }
                Box(modifier = Modifier.fillMaxSize()) {
                    if (imageRes != null) {
                        val previewPainter = if (LocalInspectionMode.current) painterResource(imageRes) else null
                        AsyncImage(
                            model = imageRes,
                            contentDescription = null,
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    if (effectiveMotionScale > 0f) {
                                        val maxShift = 8.dp.toPx() * effectiveMotionScale.coerceIn(0.4f, 1f)
                                        scaleX = 1.045f
                                        scaleY = 1.045f
                                        translationX = tiltOffset.x * maxShift
                                        translationY = tiltOffset.y * maxShift
                                    }
                                }
                        )
                        // Soft midnight veil ensuring effortless reading contrast at all hours
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.0f to Color(0x7808111E),
                                            0.38f to Color(0x4E0A1423),
                                            0.76f to Color(0x9808111E),
                                            1.0f to Color(0xD4070F1B)
                                        )
                                    )
                                )
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0xFF0C1829), Color(0xFF0E1E2B), Color(0xFF09131E))
                                    )
                                )
                        )
                    }
                    if (effectiveMotionScale > 0f) {
                        AmbientBackdropLayer(
                            style = scene,
                            motionScale = effectiveMotionScale,
                            hourOfDay = hour,
                            tiltOffset = tiltOffset
                        )
                    }
                }
            }
            }
        }

        // Smooth circadian mesopic tint protecting melatonin (DLMO) after dusk
        if (circadianVeil != Color.Transparent) {
            Box(modifier = Modifier.fillMaxSize().background(circadianVeil))
        }

        content()
    }
}

/**
 * Checks Android's system "Remove animations" setting so vestibular- or migraine-sensitive users
 * are respected automatically without needing to dig into app toggles.
 */
@Composable
fun rememberSystemReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            val scale = android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale <= 0.01f
        } catch (_: Exception) {
            false
        }
    }
}
