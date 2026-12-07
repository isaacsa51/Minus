package com.serranoie.app.minus.presentation.ui.history.sections

import androidx.compose.animation.core.animate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity

internal fun collapseHeader(offset: Float, delta: Float, height: Float): Float =
    if (height <= 0f) 0f else (offset + delta).coerceIn(-height, 0f)

internal fun snapHeader(offset: Float, height: Float): Float =
    if (height > 0f && offset < -height / 2f) -height else 0f

internal fun headerDelta(delta: Float, preScroll: Boolean): Float =
    if ((delta < 0f) == preScroll) delta else 0f

internal fun headerProgress(offset: Float, range: Float): Float =
    if (range <= 0f) 0f else ((0f - offset) / range).coerceIn(0f, 1f)

@Stable
internal class CollapsingHeaderState(private val inverted: Boolean = false) {
    var height by mutableFloatStateOf(0f)
    var offset by mutableFloatStateOf(0f)

    val progress: Float get() = headerProgress(offset, height)

    private fun consume(delta: Float): Offset {
        val next = collapseHeader(offset, delta, height)
        val consumed = next - offset
        offset = next
        return Offset(0f, consumed)
    }

    val connection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
            if (inverted) {
                if (available.y > 0f) consume(-available.y).let { Offset(0f, -it.y) } else Offset.Zero
            } else consume(headerDelta(available.y, preScroll = true))

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
            if (inverted) {
                if (available.y < 0f) consume(-available.y).let { Offset(0f, -it.y) } else Offset.Zero
            } else consume(headerDelta(available.y, preScroll = false))

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            val target = snapHeader(offset, height)
            if (target != offset) animate(offset, target) { value, _ -> offset = value }
            return Velocity.Zero
        }
    }
}

@Composable
internal fun rememberCollapsingHeaderState(inverted: Boolean = false): CollapsingHeaderState =
    remember(inverted) { CollapsingHeaderState(inverted) }

@Composable
internal fun CollapsingHistoryHeader(
    state: CollapsingHeaderState,
    modifier: Modifier = Modifier,
    content: @Composable (collapse: Float) -> Unit,
) {
    SubcomposeLayout(modifier.clipToBounds()) { constraints ->
        val loose = constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
        fun slotHeight(slot: HeaderSlot, collapse: Float): Int =
            subcompose(slot) { content(collapse) }.maxOfOrNull { it.measure(loose).height } ?: 0
        val range = (slotHeight(HeaderSlot.Open, 0f) - slotHeight(HeaderSlot.Squashed, 1f)).coerceAtLeast(0).toFloat()
        state.height = range
        state.offset = state.offset.coerceIn(-range, 0f)
        val progress = headerProgress(state.offset, range)
        val placeables = subcompose(HeaderSlot.Live) { content(progress) }.map { it.measure(loose) }
        val width = placeables.maxOfOrNull { it.width } ?: constraints.minWidth
        val height = placeables.maxOfOrNull { it.height } ?: 0
        layout(width, height) { placeables.forEach { it.place(0, 0) } }
    }
}

private enum class HeaderSlot { Open, Squashed, Live }
