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

import com.fleeksoft.ksoup.Ksoup
import com.github.zly2006.zhihu.data.AigcLevel
import com.github.zly2006.zhihu.data.AigcVerdict
import com.github.zly2006.zhihu.data.DataHolder
import com.github.zly2006.zhihu.data.FeedDisplayItem
import kotlin.math.sqrt

/**
 * 端侧 AIGC 判定的可调阈值。
 *
 * [suspectThreshold] 决定「疑似」起点，[highThreshold] 决定「高度疑似」起点；
 * 两个阈值都由设置页调整，判定本身只依赖这两个数，方便样本评估时复算。
 */
data class AigcScoringConfig(
    val suspectThreshold: Double = 0.45,
    val highThreshold: Double = 0.70,
)

/** 文本特征快照，保留原始计数，报告和单测都可以直接读。 */
data class AigcTextFeatures(
    val charCount: Int = 0,
    val paragraphCount: Int = 0,
    /** 段落长度的变异系数（标准差 / 均值），越小越均匀。 */
    val paragraphLengthCv: Double = 1.0,
    val templateOpening: String? = null,
    val templateClosing: String? = null,
    val parallelisms: List<String> = emptyList(),
    val marketingTerms: List<String> = emptyList(),
    /** 每 300 字里的具体细节数量（数字、单位、书名、英文词），越高越像真人写作。 */
    val concreteDetailDensity: Double = 0.0,
)

/**
 * 端侧规则打分器。
 *
 * 只做纯文本统计，不联网、不调用模型；所有结论都必须能还原成 [AigcTextFeatures] 里的数字，
 * 这是「可解释、可抽样复核」的前提。规则法天然有误伤，因此默认关闭，
 * 并且在文本过短时直接放弃判定，避免把一句短评误标成 AIGC。
 */
object AigcScorer {
    /** 少于这个字数时特征统计不稳定，直接判未命中。 */
    const val MIN_TEXT_LENGTH = 120

    fun assess(
        text: String?,
        config: AigcScoringConfig = AigcScoringConfig(),
    ): AigcVerdict {
        val plain = normalizeAigcText(text)
        if (plain.length < MIN_TEXT_LENGTH) {
            return AigcVerdict(level = AigcLevel.NONE, score = 0.0)
        }
        val features = extractFeatures(plain)
        val scored = scoreFeatures(features)
        val level = when {
            scored.score >= config.highThreshold -> AigcLevel.HIGHLY_SUSPECTED
            scored.score >= config.suspectThreshold -> AigcLevel.SUSPECTED
            else -> AigcLevel.NONE
        }
        return AigcVerdict(
            level = level,
            score = scored.score,
            // 未命中不展示依据，避免详情页为「正常内容」堆一串否定说明。
            reasons = if (level == AigcLevel.NONE) emptyList() else scored.reasons,
        )
    }

    fun assess(
        title: String?,
        summary: String?,
        body: String?,
        config: AigcScoringConfig = AigcScoringConfig(),
    ): AigcVerdict = assess(
        listOfNotNull(
            title?.takeIf { it.isNotBlank() },
            summary?.takeIf { it.isNotBlank() },
            body?.takeIf { it.isNotBlank() },
        ).joinToString("\n"),
        config,
    )

