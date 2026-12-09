// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    id("com.android.application") version "9.5.1" apply false
    id("com.android.library") version "9.5.1" apply false
    id("com.android.test") version "9.5.1" apply false
    id("com.android.kotlin.multiplatform.library") version "9.5.1" apply false
    id("org.jetbrains.compose") version "1.12.2" apply false
    id("com.mikepenz.aboutlibraries.plugin.android") version "15.3.0" apply false
    kotlin("jvm") version "2.4.0" apply false
    kotlin("multiplatform") version "2.4.0" apply false
    kotlin("plugin.compose") version "2.4.0" apply false
    kotlin("plugin.serialization") version "2.4.0" apply false
    id("com.google.devtools.ksp") version "2.3.9" apply false
    id("org.jlleitschuh.gradle.ktlint") version "14.2.0" apply false
}

// 版本号单点派生：唯一来源是 gradle.properties 的 app.versionName（MAJOR.MINOR.PATCH）。
// versionCode 由版本名确定性推导（MAJOR×10000 + MINOR×100 + PATCH），
// 不再手写第二处、也不再有 CI 自动 bump 回写，避免版本名与 versionCode 漂移。
val appVersionName: String = providers.gradleProperty("app.versionName").get()
val appVersionCode: Int = run {
    val match = Regex("""^(\d+)\.(\d+)\.(\d+)$""").matchEntire(appVersionName)
        ?: error("app.versionName 必须是 MAJOR.MINOR.PATCH 形式，当前为：$appVersionName")
    val major = match.groupValues[1].toInt()
    val minor = match.groupValues[2].toInt()
    val patch = match.groupValues[3].toInt()
    require(minor in 0..99 && patch in 0..99) {
        "app.versionName 的 MINOR/PATCH 必须在 0..99 之间，当前为：$appVersionName"
    }
    major * 10000 + minor * 100 + patch
}
extra["appVersionName"] = appVersionName
extra["appVersionCode"] = appVersionCode
