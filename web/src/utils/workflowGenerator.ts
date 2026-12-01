export interface AndroidBuildOptions {
  jdkVersion: string;
  moduleName: string;
  variant: 'Debug' | 'Release';
  branch: string;
}

export function generateAndroidBuildYaml(
  opts: AndroidBuildOptions,
  existingWorkflowPaths: string[]
): { filePath: string; content: string } {
  const filePath =
    existingWorkflowPaths.length === 0
      ? '.github/workflows/android-build.yml'
      : '.github/workflows/githubmanager-build.yml';
  const mod = opts.moduleName.replace(/^:/, '').trim() || 'app';
  const apkGlob = `${mod}/build/outputs/apk/${opts.variant.toLowerCase()}/**/*.apk`;

  const content = `name: GitHub Manager Android APK Build

on:
  workflow_dispatch:
    inputs:
      variant:
        description: 'Build variant (Debug or Release)'
        required: true
        default: '${opts.variant}'
        type: choice
        options:
          - Debug
          - Release
      module:
        description: 'Gradle Android module name'
        required: true
        default: '${mod}'
      jdk_version:
        description: 'Java JDK version'
        required: true
        default: '${opts.jdkVersion}'
  push:
    branches: [ '${opts.branch}' ]

permissions:
  contents: read

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - name: Checkout repository
        uses: actions/checkout@v4

      - name: Set up JDK
        uses: actions/setup-java@v4
        with:
          distribution: 'temurin'
          java-version: \${{ github.event.inputs.jdk_version || '${opts.jdkVersion}' }}

      - name: Setup Gradle
        uses: gradle/actions/setup-gradle@v4

      - name: Make gradlew executable
        run: chmod +x ./gradlew

      - name: Decode Release Keystore (if Release)
        if: \${{ (github.event.inputs.variant || '${opts.variant}') == 'Release' && secrets.RELEASE_KEYSTORE_BASE64 != '' }}
        env:
          RELEASE_KEYSTORE_BASE64: \${{ secrets.RELEASE_KEYSTORE_BASE64 }}
        run: echo "$RELEASE_KEYSTORE_BASE64" | base64 -d > release.jks

      - name: Build APK
        env:
          KEYSTORE_PATH: \${{ github.workspace }}/release.jks
          KEYSTORE_PASSWORD: \${{ secrets.KEYSTORE_PASSWORD }}
          KEY_ALIAS: \${{ secrets.KEY_ALIAS }}
          KEY_PASSWORD: \${{ secrets.KEY_PASSWORD }}
        run: |
          MODULE=\${{ github.event.inputs.module || '${mod}' }}
          VARIANT=\${{ github.event.inputs.variant || '${opts.variant}' }}
          ./gradlew :$MODULE:assemble$VARIANT --no-daemon

      - name: Upload APK Artifact
        uses: actions/upload-artifact@v4
        with:
          name: android-apk-\${{ github.event.inputs.variant || '${opts.variant}' }}
          path: ${apkGlob}
          if-no-files-found: error
`;
  return { filePath, content };
}

export function validateYaml(content: string): string[] {
  const issues: string[] = [];
  content.split('\n').forEach((line, idx) => {
    if (line.includes('\t')) {
      issues.push(`Line ${idx + 1}: Tabs are not allowed in YAML; use spaces.`);
    }
  });
  if (content.includes('workflow_dispatch') && !content.includes('jobs:')) {
    issues.push("Workflow YAML is missing a 'jobs:' section.");
  }
  return issues;
}
