package com.example.ui.screens.intro

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.DevouementBrandEmblem
import com.example.ui.components.DevouementWordmark
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.theme.LocalGlassPalette
import kotlinx.coroutines.delay

/**
 * First-launch Apple-inspired Liquid Glass introduction screen.
 * Uncluttered full-screen composition featuring the sculptural emblem,
 * wide-tracked DEVOUEMENT wordmark, calm tagline, and a frosted Continue button.
 */
@Composable
fun DevouementIntroScreen(
    onContinue: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.88f) }
    var showWordmark by remember { mutableStateOf(false) }
    var showAction by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        logoAlpha.animateTo(1f, animationSpec = tween(750, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        logoScale.animateTo(1f, animationSpec = tween(850, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        delay(280)
        showWordmark = true
        delay(260)
        showAction = true
    }

    LiquidGlassBackground(wallpaperAlpha = if (glass.isDark) 0.58f else 0.72f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.widthIn(max = 420.dp)
            ) {
                Box(
                    modifier = Modifier
                        .alpha(logoAlpha.value)
                        .scale(logoScale.value)
                ) {
                    DevouementBrandEmblem(size = 112.dp)
                }

                Spacer(modifier = Modifier.height(34.dp))

                AnimatedVisibility(
                    visible = showWordmark,
                    enter = fadeIn(tween(650)) + slideInVertically(tween(650)) { it / 4 }
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        DevouementWordmark(fontSizeSp = 24f)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.brand_tagline),
                            style = MaterialTheme.typography.bodyLarge,
                            color = glass.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = showAction,
                enter = fadeIn(tween(600)) + slideInVertically(tween(600)) { it / 3 }
            ) {
                Surface(
                    onClick = onContinue,
                    shape = RoundedCornerShape(50),
                    color = glass.glassSurfaceElevated,
                    border = BorderStroke(1.dp, glass.specularTopBorder),
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .widthIn(min = 210.dp, max = 320.dp)
                        .fillMaxWidth(0.72f)
                        .defaultMinSize(minHeight = 56.dp)
                        .testTag("intro_continue_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(R.string.action_continue),
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.textPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = glass.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Brief, refined subsequent-launch splash screen respecting the user's dark/light theme.
 */
@Composable
fun DevouementSplashScreen(
    onFinished: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val alpha = remember { Animatable(0f) }
    val scale = remember { Animatable(0.92f) }

    LaunchedEffect(Unit) {
        alpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        delay(430)
        onFinished()
    }
    LaunchedEffect(Unit) {
        scale.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
    }

    LiquidGlassBackground(wallpaperAlpha = if (glass.isDark) 0.45f else 0.6f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .alpha(alpha.value)
                .scale(scale.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            DevouementBrandEmblem(size = 86.dp)
            Spacer(modifier = Modifier.height(22.dp))
            DevouementWordmark(fontSizeSp = 20f)
        }
    }
}
