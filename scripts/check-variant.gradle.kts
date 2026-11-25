import anbu.build.VariantGuard
import anbu.build.VariantProperties
import java.util.concurrent.TimeUnit

@Suppress("UNCHECKED_CAST")
val sdkDirectory = extra["variantGuardSdkDirectory"] as Provider<Directory>
val buildToolsVersion = extra["variantGuardBuildToolsVersion"] as String

tasks.register("checkVariant") {
    group = "verification"
    description = "Check all app sources, release manifest, dependency manifests and APK permissions."
    notCompatibleWithConfigurationCache("Inspects resolved release dependency manifests and SDK artifacts")
    dependsOn("assembleRelease")
    doLast {
        val variant = file("variant.properties").reader(Charsets.UTF_8).use(VariantProperties::read).variant
        VariantGuard.sources(file("src").toPath(), variant)
        val manifests = fileTree(layout.buildDirectory.dir("intermediates/merged_manifests/release")) {
            include("**/AndroidManifest.xml")
        }.files
        check(manifests.size == 1) { "Variant guard: expected one merged release manifest" }
        VariantGuard.manifest(manifests.single().toPath(), variant)
        configurations.getByName("releaseRuntimeClasspath").resolvedConfiguration.resolvedArtifacts
            .map { it.file }.filter { it.extension == "aar" }.forEach { VariantGuard.library(it.toPath()) }
        val apks = fileTree(layout.buildDirectory.dir("outputs/apk/release")) { include("*.apk") }.files
        check(apks.size == 1) { "Variant guard: expected one release APK" }
        val executable = if (System.getProperty("os.name").startsWith("Windows")) "aapt2.exe" else "aapt2"
        val aapt = sdkDirectory.get().file("build-tools/$buildToolsVersion/$executable").asFile
        check(aapt.isFile) { "Variant guard: SDK permission inspector missing" }
        val output = layout.buildDirectory.file("tmp/checkVariant/permissions.txt").get().asFile
        output.parentFile.mkdirs()
        val process = ProcessBuilder(aapt.absolutePath, "dump", "permissions", apks.single().absolutePath)
            .redirectErrorStream(true).redirectOutput(output).start()
        if (!process.waitFor(30, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            error("Variant guard: permission inspection timed out")
        }
        check(process.exitValue() == 0) { "Variant guard: permission inspection failed" }
        VariantGuard.apk(output.readText(), variant)
        logger.lifecycle("Variant guard PASSED: {} (sources, merged manifest, libraries, APK)", variant)
    }
}
