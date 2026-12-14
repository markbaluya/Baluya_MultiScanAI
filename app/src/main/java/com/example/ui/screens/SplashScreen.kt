package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SessionBootstrap
import com.example.ui.components.AppBrandLogo
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandViolet
import com.example.ui.theme.MultiScanTextStyles
import com.example.ui.theme.MultiScanTheme
import com.example.ui.theme.SplashDeepBg
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

@Composable
fun SplashScreen(
    sessionBootstrap: SessionBootstrap,
    onNavigateNext: (String) -> Unit
) {
    val colors = MultiScanTheme.colors
    val progress = remember { Animatable(0.12f) }
    val latestBootstrap by rememberUpdatedState(sessionBootstrap)

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1350, easing = FastOutSlowInEasing)
        )
        delay(200L)
        if (!latestBootstrap.isLoaded) {
            snapshotFlow { latestBootstrap.isLoaded }.first { it }
        }
        val destination = when {
            latestBootstrap.isLoggedIn -> "home"
            latestBootstrap.onboardingCompleted -> "login"
            else -> "onboarding"
        }
        onNavigateNext(destination)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SplashDeepBg)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        BrandBlue.copy(alpha = 0.24f),
                        BrandViolet.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(540f, 700f),
                    radius = 950f
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .testTag("splash_screen")
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AppBrandLogo(
                size = 86.dp,
                cornerRadius = 22.dp
            )
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "AI VISION",
                style = MultiScanTextStyles.Micro.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.4.sp
                ),
                color = BrandBlue
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "MultiScan AI",
                style = MultiScanTextStyles.DisplayHero,
                color = Color(0xFFF8FAFC)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Discover more through every scan.",
                style = MultiScanTextStyles.BodyLarge,
                color = Color(0xFF94A3B8),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(26.dp))

            // Linear progress bar
            Box(
                modifier = Modifier
                    .width(156.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF1E293B))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.value)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.horizontalGradient(listOf(BrandBlue, BrandViolet)))
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (colors.isDark) Color(0xFF172033) else Color.White,
                border = BorderStroke(
                    1.dp,
                    if (colors.isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = BrandBlue,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Powered by Google Gemini",
                        style = MultiScanTextStyles.Caption.copy(fontWeight = FontWeight.Medium),
                        color = if (colors.isDark) Color(0xFFE2E8F0) else Color(0xFF0F172A)
                    )
                }
            }
        }

        Text(
            text = "v1.0.0 · Android",
            style = MultiScanTextStyles.Caption,
            color = Color(0xFF64748B),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp)
        )
    }
}
