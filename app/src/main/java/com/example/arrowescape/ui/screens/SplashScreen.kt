package com.example.arrowescape.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arrowescape.ui.components.OfficialBrandLogo
import com.example.arrowescape.ui.theme.DisplayFont
import com.example.arrowescape.ui.theme.EscapeColors
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val alpha = remember { Animatable(0f) }
    val scale = remember { Animatable(0.86f) }

    LaunchedEffect(Unit) {
        scale.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        alpha.animateTo(1f, tween(400))
        delay(680L)
        onFinished()
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(EscapeColors.PureWhite),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .scale(scale.value)
                .alpha(alpha.value),
        ) {
            OfficialBrandLogo(size = 112.dp, cornerRadius = 26.dp, elevation = 10.dp)

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "ZEELUX ARROW ESCAPE",
                fontFamily = DisplayFont,
                fontWeight = FontWeight.Bold,
                fontSize = 23.sp,
                letterSpacing = 0.8.sp,
                color = EscapeColors.InkNavy,
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = "500 Winding Arrow Puzzles",
                fontFamily = DisplayFont,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = EscapeColors.InkMuted,
            )
        }
    }
}
