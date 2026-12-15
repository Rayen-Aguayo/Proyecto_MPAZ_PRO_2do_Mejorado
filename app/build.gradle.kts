import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    id("jacoco")
}

jacoco {
    toolVersion = "0.8.12"
}

// Dirección del api-gateway. Para un celular físico, en gradle.properties (o en la línea de comandos):
//   gatewayUrl=http://192.168.1.50:9090/
val gatewayUrl: String = (project.findProperty("gatewayUrl") as String?) ?: "http://10.0.2.2:9090/"

// Datos de la firma del APK: keystore.properties (NO se sube a GitHub; ver keystore.properties.example)
val keystoreProps = Properties().apply {
    val archivo = rootProject.file("keystore.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

android {
    namespace = "com.example.escuela_escritora_marcela_paz"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.example.escuela_escritora_marcela_paz"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        buildConfigField("String", "GATEWAY_URL", "\"$gatewayUrl\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            if (keystoreProps.isNotEmpty()) {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // Genera el archivo .exec de cobertura al correr las pruebas unitarias
            enableUnitTestCoverage = true
        }
        release {
            if (keystoreProps.isNotEmpty()) {
                signingConfig = signingConfigs.getByName("release")
            }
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
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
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

    // Room (persistencia local)
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // Navegación, sesión y MVVM en Compose
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.compose.material:material-icons-core")

    // Red: conexión con los microservicios (api-gateway) y con la API externa
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    testImplementation(libs.junit)
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    testImplementation("io.mockk:mockk:1.13.12")
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// ---------------------------------------------------------------------------
// Cobertura de las pruebas unitarias (Jacoco)
//   ./gradlew jacocoTestReport      -> informe en app/build/reports/jacoco/jacocoTestReport/html/index.html
//   ./gradlew verificarCobertura    -> falla si la lógica (viewmodel, repository, util) queda bajo 80 %
// Se miden solo las capas de lógica; quedan fuera la interfaz (Compose), las entidades y el código generado.
// ---------------------------------------------------------------------------
val clasesDeLogica = fileTree("${layout.buildDirectory.get().asFile}/tmp/kotlin-classes/debug") {
    include("**/viewmodel/**", "**/repository/**", "**/util/**")
    exclude("**/R.class", "**/R\$*.class", "**/BuildConfig.*", "**/*ComposableSingletons*")
}

tasks.register<JacocoReport>("jacocoTestReport") {
    group = "verification"
    description = "Informe de cobertura de las pruebas unitarias (viewmodel, repository y util)"
    dependsOn("testDebugUnitTest")
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
    classDirectories.setFrom(clasesDeLogica)
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(fileTree(layout.buildDirectory) { include("**/*.exec") })
}

tasks.register<JacocoCoverageVerification>("verificarCobertura") {
    group = "verification"
    description = "Falla si la cobertura de la lógica es menor a 80 %"
    dependsOn("testDebugUnitTest")
    classDirectories.setFrom(clasesDeLogica)
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(fileTree(layout.buildDirectory) { include("**/*.exec") })
    violationRules {
        rule {
            limit {
                counter = "INSTRUCTION"
                value = "COVEREDRATIO"
                minimum = "0.80".toBigDecimal()
            }
        }
    }
}
