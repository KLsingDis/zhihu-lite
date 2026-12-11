/*
 * Zhihu++ - Free & Ad-Free Zhihu client for all platforms.
 * Copyright (C) 2024-2026, zly2006 <i@zly2006.me>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation (version 3 only).
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.github.zly2006.zhihu.viewmodel

import com.github.zly2006.zhihu.account.ZhihuAccountClient
import com.github.zly2006.zhihu.data.VoteUpState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class VoteUpCoordinatorTest {
    /** 协调器只把环境原样转交给 submit 替身，测试里不需要真的发请求。 */
    private object NoopEnvironment : ZhihuApiEnvironment {
        override val accountClient: ZhihuAccountClient? = null

        override suspend fun handleFetchFailure(tag: String?, error: Exception): Unit = throw error
    }

    /**
     * 协调器自己的 scope。`backgroundScope` 在本项目的 coroutines 版本下不会被
     * `advanceUntilIdle` 驱动，用测试调度器显式建一个，请求才会随虚拟时间推进。
     */
    private fun TestScope.newTestScope(): CoroutineScope =
        CoroutineScope(StandardTestDispatcher(testScheduler) + Job())

    private fun serverCount(state: VoteUpState): Int = when (state) {
        VoteUpState.Up -> 101
        VoteUpState.Down -> 100
        VoteUpState.Neutral -> 100
    }

    @Test
    fun tapFlipsStateAndCountBeforeRequestCompletes() = runTest {
        var state = VoteUpState.Neutral
        var count: Int? = 100
        val gate = CompletableDeferred<Unit>()
        val coordinator = VoteUpCoordinator(
            scope = newTestScope(),
            currentState = { state },
            currentCount = { count },
            onState = { state = it },
            onCount = { count = it },
            submit = { _, target ->
                gate.await()
                serverCount(target)
            },
        )

        coordinator.toggle(environment = NoopEnvironment, target = VoteUpState.Up)

        // 不等网络：同一帧内就要看到已赞同与 +1，视觉反馈才不会被往返延迟拖住。
        assertEquals(VoteUpState.Up, state)
        assertEquals(101, count)

        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(VoteUpState.Up, state)
        assertEquals(101, count)
    }

    @Test
    fun rapidTapsKeepOnlyLatestIntentAfterInFlightRequest() = runTest {
        var state = VoteUpState.Neutral
        var count: Int? = 100
        val gate = CompletableDeferred<Unit>()
        val submitted = mutableListOf<VoteUpState>()
        val coordinator = VoteUpCoordinator(
            scope = newTestScope(),
            currentState = { state },
            currentCount = { count },
            onState = { state = it },
            onCount = { count = it },
            submit = { _, target ->
                submitted += target
                if (target == VoteUpState.Up) gate.await()
                serverCount(target)
            },
        )

        coordinator.toggle(environment = NoopEnvironment, target = VoteUpState.Up)
        runCurrent()
        // 第一个请求还在飞，用户又点回未赞同：界面立刻回到 100，但请求排队而不是并发。
        coordinator.toggle(environment = NoopEnvironment, target = VoteUpState.Neutral)
        assertEquals(VoteUpState.Neutral, state)
        assertEquals(100, count)
        assertEquals(listOf(VoteUpState.Up), submitted)

        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf(VoteUpState.Up, VoteUpState.Neutral), submitted)
        assertEquals(VoteUpState.Neutral, state)
        assertEquals(100, count)
    }

    @Test
    fun duplicateTapOnSameTargetDoesNotSendAgain() = runTest {
        var state = VoteUpState.Neutral
        var count: Int? = 100
        val submitted = mutableListOf<VoteUpState>()
        val coordinator = VoteUpCoordinator(
            scope = newTestScope(),
            currentState = { state },
            currentCount = { count },
            onState = { state = it },
            onCount = { count = it },
            submit = { _, target ->
                submitted += target
                serverCount(target)
            },
        )

        coordinator.toggle(environment = NoopEnvironment, target = VoteUpState.Up)
        advanceUntilIdle()
        // 已赞同后再次双击正文（VoteUpOnly）不应发出「取消赞同」以外的多余请求。
        coordinator.toggle(environment = NoopEnvironment, target = VoteUpState.Up)
        advanceUntilIdle()

        assertEquals(listOf(VoteUpState.Up), submitted)
        assertEquals(VoteUpState.Up, state)
    }

    @Test
    fun failedRequestRollsBackToConfirmedValues() = runTest {
        var state = VoteUpState.Neutral
        var count: Int? = 100
        val coordinator = VoteUpCoordinator(
            scope = newTestScope(),
            currentState = { state },
            currentCount = { count },
            onState = { state = it },
            onCount = { count = it },
            submit = { _, _ -> null },
        )

        coordinator.toggle(environment = NoopEnvironment, target = VoteUpState.Up)
        assertEquals(101, count)

        advanceUntilIdle()
        assertEquals(VoteUpState.Neutral, state)
        assertEquals(100, count)
    }

    @Test
    fun confirmedCountFromDetailBecomesOptimisticBaseline() = runTest {
        var state = VoteUpState.Neutral
        var count: Int? = null
        val coordinator = VoteUpCoordinator(
            scope = newTestScope(),
            currentState = { state },
            currentCount = { count },
            onState = { state = it },
            onCount = { count = it },
            submit = { _, target -> if (target == VoteUpState.Up) 1395 else 1394 },
        )

        // 详情回填之前计数未知：乐观切换也只能保持未知，UI 继续画占位骨架。
        coordinator.toggle(environment = NoopEnvironment, target = VoteUpState.Up)
        assertNull(count)
        advanceUntilIdle()

        // 详情到达后以服务端值 1395 为基线，取消赞同应显示 1394。
        coordinator.syncConfirmed(VoteUpState.Up, 1395)
        assertEquals(VoteUpState.Up, state)
        assertEquals(1395, count)

        coordinator.toggle(environment = NoopEnvironment, target = VoteUpState.Neutral)
        assertEquals(1394, count)
        advanceUntilIdle()
        assertEquals(1394, count)
    }

    @Test
    fun adjustedCountOnlyMovesOnVoteUpTransitions() {
        assertNull(adjustedVoteUpCount(null, VoteUpState.Neutral, VoteUpState.Up))
        assertEquals(101, adjustedVoteUpCount(100, VoteUpState.Neutral, VoteUpState.Up))
        assertEquals(99, adjustedVoteUpCount(100, VoteUpState.Up, VoteUpState.Neutral))
        assertEquals(99, adjustedVoteUpCount(100, VoteUpState.Up, VoteUpState.Down))
        // 反对不改变赞同数。
        assertEquals(100, adjustedVoteUpCount(100, VoteUpState.Neutral, VoteUpState.Down))
        assertEquals(100, adjustedVoteUpCount(100, VoteUpState.Down, VoteUpState.Neutral))
        // 不会把计数减成负数。
        assertEquals(0, adjustedVoteUpCount(0, VoteUpState.Up, VoteUpState.Neutral))
    }
}
