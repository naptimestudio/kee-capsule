package io.github.capsulelabz.keecapsule.ui.bottombar

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.capsulelabz.keecapsule.ui.theme.SheetBackground
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Downward speed, in px per second, at which letting go closes the drawer however far it moved. */
private const val FLING_VELOCITY = 1500f

/**
 * The create sheet as a drawer that slides up out of the bottom bar's top edge. It is drawn in
 * the space above the bar, so the bar stays visible and usable while it is open, and the screen
 * behind it is dimmed.
 *
 * @param visibleState Drives the open and close animations; set its target to open or close.
 * @param barHeight How far the bar reaches below this drawer, subtracted from the keyboard's
 *   height so the drawer sits right on top of the keyboard.
 * @param onClose Called for a tap on the dimmed area or Back.
 * @param onHidden Called once the close animation has finished.
 */
@Composable
fun CreateDrawer(
    visibleState: MutableTransitionState<Boolean>,
    barHeight: Dp,
    vaultOpen: Boolean,
    location: String,
    onAction: (action: CreateAction, groupName: String?) -> Unit,
    onClose: () -> Unit,
    onHidden: () -> Unit
) {
    LaunchedEffect(visibleState.isIdle, visibleState.currentState) {
        if (visibleState.isIdle && !visibleState.currentState) onHidden()
    }

    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visibleState = visibleState, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f))
                    .clickable(interactionSource = null, indication = null, onClick = onClose)
            )
        }

        AnimatedVisibility(
            visibleState = visibleState,
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            // Registered while open, after the screens' own Back handlers, so it runs first.
            BackHandler(onBack = onClose)

            // Dragging down follows the finger. Letting go past a third of the drawer's
            // height, or with a flick, closes it; otherwise it springs back. The offset
            // lives here, so every opening starts from zero.
            val scope = rememberCoroutineScope()
            val dragOffset = remember { Animatable(0f) }
            var panelHeight by remember { mutableIntStateOf(0) }
            val dragState = rememberDraggableState { delta ->
                scope.launch { dragOffset.snapTo((dragOffset.value + delta).coerceAtLeast(0f)) }
            }

            Surface(
                color = SheetBackground,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .consumeWindowInsets(PaddingValues(bottom = barHeight))
                    .imePadding()
                    .onSizeChanged { panelHeight = it.height }
                    .offset { IntOffset(0, dragOffset.value.roundToInt()) }
                    .draggable(
                        state = dragState,
                        orientation = Orientation.Vertical,
                        onDragStopped = { velocity ->
                            if (dragOffset.value > panelHeight / 3f || velocity > FLING_VELOCITY) {
                                onClose()
                            } else {
                                dragOffset.animateTo(0f)
                            }
                        }
                    )
            ) {
                CreateSheet(
                    vaultOpen = vaultOpen,
                    location = location,
                    onAction = onAction,
                    onClose = onClose
                )
            }
        }
    }
}
