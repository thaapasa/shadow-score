import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// The follower engine: common Kotlin code only, with no platform or UI code.
// The JVM target runs the tests and gives the Android app a library to use.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvm {
        compilerOptions { jvmTarget = JvmTarget.fromTarget(libs.versions.jvmTarget.get()) }
    }

    sourceSets {
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

tasks.withType<Test>().configureEach {
    systemProperty("testdata.dir", rootProject.layout.projectDirectory.dir("testdata").asFile.absolutePath)
}
