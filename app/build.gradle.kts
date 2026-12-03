import java.text.SimpleDateFormat
import java.util.Date

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.baselineprofile)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val baseVersionName = "2.5"
val backVersionCode = 170

fun Project.gitCommitCount(): Int = try {
    providers.exec { commandLine("git", "rev-list", "--count", "HEAD") }
        .standardOutput.asText.get().trim().toInt()
} catch (_: Exception) { backVersionCode }

fun Project.gitHash(): String = try {
    providers.exec { commandLine("git", "rev-parse", "--short=7", "HEAD") }
        .standardOutput.asText.get().trim()
} catch (_: Exception) {
    SimpleDateFormat("MMddHHmm").format(Date())
}

val appVersionCode = gitCommitCount()
val appVersionName = "${baseVersionName}.${gitCommitCount()}.${gitHash()}"

// 构建时将 Git 提交日志写入 assets，供应用内「Git 日志」页读取（参考 Installer 实现）
val generateGitLog = tasks.register("generateGitLog") {
    description = "Generate Git commit log for the in-app Git log screen"
    val outputFile = layout.projectDirectory.file("src/main/assets/git_commits.md")
    val text = try {
        providers.exec {
            commandLine("git", "log", "--pretty=format:### %s%n%b%n")
            workingDir(rootProject.projectDir)
        }.standardOutput.asText.get()
    } catch (_: Exception) {
        "### 暂无提交记录"
    }
    doLast {
        val file = outputFile.asFile
        file.parentFile?.mkdirs()
        file.writeText(text, Charsets.UTF_8)
    }
}

tasks.named("preBuild") {
    dependsOn(generateGitLog)
}

tasks.matching { it.name.startsWith("assemble") || it.name.startsWith("bundle") }.configureEach {
    val printedVersionName = appVersionName
    val printedVersionCode = appVersionCode
    doLast {
        println(">>> Event-[$name]: $printedVersionName($printedVersionCode) <<<")
    }
}

android {
    namespace = "me.huidoudour.event"
    ndkVersion = "30.0.14904198"
    buildToolsVersion = "37.0.0"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "me.huidoudour.event"
        minSdk = 28
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName

        // 检查更新用的基础版本号（不含 commitCount / gitHash），与 Release tag 对齐
        resValue("string", "base_version_name", baseVersionName)

        ndk {
            // "armeabi-v7a","arm64-v8a","x86","x86_64"
            abiFilters += listOf( "arm64-v8a" , "x86_64" )
        }
    }

    val useSignKey = rootProject.hasProperty("storeFile") &&
        rootProject.hasProperty("storePassword") &&
        rootProject.hasProperty("keyAlias") &&
        rootProject.hasProperty("keyPassword")

    signingConfigs {
        if (useSignKey) {
            create("sign_key") {
                storeFile = file(rootProject.property("storeFile") as String)
                storePassword = rootProject.property("storePassword") as String
                keyAlias = rootProject.property("keyAlias") as String
                keyPassword = rootProject.property("keyPassword") as String
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
                enableV4Signing = false
            }
        }
    }

    buildTypes {
        debug {
            isDebuggable = true
            signingConfig = if (useSignKey) {
                signingConfigs.getByName("sign_key")
            } else {
                signingConfigs.getByName("debug")
            }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = if (useSignKey) {
                signingConfigs.getByName("sign_key")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    packaging {
        jniLibs {
            excludes += "**/libandroidx.graphics.path.so"
        }
    }
    buildFeatures {
        compose = true
        resValues = true
    }

    @Suppress("UnstableApiUsage")
    androidResources {
        generateLocaleConfig = true
        localeFilters += listOf(
            "en-rUS",   // 英语（美国）
            "ja-rJP",   // 日语
            "ru-rRU",   // 俄语
            "zh-rCN",   // 简体中文
            "zh-rTW"    // 繁体中文
        )
    }

    lint {
        warningsAsErrors = false
        abortOnError = true
        disable += setOf(
            "HardcodedText",           // 允许硬编码文本(调试阶段)
            "SetTextI18n",             // 允许文本拼接
            "DefaultLocale",           // 允许默认Locale
            "SdCardPath",              // 允许硬编码路径(系统工具)
            "UseTomlInstead",          // 暂不强制使用版本目录
            "ObsoleteSdkInt",          // 允许过时的SDK版本检查
            "UnusedResources",         // 允许未使用资源(可能被动态引用)
            "Overdraw",                // 允许过度绘制
            "UselessParent",           // 允许冗余父布局
            "Autofill",                // 不强制自动填充提示
            "FragmentTagUsage",        // 允许使用fragment标签
            "GradleDependency",        // 不强制更新依赖
            "NewerVersionAvailable"    // 不强制更新到最新版本
        )
        checkOnly += setOf(
            "NotSibling",              // 必须检查布局引用错误
            "DuplicateIds",            // 必须检查重复ID
            "UnknownId"                // 必须检查未知ID引用
        )
    }
}

@Suppress("UnstableApiUsage")
androidComponents {
    onVariants { variant ->
        val buildTypeLabel = variant.buildType.orEmpty().replaceFirstChar { it.uppercaseChar() }
        val outputName = "Event-${appVersionName}-${appVersionCode}-${buildTypeLabel}.apk"
        variant.outputs.forEach { output ->
            output.outputFileName.set(outputName)
        }
    }
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)
    implementation(libs.room.runtime)
    ksp(libs.room.compiler)

    implementation(libs.fragment.ktx)
    
    // Compose
    implementation(platform(libs.compose.bom))
    implementation(libs.activity.compose)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.compose.foundation)
    implementation(libs.compose.runtime.livedata)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.profileinstaller)
    "baselineProfile"(project(":baselineprofile"))

    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    // MTDataFilesProvider
    // implementation(libs.mt.data.files.provider)
    implementation(project(":lib-mtprovider"))

    // SQLite
    // implementation("com.github.requery:sqlite-android:3.49.0")
    implementation(project(":lib-sqlite"))

    // MaterialKolor - 动态取色
    // 排除 JetBrains Compose Multiplatform 传递依赖，避免与官方 androidx Compose 类同名冲突导致 AbstractMethodError
    implementation(libs.materialkolor) {
        exclude(group = "org.jetbrains.compose.material3")
        exclude(group = "org.jetbrains.compose.foundation")
        exclude(group = "org.jetbrains.compose.ui")
        exclude(group = "org.jetbrains.compose.runtime")
        exclude(group = "org.jetbrains.compose.animation")
    }

    implementation(libs.compose.markdown)
    implementation(libs.rxjava)
    implementation(libs.rxkotlin)
    implementation(libs.rxandroid)

}
