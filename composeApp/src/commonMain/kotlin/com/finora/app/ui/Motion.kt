package com.finora.app.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Single source of truth for durations and easing. */
object Motion {
    const val PRESS = 110
    const val MICRO = 180
    const val PAGE = 320
    const val CARD = 300
    const val STAGGER = 55
    const val MAX_STAGGERED = 7
    const val COUNT_UP = 700
    const val SPLASH = 1200L
    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    fun <T> tweenOr(reduced: Boolean, millis: Int, delayMillis: Int = 0): FiniteAnimationSpec<T> =
        if (reduced) snap() else tween(millis, delayMillis, FastOutSlowInEasing)

    fun <T> bouncy(reduced: Boolean): FiniteAnimationSpec<T> =
        if (reduced) snap() else spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow)
}

val LocalReducedMotion = staticCompositionLocalOf { false }

/** Shared-axis X: a short slide plus fade, direction follows the tab order. */
fun AnimatedContentTransitionScope<Int>.sharedAxis(reduced: Boolean): ContentTransform {
    if (reduced) return fadeIn(snap()) togetherWith fadeOut(snap())
    val direction = if (targetState > initialState) 1 else -1
    val slide = tween<androidx.compose.ui.unit.IntOffset>(Motion.PAGE, easing = Motion.Emphasized)
    return (slideInHorizontally(slide) { direction * it / 10 } + fadeIn(tween(Motion.PAGE - 90, 90))) togetherWith
        (slideOutHorizontally(slide) { -direction * it / 10 } + fadeOut(tween(90)))
}

/** Fade and slide up once, delayed by position. Items past [Motion.MAX_STAGGERED] appear at once. */
fun Modifier.entrance(index: Int, enabled: Boolean = true): Modifier = composed {
    val reduced = LocalReducedMotion.current
    val animate = enabled && !reduced && index < Motion.MAX_STAGGERED
    val progress = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (progress.value < 1f) {
            delay(index * Motion.STAGGER.toLong())
            progress.animateTo(1f, tween(Motion.CARD, easing = Motion.Emphasized))
        }
    }
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 18.dp.toPx()
    }
}

/** Clickable that scales down slightly while held. Keeps the ripple and screen reader semantics. */
fun Modifier.pressable(
    enabled: Boolean = true,
    role: Role = Role.Button,
    scaleTo: Float = 0.96f,
    onClick: () -> Unit,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val reduced = LocalReducedMotion.current
    val scale by animateFloatAsState(
        if (pressed && !reduced) scaleTo else 1f,
        Motion.tweenOr(reduced, Motion.PRESS),
    )
    graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(source, androidx.compose.material3.ripple(), enabled = enabled, role = role, onClick = onClick)
}
