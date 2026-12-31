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

/** Puts files of an npm package in the app's assets, so that the app works offline. */
abstract class NpmAssets : DefaultTask() {
    /** The address of the package archive in the npm registry. */
    @get:Input abstract val url: Property<String>

    /** The npm integrity hash that the archive must have. */
    @get:Input abstract val integrity: Property<String>
    @get:OutputDirectory abstract val outputDir: DirectoryProperty
    @get:Inject abstract val files: FileSystemOperations
    @get:Inject abstract val archives: ArchiveOperations

    protected fun download(): FileTree {
        val bytes = URI(url.get()).toURL().openStream().use { it.readBytes() }
        val digest = MessageDigest.getInstance("SHA-512").digest(bytes)
        val hash = "sha512-" + Base64.getEncoder().encodeToString(digest)
        check(hash == integrity.get()) { "${url.get()} doesn't match its integrity hash" }
        val tarball = temporaryDir.resolve("package.tgz").apply { writeBytes(bytes) }
        return archives.tarTree(archives.gzip(tarball))
    }
}

// The score view is a web page that runs the JavaScript build of Verovio. The
// page is shared code in app/src/commonMain/web. This task puts Verovio in the
// assets next to the page.
abstract class ScoreViewAssets : NpmAssets() {
    @get:InputDirectory abstract val webDir: DirectoryProperty

    @TaskAction
    fun run() {
        val verovio = download()
        val target = outputDir.get().dir("score").asFile
        files.delete { delete(outputDir) }
        files.copy {
            from(webDir)
            into(target)
        }
        files.copy {
            from(verovio) {
                include("package/dist/verovio-toolkit-wasm.js")
                eachFile { path = name }
                includeEmptyDirs = false
            }
            into(target)
        }
    }
}

// The piano samples of the tablet sound: the Salamander Grand Piano by Alexander
// Holm. The assets are named after the MIDI note of each sample, such as 63.ogg
// for D#4v8.ogg. The recording of C8 is left out, because it's a half step too high.
abstract class PianoSampleAssets : NpmAssets() {
    @TaskAction
    fun run() {
        val samples = download()
        files.delete { delete(outputDir) }
        files.copy {
            from(samples) {
                include("package/audio/*.ogg")
                exclude("**/C8v8.ogg")
                eachFile { path = "${midiNote(name.removeSuffix("v8.ogg"))}.ogg" }
                includeEmptyDirs = false
            }
            into(outputDir.get().dir("piano"))
        }
    }

    private fun midiNote(name: String): Int {
        val halfSteps = mapOf("C" to 0, "D#" to 3, "F#" to 6, "A" to 9)
        return 12 * (name.last().digitToInt() + 1) + halfSteps.getValue(name.dropLast(1))
    }
}

val scoreViewAssets = tasks.register<ScoreViewAssets>("scoreViewAssets") {
    url = "https://registry.npmjs.org/verovio/-/verovio-6.5.0.tgz"
    integrity = "sha512-/VvGX1tcPP4Z5DRauD8dwHipvDb7ejJ5L+IP5Ph23yDldY66PyclJ95nVtGFTNI9tLnHiP7IdRrAG6/uQyNR6w=="
    webDir = rootProject.layout.projectDirectory.dir("app/src/commonMain/web/score")
}

val pianoSampleAssets = tasks.register<PianoSampleAssets>("pianoSampleAssets") {
    url = "https://registry.npmjs.org/@audio-samples/piano-velocity8/-/piano-velocity8-1.0.5.tgz"
    integrity = "sha512-/FNxSkeYe7TqzAb3/RynUvMoKqIA8/AQ8Riiy+v7h2PZufOZ7JU/e0SLGmjoYIIc/9Uy68Fi8jStf9V6s17YrA=="
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(scoreViewAssets, ScoreViewAssets::outputDir)
        variant.sources.assets?.addGeneratedSourceDirectory(pianoSampleAssets, PianoSampleAssets::outputDir)
    }
}
