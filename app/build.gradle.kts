import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.dagger.hilt.android")
    id("com.google.devtools.ksp")
    id("io.gitlab.arturbosch.detekt")
}

val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

android {
    namespace = "com.intolerance.tracker"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.intolerance.tracker"
        minSdk = 26
        targetSdk = 36
        versionCode = 8
        versionName = "1.1.2"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (keystoreProperties.containsKey("storeFile")) {
            listOf("storeFile", "storePassword", "keyAlias", "keyPassword").forEach {
                require(keystoreProperties.containsKey(it)) { "keystore.properties is missing '$it'" }
            }
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfigs.findByName("release")?.let { signingConfig = it }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // Leave out Google's encrypted dependency list from signed APKs: F-Droid rejects it.
    // The Play bundle keeps it.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    sourceSets {
        getByName("androidTest").assets.directories.add("$projectDir/schemas")
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        freeCompilerArgs.add("-Xannotation-default-target=param-property")
    }
}

dependencies {
    val composeBom = platform(libs.composeBom)
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation(libs.appcompat)
    implementation(libs.coreKtx)
    implementation("androidx.core:core-splashscreen:1.2.0")
    implementation(libs.lifecycleRuntimeKtx)
    implementation(libs.activityCompose)
    implementation(libs.composeUi)
    implementation(libs.composeUiGraphics)
    implementation(libs.composeUiToolingPreview)
    implementation(libs.composeMaterial3)
    implementation(libs.composeMaterialIconsExtended)
    implementation(libs.navigationCompose)
    implementation(libs.lifecycleViewmodelCompose)
    implementation(libs.lifecycleRuntimeCompose)

    implementation(libs.roomRuntime)
    implementation(libs.roomKtx)
    ksp(libs.roomCompiler)

    implementation(libs.datastorePreferences)
    implementation(libs.workRuntimeKtx)

    implementation(libs.hiltAndroid)
    ksp(libs.hiltCompiler)
    implementation(libs.errorProneAnnotations)
    implementation(libs.hiltNavigationCompose)
    implementation(libs.hiltWork)
    ksp("androidx.hilt:hilt-compiler:1.4.0")

    implementation(libs.vicoCompose)
    implementation(libs.vicoComposeM3)
    implementation(libs.vicoCore)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinxCoroutinesTest)
    testImplementation("org.json:json:20231013")
    androidTestImplementation(libs.androidxJunitExt)
    androidTestImplementation(libs.roomTesting)
    androidTestImplementation(libs.espressoCore)
    androidTestImplementation(libs.composeUiTestJunit4)
    debugImplementation(libs.composeUiTooling)
    debugImplementation(libs.composeUiTestManifest)
    // room-testing needs this version to read the exported schemas; the app APK decides what tests get.
    debugImplementation("org.jetbrains.kotlinx:kotlinx-serialization-core:1.8.1")
}

detekt {
    buildUponDefaultConfig = true
    allRules = false
    config.setFrom(files("$rootDir/detekt.yml"))
    // Findings that existed when detekt was switched on are recorded here; new ones fail the check.
    baseline = file("detekt-baseline.xml")
    ignoreFailures = false
}

// A release build without signing keys used to come out unsigned without a word. Fail up front instead.
// Only the packaging tasks are guarded, so debug builds, unit tests and lint work without keys.
// -PunsignedRelease asks for an unsigned build on purpose (F-Droid signs or verifies it itself).
val releaseSigningSatisfied =
    keystoreProperties.containsKey("storeFile") || providers.gradleProperty("unsignedRelease").isPresent
val requireReleaseSigning = tasks.register("requireReleaseSigning") {
    // Copied into a local so the action does not hold the script object (configuration cache).
    val signingConfigured = releaseSigningSatisfied
    doFirst {
        if (!signingConfigured) {
            throw GradleException(
                "Release builds need keystore.properties (storeFile, storePassword, keyAlias, keyPassword) in the project root."
            )
        }
    }
}
tasks.matching { it.name == "packageRelease" || it.name == "packageReleaseBundle" }.configureEach {
    dependsOn(requireReleaseSigning)
}
