package com.firkat.fillin.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset

private val navigationSlideSpec = tween<IntOffset>(durationMillis = 300)

internal fun AnimatedContentTransitionScope<*>.slideNavigation(
    direction: SlideDirection
): ContentTransform = slideIntoContainer(direction, navigationSlideSpec) togetherWith
    slideOutOfContainer(direction, navigationSlideSpec)

internal fun AnimatedContentTransitionScope<*>.slideUpOverCurrentScreen(): ContentTransform =
    slideIntoContainer(SlideDirection.Up, navigationSlideSpec) togetherWith ExitTransition.KeepUntilTransitionsFinished

internal fun AnimatedContentTransitionScope<*>.slideDownOverPreviousScreen(): ContentTransform =
    EnterTransition.None togetherWith slideOutOfContainer(SlideDirection.Down, navigationSlideSpec)
