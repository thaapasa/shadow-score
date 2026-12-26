import java.net.URI
import java.security.MessageDigest
import java.util.Base64
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// The Android app: the activity, the manifest, and the files that the score
// view loads. Everything else is in the shared app module.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "app.shadowscore.android"
    compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }

    defaultConfig {
        applicationId = "app.shadowscore"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "0.1"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.toVersion(libs.versions.jvmTarget.get())
        targetCompatibility = JavaVersion.toVersion(libs.versions.jvmTarget.get())
    }

    buildFeatures {
        buildConfig = true
    }
}

kotlin {
    compilerOptions { jvmTarget = JvmTarget.fromTarget(libs.versions.jvmTarget.get()) }
}

dependencies {
    implementation(project(":app"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.io.core)
}

// The score view is a web page that runs the JavaScript build of Verovio. The
// page is shared code in app/src/commonMain/web. This task downloads Verovio
// from npm, checks it against the npm integrity hash, and puts it in the app's
// assets next to the page, so that the app works offline.
val verovioRelease = "6.5.0"
val verovioHash = "sha512-/VvGX1tcPP4Z5DRauD8dwHipvDb7ejJ5L+IP5Ph23yDldY66PyclJ95nVtGFTNI9tLnHiP7IdRrAG6/uQyNR6w=="

abstract class ScoreViewAssets : DefaultTask() {
    @get:Input abstract val verovioVersion: Property<String>
    @get:Input abstract val verovioIntegrity: Property<String>
    @get:InputDirectory abstract val webDir: DirectoryProperty
    @get:OutputDirectory abstract val outputDir: DirectoryProperty
    @get:Inject abstract val files: FileSystemOperations
    @get:Inject abstract val archives: ArchiveOperations

    @TaskAction
    fun run() {
        val version = verovioVersion.get()
        val url = URI("https://registry.npmjs.org/verovio/-/verovio-$version.tgz")
        val bytes = url.toURL().openStream().use { it.readBytes() }
        val digest = MessageDigest.getInstance("SHA-512").digest(bytes)
        val integrity = "sha512-" + Base64.getEncoder().encodeToString(digest)
        check(integrity == verovioIntegrity.get()) { "Verovio $version doesn't match its integrity hash" }

        val tarball = temporaryDir.resolve("verovio.tgz").apply { writeBytes(bytes) }
        val target = outputDir.get().dir("score").asFile
        files.delete { delete(outputDir) }
        files.copy {
            from(webDir)
            into(target)
        }
        files.copy {
            from(archives.tarTree(archives.gzip(tarball))) {
                include("package/dist/verovio-toolkit-wasm.js")
                eachFile { path = name }
                includeEmptyDirs = false
            }
            into(target)
        }
    }
}

val scoreViewAssets = tasks.register<ScoreViewAssets>("scoreViewAssets") {
    verovioVersion = verovioRelease
    verovioIntegrity = verovioHash
    webDir = rootProject.layout.projectDirectory.dir("app/src/commonMain/web/score")
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(scoreViewAssets, ScoreViewAssets::outputDir)
    }
}
