/*
 * 这也 - 基于 Zhihu++ 的二次开发版本。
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

plugins {
    id("com.android.test")
}

android {
    namespace = "com.klsing.zhihu.benchmark"
    compileSdk = 37

    defaultConfig {
        minSdk = 27
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // 与被测 app 模块的 flavor dimension 对齐，否则变体匹配失败。
    flavorDimensions += "version"
    productFlavors {
        create("full") {
            dimension = "version"
        }
        create("lite") {
            dimension = "version"
        }
    }

    targetProjectPath = ":app"

    buildTypes {
        // 与被测 app 的 benchmark buildType 同名匹配；测试模块默认只有 debug，
        // 不声明就不会生成 liteBenchmark 变体。
        create("benchmark") {
            // 自定义 buildType 默认不继承 debug 签名；不显式接 debug
            // 时产物没有证书，真机安装报 INSTALL_PARSE_FAILED_NO_CERTIFICATES。
            signingConfig = signingConfigs.getByName("debug")
            // app 的 benchmark 变体是 minified（带 mapping），AGP 的
            // checkTestedAppObfuscation 要求测试模块同样开启 shrink。
            // 注意：com.android.test 模块的 R8 不读 proguardFiles（实测 AGP 9.5.1
            // 忽略之，-printconfiguration 探针无输出），必须用 testProguardFiles。
            isMinifyEnabled = true
            testProguardFiles("proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin {
        jvmToolchain(17)
    }
}

dependencies {
    implementation("androidx.benchmark:benchmark-macro-junit4:1.5.0")
    implementation("androidx.test.uiautomator:uiautomator:2.4.1")
    implementation("androidx.test.ext:junit:1.3.0")
    implementation("junit:junit:4.13.2")
}
