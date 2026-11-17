package io.github.capsuleentropy.keecapsule.ui.vault

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.isActive

// How near the top or bottom edge a dragged row has to be before the list scrolls, and how fast it
// scrolls then: always the same speed, at any refresh rate.
private val EdgeZone = 72.dp
private val ScrollPerSecond = 600.dp
private const val NANOS_PER_SECOND = 1_000_000_000f

// The lift of the row being dragged.
private const val LIFT_SCALE = 1.03f
private val LiftShadow = 8.dp

/**
 * The open group in reorder mode: [draft]'s subgroups, then its entries, each with a drag handle.
 * A row can only be dragged within its own kind, because the file keeps subgroups and entries in
 * two separate lists and the app always shows the groups first. [listState] is the group's scroll
 * position, shared with its normal list. [onMove] is told each time a row passes its neighbour.
 * With [enabled] false (while the order is being saved) nothing can move.
 */
@Composable
internal fun ReorderList(
    draft: ReorderDraft,
    listState: LazyListState,
    enabled: Boolean,
    onMove: (isGroup: Boolean, from: Int, to: Int) -> Unit,
) {
    val density = LocalDensity.current
    val dragState = remember { DragState() }
    val currentDraft by rememberUpdatedState(draft)
    val currentOnMove by rememberUpdatedState(onMove)

    // Where a row is in its own kind's list, from its key; null when it is no longer there.
    fun indexOf(key: String): Int? = when {
        isGroupRowKey(key) -> currentDraft.groups.indexOfFirst { groupRowKey(it.uuid) == key }
        else -> currentDraft.entries.indexOfFirst { entryRowKey(it.uuid) == key }
    }.takeIf { it >= 0 }

    // Every move, dragged or from TalkBack, goes through here. The list keeps the row at its top
    // by key, so a row moved past the top row would end up above the screen and the rows would
    // jump under the finger. Keeping the top position by index leaves every other row in place.
    fun move(isGroup: Boolean, from: Int, to: Int) {
        listState.requestScrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        currentOnMove(isGroup, from, to)
    }

    // Whether the list has laid out the last swap. Until then, what it reports no longer matches
    // the drag offset, and a scroll would undo the position that [move] asked it to keep.
    fun swapLaidOut(dragged: LazyListItemInfo): Boolean {
        val awaited = dragState.awaitedIndex ?: return true
        if (dragged.index != awaited) return false
        dragState.awaitedIndex = null
        return true
    }

    // Where the dragged row is drawn: under the finger, but never past the top or bottom of the
    // list, nor past the first or last row of its own kind, as it cannot pass rows of the other
    // kind. A finger moved over the bars around the list leaves the row in sight at that edge, and
    // one moved over rows of the other kind leaves it at the end of its own.
    fun draggedTop(dragged: LazyListItemInfo): Float {
        val info = listState.layoutInfo
        val groupCount = currentDraft.groups.size
        val isGroup = isGroupRowKey(dragged.key as String)
        // Where the first and last rows of the dragged row's kind are in the list.
        val first = if (isGroup) 0 else groupCount
        val last = if (isGroup) groupCount - 1 else groupCount + currentDraft.entries.size - 1
        var highest = info.viewportStartOffset
        var lowest = info.viewportEndOffset - dragged.size
        for (item in info.visibleItemsInfo) {
            if (item.index == first) highest = maxOf(highest, item.offset)
            if (item.index == last) lowest = minOf(lowest, item.offset + item.size - dragged.size)
        }
        return (dragged.offset + dragState.offset).coerceIn(highest.toFloat(), maxOf(highest, lowest).toFloat())
    }

    // How far the dragged row is drawn from where the list has laid it out.
    fun liftOffset(key: String): Float {
        val dragged = listState.itemInfo(key) ?: return dragState.offset
        return draggedTop(dragged) - dragged.offset
    }

    // Swaps the dragged row with the neighbour of its own kind that its middle has reached.
    fun swapIfPassed() {
        val key = dragState.key ?: return
        val dragged = listState.itemInfo(key) ?: return
        if (!swapLaidOut(dragged)) return
        val middle = draggedTop(dragged) + dragged.size / 2f
        val target = listState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
            val other = info.key as? String
            other != null && other != key && sameKind(other, key) && middle >= info.offset &&
                middle < info.offset + info.size
        } ?: return
        val from = indexOf(key) ?: return
        val to = indexOf(target.key as String) ?: return
        // The row lands where the one it passed was; the drag offset takes up the difference so
        // the row stays under the finger.
        val landing = if (to < from) target.offset else target.offset + target.size - dragged.size
        dragState.offset += dragged.offset - landing
        dragState.awaitedIndex = target.index
        move(isGroupRowKey(key), from, to)
    }

    // Scrolls at a steady speed while the dragged row is held near the top or bottom edge. Only
    // towards an edge the row has been away from, or that the finger has gone towards since it
    // picked the row up, so a row picked up near an edge does not set the list scrolling under it
    // as it is dragged away. Only while there are rows of its own kind left to pass that way. And
    // never so far that the row's own place leaves the screen, which would end the drag.
    LaunchedEffect(dragState.key) {
        if (dragState.key == null) return@LaunchedEffect
        val zone = with(density) { EdgeZone.toPx() }
        val speed = with(density) { ScrollPerSecond.toPx() }
        var lastFrame = withFrameNanos { it }
        var beenAwayFromTop = false
        var beenAwayFromBottom = false
        while (isActive) {
            val frame = withFrameNanos { it }
            // Each step covers the time since the last frame, so the speed does not depend on how
            // often the screen draws.
            val seconds = (frame - lastFrame) / NANOS_PER_SECOND
            lastFrame = frame
            val key = dragState.key ?: break
            val dragged = listState.itemInfo(key) ?: continue
            if (!swapLaidOut(dragged)) continue
            val index = indexOf(key) ?: continue
            val ofKind = if (isGroupRowKey(key)) currentDraft.groups else currentDraft.entries
            val lastIndex = ofKind.lastIndex
            val info = listState.layoutInfo
            val top = draggedTop(dragged)
            val bottom = top + dragged.size
            val nearTop = top < info.viewportStartOffset + zone
            val nearBottom = bottom > info.viewportEndOffset - zone
            if (!nearTop) beenAwayFromTop = true
            if (!nearBottom) beenAwayFromBottom = true
            // The edge to scroll towards, and how far the list can go before the row's own place
            // leaves the screen.
            val (edge, room) = when {
                nearTop && index > 0 && (beenAwayFromTop || dragState.moved < 0) ->
                    -1 to info.viewportEndOffset - (dragged.offset + dragged.size)

                nearBottom && index < lastIndex && (beenAwayFromBottom || dragState.moved > 0) ->
                    1 to dragged.offset - info.viewportStartOffset

                else -> continue
            }
            val step = (speed * seconds).coerceAtMost(room.coerceAtLeast(0).toFloat())
            if (step > 0f) {
                // The row has to stay under the finger while the list moves beneath it.
                dragState.offset += listState.scrollBy(edge * step)
                swapIfPassed()
            }
        }
    }

    // A row, at [index] among the [count] rows of its kind: lifted while it is the one dragged,
    // and with Move up and Move down for TalkBack where there is room.
    @Composable
    fun LazyItemScope.ReorderItem(
        key: String,
        isGroup: Boolean,
        index: Int,
        count: Int,
        title: String,
        subtitle: String,
        customIcon: ByteArray?,
    ) {
        val canMoveUp = enabled && index > 0
        val canMoveDown = enabled && index < count - 1
        ReorderRow(
            title = title,
            subtitle = subtitle,
            customIcon = customIcon,
            isGroup = isGroup,
            onMoveUp = if (canMoveUp) ({ move(isGroup, index, index - 1) }) else null,
            onMoveDown = if (canMoveDown) ({ move(isGroup, index, index + 1) }) else null,
            modifier = if (dragState.key == key) Modifier.lifted { liftOffset(key) } else Modifier.animateItem(),
            handleModifier = if (enabled) {
                Modifier.dragHandle(dragState, key, ::swapIfPassed)
            } else {
                Modifier.alpha(0.4f)
            },
        )
    }

    LazyColumn(state = listState, contentPadding = PaddingValues(bottom = ListBottomPadding)) {
        itemsIndexed(draft.groups, key = { _, child -> groupRowKey(child.uuid) }) { index, child ->
            ReorderItem(
                key = groupRowKey(child.uuid),
                isGroup = true,
                index = index,
                count = draft.groups.size,
                title = child.name,
                subtitle = groupSubtitle(child),
                customIcon = child.customIcon,
            )
        }
        itemsIndexed(draft.entries, key = { _, entry -> entryRowKey(entry.uuid) }) { index, entry ->
            ReorderItem(
                key = entryRowKey(entry.uuid),
                isGroup = false,
                index = index,
                count = draft.entries.size,
                title = entry.title,
                subtitle = entrySubtitle(entry),
                customIcon = entry.customIcon,
            )
        }
    }
}

