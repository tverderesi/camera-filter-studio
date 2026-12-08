import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.android.application")
}

kotlin {
    androidTarget { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }
    jvm("desktop") { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }
    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
        }
        commonTest.dependencies { implementation(kotlin("test")) }
        val desktopTest by getting { resources.srcDir(rootProject.file("reference/goldens")) }
        androidMain.dependencies { implementation("androidx.activity:activity-compose:1.10.1") }
        val desktopMain by getting {
            dependencies { implementation(compose.desktop.currentOs) }
        }
    }
}

android {
    namespace = "dev.thomas.camera_filter_studio"
    compileSdk = 35
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    defaultConfig {
        applicationId = "dev.thomas.camerafilterstudio"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }
}

compose.resources {
    packageOfResClass = "dev.thomas.camerafilter.resources"
}

compose.desktop {
    application {
        from(kotlin.targets["desktop"])
        mainClass = "dev.thomas.camerafilter.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi)
            modules("java.desktop", "java.logging", "java.management", "java.naming", "jdk.unsupported")
            packageName = "Camera Filter Studio"
            packageVersion = "0.1.0"
            macOS {
                bundleID = "dev.thomas.camerafilterstudio"
                packageVersion = "1.0.0"
                packageBuildVersion = "1"
                iconFile.set(project.file("icons/camera-filter-studio.icns"))
            }
            windows { iconFile.set(project.file("icons/camera-filter-studio.ico")) }
        }
    }
}
