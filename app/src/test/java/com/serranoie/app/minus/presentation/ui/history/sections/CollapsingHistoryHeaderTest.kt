package com.serranoie.app.minus.presentation.ui.history.sections

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CollapsingHistoryHeaderTest {

    @Test
    fun `scrolling down collapses the header by the scrolled amount`() {
        assertThat(collapseHeader(offset = 0f, delta = -40f, height = 300f)).isEqualTo(-40f)
    }

    @Test
    fun `the header never collapses past its own height`() {
        assertThat(collapseHeader(offset = -280f, delta = -100f, height = 300f)).isEqualTo(-300f)
    }

    @Test
    fun `growing the header back is clamped to fully open`() {
        assertThat(collapseHeader(offset = -300f, delta = 120f, height = 300f)).isEqualTo(-180f)
        assertThat(collapseHeader(offset = -20f, delta = 120f, height = 300f)).isEqualTo(0f)
    }

    @Test
    fun `a half collapsed header snaps to the nearest edge`() {
        assertThat(snapHeader(offset = -100f, height = 300f)).isEqualTo(0f)
        assertThat(snapHeader(offset = -200f, height = 300f)).isEqualTo(-300f)
    }

    @Test
    fun `an unmeasured header stays open`() {
        assertThat(snapHeader(offset = 0f, height = 0f)).isEqualTo(0f)
        assertThat(collapseHeader(offset = 0f, delta = -50f, height = 0f)).isEqualTo(0f)
    }

    @Test
    fun `squash progress goes from open to fully squashed across the collapse range`() {
        assertThat(headerProgress(offset = 0f, range = 120f)).isEqualTo(0f)
        assertThat(headerProgress(offset = -60f, range = 120f)).isEqualTo(0.5f)
        assertThat(headerProgress(offset = -120f, range = 120f)).isEqualTo(1f)
    }

    @Test
    fun `an unmeasured squash range reads as open`() {
        assertThat(headerProgress(offset = -60f, range = 0f)).isEqualTo(0f)
    }

    @Test
    fun `scrolling down collapses the header before the list moves`() {
        assertThat(headerDelta(delta = -30f, preScroll = true)).isEqualTo(-30f)
        assertThat(headerDelta(delta = -30f, preScroll = false)).isEqualTo(0f)
    }

    @Test
    fun `the header only grows back with the scroll left over at the top of the list`() {
        assertThat(headerDelta(delta = 30f, preScroll = true)).isEqualTo(0f)
        assertThat(headerDelta(delta = 30f, preScroll = false)).isEqualTo(30f)
    }

    @Test
    fun `an inverted header collapses in pre scroll and expands in post scroll`() {
        val state = CollapsingHeaderState(inverted = true).apply { height = 300f }

        val collapsed = state.connection.onPreScroll(Offset(0f, 40f), NestedScrollSource.UserInput)
        assertThat(collapsed).isEqualTo(Offset(0f, 40f))
        assertThat(state.offset).isEqualTo(-40f)

        val ignoredPreScroll = state.connection.onPreScroll(Offset(0f, -100f), NestedScrollSource.UserInput)
        assertThat(ignoredPreScroll).isEqualTo(Offset.Zero)
        assertThat(state.offset).isEqualTo(-40f)

        val restored = state.connection.onPostScroll(Offset.Zero, Offset(0f, -100f), NestedScrollSource.UserInput)
        assertThat(restored).isEqualTo(Offset(0f, -40f))
        assertThat(state.offset).isEqualTo(0f)
    }

    @Test
    fun `an inverted header ignores positive deltas in post scroll`() {
        val state = CollapsingHeaderState(inverted = true).apply { height = 300f }

        assertThat(state.connection.onPostScroll(Offset.Zero, Offset(0f, 30f), NestedScrollSource.UserInput))
            .isEqualTo(Offset.Zero)
    }
}
