package com.d4viddf.hyperbridge.ui.panel

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.ColumnScope

internal val Grey = Color(0xFF8E8E93)
internal val Tile = Color(0xFF1C1C1E)

/** The camera hole, just above the sheet. */
private val ISLAND_ORIGIN = TransformOrigin(0.5f, 0f)
private const val FLING = 1_200f

/** Black card that grows out of the island. Closes on a tap outside, a swipe up or back. */
@Composable
internal fun IslandSheet(onClosed: () -> Unit, content: @Composable ColumnScope.(close: () -> Unit) -> Unit) {
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    val close = { visible.targetState = false }
    val scope = rememberCoroutineScope()
    val drag = remember { Animatable(0f) }
    val closeDistance = with(LocalDensity.current) { 80.dp.toPx() }
    LaunchedEffect(visible.isIdle, visible.currentState) {
        if (visible.isIdle && !visible.currentState) onClosed()
    }
    BackHandler(onBack = close)
    Box(
        Modifier
            .fillMaxSize()
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = close)
            .statusBarsPadding()
            .padding(12.dp)
    ) {
        AnimatedVisibility(
            visibleState = visible,
            enter = scaleIn(spring(dampingRatio = 0.75f, stiffness = 380f), 0.25f, ISLAND_ORIGIN) + fadeIn(tween(120)),
            exit = scaleOut(tween(180), 0.25f, ISLAND_ORIGIN) + fadeOut(tween(180))
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, drag.value.roundToInt()) }
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { delta ->
                            scope.launch { drag.snapTo((drag.value + delta).coerceAtMost(0f)) }
                        },
                        onDragStopped = { velocity ->
                            if (drag.value < -closeDistance || velocity < -FLING) close() else drag.animateTo(0f)
                        }
                    )
                    .clip(RoundedCornerShape(36.dp))
                    .background(Color.Black)
                    // Swallows taps so only the outside closes the panel.
                    .clickable(remember { MutableInteractionSource() }, indication = null) {}
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                content(close)
            }
        }
    }
}
