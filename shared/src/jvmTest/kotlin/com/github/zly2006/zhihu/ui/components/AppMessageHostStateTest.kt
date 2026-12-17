package com.github.zly2006.zhihu.ui.components

import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AppMessageHostStateTest {
    private fun currentMessage(state: AppMessageHostState): String? {
        val data = state.snackbarHostState.currentSnackbarData ?: return null
        return data.visuals.message
    }

    @Test
    fun newMessageReplacesCurrentMessageAndShortTimeoutDismisses() = runTest {
        val state = AppMessageHostState(this, shortDurationMillis = 100L, longDurationMillis = 200L)

        state.show("第一条")
        runCurrent()
        assertEquals("第一条", currentMessage(state))

        state.show("第二条")
        runCurrent()
        assertEquals("第二条", currentMessage(state))

        advanceTimeBy(101L)
        runCurrent()
        assertNull(state.snackbarHostState.currentSnackbarData)
    }

    @Test
    fun longMessageUsesLongTimeout() = runTest {
        val state = AppMessageHostState(this, shortDurationMillis = 100L, longDurationMillis = 300L)

        state.show("长提示", long = true)
        runCurrent()
        advanceTimeBy(150L)
        runCurrent()
        assertEquals("长提示", currentMessage(state))

        advanceTimeBy(160L)
        runCurrent()
        assertNull(state.snackbarHostState.currentSnackbarData)
    }
}
