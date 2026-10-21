import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.dsl.ApplicationExtension

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    jvmToolchain(11)
    compilerOptions {
        allWarningsAsErrors = true
    }
}

configure<ApplicationExtension> {
    namespace = "io.github.capsulelabz.keecapsule"
    //noinspection GradleDependency
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.capsulelabz.keecapsule"
        minSdk = 26
        //noinspection OldTargetApi
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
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
            // Fix for your current error
            excludes += "META-INF/INDEX.LIST"

            // Fix for the previous error
            excludes += "META-INF/LICENSE.md"
            excludes += "META-INF/NOTICE.md"

            // Broad "catch-all" for other common duplicates
            excludes += "META-INF/LICENSE*"
            excludes += "META-INF/NOTICE*"
            excludes += "META-INF/DEPENDENCIES"
            excludes += "META-INF/MANIFEST.MF"

            // Specifically for the XML/Jakarta libraries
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
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)
    testImplementation(libs.junit)
    testImplementation(libs.json)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    implementation(libs.appcompat)
    implementation(libs.androidx.biometric)
    implementation(libs.material)
    implementation(libs.kotpass)
}

// The app has no internet access, and no library should add it. Reads the merged release manifest.
androidComponents {
    onVariants(selector().withBuildType("release")) { variant ->
        val manifest = variant.artifacts.get(SingleArtifact.MERGED_MANIFEST)
        tasks.register("checkNoInternetPermission") {
            description = "Fails if the merged release manifest contains android.permission.INTERNET."
            group = "verification"
            inputs.file(manifest)
            doLast {
                check(!manifest.get().asFile.readText().contains("android.permission.INTERNET")) {
                    "The merged release manifest contains android.permission.INTERNET."
                }
            }
        }
    }
}
