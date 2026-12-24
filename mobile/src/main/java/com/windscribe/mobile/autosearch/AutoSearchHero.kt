package com.windscribe.mobile.autosearch

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.windscribe.mobile.ui.theme.AppColors
import com.windscribe.vpn.backend.VPNState

private enum class HeroMode { Idle, Searching, Connected }

private data class HeroUi(
    val mode: HeroMode,
    val label: String,
    val sub: String,
    val status: String,
)

private val ConnectedGreen = Color(0xFF2EF29A)
private val ConnectedMint = Color(0xFF7BFFC4)

/**
 * The big round Persian auto-connect button in the middle of the minimal home screen.
 *
 * Everything is drawn in Compose (no glyphs or images in the centre): a vector power symbol,
 * a breathing glow when idle, a rotating comet ring with outward ripples while searching, and a
 * green glow with a check mark and soft ripples when connected.
 */
@Composable
fun AutoSearchHero(
    modifier: Modifier = Modifier,
    viewModel: AutoSearchViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val vpnState by viewModel.vpnState.collectAsState()
    val ui = heroUi(state, vpnState)
    val mode = ui.mode

    // ---- animated palette -------------------------------------------------------------------
    val colorSpec = tween<Color>(700, easing = FastOutSlowInEasing)
    val accentA by animateColorAsState(
        when (mode) {
            HeroMode.Idle -> AppColors.abparIndigo
            HeroMode.Searching -> AppColors.abparBlue
            HeroMode.Connected -> ConnectedGreen
        },
        colorSpec,
        label = "accentA",
    )
    val accentB by animateColorAsState(
        when (mode) {
            HeroMode.Idle -> AppColors.abparBlue
            HeroMode.Searching -> AppColors.abparTeal
            HeroMode.Connected -> AppColors.abparTeal
        },
        colorSpec,
        label = "accentB",
    )
    val accentC by animateColorAsState(
        when (mode) {
            HeroMode.Idle -> AppColors.abparTeal
            HeroMode.Searching -> AppColors.abparIndigo
            HeroMode.Connected -> ConnectedMint
        },
        colorSpec,
        label = "accentC",
    )
    val coreTop by animateColorAsState(
        when (mode) {
            HeroMode.Idle -> Color(0xFF2A2F9E)
            HeroMode.Searching -> Color(0xFF132A7A)
            HeroMode.Connected -> Color(0xFF0F6B52)
        },
        colorSpec,
        label = "coreTop",
    )
    val coreBottom by animateColorAsState(
        when (mode) {
            HeroMode.Idle -> Color(0xFF0C1248)
            HeroMode.Searching -> Color(0xFF070D30)
            HeroMode.Connected -> Color(0xFF042A21)
        },
        colorSpec,
        label = "coreBottom",
    )
    val iconColor by animateColorAsState(
        when (mode) {
            HeroMode.Idle -> Color.White
            HeroMode.Searching -> AppColors.abparTeal
            HeroMode.Connected -> ConnectedMint
        },
        colorSpec,
        label = "icon",
    )
    val rippleStrength by animateFloatAsState(
        when (mode) {
            HeroMode.Idle -> 0f
            HeroMode.Searching -> 1f
            HeroMode.Connected -> 0.55f
        },
        tween(700),
        label = "ripple",
    )
    val searchArc by animateFloatAsState(if (mode == HeroMode.Searching) 1f else 0f, tween(600), label = "arc")

    // ---- infinite motion ----------------------------------------------------------------------
    val transition = rememberInfiniteTransition(label = "hero")
    val slowAngle by transition.animateFloat(
        0f,
        360f,
        infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "slowAngle",
    )
    val fastAngle by transition.animateFloat(
        0f,
        360f,
        infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "fastAngle",
    )
    val breath by transition.animateFloat(
        0f,
        1f,
        infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breath",
    )
    val rippleFast by transition.animateFloat(
        0f,
        1f,
        infiniteRepeatable(tween(1800, easing = LinearEasing)),
        label = "rippleFast",
    )
    val rippleSlow by transition.animateFloat(
        0f,
        1f,
        infiniteRepeatable(tween(3200, easing = LinearEasing)),
        label = "rippleSlow",
    )
    val ripplePhase = if (mode == HeroMode.Searching) rippleFast else rippleSlow

    // ---- press bounce ------------------------------------------------------------------------
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        if (pressed) 0.92f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "press",
    )
    val haptics = LocalHapticFeedback.current

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(modifier = Modifier.size(290.dp), contentAlignment = Alignment.Center) {
                // glow, ripples and ring
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val coreR = 94.dp.toPx()
                    val ringR = 104.dp.toPx()
                    val maxR = size.minDimension / 2f

                    // breathing halo
                    val haloBoost = if (mode == HeroMode.Idle) breath else 0.5f + breath * 0.3f
                    val haloR = ringR + 14.dp.toPx() + haloBoost * 16.dp.toPx()
                    drawCircle(
                        brush =
                            Brush.radialGradient(
                                listOf(accentB.copy(alpha = 0.30f + 0.18f * haloBoost), accentA.copy(alpha = 0.10f), Color.Transparent),
                                center = center,
                                radius = haloR,
                            ),
                        radius = haloR,
                        center = center,
                    )

                    // expanding ripples
                    if (rippleStrength > 0.01f) {
                        for (k in 0 until 3) {
                            val q = (ripplePhase + k / 3f) % 1f
                            val r = ringR + q * (maxR - ringR)
                            val a = (1f - q) * (1f - q) * 0.55f * rippleStrength
                            drawCircle(color = accentB.copy(alpha = a), radius = r, center = center, style = Stroke(width = 2.dp.toPx()))
                            drawCircle(color = accentA.copy(alpha = a * 0.18f), radius = r, center = center)
                        }
                    }

                    val ringWidth = 7.dp.toPx()
                    // full gradient ring (idle / connected), fades out while searching
                    if (searchArc < 0.99f) {
                        rotate(slowAngle, center) {
                            drawCircle(
                                brush = Brush.sweepGradient(listOf(accentA, accentB, accentC, accentA), center),
                                radius = ringR,
                                center = center,
                                style = Stroke(width = ringWidth),
                                alpha = 1f - searchArc,
                            )
                        }
                    }
                    // searching: faint track + fast comet sweep
                    if (searchArc > 0.01f) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.08f * searchArc),
                            radius = ringR,
                            center = center,
                            style = Stroke(width = ringWidth),
                        )
                        rotate(fastAngle, center) {
                            drawArc(
                                brush =
                                    Brush.sweepGradient(
                                        0f to Color.Transparent,
                                        0.45f to accentC.copy(alpha = 0.7f),
                                        0.8f to accentB,
                                        0.84f to Color.White,
                                        1f to Color.Transparent,
                                        center = center,
                                    ),
                                startAngle = 0f,
                                sweepAngle = 302f,
                                useCenter = false,
                                topLeft = Offset(center.x - ringR, center.y - ringR),
                                size = androidx.compose.ui.geometry.Size(ringR * 2, ringR * 2),
                                style = Stroke(width = ringWidth + 2.dp.toPx(), cap = StrokeCap.Round),
                                alpha = searchArc,
                            )
                        }
                    }
                    // thin inner highlight just outside the core
                    drawCircle(
                        color = Color.White.copy(alpha = 0.10f),
                        radius = coreR + 1.dp.toPx(),
                        center = center,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }

                // core button
                Box(
                    modifier =
                        Modifier
                            .size(188.dp)
                            .graphicsLayer {
                                val idleBreath = if (mode == HeroMode.Idle) 1f + breath * 0.025f else 1f
                                scaleX = pressScale * idleBreath
                                scaleY = pressScale * idleBreath
                            }.clip(CircleShape)
                            .background(Brush.verticalGradient(listOf(coreTop, coreBottom)))
                            .background(
                                Brush.radialGradient(
                                    listOf(Color.White.copy(alpha = 0.10f), Color.Transparent),
                                    center = Offset(180f, 120f),
                                    radius = 420f,
                                ),
                            ).border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                            .clickable(interactionSource = interaction, indication = null) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.onButtonClick()
                            }.testTag("auto_search_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AnimatedContent(
                            targetState = mode == HeroMode.Connected,
                            transitionSpec = {
                                (fadeIn(tween(350)) + scaleIn(tween(450), initialScale = 0.6f)) togetherWith
                                    (fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 0.6f))
                            },
                            label = "icon",
                        ) { connected ->
                            val iconAlpha =
                                if (mode == HeroMode.Searching) 0.55f + 0.45f * breath else 1f
                            if (connected) {
                                CheckIcon(color = iconColor, modifier = Modifier.size(54.dp))
                            } else {
                                PowerIcon(color = iconColor.copy(alpha = iconAlpha), modifier = Modifier.size(54.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        AnimatedContent(
                            targetState = ui.label to ui.sub,
                            transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) },
                            label = "label",
                        ) { (label, sub) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = label,
                                    style = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                                    color = Color.White,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                )
                                if (sub.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = sub,
                                        style = TextStyle(fontSize = 12.sp, textAlign = TextAlign.Center),
                                        color = Color.White.copy(alpha = 0.72f),
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            AnimatedContent(
                targetState = ui.status,
                transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) },
                label = "status",
            ) { status ->
                Text(
                    text = status,
                    style = TextStyle(fontSize = 14.sp, textAlign = TextAlign.Center, lineHeight = 22.sp),
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private fun heroUi(
    state: AutoSearchState,
    vpnState: VPNState,
): HeroUi {
    val vpnConnected = vpnState.status == VPNState.Status.Connected
    val vpnBusy = vpnState.status == VPNState.Status.Connecting || vpnState.status == VPNState.Status.Disconnecting
    val connected = { status: String ->
        HeroUi(HeroMode.Connected, AutoSearchStrings.HERO_CONNECTED, AutoSearchStrings.HERO_CONNECTED_SUB, status)
    }
    val idle = { status: String ->
        HeroUi(HeroMode.Idle, AutoSearchStrings.HERO_IDLE, AutoSearchStrings.HERO_IDLE_SUB, status)
    }
    return when (state) {
        is AutoSearchState.Searching ->
            HeroUi(HeroMode.Searching, AutoSearchStrings.HERO_SEARCHING, AutoSearchStrings.HERO_SEARCHING_SUB, state.status)
        is AutoSearchState.Found ->
            if (vpnState.status != VPNState.Status.Disconnected) {
                connected(AutoSearchStrings.connected(state.location))
            } else {
                idle(AutoSearchStrings.STATUS_IDLE)
            }
        is AutoSearchState.Failed -> if (vpnConnected) connected(state.status) else idle(state.status)
        else ->
            when {
                vpnConnected -> connected(AutoSearchStrings.CONNECTED_MANUAL)
                vpnBusy -> HeroUi(HeroMode.Searching, AutoSearchStrings.BUSY, "", AutoSearchStrings.STATUS_IDLE)
                else -> idle(AutoSearchStrings.STATUS_IDLE)
            }
    }
}

/** Vector power symbol: an open ring with a stem through the gap at the top. */
@Composable
private fun PowerIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.12f
        val inset = stroke / 2f + size.minDimension * 0.06f
        val d = size.minDimension - inset * 2
        drawArc(
            color = color,
            startAngle = 300f,
            sweepAngle = 300f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = androidx.compose.ui.geometry.Size(d, d),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawLine(
            color = color,
            start = Offset(size.width / 2f, stroke / 2f),
            end = Offset(size.width / 2f, size.height * 0.46f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

/** Vector check mark used once connected. */
@Composable
private fun CheckIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.13f
        val w = size.width
        val h = size.height
        val path =
            Path().apply {
                moveTo(w * 0.16f, h * 0.54f)
                lineTo(w * 0.41f, h * 0.77f)
                lineTo(w * 0.86f, h * 0.27f)
            }
        drawPath(path, color = color, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
