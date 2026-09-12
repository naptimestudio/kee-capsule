import com.android.build.api.dsl.ApplicationExtension

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    jvmToolchain(11)
}

configure<ApplicationExtension> {
    namespace = "io.github.capsulelabz.keecapsule"
    //noinspection GradleDependency
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.capsulelabz.keecapsule"
        minSdk = 24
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
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        viewBinding = true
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
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    implementation(libs.appcompat)
    implementation(libs.material)
    // KeePassJava2 library for KDBX 3/4 support
    // Using version catalog for better dependency management
    implementation(libs.keepass.java2) {
        // Exclude older 'javax' and 'jakarta' modules that KeePass carries transitively
        // to avoid duplicate class issues on Android
        exclude(group = "javax.activation", module = "activation")
        exclude(group = "javax.xml.bind", module = "jaxb-api")
        exclude(group = "com.sun.xml.bind", module = "jaxb-impl")
        exclude(group = "jakarta.activation", module = "jakarta.activation-api")
    }

    // Explicitly add clean, non-conflicting versions from the catalog
    implementation(libs.jakarta.xml.bind.api)
    implementation(libs.jakarta.activation.api)
    implementation(libs.jaxb.impl)
    implementation(libs.keepass.java2.dom)

    // Woodstox and StAX API required to fix XMLInputFactory errors on Android
    implementation(libs.woodstox.core)
    implementation(libs.stax.api)
}

configurations.all {
    resolutionStrategy {
        // This solves the 'javax.activation' duplicate class error
        dependencySubstitution {
            substitute(module("com.sun.activation:jakarta.activation"))
                .using(
                    module(
                        libs.jakarta.activation.api
                            .get()
                            .run { "$group:$name:$version" }
                    )
                )
        }
        // Force the project to use consistent versions from the catalog
        force(libs.jakarta.activation.api)
        force(libs.jakarta.xml.bind.api)
    }
}
