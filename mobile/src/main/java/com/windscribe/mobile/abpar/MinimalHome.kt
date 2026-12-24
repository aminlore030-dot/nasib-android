package com.windscribe.mobile.abpar

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.windscribe.mobile.R
import com.windscribe.mobile.autosearch.AutoSearchHero
import com.windscribe.mobile.ui.theme.AppColors
import kotlinx.coroutines.delay
import kotlin.random.Random

/** One rotating promo on the home screen. */
data class Promo(
    val title: String,
    val subtitle: String,
    val badge: String,
    val url: String,
    val colors: List<Color>,
)

val ABPAR_PROMOS =
    listOf(
        Promo(
            title = "امین فارکس — اندیکاتور و ربات رایگان",
            subtitle = "aminxparsa.vercel.app",
            badge = "📈",
            url = "https://aminxparsa.vercel.app",
            colors = listOf(Color(0xFF7048FF), Color(0xFF2478FF)),
        ),
        Promo(
            title = "اینستاگرام: @aminxparsa",
            subtitle = "instagram.com/aminxparsa",
            badge = "📸",
            url = "https://instagram.com/aminxparsa",
            colors = listOf(Color(0xFFE1306C), Color(0xFF833AB4)),
        ),
        Promo(
            title = "کانال تلگرام: @aminnparsaa",
            subtitle = "t.me/aminnparsaa",
            badge = "✈️",
            url = "https://t.me/aminnparsaa",
            colors = listOf(Color(0xFF229ED9), Color(0xFF00C2B8)),
        ),
    )

private const val PROMO_ROTATE_MS = 8_000L

fun openAbparLink(
    context: Context,
    url: String,
) {
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    } catch (e: ActivityNotFoundException) {
        e.printStackTrace()
    } catch (e: SecurityException) {
        e.printStackTrace()
    }
}

/**
 * Minimal home: logo on top, the big Persian auto-connect button in the middle, a rotating promo
 * banner at the bottom. Everything else (server list, location, preferences) sits behind the ⋮ menu.
 */
@Composable
fun MinimalHome(
    onOpenFullUi: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(AppColors.abparNavy, AppColors.abparNavyDeep)))
                .background(
                    Brush.radialGradient(
                        listOf(AppColors.abparBlue.copy(alpha = 0.22f), Color.Transparent),
                        radius = 900f,
                    ),
                ),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MinimalTopBar(onOpenFullUi, onOpenSettings)
            Spacer(modifier = Modifier.weight(1f))
            AutoSearchHero()
            Spacer(modifier = Modifier.weight(1f))
            PromoBanner(modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
}

@Composable
private fun MinimalTopBar(
    onOpenFullUi: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(R.drawable.abpar_mark),
                contentDescription = null,
                modifier = Modifier.size(34.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Image(
                painter = painterResource(R.drawable.abpar_wordmark),
                contentDescription = "abpardevpn",
                modifier = Modifier.height(24.dp),
                contentScale = ContentScale.FillHeight,
            )
        }
        Box(modifier = Modifier.align(Alignment.CenterEnd)) {
            Box(
                modifier =
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable { menuOpen = true }
                        .testTag("abpar_more_menu"),
                contentAlignment = Alignment.Center,
            ) {
                Text("⋮", color = Color.White, style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold))
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("انتخاب سرور (حالت کامل)") },
                    onClick = {
                        menuOpen = false
                        onOpenFullUi()
                    },
                )
                DropdownMenuItem(
                    text = { Text("تنظیمات و حساب") },
                    onClick = {
                        menuOpen = false
                        onOpenSettings()
                    },
                )
            }
        }
    }
}

@Composable
fun PromoBanner(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var index by remember { mutableIntStateOf(Random.nextInt(ABPAR_PROMOS.size)) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(PROMO_ROTATE_MS)
            index = (index + 1 + Random.nextInt(ABPAR_PROMOS.size - 1)) % ABPAR_PROMOS.size
        }
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        AnimatedContent(
            targetState = index,
            transitionSpec = { fadeIn(tween(500)) togetherWith fadeOut(tween(500)) },
            label = "promo",
            modifier = modifier.fillMaxWidth(),
        ) { i ->
            val promo = ABPAR_PROMOS[i]
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.horizontalGradient(promo.colors))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(20.dp))
                        .clickable { openAbparLink(context, promo.url) }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("abpar_promo"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(promo.badge, style = TextStyle(fontSize = 22.sp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = promo.title,
                        color = Color.White,
                        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start),
                        maxLines = 2,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = promo.subtitle,
                        color = Color.White.copy(alpha = 0.8f),
                        style = TextStyle(fontSize = 12.sp, textAlign = TextAlign.Start),
                        maxLines = 1,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text("‹", color = Color.White, style = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold))
            }
        }
    }
}
