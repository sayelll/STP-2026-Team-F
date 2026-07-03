import korlibs.korge.gradle.*
import org.gradle.api.Project
import org.gradle.testing.jacoco.tasks.JacocoReport

fun Project.patchMacosCameraPermission() {
    val appName = korge.name

    // Patch the generated macOS bundle so AVFoundation can prompt for camera access.
    tasks.matching { it.name == "packageJvmMacosApp" }.configureEach {
        doLast {
            val plistFile = layout.buildDirectory
                .file("platforms/jvm-macos/game.app/Contents/Info.plist")
                .get()
                .asFile

            if (!plistFile.isFile) return@doLast

            val currentText = plistFile.readText()
            val usageDescription = "$appName requires camera access for live road detection."
            val usageEntries = listOf(
                "NSCameraUsageDescription" to usageDescription,
                "NSMainCameraUsageDescription" to usageDescription
            )

            val missingEntries = usageEntries.filter { (key, _) ->
                !currentText.contains("<key>$key</key>")
            }
            if (missingEntries.isEmpty()) return@doLast

            val injectedEntries = missingEntries.joinToString("\n") { (key, description) ->
                "  <key>$key</key>\n" +
                    "  <string>$description</string>"
            }
            val updatedText = currentText.replace("</dict></plist>", "$injectedEntries\n</dict></plist>")

            if (updatedText == currentText) {
                error("Could not patch macOS Info.plist with camera usage description")
            }

            plistFile.writeText(updatedText)
        }
    }
}

plugins {
	alias(libs.plugins.korge)
    jacoco
}

korge {
	id = "com.sample.demo"

// To enable all targets at once

	//targetAll()

// To enable targets based on properties/environment variables
	//targetDefault()

// To selectively enable targets

	targetJvm()
	//targetJs()
    //targetWasm()
	targetDesktop()
	//targetIos()
	//targetAndroid()

	serializationJson()
}


dependencies {
    add("commonMainApi", project(":deps"))
    //add("commonMainApi", project(":korge-dragonbones"))
    add("jvmMainImplementation", "org.jgrapht:jgrapht-core:1.5.2")

    add("jvmMainImplementation", "org.bytedeco:opencv-platform:4.9.0-1.5.10")
    add("jvmMainImplementation", platform("io.ktor:ktor-bom:2.3.12"))
    add("jvmMainImplementation", "io.ktor:ktor-client-cio")
    add("jvmMainImplementation", "io.ktor:ktor-client-content-negotiation")
    add("jvmMainImplementation", "io.ktor:ktor-client-websockets")
    add("jvmMainImplementation", "io.ktor:ktor-serialization-kotlinx-json")
    add("jvmMainRuntimeOnly", "org.slf4j:slf4j-simple:1.7.36")
    add("jvmTestImplementation", "io.ktor:ktor-server-cio:2.3.12")
    add("jvmTestImplementation", "io.ktor:ktor-server-netty:2.3.12")
    add("jvmTestImplementation", "io.ktor:ktor-server-websockets:2.3.12")
}

repositories {
    mavenCentral()
}

patchMacosCameraPermission()

tasks.named("jvmTest") {
    finalizedBy(tasks.named("jacocoTestReport"))
}

tasks.named<JacocoReport>("jacocoTestReport") {
    dependsOn(tasks.named("jvmTest"))
    reports {
        xml.required.set(true)
        csv.required.set(false)
        html.required.set(true)
    }
    executionData.setFrom(fileTree(layout.buildDirectory.dir("jacoco")) {
        include("jvmTest.exec")
    })
    classDirectories.setFrom(
        fileTree(layout.buildDirectory.dir("classes/kotlin/jvm/main"))
    )
    sourceDirectories.setFrom(files("src/jvmMain/kotlin", "src/commonMain/kotlin"))
}
