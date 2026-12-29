plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "com.plasmabrowser.app"
    compileSdk = 35
    buildToolsVersion = "35.0.0"

    defaultConfig {
        applicationId = "com.plasmabrowser.app"
        minSdk = 29
        targetSdk = 35
        versionCode = 15
        versionName = "0.6.9-iv-compiler-version-proof-alpha"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        ndk {
            abiFilters += listOf("arm64-v8a")
        }
        vectorDrawables.useSupportLibrary = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
        debug {
            applicationIdSuffix = ""
            isDebuggable = true
        }
        // Disposable side-by-side QA package. Never an upgrade of the normal app.
        create("preview") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".preview069"
            versionNameSuffix = "-preview"
            matchingFallbacks += listOf("debug")
        }
    }

    // Keep normal debug instrumentation behavior unless preview QA is explicitly requested.
    testBuildType = if (providers.gradleProperty("plasmaPreviewTests").orNull == "true") "preview" else "debug"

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

    sourceSets.getByName("main") {
        assets.srcDir("build/generated/plasmaIv/assets")
        jniLibs.srcDir("build/generated/plasmaIv/jniLibs")
        assets.srcDir("build/generated/plasmaAi/assets")
        jniLibs.srcDir("build/generated/plasmaAi/jniLibs")
    }

    // The full compiler is present ONLY in this isolated preview, after exact CI staging.
    sourceSets.getByName("preview") {
        assets.srcDir("build/generated/plasmaCompiler/assets")
        jniLibs.srcDir("build/generated/plasmaCompiler/jniLibs")
    }

    packaging {
        // The trusted PIE must be extracted to nativeLibraryDir and remain byte-identical.
        jniLibs {
            useLegacyPackaging = true
            keepDebugSymbols += "**/libblood_program.so"
            keepDebugSymbols += "**/libplasma_ai_proof.so"
            keepDebugSymbols += "**/libblood_compiler.so"
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.all {
            it.systemProperty("plasmaCompilerStage", file("build/generated/plasmaCompiler").absolutePath)
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.webkit:webkit:1.12.1")
    implementation("androidx.browser:browser:1.8.0")
    implementation("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")

    val ink = "1.0.0"
    implementation("androidx.ink:ink-nativeloader:$ink")
    implementation("androidx.ink:ink-rendering:$ink")
    implementation("androidx.ink:ink-strokes:$ink")
    implementation("androidx.ink:ink-brush:$ink")
    implementation("androidx.ink:ink-authoring-compose:$ink")
    implementation("androidx.ink:ink-brush-compose:$ink")
    implementation("androidx.ink:ink-geometry-compose:$ink")
    implementation("androidx.ink:ink-storage:$ink")
    implementation("androidx.input:input-motionprediction:1.0.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    add("previewImplementation", "androidx.compose.ui:ui-tooling")
    add("previewImplementation", "androidx.compose.ui:ui-test-manifest")

    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}
