package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.localization.BrandingConstants
import com.example.ui.theme.LocalAppColors
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val colors = LocalAppColors.current
    val scale = remember { Animatable(0.75f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        scale.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        alpha.animateTo(1f, tween(600))
        delay(1200)
        onFinished()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(28.dp)
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .scale(scale.value),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_app_emblem),
                    contentDescription = BrandingConstants.APP_NAME,
                    modifier = Modifier
                        .size(136.dp)
                        .clip(CircleShape)
                        .border(2.5.dp, colors.accent, CircleShape),
                    contentScale = ContentScale.Crop
                )
                Text(
                    text = BrandingConstants.APP_NAME,
                    style = MaterialTheme.typography.displayLarge,
                    color = colors.accent,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = BrandingConstants.TAGLINE,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText,
                    textAlign = TextAlign.Center
                )
            }

            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .alpha(alpha.value),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = colors.cardBackground)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = BrandingConstants.OWNER_NAME,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.accent,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = BrandingConstants.MINISTRY_TAMIL,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.primaryText,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = BrandingConstants.MINISTRY_ENGLISH,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
