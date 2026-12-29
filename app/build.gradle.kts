plugins {
    id("com.android.application")
}

android {
    namespace = "com.vyke.digital.tiktok.downloader"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.vyke.digital.tiktok.downloader"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // AndroidX & Material UI
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.11.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.cardview:cardview:1.0.0")

    // Networking & JSON Parsing
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Unity Ads SDK
    implementation("com.unity3d.ads:unity-ads:4.12.1") {
        exclude(group = "androidx.legacy", module = "legacy-support-core-ui")
        exclude(group = "androidx.legacy", module = "legacy-support-core-utils")
        exclude(group = "androidx.drawerlayout", module = "drawerlayout")
        exclude(group = "androidx.customview", module = "customview")
    }
}