/**
 * Which row is being dragged and how far the finger has taken it from where the list has laid it
 * out. The row is drawn there, short of the list's edges.
 */
private class DragState {
    var key by mutableStateOf<String?>(null)
    var offset by mutableFloatStateOf(0f)

    // How far the finger has gone since it picked the row up: up when negative.
    var moved = 0f

    // Where the list has to show the dragged row before the next swap is looked for.
    var awaitedIndex: Int? = null

    fun start(key: String) {
        this.key = key
        offset = 0f
        moved = 0f
        awaitedIndex = null
    }

    fun dragBy(amount: Float) {
        offset += amount
        moved += amount
    }

    fun reset() {
        key = null
        offset = 0f
        moved = 0f
        awaitedIndex = null
    }
}

private fun sameKind(a: String, b: String) = isGroupRowKey(a) == isGroupRowKey(b)

private fun LazyListState.itemInfo(key: String): LazyListItemInfo? =
    layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }

/** The row being dragged, drawn [translation] from its place, slightly lifted and above the others. */
private fun Modifier.lifted(translation: () -> Float): Modifier = this
    .zIndex(1f)
    .graphicsLayer {
        translationY = translation()
        scaleX = LIFT_SCALE
        scaleY = LIFT_SCALE
        shadowElevation = LiftShadow.toPx()
        shape = RoundedCornerShape(12.dp)
        clip = false
    }

/**
 * The drag on a row's handle: it starts at once, with no long press to wait for. [onDrag] runs
 * after each movement. It only reads state, so the one from the first composition stays good.
 * While a row is being dragged, a second finger on another handle is ignored, and only the
 * gesture that picked a row up puts it down.
 */
private fun Modifier.dragHandle(dragState: DragState, key: String, onDrag: () -> Unit): Modifier = pointerInput(key) {
    var holding = false
    fun putDown() {
        if (holding) dragState.reset()
        holding = false
    }
    try {
        detectDragGestures(
            onDragStart = {
                holding = dragState.key == null
                if (holding) dragState.start(key)
            },
            onDrag = { change, amount ->
                if (holding) {
                    change.consume()
                    dragState.dragBy(amount.y)
                    onDrag()
                }
            },
            onDragEnd = { putDown() },
            onDragCancel = { putDown() },
        )
    } finally {
        // A gesture cut short, as when the rows stop taking touches while the order is saved or
        // the row leaves the list, reports neither its end nor a cancel.
        putDown()
    }
}
