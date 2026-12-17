package com.github.zly2006.zhihu.util

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class UserFacingMessageSourceTest {
    @Test
    fun productionSourcesDoNotExposeRawThrowableMessage() {
        val roots = listOf(
            File("src/commonMain"),
            File("src/androidMain"),
            File("src/jvmMain"),
            File("../app/src/main"),
            File("../app/src/full"),
        )
        roots.forEach { root ->
            assertTrue(root.isDirectory, "扫描目录不存在：${root.absolutePath}")
        }
        val userFacingContext = Regex(
            "showShortMessage\\s*\\(|showLongMessage\\s*\\(|showMessage\\s*\\(|Toast\\.makeText\\s*\\(" +
                "|\\b(errorMessage|votersError|pollErrorMessage|resultMessage|topicSuggestionError)\\s*=" +
                "|\\b(error|statusText|riskControlMessage|createCollectionError|deleteCollectionError)\\s*=\\s*\".*\\$\\{" +
                "|ModelState\\.Error\\s*\\(|SystemUpdateState\\.Error\\s*\\(|UpdateState\\.Error\\s*\\(",
        )
        val rawMessage = Regex("\\.message")
        val allowedFileNames = setOf("UserFacingError.kt", "UserFacingErrorTest.kt")
        val offenders = mutableListOf<String>()
        for (root in roots) {
            for (file in root.walkTopDown()) {
                if (!file.isFile || file.extension != "kt" || file.name in allowedFileNames) continue
                file.readLines().forEachIndexed { index, line ->
                    val isUserFacingLine = userFacingContext.containsMatchIn(line)
                    val hasRawMessage = rawMessage.containsMatchIn(line)
                    val alreadyMapped = line.contains("toUserFacingError") || line.contains("toUserFacingMessage")
                    if (isUserFacingLine && hasRawMessage && !alreadyMapped) {
                        offenders += "${file.invariantSeparatorsPath}:${index + 1}: ${line.trim()}"
                    }
                }
            }
        }
        assertTrue(
            offenders.isEmpty(),
            "用户提示仍在拼接原始异常 message：\n${offenders.joinToString("\n")}",
        )
    }
}
