import com.android.build.api.dsl.ApplicationExtension
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val localProperties = Properties().apply {
    rootProject.file("local.properties").takeIf { it.isFile }?.reader()?.use(::load)
}

fun quotedProperty(name: String, fallback: String = ""): String {
    val value = providers.gradleProperty(name).orElse(localProperties.getProperty(name, fallback)).get()
    return "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""
}

extensions.configure<ApplicationExtension> {
    namespace = "com.aborsato.swimtrack"
    compileSdk = 37
    defaultConfig {
        applicationId = "com.aborsato.swimtrack"
        minSdk = 33
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "SWIMTRACK_API_BASE_URL", quotedProperty("SWIMTRACK_API_BASE_URL"))
    }
    buildTypes {
        create("athleteDemo") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".athlete"
            versionNameSuffix = "-athlete-demo"
            buildConfigField("String", "SWIMTRACK_API_BASE_URL", "\"https://gw-swimtrack-dev-demo.vercel.app/\"")
        }
        create("coachDemo") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".coach"
            versionNameSuffix = "-coach-demo"
            buildConfigField("String", "SWIMTRACK_API_BASE_URL", "\"https://gw-swimtrack-dev-demo.vercel.app/\"")
        }
    }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    packaging.resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.gson)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
