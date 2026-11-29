plugins {
    id("com.android.application")
}

android {
    namespace = "br.com.gouveatech.liberta"
    compileSdk = 36

    defaultConfig {
        applicationId = "br.com.gouveatech.liberta"
        minSdk = 24
        targetSdk = 36
        versionCode = 4
        versionName = "0.4.0-poc"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
