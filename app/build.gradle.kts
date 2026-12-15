import java.security.MessageDigest
import java.time.Instant
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

// Optional release signing configuration loaded strictly from untracked local properties
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties()
if (keystorePropertiesFile.exists()) {
    keystorePropertiesFile.inputStream().use { keystoreProperties.load(it) }
}

// Play Store builds can pass -PenableExternalDonations=false; direct GitHub APK builds default to true.
val enableExternalDonations: Boolean =
    (project.findProperty("enableExternalDonations")?.toString()?.toBooleanStrictOrNull() ?: true)

android {
    namespace = "com.spacedrep.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.spacedrep.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "1.2.0"

        buildConfigField("boolean", "ENABLE_EXTERNAL_DONATIONS", enableExternalDonations.toString())

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    if (keystorePropertiesFile.exists()) {
        signingConfigs {
            create("release") {
                val storePath = keystoreProperties.getProperty("storeFile")
                if (!storePath.isNullOrBlank()) {
                    storeFile = rootProject.file(storePath)
                }
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            applicationIdSuffix = ".debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
    }

    sourceSets {
        getByName("androidTest").assets.srcDir("$projectDir/schemas")
    }

    applicationVariants.all {
        val variant = this
        outputs.all {
            val output = this as? com.android.build.gradle.internal.api.BaseVariantOutputImpl
            output?.outputFileName = "SpacedRep-${variant.buildType.name}.apk"
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

// Prevent concurrent Room KSP workers from racing on the shared schema output file
tasks.matching { it.name == "kspReleaseKotlin" }.configureEach {
    mustRunAfter(tasks.matching { it.name == "kspDebugKotlin" })
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    // Compose UI & Material 3 + Adaptive
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material3:material3-window-size-class")
    implementation("androidx.compose.material3.adaptive:adaptive:1.0.0")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.window:window:1.3.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    // Navigation
    implementation("androidx.navigation:navigation-compose:2.8.5")

    // Room Database
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // DataStore
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // WorkManager
    implementation("androidx.work:work-runtime-ktx:2.10.0")

    // Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation("org.json:json:20240303")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.room:room-testing:$roomVersion")
    androidTestImplementation("androidx.window:window-testing:1.3.0")
}

// Generates SpacedRep-universal.apk, SpacedRep-universal.apk.sha256, and SpacedRep-update.json
// from the actual release APK build metadata for manual GitHub Releases publishing.
tasks.register("prepareGitHubReleaseAssets") {
    group = "distribution"
    description = "Packages SpacedRep-universal.apk, SHA-256 checksum, and SpacedRep-update.json from the release APK."
    dependsOn("assembleRelease")

    doLast {
        val releaseApk = layout.buildDirectory.file("outputs/apk/release/SpacedRep-release.apk").get().asFile
        if (!releaseApk.exists()) {
            throw GradleException("Release APK not found at ${releaseApk.absolutePath}. Run assembleRelease first.")
        }
        val outDir = layout.buildDirectory.dir("release-assets").get().asFile
        outDir.mkdirs()

        val universalApk = File(outDir, "SpacedRep-universal.apk")
        releaseApk.copyTo(universalApk, overwrite = true)

        val digest = MessageDigest.getInstance("SHA-256")
        universalApk.inputStream().use { fis ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val read = fis.read(buf)
                if (read == -1) break
                digest.update(buf, 0, read)
            }
        }
        val sha256Hex = digest.digest().joinToString("") { "%02x".format(it) }

        val shaFile = File(outDir, "SpacedRep-universal.apk.sha256")
        shaFile.writeText("$sha256Hex  SpacedRep-universal.apk\n")

        val appId = android.defaultConfig.applicationId ?: "com.spacedrep.app"
        val verName = android.defaultConfig.versionName ?: "1.0.0"
        val verCode = android.defaultConfig.versionCode ?: 1
        val minSdkVal = android.defaultConfig.minSdk ?: 26
        val releaseTag = "v$verName"
        val publishedAt = Instant.now().toString()
        val downloadUrl = "https://github.com/vedsmalve/spacedrep/releases/download/$releaseTag/SpacedRep-universal.apk"

        val updateJson = """
            {
              "applicationId": "$appId",
              "versionName": "$verName",
              "versionCode": $verCode,
              "releaseTag": "$releaseTag",
              "apkAssetName": "SpacedRep-universal.apk",
              "apkDownloadUrl": "$downloadUrl",
              "sha256": "$sha256Hex",
              "minimumSupportedSdk": $minSdkVal,
              "releaseNotes": "SpacedRep $releaseTag stable release. See GitHub Releases for full changelog.",
              "publishedAt": "$publishedAt",
              "releaseChannel": "stable"
            }
        """.trimIndent() + "\n"

        val metadataFile = File(outDir, "SpacedRep-update.json")
        metadataFile.writeText(updateJson)

        val isSigned = rootProject.file("keystore.properties").exists()
        logger.lifecycle("Prepared GitHub Release assets in ${outDir.absolutePath} (releaseSigningConfigured=$isSigned)")
    }
}
