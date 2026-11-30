plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.gothmi.tameed"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.gothmi.tameed"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "2.0.0"
        // عنوان الموقع الذي يعرضه التطبيق: نفس الموقع ونفس قاعدة البيانات
        buildConfigField("String", "SITE_URL", "\"https://gothmi.com\"")
    }

    signingConfigs {
        // مفتاح ثابت داخل المشروع: كل نسخة جديدة تثبت فوق القديمة بلا حذف
        create("tameed") {
            storeFile = file("tameed.keystore")
            storePassword = "tameed123"
            keyAlias = "tameed"
            keyPassword = "tameed123"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("tameed")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("tameed")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        buildConfig = true
    }
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.webkit)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.kotlinx.coroutines.android)
}