    fun extractFeatures(plain: String): AigcTextFeatures {
        val paragraphs = plain
            .split('\n')
            .map { it.trim() }
            .filter { it.length >= 8 }
        val paragraphLengths = paragraphs.map { it.length }
        val paragraphCv = if (paragraphLengths.size >= 3) {
            val mean = paragraphLengths.average()
            if (mean <= 0.0) {
                1.0
            } else {
                val variance = paragraphLengths.sumOf { (it - mean) * (it - mean) } / paragraphLengths.size
                sqrt(variance) / mean
            }
        } else {
            1.0
        }
        val detailCount = countConcreteDetails(plain)
        return AigcTextFeatures(
            charCount = plain.length,
            paragraphCount = paragraphs.size,
            paragraphLengthCv = paragraphCv,
            templateOpening = templateOpenings.firstOrNull { plain.startsWith(it) }
                ?: templateOpeningPatterns.firstOrNull { it.containsMatchIn(plain.take(60)) }?.let { "随着……的发展/普及" },
            templateClosing = templateClosings.firstOrNull { plain.trimEnd('。', '！', '!', '.', ' ', '\n').endsWith(it) },
            parallelisms = detectParallelisms(plain),
            marketingTerms = marketingTerms.filter { plain.contains(it) },
            concreteDetailDensity = detailCount * 300.0 / plain.length.coerceAtLeast(1),
        )
    }

    private fun scoreFeatures(features: AigcTextFeatures): ScoredAigc {
        var score = 0.0
        val reasons = mutableListOf<String>()

        if (features.marketingTerms.isNotEmpty()) {
            val density = features.marketingTerms.size * 300.0 / features.charCount.coerceAtLeast(1)
            val contribution = (density / 1.5).coerceIn(0.0, 1.0) * 0.30
            if (contribution >= 0.10) {
                val shown = features.marketingTerms.take(4).joinToString("、")
                reasons += "营销词密度偏高：$shown（${features.marketingTerms.size} 处）"
            }
            score += contribution
        }

        features.templateOpening?.let {
            score += 0.12
            reasons += "模板化开头：「$it」"
        }
        features.templateClosing?.let {
            score += 0.12
            reasons += "模板化结尾：「$it」"
        }

        if (features.paragraphCount >= 4) {
            val uniformity = (1.0 - features.paragraphLengthCv / 0.5).coerceIn(0.0, 1.0)
            if (uniformity >= 0.5) {
                reasons += "段落长度过于均匀（${features.paragraphCount} 段，变异系数 ${formatAigcRatio(features.paragraphLengthCv)}）"
            }
            score += uniformity * 0.20
        }

        if (features.parallelisms.isNotEmpty()) {
            score += (features.parallelisms.size * 0.08).coerceAtMost(0.16)
            reasons += "空泛排比：${features.parallelisms.take(3).joinToString("、")}"
        }

        if (features.concreteDetailDensity < 1.0) {
            val lackDetail = (1.0 - features.concreteDetailDensity).coerceIn(0.0, 1.0)
            if (lackDetail >= 0.6) {
                reasons += "具体细节偏少（每 300 字仅 ${formatAigcRatio(features.concreteDetailDensity)} 处数字/单位/引用）"
            }
            score += lackDetail * 0.20
        }

        return ScoredAigc(score.coerceIn(0.0, 1.0), reasons)
    }
}

/** 把 HTML 正文归一成纯文本；段落之间保留换行，供段落均匀度统计使用。 */
fun normalizeAigcText(text: String?): String {
    if (text.isNullOrBlank()) return ""
    val plain = if ('<' in text && '>' in text) {
        val document = Ksoup.parse(text)
        document.select(".invisible").forEach { it.remove() }
        // 直接取 .text() 会把所有段落压成一行，段落均匀度特征就失效了；
        // 按块级元素逐个取文本，才能保住「几段、每段多长」这个信号。
        val blocks = document
            .select("p, li, h1, h2, h3, h4, h5, h6")
            .map { it.text().trim() }
            .filter { it.isNotEmpty() }
        if (blocks.isNotEmpty()) blocks.joinToString("\n") else document.text()
    } else {
        text
    }
    return plain
        .replace('\u00A0', ' ')
        .replace("\r\n", "\n")
        .replace('\r', '\n')
        .lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .joinToString("\n")
}

/** 卡片可用于判定的文本：优先完整正文，退化到摘要，再退化到标题。 */
fun FeedDisplayItem.aigcAssessmentText(): String {
    val body = when (val content = raw) {
        is DataHolder.Answer -> content.content
        is DataHolder.Article -> content.content
        is DataHolder.Pin -> content.contentHtml
        else -> null
    } ?: content
    return buildString {
        append(title)
        if (!body.isNullOrBlank()) {
            append('\n').append(body)
        } else if (!summary.isNullOrBlank()) {
            append('\n').append(summary)
        }
    }
}

