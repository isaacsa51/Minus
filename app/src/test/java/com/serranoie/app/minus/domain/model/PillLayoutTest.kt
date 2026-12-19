package com.serranoie.app.minus.domain.model

import com.serranoie.app.minus.domain.model.PillAction.CREDIT
import com.serranoie.app.minus.domain.model.PillAction.RECURRING
import com.serranoie.app.minus.domain.model.PillAction.SAVINGS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PillLayoutTest {

    @Test
    fun `layouts survive an encode and decode round trip`() {
        val layouts = listOf(
            PillLayout(listOf(listOf(SAVINGS), listOf(CREDIT, RECURRING))),
            PillLayout(listOf(listOf(RECURRING, CREDIT), listOf(SAVINGS))),
            PillLayout(listOf(listOf(SAVINGS, CREDIT, RECURRING))),
            PillLayout(emptyList()),
        )

        layouts.forEach { layout ->
            assertEquals(layout, PillLayout.decode(layout.encode()))
        }
    }

    @Test
    fun `encode writes slots split by bars and groups split by commas`() {
        val layout = PillLayout(listOf(listOf(SAVINGS), listOf(CREDIT, RECURRING)))

        assertEquals("S|C,R", layout.encode())
    }

    @Test
    fun `decode rejects unknown codes, duplicates and empty slots`() {
        listOf("S|X", "S|S", "S||R", "C,R,C", "S|C,", " S").forEach { raw ->
            assertNull(raw, PillLayout.decode(raw))
        }
    }

    @Test
    fun `a layout saved with the removed date button is rejected so the default is used`() {
        assertNull(PillLayout.decode("S|C,R|D"))
    }

    @Test
    fun `the default layout keeps savings alone and credit grouped with recurring`() {
        assertEquals(PillLayout.decode("S|C,R"), PillLayout.DEFAULT)
    }

    @Test
    fun `every preset holds the three pill buttons so switching presets never drops one`() {
        assertEquals(listOf("S|C,R", "S|C|R", "R,C|S", "S,C,R"), PillLayout.PRESETS.map { it.encode() })
        PillLayout.PRESETS.forEach { assertEquals(PillAction.entries.toSet(), it.actions) }
    }

    @Test
    fun `the default layout is the first preset`() {
        assertEquals(0, PillLayout.DEFAULT.presetIndex)
    }

    @Test
    fun `a layout matching no preset has no preset index`() {
        assertNull(PillLayout.decode("C,S")?.presetIndex)
    }

    @Test
    fun `picking a preset keeps the visible buttons and uses the preset order`() {
        assertEquals("R,C|S", PillLayout.DEFAULT.withPreset(2).encode())
        assertEquals("S|C", PillLayout.decode("C,S")!!.withPreset(1).encode())
    }

    @Test
    fun `the grouped preset puts every visible button in one connected group`() {
        assertEquals("S,C,R", PillLayout.DEFAULT.withPreset(3).encode())
        assertEquals(3, PillLayout.decode("S,C,R")?.presetIndex)
    }

    @Test
    fun `hiding a button removes it and showing it puts it back where its preset places it`() {
        val third = PillLayout.decode("R,C|S")!!

        assertEquals("R,C", third.toggle(SAVINGS).encode())
        assertEquals("R,C|S", third.toggle(SAVINGS).toggle(SAVINGS).encode())
    }

    @Test
    fun `showing a button on a layout matching no preset falls back to the first preset`() {
        assertEquals("S|C,R", PillLayout.decode("C,S")!!.toggle(RECURRING).encode())
    }

    @Test
    fun `without drops the action and any slot it leaves empty`() {
        val layout = PillLayout(listOf(listOf(SAVINGS), listOf(CREDIT, RECURRING)))

        assertEquals(PillLayout(listOf(listOf(CREDIT, RECURRING))), layout.without(SAVINGS))
        assertEquals(PillLayout(listOf(listOf(SAVINGS), listOf(RECURRING))), layout.without(CREDIT))
    }
}
