plugins {
    alias(libs.plugins.android.library)
    id("maven-publish")
}

val libVersion = "1.0.0-alpha-04"

android {
    namespace = "com.ogmediaapps.signalcore"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        minSdk = 26
        buildConfigField("String", "LIBRARY_VERSION", "\"$libVersion\"")
    }

    buildFeatures {
        buildConfig = true
    }

    publishing {
        singleVariant("release") {
            withSourcesJar()
            withJavadocJar()
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

afterEvaluate {
    publishing {
        publications {
            create<MavenPublication>("release") {
                from(components["release"])
                groupId = "com.github.hiralorigin32"
                artifactId = "paid-event"
                version = libVersion
            }
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)

}
