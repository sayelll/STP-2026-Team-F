import korlibs.korge.gradle.*

plugins {
	alias(libs.plugins.korge)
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
}

repositories {
    mavenCentral()
}