private data class ScoredAigc(
    val score: Double,
    val reasons: List<String>,
)

private fun formatAigcRatio(value: Double): String {
    val percent = (value * 100).toInt()
    return "${percent / 100}.${(percent % 100).toString().padStart(2, '0')}"
}

/** 模板化开头：只匹配非常典型、几乎不会出现在真人叙事里的说法。 */
private val templateOpenings = listOf(
    "在当今社会",
    "在当今这个",
    "在如今这个",
    "在这个信息爆炸的时代",
    "随着科技的飞速发展",
    "随着社会的不断发展",
    "随着时代的发展",
    "众所周知",
    "不可否认的是",
)

/** 「随着 X 的 Y」这类万能开头，用正则兜住不同中间词。 */
private val templateOpeningPatterns = listOf(
    Regex("^随着[^，。！？]{2,20}(发展|普及|进步|加快|提升)"),
)

private val templateClosings = listOf(
    "总而言之",
    "综上所述",
    "总之",
    "以上就是本文的全部内容",
    "希望本文对你有所帮助",
    "希望对你有帮助",
    "让我们一起期待",
    "欢迎在评论区留言",
    "点赞关注",
    "点赞收藏",
    "持续关注",
    "共勉",
)

private val parallelismPatterns = listOf(
    "不仅" to "而且",
    "不但" to "而且",
    "无论是" to "还是",
    "一方面" to "另一方面",
    "不是" to "而是",
    "与其" to "不如",
)

private fun detectParallelisms(plain: String): List<String> {
    val hits = mutableListOf<String>()
    parallelismPatterns.forEach { (first, second) ->
        if (plain.contains(first) && plain.contains(second)) {
            hits += "$first…$second"
        }
    }
    if (plain.contains("首先") && plain.contains("其次") && plain.contains("最后")) {
        hits += "首先…其次…最后"
    } else if (plain.contains("首先") && plain.contains("其次")) {
        hits += "首先…其次"
    }
    return hits
}

/**
 * 营销词表。
 *
 * 只统计「领域黑话」和「催互动话术」，不放「学习」「工作」这类日常词，
 * 否则正常经验分享会被大面积误伤。
 */
private val marketingTerms = listOf(
    "赋能",
    "抓手",
    "闭环",
    "私域",
    "公域",
    "变现",
    "流量",
    "爆款",
    "赛道",
    "底层逻辑",
    "认知升级",
    "干货",
    "建议收藏",
    "点赞关注",
    "一键三连",
    "涨粉",
    "裂变",
    "用户画像",
    "打法",
    "护城河",
    "降本增效",
    "顶层设计",
    "颗粒度",
    "组合拳",
    "方法论",
    "破圈",
    "出圈",
    "种草",
    "价值感",
    "松弛感",
    "氛围感",
    "沉浸式",
    "干货满满",
    "必看",
    "速看",
    "风口",
    "矩阵",
)

private val digitRun = Regex("\\d+")
private val unitNumber = Regex("\\d+(?:\\.\\d+)?\\s*(?:%|％|元|万|亿|岁|年|月|日|天|小时|分钟|公里|km|kg|GB|MB|次|条|个|人|页|倍)")
private val quotedTitle = Regex("[《「『\"“][^》」』\"”]{2,30}[》」』\"”]")
private val englishWord = Regex("[A-Za-z]{3,}")

private fun countConcreteDetails(plain: String): Int {
    val numbers = digitRun.findAll(plain).count()
    val units = unitNumber.findAll(plain).count()
    val titles = quotedTitle.findAll(plain).count()
    val english = englishWord.findAll(plain).count()
    return numbers + units + titles * 2 + english
}
