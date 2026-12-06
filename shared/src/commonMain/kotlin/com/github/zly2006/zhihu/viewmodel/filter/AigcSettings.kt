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

package com.github.zly2006.zhihu.viewmodel.filter

import com.github.zly2006.zhihu.platform.SettingsStore

/** 命中 AIGC 判定后的处理方式。 */
enum class AigcAction(
    val key: String,
    val label: String,
    val description: String,
) {
    /** 只画标记，列表顺序与内容完全不变。 */
    MARK("mark", "仅标记", "在卡片上显示标记，不改变列表顺序"),

    /** 标记 + 稳定后移，不隐藏。 */
    DEMOTE("demote", "标记并降权", "命中内容保持可见，但会稳定排到当前页末尾"),

    /** 标记 + 直接移除。 */
    HIDE("hide", "标记并隐藏", "命中内容直接从列表中移除，可通过关闭开关恢复"),
    ;

    companion object {
        fun fromKey(key: String?): AigcAction = entries.firstOrNull { it.key == key } ?: MARK
    }
}

/**
 * 端侧 AIGC 识别设置。
 *
 * 默认关闭：规则法的误伤率在拿到人工标注样本前无法证明可接受，
 * PRD 要求「误伤率可接受后再默认开启」，所以首次安装不能替用户做这个决定。
 */
data class AigcSettings(
    val enabled: Boolean = false,
    val suspectThreshold: Double = DEFAULT_SUSPECT_THRESHOLD,
    val highThreshold: Double = DEFAULT_HIGH_THRESHOLD,
    val action: AigcAction = AigcAction.MARK,
) {
    val scoringConfig: AigcScoringConfig
        get() = AigcScoringConfig(
            suspectThreshold = suspectThreshold,
            highThreshold = highThreshold,
        )

    companion object {
        const val ENABLED_KEY = "aigcAutoEnabled"
        const val SUSPECT_THRESHOLD_KEY = "aigcSuspectThreshold"
        const val HIGH_THRESHOLD_KEY = "aigcHighThreshold"
        const val ACTION_KEY = "aigcAction"

        const val DEFAULT_SUSPECT_THRESHOLD = 0.45
        const val DEFAULT_HIGH_THRESHOLD = 0.70

        /** 阈值可调范围；低于 0.2 几乎全命中，高于 0.9 规则法很难达到。 */
        const val MIN_THRESHOLD = 0.20
        const val MAX_THRESHOLD = 0.90

        val DEFAULT = AigcSettings()
    }
}

fun SettingsStore.toAigcSettings(): AigcSettings {
    val suspect = getFloat(AigcSettings.SUSPECT_THRESHOLD_KEY, AigcSettings.DEFAULT_SUSPECT_THRESHOLD.toFloat())
        .toDouble()
        .coerceIn(AigcSettings.MIN_THRESHOLD, AigcSettings.MAX_THRESHOLD)
    val high = getFloat(AigcSettings.HIGH_THRESHOLD_KEY, AigcSettings.DEFAULT_HIGH_THRESHOLD.toFloat())
        .toDouble()
        .coerceIn(suspect + 0.05, AigcSettings.MAX_THRESHOLD)
    return AigcSettings(
        enabled = getBoolean(AigcSettings.ENABLED_KEY, false),
        suspectThreshold = suspect,
        highThreshold = high,
        action = AigcAction.fromKey(getStringOrNull(AigcSettings.ACTION_KEY)),
    )
}

fun SettingsStore.putAigcSettings(settings: AigcSettings) {
    putBoolean(AigcSettings.ENABLED_KEY, settings.enabled)
    putFloat(AigcSettings.SUSPECT_THRESHOLD_KEY, settings.suspectThreshold.toFloat())
    putFloat(AigcSettings.HIGH_THRESHOLD_KEY, settings.highThreshold.toFloat())
    putString(AigcSettings.ACTION_KEY, settings.action.key)
}
