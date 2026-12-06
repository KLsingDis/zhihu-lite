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

import com.github.zly2006.zhihu.data.AigcLevel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AigcScorerTest {
    @Test
    fun templateAndMarketingTextIsFlagged() {
        val verdict = AigcScorer.assess(aiStyleText)

        assertTrue(verdict.isHit)
        assertEquals(AigcLevel.HIGHLY_SUSPECTED, verdict.level)
        assertTrue(verdict.reasons.any { "营销词" in it })
        assertTrue(verdict.reasons.any { "模板化开头" in it })
    }

    @Test
    fun concretePersonalTextIsNotFlagged() {
        val verdict = AigcScorer.assess(humanStyleText)

        assertFalse(verdict.isHit)
        assertEquals(AigcLevel.NONE, verdict.level)
        assertTrue(verdict.reasons.isEmpty())
    }

    @Test
    fun shortTextIsSkipped() {
        val verdict = AigcScorer.assess("这个回答写得不错。")

        assertEquals(AigcLevel.NONE, verdict.level)
        assertEquals(0.0, verdict.score)
    }

    @Test
    fun blankAndNullTextIsSkipped() {
        assertEquals(AigcLevel.NONE, AigcScorer.assess(null as String?).level)
        assertEquals(AigcLevel.NONE, AigcScorer.assess("   \n  ").level)
    }

    @Test
    fun thresholdsOnlyChangeLevelNotScore() {
        val lenient = AigcScorer.assess(aiStyleText, AigcScoringConfig(suspectThreshold = 0.4, highThreshold = 0.6))
        val strict = AigcScorer.assess(aiStyleText, AigcScoringConfig(suspectThreshold = 0.9, highThreshold = 0.95))

        assertEquals(lenient.score, strict.score)
        assertTrue(lenient.level.ordinal >= strict.level.ordinal)
    }

    @Test
    fun featuresExposeExplainableCounts() {
        val features = AigcScorer.extractFeatures(normalizeAigcText(aiStyleText))

        assertEquals("在当今社会", features.templateOpening)
        assertTrue(features.marketingTerms.contains("底层逻辑"))
        assertTrue(features.parallelisms.any { it.startsWith("无论是") })
        assertTrue(features.paragraphCount >= 4)
        assertTrue(features.paragraphLengthCv < 0.5)
        assertTrue(features.concreteDetailDensity < 1.0)
    }

    @Test
    fun humanTextHasConcreteDetails() {
        val features = AigcScorer.extractFeatures(normalizeAigcText(humanStyleText))

        assertTrue(features.concreteDetailDensity >= 1.0)
        assertEquals(null, features.templateOpening)
        assertTrue(features.marketingTerms.isEmpty())
    }

    @Test
    fun htmlIsNormalizedAndKeepsParagraphBreaks() {
        val plain = normalizeAigcText(
            "<p>第一段内容，记录今天的配方。</p><p>第二段内容，写失败的原因。</p><p><b>第三段</b>内容，写改进方向。</p>",
        )

        assertFalse(plain.contains("<"))
        assertFalse(plain.contains(">"))
        assertEquals(3, plain.split('\n').size)
        assertTrue(plain.contains("第三段"))
    }

    @Test
    fun titleAndSummaryAreJoinedForScoring() {
        // 正文是真人叙事，单看正文不会命中；命中只能来自标题的模板开头和摘要的营销词/排比。
        val verdict = AigcScorer.assess(
            title = "在当今社会，普通人如何抓住机会",
            summary = "无论是个人还是企业，都要重视赋能、抓手、闭环、私域、公域、变现、流量、爆款、赛道、底层逻辑。",
            body = humanStyleText,
        )

        assertTrue(verdict.isHit)
        assertTrue(verdict.reasons.any { "模板化开头" in it })
        assertTrue(verdict.reasons.any { "营销词" in it })
    }
}

private val aiStyleText = """
    在当今社会，人工智能技术正以前所未有的速度改变着我们的生活。越来越多的人开始关注这一领域，并希望从中找到属于自己的机会。这不仅是一次技术革命，更是一场认知升级。

    首先，我们需要理解人工智能的底层逻辑。它不是简单的工具，而是一套完整的方法论。只有掌握了这套方法论，才能真正实现降本增效，打造属于自己的护城河。

    其次，无论是个人还是企业，都应该重视数据的价值。数据是新时代的石油，是驱动业务增长的核心动力。通过精细化的运营，我们可以提升用户的价值感，形成正向的闭环。

    最后，我想说的是，面对变化，我们不必焦虑。只要持续学习，保持开放的心态，就一定能够抓住风口，实现破圈。希望本文对你有所帮助，欢迎在评论区留言交流，点赞关注，我们一起共勉。
""".trimIndent()

private val humanStyleText = """
    上周三晚上十一点，我在厨房试了第五次戚风蛋糕。配方来自《小岛老师的蛋糕教室》，低筋面粉 60 克、牛奶 40 克、玉米油 35 克，蛋黄糊调到能挂住打蛋器尖端的程度。

    第一次烤的时候我忘了预热，170 度直接放进去，结果中间塌成一个大坑。第二次蛋白打到硬性发泡，翻拌的时候消泡了，出炉只有 3 厘米高。后来我把烤箱温度计塞进去才发现，面板显示 170 度，实际只有 150 度。

    现在这个配方我已经稳定做出 8 厘米高的成品，切面没有布丁层，冷藏一夜后口感更湿润。唯一的问题是脱模时边缘总会掉一点屑，我打算下次垫油纸试试。
""".trimIndent()
