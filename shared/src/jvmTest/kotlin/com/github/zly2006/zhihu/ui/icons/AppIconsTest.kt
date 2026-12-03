package com.github.zly2006.zhihu.ui.icons

import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppIconsTest {
    @Test
    fun everyIconUsesTheSameCanvas() {
        assertTrue(appIconBuilders.isNotEmpty(), "图标注册表为空")
        appIconBuilders.forEach { (name, builder) ->
            val icon = builder()
            assertEquals(24.dp, icon.defaultWidth, "$name 的默认宽度必须是 24dp")
            assertEquals(24.dp, icon.defaultHeight, "$name 的默认高度必须是 24dp")
            assertEquals(256f, icon.viewportWidth, "$name 的 viewport 宽度必须是 256")
            assertEquals(256f, icon.viewportHeight, "$name 的 viewport 高度必须是 256")
        }
    }

    @Test
    fun registryHasNoDuplicates() {
        val names = appIconBuilders.map { it.first }
        assertEquals(names.size, names.toSet().size, "图标注册表存在重名")
    }

    @Test
    fun productionSourcesDoNotReferenceMaterialIcons() {
        val sourceSets = listOf("commonMain", "androidMain", "jvmMain", "nativeMain")
        val forbidden = listOf("androidx.compose." + "material.icons", "Icons.")
        val offenders = sourceSets
            .map { File("src", it) }
            .filter { it.isDirectory }
            .flatMap { dir ->
                dir
                    .walkTopDown()
                    .filter { it.isFile && it.extension == "kt" }
                    .mapNotNull { file ->
                        val text = file.readText()
                        val matched = forbidden.filter { token ->
                            val pattern = if (token == "Icons.") Regex("(?<![A-Za-z])Icons\\.") else Regex(Regex.escape(token))
                            pattern.containsMatchIn(text)
                        }
                        if (matched.isEmpty()) null else "${file.invariantSeparatorsPath}: ${matched.joinToString()}"
                    }
            }.toList()
        assertTrue(offenders.isEmpty(), "仍有 Material Icons 引用：\n${offenders.joinToString("\n")}")
    }
}
