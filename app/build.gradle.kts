import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.hachihi.remote"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.aistudio.smartremote.hchvnm"
        minSdk = 26
        targetSdk = 36
        versionCode = 248
        versionName = "2.5.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("debugConfig") {
            storeFile = file("${rootDir}/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        create("release") {
            fun firstNonBlank(vararg values: String?): String? =
                values.firstOrNull { !it.isNullOrBlank() }?.trim()

            fun lookup(vararg names: String): String? =
                firstNonBlank(
                    *names.flatMap { name ->
                        listOf(
                            System.getenv(name),
                            System.getProperty(name),
                            project.findProperty(name) as? String
                        )
                    }.toTypedArray()
                )

            val props = Properties()
            val propsFile = file("${rootDir}/keystore.properties")
            if (propsFile.exists()) propsFile.inputStream().use { props.load(it) }

            val propStore = props.getProperty("storeFile")?.trim()
            val envStore = lookup(
                "KEYSTORE_PATH",
                "RELEASE_STORE_FILE",
                "KEYSTORE_FILE",
                "android.injected.signing.store.file"
            )
            if (!propStore.isNullOrBlank()) {
                // Khóa phát hành riêng do make-keystore tạo (không bao giờ đưa lên GitHub).
                val sf = file(propStore)
                storeFile = if (sf.isAbsolute) sf else file("${rootDir}/$propStore")
                storePassword = props.getProperty("storePassword")?.trim().orEmpty()
                keyAlias = props.getProperty("keyAlias")?.trim().orEmpty()
                keyPassword = props.getProperty("keyPassword")?.trim().orEmpty().ifBlank { storePassword.orEmpty() }
            } else if (!envStore.isNullOrBlank() && file(envStore).exists()) {
                val resolvedStorePassword = lookup(
                    "KEYSTORE_PASSWORD",
                    "KEYSTORE_STORE_PASSWORD",
                    "KEY_STORE_PASSWORD",
                    "STORE_PASSWORD",
                    "KEYSTORE_PASS",
                    "RELEASE_STORE_PASSWORD",
                    "android.injected.signing.store.password"
                )
                val resolvedKeyAlias = lookup(
                    "KEY_ALIAS",
                    "KEYSTORE_ALIAS",
                    "KEYSTORE_KEY_ALIAS",
                    "RELEASE_KEY_ALIAS",
                    "android.injected.signing.key.alias"
                )
                val resolvedKeyPassword = lookup(
                    "KEY_PASSWORD",
                    "KEYSTORE_KEY_PASSWORD",
                    "KEY_PASS",
                    "RELEASE_KEY_PASSWORD",
                    "android.injected.signing.key.password"
                ) ?: resolvedStorePassword

                storeFile = file(envStore)
                storePassword = resolvedStorePassword.orEmpty()
                keyAlias = resolvedKeyAlias.orEmpty()
                keyPassword = resolvedKeyPassword.orEmpty()
            } else {
                storeFile = file("${rootDir}/debug.keystore")
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        release {
            // Mặc định tắt thu nhỏ mã vì chưa thử kỹ; thử bằng: gradlew bundleRelease -Pminify=true
            isMinifyEnabled = (project.findProperty("minify") as String?) == "true"
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            signingConfig = signingConfigs.getByName("debugConfig")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.kotlinx.coroutines.android)
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
}
