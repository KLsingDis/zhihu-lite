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

package com.ml.shubham0204.sentence_embeddings

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.providers.NNAPIFlags
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.LongBuffer
import java.util.EnumSet
import kotlin.math.max
import kotlin.math.sqrt

class SentenceEmbedding {
    private lateinit var hfTokenizer: HFTokenizer
    private lateinit var ortEnvironment: OrtEnvironment
    private lateinit var ortSession: OrtSession
    private var useTokenTypeIds: Boolean = false
    private var outputTensorName: String = ""
    private var normalizeEmbedding: Boolean = false

    val isModelReady: Boolean
        get() = this::ortSession.isInitialized && this::hfTokenizer.isInitialized

    suspend fun init(
        modelFilepath: String,
        tokenizerBytes: ByteArray,
        useTokenTypeIds: Boolean,
        outputTensorName: String,
        useFP16: Boolean = false,
        useXNNPack: Boolean = false,
        normalizeEmbeddings: Boolean,
    ) = withContext(Dispatchers.IO) {
        hfTokenizer = HFTokenizer(tokenizerBytes)
        ortEnvironment = OrtEnvironment.getEnvironment()
        OrtSession.SessionOptions().apply {
            if (useFP16) {
                addNnapi(EnumSet.of(NNAPIFlags.USE_FP16, NNAPIFlags.CPU_DISABLED))
            }
            if (useXNNPack) {
                addXnnpack(
                    mapOf(
                        "intra_op_num_threads" to "2",
                    ),
                )
            }
        }.use { options ->
            ortSession = ortEnvironment.createSession(modelFilepath, options)
        }
        this@SentenceEmbedding.useTokenTypeIds = useTokenTypeIds
        this@SentenceEmbedding.outputTensorName = outputTensorName
        this@SentenceEmbedding.normalizeEmbedding = normalizeEmbeddings
        Log.d(SentenceEmbedding::class.simpleName, "Input Names: " + ortSession.inputNames.toList())
        Log.d(
            SentenceEmbedding::class.simpleName,
            "Output Names: " + ortSession.outputNames.toList(),
        )
    }

    suspend fun encode(sentence: String): FloatArray =
        withContext(Dispatchers.IO) {
            val result = hfTokenizer.tokenize(sentence)
            val inputTensorMap = mutableMapOf<String, OnnxTensor>()
            var outputs: OrtSession.Result? = null
            try {
                val idsTensor =
                    OnnxTensor.createTensor(
                        ortEnvironment,
                        LongBuffer.wrap(result.ids),
                        longArrayOf(1, result.ids.size.toLong()),
                    )
                inputTensorMap["input_ids"] = idsTensor
                val attentionMaskTensor =
                    OnnxTensor.createTensor(
                        ortEnvironment,
                        LongBuffer.wrap(result.attentionMask),
                        longArrayOf(1, result.attentionMask.size.toLong()),
                    )
                inputTensorMap["attention_mask"] = attentionMaskTensor
                if (useTokenTypeIds) {
                    val tokenTypeIdsTensor =
                        OnnxTensor.createTensor(
                            ortEnvironment,
                            LongBuffer.wrap(result.tokenTypeIds),
                            longArrayOf(1, result.tokenTypeIds.size.toLong()),
                        )
                    inputTensorMap["token_type_ids"] = tokenTypeIdsTensor
                }
                val sessionOutputs = ortSession.run(inputTensorMap)
                outputs = sessionOutputs
                val tokenEmbeddings3D = sessionOutputs.get(0).value as Array<Array<FloatArray>>
                val tokenEmbeddings = tokenEmbeddings3D[0]
                val pooledEmbedding = meanPooling(tokenEmbeddings, result.attentionMask)
                if (normalizeEmbedding) {
                    normalize(pooledEmbedding)
                } else {
                    pooledEmbedding
                }
            } finally {
                outputs?.close()
                inputTensorMap.values.forEach { it.close() }
            }
        }

    private fun meanPooling(
        tokenEmbeddings: Array<FloatArray>,
        attentionMask: LongArray,
    ): FloatArray {
        val dim = tokenEmbeddings[0].size
        val pooledEmbeddings = FloatArray(dim)
        var validTokenCount = 0
        for (i in tokenEmbeddings.indices) {
            if (i >= attentionMask.size || attentionMask[i] != 1L) continue
            val token = tokenEmbeddings[i]
            validTokenCount++
            val limit = minOf(dim, token.size)
            for (j in 0 until limit) {
                pooledEmbeddings[j] += token[j]
            }
        }

        // Avoid division by zero
        val divisor = max(validTokenCount, 1).toFloat()
        for (j in pooledEmbeddings.indices) {
            pooledEmbeddings[j] /= divisor
        }
        return pooledEmbeddings
    }

    // Function to normalize embeddings
    private fun normalize(embeddings: FloatArray): FloatArray {
        var sumSquares = 0.0
        for (value in embeddings) {
            sumSquares += value.toDouble() * value.toDouble()
        }
        val norm = sqrt(sumSquares).toFloat()
        if (norm == 0f) return embeddings
        for (i in embeddings.indices) {
            embeddings[i] /= norm
        }
        return embeddings
    }

    fun close() {
        if (this::ortSession.isInitialized) ortSession.close()
        if (this::ortEnvironment.isInitialized) ortEnvironment.close()
        if (this::hfTokenizer.isInitialized) hfTokenizer.close()
    }
}
