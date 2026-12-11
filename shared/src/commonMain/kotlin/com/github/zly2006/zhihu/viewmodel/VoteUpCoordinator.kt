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

import com.github.zly2006.zhihu.data.VoteUpState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * 赞同按钮的乐观更新与请求串行化。
 *
 * 点击后立刻切换界面状态（视觉反馈只受下一帧限制），网络请求在后台完成；连点时请求排队、
 * 只保留最后一次意图，失败则回滚到最后一次服务端确认的状态与计数。之前是等响应回来才改
 * [ArticleViewModel.voteUpState]，网络往返期间按钮毫无反应，双击点赞「慢」的观感即来自此。
 *
 * [submit] 返回服务端确认后的赞同数；返回 null 表示失败（调用方负责提示）。
 */
internal class VoteUpCoordinator(
    private val scope: CoroutineScope,
    private val currentState: () -> VoteUpState,
    private val currentCount: () -> Int?,
    private val onState: (VoteUpState) -> Unit,
    private val onCount: (Int?) -> Unit,
    private val submit: suspend (ZhihuApiEnvironment, VoteUpState) -> Int?,
) {
    private val mutex = Mutex()
    private var confirmedState = currentState()
    private var confirmedCount = currentCount()
    private var desiredState: VoteUpState? = null
    private var job: Job? = null

    /** 详情或缓存内容到手后同步「服务端已确认」的状态与计数，进行中的意图作废。 */
    fun syncConfirmed(state: VoteUpState, count: Int?) {
        confirmedState = state
        confirmedCount = count
        desiredState = null
        onState(state)
        onCount(count)
    }

    fun toggle(environment: ZhihuApiEnvironment, target: VoteUpState) {
        // 连点同一目标（例如双击已赞同的正文）不重复发请求。
        if (target == (desiredState ?: confirmedState)) return
        desiredState = target
        render(target)
        if (job?.isActive == true) return
        job = scope.launch {
            mutex.withLock {
                while (true) {
                    val next = desiredState ?: break
                    if (next == confirmedState) {
                        desiredState = null
                        render(next)
                        break
                    }
                    val serverCount = submit(environment, next)
                    if (serverCount == null) {
                        // 失败：丢弃这次意图并回滚；若期间用户已点向别处，继续发送最新意图。
                        if (desiredState == next) desiredState = null
                        render(desiredState ?: confirmedState)
                        if (desiredState == null) break else continue
                    }
                    confirmedState = next
                    confirmedCount = serverCount
                    if (desiredState == next) desiredState = null
                    render(desiredState ?: next)
                    if (desiredState == null) break
                }
            }
        }
    }

    private fun render(target: VoteUpState) {
        onState(target)
        onCount(adjustedVoteUpCount(confirmedCount ?: currentCount(), confirmedState, target))
    }
}

/**
 * 切换赞同状态后的展示计数：只有「赞同 ↔ 非赞同」会改变赞同数，反对不影响它。
 * 计数未知（null）时保持未知，由 UI 画占位骨架。
 */
internal fun adjustedVoteUpCount(count: Int?, from: VoteUpState, to: VoteUpState): Int? {
    if (count == null || from == to) return count
    val delta = when {
        from == VoteUpState.Up -> -1
        to == VoteUpState.Up -> 1
        else -> 0
    }
    return (count + delta).coerceAtLeast(0)
}
