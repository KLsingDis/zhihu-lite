# Macrobenchmark 测试模块的 R8 规则。
# 测试 APK 被 shrink 后，AndroidJUnitRunner 靠运行时扫描 dex 发现用例，
# 必须保住测试类与 JUnit 注解，否则设备上找不到任何测试。

-keep class com.klsing.zhihu.benchmark.** { *; }

# 以下反射保持规则来自 androidx benchmark 团队对 minify 测试模块的建议
# （android/android-test#2167）：runner、JUnit 与 @RunWith 用例都靠反射加载。
-keepclasseswithmembers class androidx.test.** { *; }
-keepclasseswithmembers class org.junit.** { *; }
-keepclasseswithmembers class junit.** { *; }
-keepclasseswithmembers @org.junit.runner.RunWith class * { *; }
-keepattributes *Annotation*

# AGP 对被测 app 的依赖去重后，这些类不在测试 APK 内（运行时由 app 进程提供），
# 是 minify 测试模块的官方标准处理（AGP 在 missing_rules.txt 中自动生成）。
# errorprone 注解为 CLASS 保留期，运行时本就不加载。
-dontwarn androidx.arch.core.executor.ArchTaskExecutor
-dontwarn androidx.arch.core.internal.FastSafeIterableMap
-dontwarn androidx.arch.core.internal.SafeIterableMap$IteratorWithAdditions
-dontwarn androidx.profileinstaller.ProfileInstallReceiver
-dontwarn androidx.startup.Initializer
-dontwarn com.google.errorprone.annotations.CanIgnoreReturnValue
-dontwarn com.google.errorprone.annotations.MustBeClosed
