package com.windscribe.mobile.autosearch

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.windscribe.vpn.backend.VPNState

/** One-button auto search: the Persian control pinned to the bottom of the home screen. */
@Composable
fun AutoSearchBar(
    modifier: Modifier = Modifier,
    viewModel: AutoSearchViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val vpnState by viewModel.vpnState.collectAsState()
    val stillConnected = vpnState.status != VPNState.Status.Disconnected
    val (label, status, color) =
        when (val s = state) {
            is AutoSearchState.Searching ->
                Triple(AutoSearchStrings.BUTTON_SEARCHING, s.status, Color(0xFFFFB020))
            is AutoSearchState.Found ->
                if (stillConnected) {
                    Triple(AutoSearchStrings.BUTTON_CONNECTED, AutoSearchStrings.connected(s.location), Color(0xFF55FF8A))
                } else {
                    Triple(AutoSearchStrings.BUTTON_IDLE, AutoSearchStrings.STATUS_IDLE, Color(0xFF006AFF))
                }
            is AutoSearchState.Failed ->
                Triple(AutoSearchStrings.BUTTON_IDLE, s.status, Color(0xFF006AFF))
            AutoSearchState.Idle ->
                Triple(AutoSearchStrings.BUTTON_IDLE, AutoSearchStrings.STATUS_IDLE, Color(0xFF006AFF))
        }
    val textColor = if (color == Color(0xFF006AFF)) Color.White else Color(0xFF020D1C)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier =
                modifier
                    .fillMaxWidth()
                    .background(Color(0xF2020D1C))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                color = textColor,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(color)
                        .clickable { viewModel.onButtonClick() }
                        .padding(vertical = 12.dp)
                        .testTag("auto_search_button"),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = status,
                style = TextStyle(fontSize = 13.sp, textAlign = TextAlign.Center),
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
