plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    // `app/google-services.json` dosyasını okuyup Firebase ayarlarını kaynaklara gömer.
    // Dosyadaki paket adı aşağıdaki applicationId ile birebir aynı olmak zorunda.
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.example.grandliftbarbell"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        // Firebase'de kayıtlı paket adı (`google-services.json`). Kotlin paket adı (namespace) ayrı
        // kalıyor: Firebase ve Play Store uygulamayı applicationId ile tanır, namespace sadece
        // üretilen R/BuildConfig sınıflarının yeri.
        applicationId = "com.grandliftbarbell.app"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        // minSdk 24'te java.time (Instant, LocalDate) kullanabilmek için
        isCoreLibraryDesugaringEnabled = true
    }
    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    sourceSets {
        // `MigrationTestHelper` eski şemaları assets üzerinden okuyor ve birim testleri assets'i
        // **debug varyantının** birleştirilmiş klasöründen görüyor (test kaynak kümesininki
        // birleştirilmiyor). O yüzden şemalar debug'a bağlanıyor: migration testleri dosyaları
        // buluyor, yayın paketine girmiyorlar.
        getByName("debug") {
            assets.srcDir("$projectDir/schemas")
        }
    }
}

// Room, ürettiği şemayı buraya yazar; ileride migration testleri bu dosyalara bakar.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    // Firebase sürümlerini BoM belirler; tek tek sürüm verilmez.
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    // Firebase'in Task API'sini suspend fonksiyona çeviren `await()` için.
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui)
    // Form analizi kamerası (Faz 7). `camera-view` PreviewView için: poz iskeletini önizlemenin
    // üstüne doğru hizalayabilmek kadrajın nasıl kırpıldığını bilmeyi gerektiriyor, PreviewView'ın
    // FILL_CENTER'ı bu hesabın bilinen tarafı (bkz. ui/form/PoseOverlay.kt).
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    // Poz algılama cihazda koşar, görüntü hiçbir yere gitmez (karar 55).
    implementation(libs.mlkit.pose.detection)
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.robolectric)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
