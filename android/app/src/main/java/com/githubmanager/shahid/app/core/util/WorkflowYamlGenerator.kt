package com.githubmanager.shahid.app.core.util

data class AndroidBuildConfig(
    val jdkVersion: String = "17",
    val moduleName: String = "app",
    val variant: String = "Debug", // Debug or Release
    val defaultBranch: String = "main"
)

data class GeneratedWorkflow(
    val filePath: String,
    val yamlContent: String
)

object WorkflowYamlGenerator {
    const val STANDARD_WORKFLOW_PATH = ".github/workflows/android-build.yml"
    const val SEPARATE_WORKFLOW_PATH = ".github/workflows/githubmanager-build.yml"

    fun resolveTargetPath(existingWorkflowPaths: List<String>): String {
        return if (existingWorkflowPaths.isEmpty()) {
            STANDARD_WORKFLOW_PATH
        } else {
            SEPARATE_WORKFLOW_PATH
        }
    }

    fun generateAndroidBuildWorkflow(
        config: AndroidBuildConfig,
        existingWorkflowPaths: List<String> = emptyList()
    ): GeneratedWorkflow {
        val targetPath = resolveTargetPath(existingWorkflowPaths)
        val safeModule = config.moduleName.trim().removePrefix(":").ifBlank { "app" }
        val normalizedVariant = if (config.variant.equals("Release", ignoreCase = true)) "Release" else "Debug"
        val gradleTask = ":$safeModule:assemble$normalizedVariant"
        val apkGlob = "$safeModule/build/outputs/apk/${normalizedVariant.lowercase()}/**/*.apk"

        val yaml = buildString {
            appendLine("name: GitHub Manager Android APK Build")
            appendLine()
            appendLine("on:")
            appendLine("  workflow_dispatch:")
            appendLine("    inputs:")
            appendLine("      variant:")
            appendLine("        description: 'Build variant (Debug or Release)'")
            appendLine("        required: true")
            appendLine("        default: '$normalizedVariant'")
            appendLine("        type: choice")
            appendLine("        options:")
            appendLine("          - Debug")
            appendLine("          - Release")
            appendLine("      module:")
            appendLine("        description: 'Gradle Android module name'")
            appendLine("        required: true")
            appendLine("        default: '$safeModule'")
            appendLine("      jdk_version:")
            appendLine("        description: 'Java JDK version'")
            appendLine("        required: true")
            appendLine("        default: '${config.jdkVersion}'")
            appendLine("  push:")
            appendLine("    branches: [ '${config.defaultBranch}' ]")
            appendLine()
            appendLine("permissions:")
            appendLine("  contents: read")
            appendLine()
            appendLine("jobs:")
            appendLine("  build:")
            appendLine("    runs-on: ubuntu-latest")
            appendLine("    steps:")
            appendLine("      - name: Checkout repository")
            appendLine("        uses: actions/checkout@v4")
            appendLine()
            appendLine("      - name: Set up JDK")
            appendLine("        uses: actions/setup-java@v4")
            appendLine("        with:")
            appendLine("          distribution: 'temurin'")
            appendLine("          java-version: \${{ github.event.inputs.jdk_version || '${config.jdkVersion}' }}")
            appendLine()
            appendLine("      - name: Setup Gradle")
            appendLine("        uses: gradle/actions/setup-gradle@v4")
            appendLine("        with:")
            appendLine("          gradle-version: 8.10.2")
            appendLine()
            appendLine("      - name: Make gradlew executable")
            appendLine("        run: if [ -f ./gradlew ]; then chmod +x ./gradlew; fi")
            appendLine()
            appendLine("      - name: Decode Release Keystore (if Release)")
            appendLine("        if: \${{ (github.event.inputs.variant || '$normalizedVariant') == 'Release' }}")
            appendLine("        env:")
            appendLine("          RELEASE_KEYSTORE_BASE64: \${{ secrets.RELEASE_KEYSTORE_BASE64 }}")
            appendLine("        run: |\n          if [ -n \"\$RELEASE_KEYSTORE_BASE64\" ]; then\n            echo \"\$RELEASE_KEYSTORE_BASE64\" | base64 -d > release.jks\n          fi")
            appendLine()
            appendLine("      - name: Build APK")
            appendLine("        env:")
            appendLine("          KEYSTORE_PATH: \${{ github.workspace }}/release.jks")
            appendLine("          KEYSTORE_PASSWORD: \${{ secrets.KEYSTORE_PASSWORD }}")
            appendLine("          KEY_ALIAS: \${{ secrets.KEY_ALIAS }}")
            appendLine("          KEY_PASSWORD: \${{ secrets.KEY_PASSWORD }}")
            appendLine("        run: |")
            appendLine("          MODULE=\${{ github.event.inputs.module || '$safeModule' }}")
            appendLine("          VARIANT=\${{ github.event.inputs.variant || '$normalizedVariant' }}")
            appendLine("          if [ -f ./gradlew ]; then ./gradlew :\$MODULE:assemble\$VARIANT --no-daemon; else gradle :\$MODULE:assemble\$VARIANT --no-daemon; fi")
            appendLine()
            appendLine("      - name: Upload APK Artifact")
            appendLine("        uses: actions/upload-artifact@v4")
            appendLine("        with:")
            appendLine("          name: android-apk-\${{ github.event.inputs.variant || '$normalizedVariant' }}")
            appendLine("          path: $apkGlob")
            appendLine("          if-no-files-found: error")
        }
        return GeneratedWorkflow(filePath = targetPath, yamlContent = yaml)
    }

