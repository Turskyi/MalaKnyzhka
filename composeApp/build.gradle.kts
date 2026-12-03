import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSet
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.gradle.targets.js.webpack.KotlinWebpackConfig
import java.util.Properties

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.googleGmsGoogleServices)
    alias(libs.plugins.googleFirebaseCrashlytics)
    alias(libs.plugins.kotlinSerialization)
}

val keyPropertiesFile: File = rootProject.file(
    "composeApp/src/androidMain/key.properties",
)

val keyProperties: Properties = Properties()

if (keyPropertiesFile.exists()) {
    keyProperties.load(keyPropertiesFile.inputStream())
} else {
    logger.warn(
        "key.properties file is missing. Android signing will not work.",
    )
}

// Debug environment variables.
val signingKeyDebugPath: String = keyProperties.getProperty(
    "dev.SIGNING_KEY_DEBUG_PATH",
    "",
)

val signingKeyDebugPassword: String = keyProperties.getProperty(
    "dev.SIGNING_KEY_DEBUG_PASSWORD",
    "",
)

val signingKeyDebugKey: String = keyProperties.getProperty(
    "dev.SIGNING_KEY_DEBUG_KEY",
    "",
)

val signingKeyDebugKeyPassword: String = keyProperties.getProperty(
    "dev.SIGNING_KEY_DEBUG_KEY_PASSWORD",
    "",
)

// Release environment variables.
val signingKeyReleasePath: String = keyProperties.getProperty(
    "production.SIGNING_KEY_RELEASE_PATH",
    "",
)

val signingKeyReleasePassword: String = keyProperties.getProperty(
    "production.SIGNING_KEY_RELEASE_PASSWORD",
    "",
)

val signingKeyReleaseKey: String = keyProperties.getProperty(
    "production.SIGNING_KEY_RELEASE_KEY",
    "",
)

val signingKeyReleaseKeyPassword: String = keyProperties.getProperty(
    "production.SIGNING_KEY_RELEASE_KEY_PASSWORD",
    "",
)

val generateBuildVersion = tasks.register("generateBuildVersion") {
    val outputDir = layout.buildDirectory.dir("generated/source/version/kotlin")
    outputs.dir(outputDir)
    doLast {
        val dir = outputDir.get().asFile.resolve("com/turskyi/malaknyzhka")
        dir.mkdirs()
        val versionName = libs.versions.versionName.get()
        val versionCode = libs.versions.versionCode.get()
        dir.resolve("BuildVersion.kt").writeText("""
            package com.turskyi.malaknyzhka

            object BuildVersion {
                const val VERSION_NAME = "$versionName"
                const val VERSION_CODE = "$versionCode"
            }
        """.trimIndent())
    }
}

kotlin {
    sourceSets.commonMain.get().kotlin.srcDir(generateBuildVersion.map { it.outputs.files.singleFile })
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget: KotlinNativeTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    jvm("desktop")

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName = "composeApp"
        browser {
            val rootDirPath = project.rootDir.path
            val projectDirPath = project.projectDir.path
            commonWebpackConfig {
                configDirectory = project.file("webpack.config.d")
                outputFileName = "composeApp.js"
                devServer =
                    (devServer ?: KotlinWebpackConfig.DevServer()).apply {
                        static = (static ?: mutableListOf()).apply {
                            // Serve sources to debug inside browser.
                            add(rootDirPath)
                            add(projectDirPath)
                        }
                        open = mapOf(
                            "app" to mapOf(
                                "name" to "google chrome",
                            ),
                        )
                    }
            }
        }
        binaries.executable()
    }

    sourceSets {
        val desktopMain: KotlinSourceSet by getting

        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material)
            implementation(compose.materialIconsExtended)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(
                compose.components.uiToolingPreview,
            )
            implementation(compose.preview)
            implementation(
                libs.androidx.lifecycle.viewmodel,
            )
            implementation(
                libs.androidx.lifecycle.viewmodelCompose,
            )
            implementation(
                libs.androidx.lifecycle.runtime.compose,
            )
            implementation(libs.navigation.compose)
            implementation(libs.ktorClientCore)
            implementation(
                libs.ktorClientContentNegotiation,
            )
            implementation(
                libs.ktorSerializationKotlinxJson,
            )
            api(libs.multiplatform.settings)
        }
        androidMain.dependencies {
            implementation(compose.preview)
            implementation(libs.androidx.activity.compose)
            implementation(libs.ktorClientAndroid)
            implementation(libs.androidx.glance.appwidget)
            implementation(libs.androidx.glance.material3)
            implementation(libs.firebase.analytics)
            implementation(libs.firebase.crashlytics)
            implementation(libs.androidx.appcompat)
        }
        iosMain.dependencies {
            implementation(libs.ktorClientDarwin)
        }
        desktopMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutines.swing)
            implementation(libs.ktorClientCio)
        }

        wasmJsMain.dependencies {
            implementation(libs.ktorClientJs)
        }

        val commonTest by getting {
            dependencies {
                implementation(
                    kotlin("test"),
                )
            }
        }
    }
}

