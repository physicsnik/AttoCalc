import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val localProperties = Properties().apply {
    val propertiesFile = rootProject.file("local.properties")
    if (propertiesFile.isFile) {
        propertiesFile.inputStream().use { load(it) }
    }
}

fun releaseProperty(gradleProperty: String, environmentVariable: String, localProperty: String): String? =
    providers.gradleProperty(gradleProperty)
        .orElse(providers.environmentVariable(environmentVariable))
        .orElse(localProperties.getProperty(localProperty) ?: "")
        .orNull
        ?.takeIf { it.isNotBlank() }

val releaseStoreFile = releaseProperty(
    "attocalcReleaseStoreFile",
    "ATTOCALC_RELEASE_STORE_FILE",
    "attocalc.release.storeFile"
)
val releaseStorePassword = releaseProperty(
    "attocalcReleaseStorePassword",
    "ATTOCALC_RELEASE_STORE_PASSWORD",
    "attocalc.release.storePassword"
)
val releaseKeyAlias = releaseProperty(
    "attocalcReleaseKeyAlias",
    "ATTOCALC_RELEASE_KEY_ALIAS",
    "attocalc.release.keyAlias"
)
val releaseKeyPassword = releaseProperty(
    "attocalcReleaseKeyPassword",
    "ATTOCALC_RELEASE_KEY_PASSWORD",
    "attocalc.release.keyPassword"
)
val hasReleaseSigning = listOf(
    releaseStoreFile,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword
).all { it != null }

android {
    namespace = "com.xx.attocalc"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.xx.attocalc"
        minSdk = 26
        targetSdk = 36
        versionCode = 53
        versionName = "1.0.49"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }

    if (hasReleaseSigning) {
        signingConfigs {
            create("release") {
                storeFile = project.file(releaseStoreFile!!)
                storePassword = releaseStorePassword!!
                keyAlias = releaseKeyAlias!!
                keyPassword = releaseKeyPassword!!
            }
        }
    }

    buildTypes {
        release {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = true
            isShrinkResources = false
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
    buildFeatures { compose = true; buildConfig = true }
    packaging.resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
}

tasks.configureEach {
    if (name == "assembleRelease" || name == "bundleRelease") {
        doFirst {
            check(hasReleaseSigning) {
                "Release signing is not configured. Set ATTOCALC_RELEASE_* environment variables, Gradle properties, or local.properties."
            }
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("com.google.android.gms:play-services-ads:23.3.0")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