    fun detectAndroidConfig(buildGradleContent: String?): AndroidBuildConfig {
        if (buildGradleContent.isNullOrBlank()) return AndroidBuildConfig()
        val jdk = when {
            buildGradleContent.contains("VERSION_21") || buildGradleContent.contains("jvmTarget = \"21\"") -> "21"
            buildGradleContent.contains("VERSION_17") || buildGradleContent.contains("jvmTarget = \"17\"") -> "17"
            buildGradleContent.contains("VERSION_11") || buildGradleContent.contains("jvmTarget = \"11\"") -> "11"
            else -> "17"
        }
        val hasReleaseSigning = buildGradleContent.contains("signingConfigs") && buildGradleContent.contains("release")
        return AndroidBuildConfig(
            jdkVersion = jdk,
            moduleName = "app",
            variant = if (hasReleaseSigning) "Release" else "Debug"
        )
    }

    fun generateWebPagesWorkflow(
        defaultBranch: String = "main",
        buildDir: String = "dist",
        existingWorkflowPaths: List<String> = emptyList()
    ): GeneratedWorkflow {
        val targetPath = if (existingWorkflowPaths.isEmpty()) {
            ".github/workflows/deploy-pages.yml"
        } else {
            ".github/workflows/githubmanager-pages.yml"
        }
        val yaml = """
name: GitHub Manager Website Deploy

on:
  workflow_dispatch:
  push:
    branches: [ '$defaultBranch' ]

permissions:
  contents: read
  pages: write
  id-token: write

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-node@v4
        with:
          node-version: 20
      - name: Build if package.json exists
        run: |
          if [ -f package.json ]; then
            npm install && npm run build
          else
            mkdir -p $buildDir
            cp -r * $buildDir/ 2>/dev/null || true
          fi
      - uses: actions/upload-pages-artifact@v3
        with:
          path: $buildDir
  deploy:
    environment:
      name: github-pages
      url: ${'$'}{{ steps.deployment.outputs.page_url }}
    runs-on: ubuntu-latest
    needs: build
    steps:
      - id: deployment
        uses: actions/deploy-pages@v4
""".trimStart()
        return GeneratedWorkflow(filePath = targetPath, yamlContent = yaml)
    }
}
