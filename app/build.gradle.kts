// Application module: the InputMethodService (keyboard) and the settings activity.
// Uygulama modülü: InputMethodService (klavye) ve ayarlar etkinliği.
plugins {
    alias(libs.plugins.ruby.android.application)
    alias(libs.plugins.ruby.android.compose)
}

android {
    namespace = "com.shurai.rubyboard"

    defaultConfig {
        applicationId = "com.shurai.rubyboard"
        // CI passes -PrubyVersionCode / -PrubyVersionName on every push (.github/workflows/surum.yml);
        // local builds keep these defaults.
        // CI her push'ta -PrubyVersionCode / -PrubyVersionName verir (.github/workflows/surum.yml);
        // yerel derlemeler bu varsayılanlarla kalır.
        versionCode = (project.findProperty("rubyVersionCode") as String?)?.toInt() ?: 1
        versionName = (project.findProperty("rubyVersionName") as String?) ?: "0.1.0"
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.designsystem)
    implementation(projects.core.data)
    implementation(projects.core.dictionary)
    implementation(projects.feature.keyboard)
    implementation(projects.feature.panels)
    implementation(projects.feature.settings)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
}
