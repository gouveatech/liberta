plugins {
    id("com.android.application")
}

val robolectricSdkRuntime = configurations.create("robolectricSdkRuntime") {
    isCanBeConsumed = false
    isCanBeResolved = true
    isTransitive = false
}
val prepareRobolectricSdk = tasks.register<Copy>("prepareRobolectricSdk") {
    from(robolectricSdkRuntime)
    into(rootProject.file(".robolectric-home/dependencies"))
}

val releaseStorePath = System.getenv("LIBERTA_RELEASE_STORE_FILE")
val releaseStorePassword = System.getenv("LIBERTA_RELEASE_STORE_PASSWORD")
val releaseKeyAlias = System.getenv("LIBERTA_RELEASE_KEY_ALIAS")
val releaseKeyPassword = System.getenv("LIBERTA_RELEASE_KEY_PASSWORD")
val releaseSigningValues = listOf(
    releaseStorePath,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword,
)
val hasAnyReleaseSigningValue = releaseSigningValues.any { !it.isNullOrBlank() }
val hasCompleteReleaseSigningValues = releaseSigningValues.all { !it.isNullOrBlank() }

if (hasAnyReleaseSigningValue && !hasCompleteReleaseSigningValues) {
    throw GradleException("Assinatura release exige o conjunto completo de variáveis LIBERTA_RELEASE_*.")
}

val releaseStore = if (hasCompleteReleaseSigningValues) {
    File(requireNotNull(releaseStorePath)).canonicalFile.also { candidate ->
        val checkout = rootDir.canonicalFile.toPath()
        if (candidate.toPath().startsWith(checkout)) {
            throw GradleException("A chave release precisa ficar fora do checkout Git.")
        }
        if (!candidate.isFile) {
            throw GradleException("O arquivo da chave release configurada não existe.")
        }
    }
} else {
    null
}

android {
    namespace = "br.com.gouveatech.liberta"
    compileSdk = 36

    defaultConfig {
        applicationId = "br.com.gouveatech.liberta"
        minSdk = 24
        targetSdk = 36
        versionCode = 5
        versionName = "0.5.0-rc.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        buildConfig = true
        viewBinding = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            val robolectricHome = rootProject.file(".robolectric-home")
            val robolectricTemp = File(robolectricHome, "tmp")
            it.doFirst {
                if (!robolectricTemp.isDirectory && !robolectricTemp.mkdirs()) {
                    throw GradleException("Não foi possível criar o diretório local de temporários do Robolectric.")
                }
            }
            it.systemProperty("user.home", robolectricHome.absolutePath)
            it.systemProperty("java.io.tmpdir", robolectricTemp.absolutePath)
            it.dependsOn(prepareRobolectricSdk)
            it.systemProperty(
                "robolectric.dependency.dir",
                File(robolectricHome, "dependencies").absolutePath,
            )
            it.systemProperty(
                "maven.repo.local",
                File(robolectricHome, ".m2/repository").absolutePath,
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    signingConfigs {
        if (hasCompleteReleaseSigningValues) {
            create("release") {
                storeFile = releaseStore
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            if (hasCompleteReleaseSigningValues) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
}

dependencies {
    add(robolectricSdkRuntime.name, "org.robolectric:android-all-instrumented:14-robolectric-10818077-i7")

    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.appcompat:appcompat:1.8.0")
    implementation("com.google.android.material:material:1.14.0")
    implementation("androidx.core:core-splashscreen:1.2.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("androidx.test:core:1.7.0")
    testImplementation("androidx.test.ext:junit:1.3.0")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("org.ow2.asm:asm:9.11.1")
    testImplementation("org.ow2.asm:asm-commons:9.11.1")
    testImplementation("org.ow2.asm:asm-tree:9.11.1")
    testImplementation("org.ow2.asm:asm-analysis:9.11.1")
    testImplementation("org.ow2.asm:asm-util:9.11.1")

    androidTestImplementation("androidx.test:core:1.7.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
}
