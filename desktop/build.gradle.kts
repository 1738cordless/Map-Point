import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

sourceSets {
    main {
        resources {
            // Reuse the exact same maps, atlases, datasets, fonts, art & logos from Android (zero duplication!)
            srcDir(rootProject.file("app/src/main/res/drawable-nodpi"))
            srcDir(rootProject.file("app/src/main/res/raw"))
            srcDir(rootProject.file("app/src/main/res/font"))
        }
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(compose.desktop.currentOs)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.9.0")
    // Native Windows XInput (xinput1_4.dll) bindings for 1:1 Xbox / ROG Ally / Legion Go controller support
    implementation("net.java.dev.jna:jna:5.15.0")
}

compose.desktop {
    application {
        mainClass = "com.cordless.mappoint.desktop.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Exe)
            packageName = "Map Point"
            packageVersion = "2.1.1"
            description = "Map Point"
            vendor = "1738cordless"

            // Include required JDK modules for OkHttp TLS, Skia, JNA XInput, and Desktop browser launch
            modules(
                "java.desktop",
                "java.instrument",
                "java.logging",
                "java.management",
                "java.naming",
                "java.net.http",
                "java.prefs",
                "java.sql",
                "jdk.crypto.ec",
                "jdk.unsupported"
            )

            windows {
                iconFile.set(project.file("src/main/resources/mappoint.ico"))
                menuGroup = "Map Point"
                shortcut = true
                perUserInstall = true
                upgradeUuid = "9a71c32e-6d84-4a38-9c31-7f4e91c4e0a2"
            }
        }
    }
}