android {
    namespace = libs.versions.applicationId.get()
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = libs.versions.applicationId.get()
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = libs.versions.versionCode.get().toInt()
        versionName = libs.versions.versionName.get()
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    signingConfigs {
        create("dev") {
            val cmBuildId = System.getenv("FCI_BUILD_ID")
            val cmKeystorePath = System.getenv("CM_KEYSTORE_PATH")
            val cmKeystorePassword = System.getenv("CM_KEYSTORE_PASSWORD")
            val cmKeyAlias = System.getenv("CM_KEY_ALIAS")
            val cmKeyPassword = System.getenv("CM_KEY_PASSWORD")

            if (!cmBuildId.isNullOrBlank() && !cmKeystorePath.isNullOrBlank()) {
                storeFile = file(cmKeystorePath)
                storePassword = cmKeystorePassword
                keyAlias = cmKeyAlias
                keyPassword = cmKeyPassword
            } else if (signingKeyDebugPath.isNotEmpty()) {
                storeFile = file(signingKeyDebugPath)
                storePassword = signingKeyDebugPassword
                keyAlias = signingKeyDebugKey
                keyPassword = signingKeyDebugKeyPassword
            } else {
                logger.warn(
                    "Android debug signing keys are not configured; " +
                            "skipping dev signing.",
                )
            }
        }

        create("production") {
            val cmBuildId = System.getenv("FCI_BUILD_ID")
            val cmKeystorePath = System.getenv("CM_KEYSTORE_PATH")
            val cmKeystorePassword = System.getenv("CM_KEYSTORE_PASSWORD")
            val cmKeyAlias = System.getenv("CM_KEY_ALIAS")
            val cmKeyPassword = System.getenv("CM_KEY_PASSWORD")

            if (!cmBuildId.isNullOrBlank() && !cmKeystorePath.isNullOrBlank()) {
                storeFile = file(cmKeystorePath)
                storePassword = cmKeystorePassword
                keyAlias = cmKeyAlias
                keyPassword = cmKeyPassword
            } else if (signingKeyReleasePath.isNotEmpty()) {
                storeFile = file(signingKeyReleasePath)
                storePassword = signingKeyReleasePassword
                keyAlias = signingKeyReleaseKey
                keyPassword = signingKeyReleaseKeyPassword
            } else {
                logger.warn(
                    "Android release signing keys are not configured; " +
                            "skipping production signing.",
                )
            }
        }
    }

    buildTypes {
        getByName("debug") {
            val hasDevSigning =
                signingConfigs.getByName("dev").storeFile != null
            if (hasDevSigning) {
                signingConfig = signingConfigs.getByName("dev")
            }
        }
        getByName("release") {
            isMinifyEnabled = false
            val hasProductionSigning =
                signingConfigs.getByName("production").storeFile != null
            if (hasProductionSigning) {
                signingConfig = signingConfigs.getByName("production")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    androidResources {
        generateLocaleConfig = true
    }
}

dependencies {
    debugImplementation(compose.uiTooling)
}

compose.desktop {
    application {
        mainClass = "com.turskyi.malaknyzhka.MainKt"

        buildTypes {
            release {
                proguard {
                    configurationFiles.from(
                        project.file("proguard-desktop-rules.pro"),
                    )
                }
            }
        }

        nativeDistributions {
            targetFormats(
                TargetFormat.Dmg,
                TargetFormat.Msi,
                TargetFormat.Deb,
                TargetFormat.Pkg,
            )
            packageName = libs.versions.dockName.get()
            packageVersion = libs.versions.versionName.get()

            macOS {
                iconFile.set(
                    project.file(
                        "src/desktopMain/icons/icon.icns",
                    )
                )
                bundleID = libs.versions.applicationId.get()
                dockName = libs.versions.dockName.get()
                appStore = false
                entitlementsFile.set(
                    project.file("src/desktopMain/entitlements/entitlements.plist"),
                )
                signing {
                    sign.set(false)
                }
                infoPlist {
                    extraKeysRawXml =
                        "<key>ITSAppUsesNonExemptEncryption</key><false/>" +
                                "<key>LSApplicationCategoryType</key>" +
                                "<string>public.app-category.education</string>" +
                                "<key>CFBundleURLTypes</key><array><dict>" +
                                "<key>CFBundleURLSchemes</key><array>" +
                                "<string>malaknyzhka</string></array></dict></array>"
                }
            }
            windows {
                iconFile.set(
                    project.file(
                        "../composeApp/src/desktopMain/icons/icon.ico",
                    )
                )
            }
            linux {
                iconFile.set(
                    project.file(
                        "../composeApp/src/desktopMain/icons/icon.png",
                    )
                )
            }
        }
    }
}

val macOSWidgetDerivedData = layout.buildDirectory.dir("macos-widget-derived")
val macOSAppBundle = layout.buildDirectory.dir(
    "compose/binaries/main-release/app/${libs.versions.dockName.get()}.app",
)

val buildMacOSWidgetExtension = tasks.register<Exec>("buildMacOSWidgetExtension") {
    group = "distribution"
    description = "Builds the native macOS Continue Reading widget extension."
    workingDir = rootProject.file("macOSWidget")
    commandLine(
        "xcodebuild",
        "-project",
        "MalaKnyzhkaWidget.xcodeproj",
        "-scheme",
        "MalaKnyzhkaWidgetExtension",
        "-configuration",
        "Release",
        "-sdk",
        "macosx",
        "-derivedDataPath",
        macOSWidgetDerivedData.get().asFile.absolutePath,
        "MARKETING_VERSION=${libs.versions.versionName.get()}",
        "CURRENT_PROJECT_VERSION=${libs.versions.versionCode.get()}",
        "CODE_SIGNING_ALLOWED=NO",
    )
    onlyIf { System.getProperty("os.name").startsWith("Mac", ignoreCase = true) }
}

val embedMacOSWidgetExtension = tasks.register<Copy>("embedMacOSWidgetExtension") {
    group = "distribution"
    description = "Embeds the native widget extension in the macOS app bundle."
    dependsOn("createReleaseDistributable", buildMacOSWidgetExtension)
    from(macOSWidgetDerivedData.map { it.dir("Build/Products/Release") }) {
        include("MalaKnyzhkaWidgetExtension.appex/**")
    }
    into(macOSAppBundle.map { it.dir("Contents/PlugIns") })
    onlyIf { System.getProperty("os.name").startsWith("Mac", ignoreCase = true) }
}

tasks.matching { it.name == "packageReleaseDmg" || it.name == "packageReleasePkg" }
    .configureEach {
        dependsOn(embedMacOSWidgetExtension)
    }

repositories {
    mavenCentral()
    google()
}
