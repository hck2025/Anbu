import anbu.build.VariantProperties
import java.security.MessageDigest
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val variantFile = layout.projectDirectory.file("variant.properties")
val variantConfig = variantFile.asFile.reader(Charsets.UTF_8).use(VariantProperties::read)
val privacyPolicyUrlLiteral = variantConfig.privacyPolicyUrl
    .replace("\\", "\\\\").replace("\"", "\\\"")
    .replace("\n", "\\n").replace("\r", "\\r")
// Only Gradle consumes signing secrets; never include their values in diagnostics.
val releaseSigningFile = rootProject.file("keystore.properties")
val releaseSigning = if (releaseSigningFile.isFile) Properties().apply {
    releaseSigningFile.inputStream().use { load(it) }
} else null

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
        buildConfigField("String", "PRIVACY_POLICY_URL", "\"$privacyPolicyUrlLiteral\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    if (releaseSigning != null) {
        signingConfigs.create("localRelease") {
            storeFile = rootProject.file(requireNotNull(releaseSigning.getProperty("storeFile")))
            storePassword = requireNotNull(releaseSigning.getProperty("storePassword"))
            keyAlias = requireNotNull(releaseSigning.getProperty("keyAlias"))
            keyPassword = requireNotNull(releaseSigning.getProperty("keyPassword"))
        }
    }
    buildTypes {
        release {
            optimization {
                enable = true
            }
            if (releaseSigning != null) signingConfig = signingConfigs.getByName("localRelease")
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

tasks.register("exportReleaseArtifact") {
    group = "build"
    description = "Export a locally signed release APK and SHA-256 when signing is configured."
    dependsOn("assembleRelease")
    val signingFile = releaseSigningFile
    val releaseDirectory = layout.buildDirectory.dir("outputs/apk/release")
    val destination = rootProject.file("release-out")
    val artifactName = "anbu-${variantConfig.variant}-${variantConfig.versionName}-${variantConfig.versionCode}.apk"
    onlyIf { signingFile.isFile }
    doLast {
        val apk = requireNotNull(releaseDirectory.get().asFile.listFiles())
            .single { it.extension == "apk" && !it.name.endsWith("-unsigned.apk") }
        check(destination.isDirectory || destination.mkdirs()) { "Release export directory unavailable" }
        val exported = apk.copyTo(destination.resolve(artifactName), overwrite = true)
        val digest = MessageDigest.getInstance("SHA-256").digest(exported.readBytes())
            .joinToString("") { "%02x".format(it) }
        destination.resolve("${exported.name}.sha256").writeText("$digest  ${exported.name}\n")
    }
}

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
