plugins { id("com.android.application") }

android {
    namespace = "com.tesmakerco.stillness"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.tesmakerco.stillness"
        minSdk = 30
        targetSdk = 34
        versionCode = 4
        versionName = "1.3"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    // Signed with your own debug key, so it installs without a release key. Not debuggable.
    buildTypes { release { signingConfig = signingConfigs.getByName("debug") } }
    // Read straight from the APK, so they can be streamed and looped without unpacking.
    androidResources { noCompress += listOf("flac", "mp4") }
}

dependencies { testImplementation("junit:junit:4.13.2") }
