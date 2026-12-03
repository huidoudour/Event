plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "org.sqlite.database"

    ndkVersion = "30.0.14904198"
    buildToolsVersion = "37.0.0"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        minSdk = 28

        // 与 app 保持一致，只编入实际打包的 ABI，缩短 native 构建时间
        ndk {
            abiFilters += listOf("arm64-v8a", "x86_64")
        }

        // 库内 JNI 通过类名查找 org.sqlite 实现，消费方混淆时必须保留
        consumerProguardFiles("consumer-rules.pro")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
            isJniDebuggable = true
        }
    }

    externalNativeBuild {
        ndkBuild {
            path = file("src/main/jni/Android.mk")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    lint {
        // 将警告视为警告，不作为错误
        warningsAsErrors = false
        // 出现错误时终止构建
        abortOnError = true
        disable += setOf(
            "HardcodedText",           // 允许硬编码文本
            "SetTextI18n",             // 允许文本拼接
            "DefaultLocale",           // 允许默认Locale
            "SdCardPath",              // 允许硬编码路径
            "UseTomlInstead",          // 暂不强制使用版本目录
            "ObsoleteSdkInt",          // 允许过时的SDK版本检查
            "UnusedResources",         // 允许未使用资源（可能被动态引用）
            "Overdraw",                // 允许过度绘制
            "UselessParent",           // 允许冗余父布局
            "Autofill",                // 不强制自动填充提示
            "FragmentTagUsage",        // 允许使用fragment标签
            "GradleDependency",        // 不强制更新依赖
            "NewerVersionAvailable"    // 不强制更新到最新版本
        )
    }
}
