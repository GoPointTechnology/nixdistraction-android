package com.gopointtech.nixhello.ui

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gopointtech.nixhello.R
import kotlinx.coroutines.delay

private const val SPLASH_VISIBLE_MS = 2500L
private const val SPLASH_FADE_MS = 400

@Composable
fun SplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val animatorScale = remember {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
        }.getOrDefault(1f)
    }
    val motionOff = animatorScale == 0f

    val lockupAlpha = remember { Animatable(if (motionOff) 1f else 0f) }
    val lockupScale = remember { Animatable(if (motionOff) 1f else 0.96f) }
    val textAlpha = remember { Animatable(if (motionOff) 1f else 0f) }
    val screenAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        if (!motionOff) {
            lockupAlpha.animateTo(1f, tween(350))
            lockupScale.animateTo(1f, tween(350))
            delay(400)
            textAlpha.animateTo(1f, tween(300))
        }
        delay(SPLASH_VISIBLE_MS)
        if (!motionOff) {
            screenAlpha.animateTo(0f, tween(SPLASH_FADE_MS, easing = LinearEasing))
        } else {
            screenAlpha.snapTo(0f)
        }
        onFinished()
    }

    val glowPulse = if (motionOff) {
        0.4f
    } else {
        val infinite = rememberInfiniteTransition(label = "glow")
        val pulse by infinite.animateFloat(
            initialValue = 0.3f,
            targetValue = 0.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "glowPulse",
        )
        pulse
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .alpha(screenAlpha.value)
            .background(NixPalette.SplashBackground),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .scale(lockupScale.value)
                .alpha(lockupAlpha.value),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ShieldLockup(glowAlpha = glowPulse)
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .alpha(textAlpha.value)
                .padding(bottom = 60.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = NixPalette.SplashNixText,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 46.sp,
                            letterSpacing = (-1.4).sp,
                        ),
                    ) { append("Nix") }
                    withStyle(
                        SpanStyle(
                            color = NixPalette.SplashOrange,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 46.sp,
                            letterSpacing = (-1.4).sp,
                        ),
                    ) { append("Hello") }
                },
                textAlign = TextAlign.Center,
            )
            Text(
                text = "ATTENTION STAYS ON THE WORK",
                color = Color.White.copy(alpha = 0.48f),
                fontSize = 14.sp,
                letterSpacing = 2.5.sp,
                modifier = Modifier.padding(bottom = 100.dp, top = 8.dp),
            )
            Image(
                painter = painterResource(R.drawable.nix_gopoint_wordmark),
                contentDescription = "GoPoint",
                modifier = Modifier.height(36.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "EXAMPLE APP",
                color = Color.White.copy(alpha = 0.38f),
                fontSize = 11.sp,
                letterSpacing = 3.1.sp,
            )
        }
    }
}

@Composable
private fun ShieldLockup(glowAlpha: Float) {
    Box(
        modifier = Modifier.size(width = 300.dp, height = 380.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val path = shieldPath(size.width, size.height)
            // Soft glow behind stroke
            drawPath(
                path = path,
                color = NixPalette.SplashOrange.copy(alpha = glowAlpha),
                style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            // Fill
            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        NixPalette.SplashOrange.copy(alpha = 0.16f),
                        NixPalette.SplashOrange.copy(alpha = 0.03f),
                    ),
                ),
                style = Fill,
            )
            // Outline
            drawPath(
                path = path,
                brush = Brush.linearGradient(
                    colors = listOf(
                        NixPalette.SplashOrangeMid,
                        NixPalette.SplashOrange,
                        NixPalette.SplashOrangeDeep,
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                ),
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }

        Image(
            painter = painterResource(R.drawable.nix_diamond_badge),
            contentDescription = null,
            modifier = Modifier
                .size(70.dp)
                .offset(y = (-20).dp)
                .align(Alignment.TopCenter)
                .padding(top = 48.dp),
        )

        PhoneMock(modifier = Modifier.offset(y = 20.dp))
    }
}

@Composable
private fun PhoneMock(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(width = 168.dp, height = 340.dp)
            .background(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF3A3B40), Color(0xFF1C1D21), Color(0xFF0A0A0C)),
                ),
                shape = RoundedCornerShape(42.dp),
            )
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(42.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 152.dp, height = 324.dp)
                .background(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF1A1C22), Color(0xFF0C0D10)),
                    ),
                    shape = RoundedCornerShape(36.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        NixPalette.SplashOrange.copy(alpha = 0.06f),
                        CircleShape,
                    )
                    .border(
                        2.dp,
                        NixPalette.SplashOrange.copy(alpha = 0.45f),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = NixPalette.SplashOrange,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

/** Shield outline as fractions of width/height (from iOS SplashView). */
private fun shieldPath(w: Float, h: Float): Path {
    return Path().apply {
        moveTo(0.5f * w, 0.08f * h)
        cubicTo(0.68f * w, 0.11f * h, 0.84f * w, 0.14f * h, 0.87f * w, 0.18f * h)
        cubicTo(0.90f * w, 0.52f * h, 0.66f * w, 0.88f * h, 0.5f * w, 0.95f * h)
        cubicTo(0.34f * w, 0.88f * h, 0.10f * w, 0.52f * h, 0.13f * w, 0.18f * h)
        cubicTo(0.16f * w, 0.14f * h, 0.32f * w, 0.11f * h, 0.5f * w, 0.08f * h)
        close()
    }
}
