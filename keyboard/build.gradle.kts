plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.iboard.keyboard"
    compileSdk = 35

    defaultConfig {
        minSdk = 29
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)
    implementation(project(":keyboard-engine"))
    implementation(project(":keyboard-ui"))
    implementation(project(":suggestion-engine"))
    implementation(project(":gesture-engine"))
    implementation(project(":emoji"))
    implementation(project(":clipboard"))
    implementation(project(":themes"))
    implementation(project(":privacy"))
}
