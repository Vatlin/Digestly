package com.intolerance.tracker.rules

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import org.junit.Assert.fail
import org.junit.Test

class UiCrossFeatureImportTest {

    // UI roots that are allowed to be imported cross-feature.
    private val allowedUiRoots = setOf("common", "theme", "navigation", "locale")

    // `com.intolerance.tracker.ui.<root>.Something...`
    private val uiImportRegex = Regex("""^import\s+com\.intolerance\.tracker\.ui\.([A-Za-z0-9_]+)\.""")

    @Test
    fun ui_feature_files_doNotImportOtherUiFeatures() {
        val projectRoot = locateProjectRoot()
        val appMainJava = projectRoot
            .resolve("app")
            .resolve("src")
            .resolve("main")
            .resolve("java")

        if (!Files.exists(appMainJava)) {
            fail("Could not locate app/src/main/java at: $appMainJava")
        }

        val violations = mutableListOf<String>()

        Files.walk(appMainJava).use { paths ->
            paths
                .filter { it.toString().endsWith(".kt") }
                .forEach { file ->
                    val rel = appMainJava.relativize(file).toString().replace('\\', '/')
                    val parts = rel.split('/')

                    // Find `ui/<feature>/...` in the path.
                    val uiIndex = parts.indexOf("ui")
                    if (uiIndex < 0 || uiIndex + 1 >= parts.size) return@forEach

                    val currentFeature = parts[uiIndex + 1]
                    if (currentFeature in allowedUiRoots) return@forEach
                    // Root-level ui/*.kt files (e.g. AppRoot.kt) may import feature screens.
                    if (uiIndex + 2 >= parts.size) return@forEach

                    val lines = Files.readAllLines(file)
                    for (line in lines) {
                        val match = uiImportRegex.find(line.trim()) ?: continue
                        val importedRoot = match.groupValues[1]
                        if (importedRoot != currentFeature && importedRoot !in allowedUiRoots) {
                            violations.add(
                                "Forbidden import: file=$rel imports ui.$importedRoot (currentFeature=$currentFeature)"
                            )
                        }
                    }
                }
        }

        if (violations.isNotEmpty()) {
            fail(
                buildString {
                    appendLine("Found forbidden cross-feature UI imports (${violations.size}):")
                    violations.forEach { appendLine(" - $it") }
                }
            )
        }
    }

    private fun locateProjectRoot(): Path {
        val start = Paths.get(System.getProperty("user.dir"))
        return generateSequence(start) { it.parent }
            .firstOrNull { Files.exists(it.resolve("settings.gradle.kts")) || Files.exists(it.resolve("gradlew")) }
            ?: start
    }
}

