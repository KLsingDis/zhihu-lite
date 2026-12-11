# Macrobenchmark 被测变体专用规则（Q-007）：
# 保留 -shrink 与 -optimize（贴近 release 性能基线），但禁用混淆改名，
# 防止测试 APK 与被测 app 共享 Kotlin 运行时/androidx.tracing 类因独立混淆改名
# 在运行时报 NoClassDefFoundError 或 VerifyError。
-dontobfuscate

-keep class kotlin.jvm.internal.Intrinsics { *; }
-keep class kotlin.LazyKt** { *; }
-keep class androidx.tracing.** { *; }
