import kotlinx.kover.gradle.plugin.dsl.CoverageUnit

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.room3)
    alias(libs.plugins.kover)
}

// MVP release R1: the release key lives outside the repo; its path and passwords come from ~/.gradle/gradle.properties.
val releaseSigning =
    listOf("storeFile", "storePassword", "keyAlias", "keyPassword")
        .associateWith { providers.gradleProperty("aha.release.$it").orNull }
val releaseSigningReady = releaseSigning.values.none { it.isNullOrBlank() }

android {
    namespace = "com.aha.wealth"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.aha.wealth"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"
    }

    signingConfigs {
        create("release") {
            releaseSigning["storeFile"]?.let { storeFile = file(it) }
            storePassword = releaseSigning["storePassword"]
            keyAlias = releaseSigning["keyAlias"]
            keyPassword = releaseSigning["keyPassword"]
        }
    }

    buildTypes {
        // Installs next to the real app, so testing on the owner's phone never touches the real data (MVP release R3).
        debug {
            applicationIdSuffix = ".debug"
        }
        // R8 shrinks and obfuscates the real app (MVP release R5); keep rules go in proguard-rules.pro only when needed.
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (releaseSigningReady) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    sourceSets {
        getByName("debug") {
            assets.directories.add("$projectDir/schemas")
        }
    }
}

// Without the key, packaging the release stops here: never an unsigned or debug-signed release APK (MVP release R1).
// R8, tests and lint do not package, so they still run without the key.
val checkReleaseSigning by tasks.registering {
    val ready = releaseSigningReady
    doLast {
        if (!ready) {
            throw GradleException(
                "Release signing is not configured: set aha.release.storeFile, aha.release.storePassword, " +
                    "aha.release.keyAlias and aha.release.keyPassword in ~/.gradle/gradle.properties.",
            )
        }
    }
}
tasks.named { it == "packageRelease" || it == "bundleRelease" }.configureEach { dependsOn(checkReleaseSigning) }

room3 {
    schemaDirectory("$projectDir/schemas")
}

kover {
    reports {
        filters {
            includes {
                packages("com.aha.wealth.domain", "com.aha.wealth.data")
            }
            excludes {
                classes("*_Factory", "*_MembersInjector", "*_HiltModules*", "Hilt_*", "*_Impl", "*_Impl$*")
                annotatedBy("dagger.Module")
            }
        }
        verify {
            rule {
                minBound(90, CoverageUnit.LINE)
                minBound(80, CoverageUnit.BRANCH)
            }
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    implementation(libs.room3.runtime)
    implementation(libs.androidx.sqlite.bundled)
    ksp(libs.room3.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.androidx.sqlite.bundled.jvm)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.room3.testing)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.robolectric)
    testImplementation(libs.hilt.android.testing)
    testImplementation(libs.androidx.work.testing)
    kspTest(libs.hilt.compiler)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
