import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.dsl.ApplicationExtension

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    compilerOptions {
        allWarningsAsErrors = true
    }
}

configure<ApplicationExtension> {
    namespace = "io.github.naptimestudio.keecapsule"
    //noinspection GradleDependency
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.naptimestudio.keecapsule"
        minSdk = 26
        //noinspection OldTargetApi
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }

    // F-Droid rejects the encrypted dependency blob that Android Gradle Plugin adds by default.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    // F-Droid and CI build without these variables, so the release build stays unsigned then.
    val keystorePath = providers.environmentVariable("KEECAPSULE_KEYSTORE_PATH").orNull
    if (keystorePath != null) {
        signingConfigs {
            create("release") {
                // PKCS12 keystores, keytool's default, have a single password for the store and the key.
                val keystorePassword = providers.environmentVariable("KEECAPSULE_KEYSTORE_PASSWORD").get()
                storeFile = file(keystorePath)
                storePassword = keystorePassword
                keyAlias = providers.environmentVariable("KEECAPSULE_KEY_ALIAS").get()
                keyPassword = keystorePassword
            }
        }
    }

    buildTypes {
        release {
            if (keystorePath != null) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        // BuildConfig.VERSION_NAME, shown on the Settings screen.
        buildConfig = true
    }

    lint {
        abortOnError = true
        warningsAsErrors = true
        // Dependabot handles version updates; these would turn CI red on a day nobody changed anything.
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion")
    }

    packaging {
        resources {
            // Licence and metadata files that several dependencies ship, which clash when merged.
            excludes += "META-INF/INDEX.LIST"
            excludes += "META-INF/LICENSE.md"
            excludes += "META-INF/NOTICE.md"
            excludes += "META-INF/LICENSE*"
            excludes += "META-INF/NOTICE*"
            excludes += "META-INF/DEPENDENCIES"
            excludes += "META-INF/MANIFEST.MF"
            excludes += "META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.exifinterface)
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)
    testImplementation(libs.junit)
    testImplementation(libs.json)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.appcompat)
    implementation(libs.androidx.biometric)
    implementation(libs.material)
    implementation(libs.kotpass)
}

// The app has no internet access and no network checks, and no library should add either. Reads the merged
// release manifest.
androidComponents {
    onVariants(selector().withBuildType("release")) { variant ->
        val manifest = variant.artifacts.get(SingleArtifact.MERGED_MANIFEST)
        tasks.register("checkNoNetworkPermissions") {
            description = "Fails if the merged release manifest contains INTERNET or ACCESS_NETWORK_STATE."
            group = "verification"
            inputs.file(manifest)
            doLast {
                val text = manifest.get().asFile.readText()
                listOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE").forEach {
                    check(!text.contains(it)) { "The merged release manifest contains $it." }
                }
            }
        }
    }
}
