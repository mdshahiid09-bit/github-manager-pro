package com.githubmanager.shahid.app

import com.githubmanager.shahid.app.core.util.AndroidBuildConfig
import com.githubmanager.shahid.app.core.util.WorkflowInputsParser
import com.githubmanager.shahid.app.core.util.WorkflowYamlGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkflowYamlGeneratorTest {

    @Test
    fun `uses standard android-build yml when repository has no workflows`() {
        val result = WorkflowYamlGenerator.generateAndroidBuildWorkflow(
            config = AndroidBuildConfig(jdkVersion = "17", moduleName = "app", variant = "Debug"),
            existingWorkflowPaths = emptyList()
        )
        assertEquals(".github/workflows/android-build.yml", result.filePath)
        assertTrue(result.yamlContent.contains("java-version:"))
        assertTrue(result.yamlContent.contains("assemble\$VARIANT"))
    }

    @Test
    fun `creates separate githubmanager-build yml when existing workflows exist`() {
        val result = WorkflowYamlGenerator.generateAndroidBuildWorkflow(
            config = AndroidBuildConfig(jdkVersion = "21", moduleName = "mobile", variant = "Release"),
            existingWorkflowPaths = listOf(".github/workflows/ci.yml")
        )
        assertEquals(".github/workflows/githubmanager-build.yml", result.filePath)
        assertTrue(result.yamlContent.contains("default: 'Release'"))
        assertTrue(result.yamlContent.contains("default: 'mobile'"))
        assertTrue(result.yamlContent.contains("default: '21'"))
    }

    @Test
    fun `parses generated workflow_dispatch inputs accurately`() {
        val generated = WorkflowYamlGenerator.generateAndroidBuildWorkflow(AndroidBuildConfig())
        val inputs = WorkflowInputsParser.parseDispatchInputs(generated.yamlContent)
        assertEquals(3, inputs.size)
        assertEquals("variant", inputs[0].name)
        assertEquals(listOf("Debug", "Release"), inputs[0].options)
    }

    @Test
    fun `detects JDK 21 and Release signing from build gradle`() {
        val sampleGradle = "android { compileOptions { sourceCompatibility = JavaVersion.VERSION_21 } signingConfigs { create(\"release\") {} } }"
        val detected = WorkflowYamlGenerator.detectAndroidConfig(sampleGradle)
        assertEquals("21", detected.jdkVersion)
        assertEquals("Release", detected.variant)
    }
}
