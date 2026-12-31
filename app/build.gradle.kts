plugins {
    kotlin("multiplatform")
    kotlin("plugin.compose")
    kotlin("plugin.serialization")
    id("org.jetbrains.compose")
}

// Apple's tools only exist on a Mac, so other computers skip the iPhone targets (and their large downloads).
// IPHONE=1 switches them on anywhere: the code can then be compiled, but not linked into an app or run.
val iPhone = System.getProperty("os.name").startsWith("Mac") || System.getenv("IPHONE") != null

// The iPhone's own java.time (src/iosMain/kotlin/java) under another package name, so a test can run it beside Java's and compare the two.
val javaTimeCopy by tasks.registering(Sync::class) {
    from("src/iosMain/kotlin/java") {
        exclude("time/Platform.kt")
        filter { line: String -> line.replace("java.time", "copied.time").replace("java.util", "copied.util").replace("java.text", "copied.text") }
    }
    into(layout.buildDirectory.dir("generated/javaTimeCopy"))
}

// One app, two builds: the iPhone app, and a desktop build of the very same screens that runs the tests and draws the pictures.
//  - src/shared     : files taken from ME for Android (tools/sync_from_android.py): the same rules and the same screens
//  - src/sharedTest : that app's own tests for them
//  - src/platform   : what this app adds: storage, the app shell, and small stand-ins for the Android classes the shared files name
//  - src/iosMain    : what only the iPhone needs, including the parts of java.time the shared files use (iPhones have no Java)
kotlin {
    jvm("desktop")
    if (iPhone) {
        listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
            target.binaries.framework {
                baseName = "MeApp"
                isStatic = true
            }
            // iosMain adds a few names to Kotlin's own package (src/iosMain/kotlin/kotlin/JavaLang.kt).
            target.compilations.all { compileTaskProvider.configure { compilerOptions.freeCompilerArgs.add("-Xallow-kotlin-package") } }
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation("org.jetbrains.compose.ui:ui-backhandler:1.12.1")
            implementation("org.jetbrains.compose.material:material-icons-core:1.7.3")
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
            implementation("org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
            implementation("org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
        }
        commonTest.dependencies { implementation(kotlin("test")) }
        // The shared files say `import java.time.LocalDate`: on the desktop that is Java's own, on the iPhone it is src/iosMain/kotlin/java/time.
        // So they are compiled once for each instead of sitting in commonMain, which has neither.
        val desktopMain by getting {
            kotlin.srcDirs("src/shared/kotlin", "src/platform/kotlin")
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2") // the desktop's main thread
            }
        }
        val desktopTest by getting {
            kotlin.srcDirs("src/sharedTest/kotlin", "src/platformTest/kotlin", javaTimeCopy)
            dependencies {
                implementation(kotlin("test-junit"))
                implementation("org.jetbrains.compose.ui:ui-test-junit4:1.12.1") // presses the buttons
            }
        }
        if (iPhone) {
            iosMain { kotlin.srcDirs("src/shared/kotlin", "src/platform/kotlin") }
            iosTest { kotlin.srcDirs("src/sharedTest/kotlin", "src/platformTest/kotlin") }
        }
        all { languageSettings.optIn("androidx.compose.material3.ExperimentalMaterial3Api") }
    }
}

tasks.withType<Test>().configureEach {
    systemProperty("me.folder", temporaryDir.resolve("me").path)
    systemProperty("me.pictures", layout.buildDirectory.dir("pictures").get().asFile.path)
    systemProperty("java.awt.headless", "true")
    testLogging { exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
}
