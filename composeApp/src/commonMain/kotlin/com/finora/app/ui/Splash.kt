package com.finora.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.finora.app.res.Res
import com.finora.app.res.logo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource

/** Logo scales and fades in, then the name rises. The spinner shows only if loading is slow. */
@Composable
fun Splash(loading: Boolean) {
    val reduced = LocalReducedMotion.current
    val logo = remember { Animatable(if (reduced) 1f else 0f) }
    val name = remember { Animatable(if (reduced) 1f else 0f) }
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        launch { logo.animateTo(1f, tween(550, easing = Motion.Emphasized)) }
        launch { delay(280); name.animateTo(1f, tween(420, easing = Motion.Emphasized)) }
        delay(Motion.SPLASH)
        slow = true
    }
    Box(Modifier.fillMaxSize().background(Palette.DeepForest), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painterResource(Res.drawable.logo),
                contentDescription = null,
                modifier = Modifier.graphicsLayer {
                    alpha = logo.value
                    scaleX = 0.82f + 0.18f * logo.value
                    scaleY = scaleX
                }.size(112.dp).clip(RoundedCornerShape(28.dp)),
            )
            Text(
                "Finora",
                Modifier.padding(top = 18.dp).graphicsLayer {
                    alpha = name.value
                    translationY = (1f - name.value) * 14.dp.toPx()
                },
                style = MaterialTheme.typography.headlineMedium,
            )
            Box(Modifier.height(48.dp).padding(top = 20.dp)) {
                if (slow && loading) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
            }
        }
    }
}
