package com.example.designsystem.component

import org.junit.Assert.assertEquals
import org.junit.Test

class ToastStateTest {
    @Test
    fun keepsOnlyTheNewestThree() {
        val state = ToastState()
        listOf("a", "b", "c", "d").forEach { state.show(it) }
        assertEquals(listOf("b", "c", "d"), state.toasts.map { it.message })
    }

    @Test
    fun identicalMessagesStayDistinct() {
        val state = ToastState()
        repeat(2) { state.show("same") }
        assertEquals(2, state.toasts.map { it.id }.distinct().size)
    }

    @Test
    fun removingOneLeavesTheOthers() {
        val state = ToastState()
        state.show("a")
        state.show("b")
        state.remove(state.toasts.first())
        assertEquals(listOf("b"), state.toasts.map { it.message })
    }
}
