package com.windscribe.mobile.autosearch

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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

/** The big round Persian auto-connect button that is the centre of the minimal home screen. */
@Composable
fun AutoSearchHero(
    modifier: Modifier = Modifier,
    viewModel: AutoSearchViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val vpnState by viewModel.vpnState.collectAsState()
    val vpnConnected = vpnState.status == VPNState.Status.Connected
    val vpnBusy = vpnState.status == VPNState.Status.Connecting || vpnState.status == VPNState.Status.Disconnecting
    val ui: Triple<HeroMode, String, String> =
        when (val s = state) {
            is AutoSearchState.Searching ->
                Triple(HeroMode.Searching, AutoSearchStrings.BUTTON_SEARCHING, s.status)
            is AutoSearchState.Found ->
                if (vpnState.status != VPNState.Status.Disconnected) {
                    Triple(HeroMode.Connected, AutoSearchStrings.BUTTON_CONNECTED, AutoSearchStrings.connected(s.location))
                } else {
                    Triple(HeroMode.Idle, AutoSearchStrings.BUTTON_IDLE, AutoSearchStrings.STATUS_IDLE)
                }
            is AutoSearchState.Failed ->
                if (vpnConnected) {
                    Triple(HeroMode.Connected, AutoSearchStrings.BUTTON_CONNECTED, s.status)
                } else {
                    Triple(HeroMode.Idle, AutoSearchStrings.BUTTON_IDLE, s.status)
                }
            else ->
                if (vpnConnected) {
                    Triple(HeroMode.Connected, AutoSearchStrings.BUTTON_CONNECTED, AutoSearchStrings.CONNECTED_MANUAL)
                } else if (vpnBusy) {
                    Triple(HeroMode.Searching, AutoSearchStrings.BUSY, AutoSearchStrings.STATUS_IDLE)
                } else {
                    Triple(HeroMode.Idle, AutoSearchStrings.BUTTON_IDLE, AutoSearchStrings.STATUS_IDLE)
                }
        }
    val mode = ui.first
    val label = ui.second
    val status = ui.third

    val ringColors =
        when (mode) {
            HeroMode.Idle -> listOf(AppColors.abparIndigo, AppColors.abparBlue, AppColors.abparTeal, AppColors.abparIndigo)
            HeroMode.Searching -> listOf(Color(0xFFFFB020), Color(0xFFFF6A3D), Color(0xFFFFD36B), Color(0xFFFFB020))
            HeroMode.Connected -> listOf(Color(0xFF2EF29A), AppColors.abparTeal, Color(0xFF55FF8A), Color(0xFF2EF29A))
        }
    val coreBrush =
        when (mode) {
            HeroMode.Connected -> Brush.verticalGradient(listOf(Color(0xFF0E5B4A), Color(0xFF06302A)))
            HeroMode.Searching -> Brush.verticalGradient(listOf(Color(0xFF3B2A10), Color(0xFF1C1408)))
            HeroMode.Idle -> Brush.verticalGradient(listOf(Color(0xFF1B3FA8), Color(0xFF0B1A4A)))
        }

    val transition = rememberInfiniteTransition(label = "hero")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(if (mode == HeroMode.Searching) 1400 else 9000, easing = LinearEasing)),
        label = "ring",
    )
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(contentAlignment = Alignment.Center) {
                // soft halo
                Box(
                    modifier =
                        Modifier
                            .size(250.dp)
                            .scale(if (mode == HeroMode.Connected) 1f else pulse)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(ringColors[1].copy(alpha = 0.35f), Color.Transparent),
                                ),
                            ),
                )
                // rotating gradient ring
                Box(
                    modifier =
                        Modifier
                            .size(206.dp)
                            .rotate(angle)
                            .clip(CircleShape)
                            .background(Brush.sweepGradient(ringColors)),
                )
                // core button
                Box(
                    modifier =
                        Modifier
                            .size(190.dp)
                            .clip(CircleShape)
                            .background(coreBrush)
                            .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                            .clickable { viewModel.onButtonClick() }
                            .testTag("auto_search_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text =
                                when (mode) {
                                    HeroMode.Connected -> "⏻"
                                    HeroMode.Searching -> "⟳"
                                    HeroMode.Idle -> "⏻"
                                },
                            style = TextStyle(fontSize = 40.sp, textAlign = TextAlign.Center),
                            color = ringColors[1],
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = label,
                            style = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 18.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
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
