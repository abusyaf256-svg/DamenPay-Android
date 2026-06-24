plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.aistudio.alwaseet.yemeni.pruwx"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.aistudio.alwaseet.yemeni.pruwx"
        minSdk = 24
        targetSdk = 35
        versionCode = 2
        versionName = "1.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.coil.compose)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit)
    testImplementation(libs.androidx.ui.test.junit4)

    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}

val srcApkPath = file("${layout.buildDirectory.get().asFile}/outputs/apk/debug/app-debug.apk").absolutePath
val dstApkPath = file("${rootDir}/الوسيط_اليمني.apk").absolutePath

tasks.register("copyApkToRoot") {
  val inputPath = srcApkPath
  val outputPath = dstApkPath

  inputs.file(inputPath).withPropertyName("inputApk").optional()
  outputs.file(outputPath).withPropertyName("outputApk")

  doLast {
    val src = File(inputPath)
    val dst = File(outputPath)
    if (src.exists()) {
      src.copyTo(dst, overwrite = true)
      println("Successfully copied APK to workspace root: ${dst.absolutePath}")
    } else {
      println("Source APK not found at: ${src.absolutePath}")
    }
  }
}

afterEvaluate {
  tasks.findByName("assembleDebug")?.finalizedBy("copyApkToRoot")
}
