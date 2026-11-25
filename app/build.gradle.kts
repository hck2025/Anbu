import anbu.build.VariantProperties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val variantFile = layout.projectDirectory.file("variant.properties")
val variantConfig = variantFile.asFile.reader(Charsets.UTF_8).use(VariantProperties::read)

android {
    namespace = "com.kghc4232.anbu"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.kghc4232.anbu"
        minSdk = 26
        targetSdk = 37
        versionCode = variantConfig.versionCode
        versionName = variantConfig.versionName
        buildConfigField("String", "VARIANT", "\"${variantConfig.variant}\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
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
        buildConfig = true
    }
    sourceSets.getByName("test").java.srcDir(rootProject.file("scripts/check-variant/src/main/java"))
}

extra["variantGuardSdkDirectory"] = androidComponents.sdkComponents.sdkDirectory
extra["variantGuardBuildToolsVersion"] = android.buildToolsVersion
apply(from = rootProject.file("scripts/check-variant.gradle.kts"))

ksp {
    // Issue #13: suspend DAO의 Java Continuation 서명 충돌을 피한다.
    arg("room.generateKotlin", "true")
    arg("room.schemaLocation", layout.projectDirectory.dir("schemas").asFile.absolutePath)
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
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    ksp(libs.androidx.room.compiler)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.runner)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
