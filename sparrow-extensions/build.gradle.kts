plugins {
    kotlin("multiplatform")
    kotlin("plugin.serialization")
    `maven-publish`
}
kotlin {
    jvm()
    wasmJs { browser() }
    jvmToolchain(25)
    sourceSets {
        commonMain.dependencies {
            api(project(":opensubsonic"))
            api("io.ktor:ktor-client-core:3.5.0")
            api("org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0")
        }
        jvmMain.dependencies { implementation("io.ktor:ktor-client-cio:3.5.0") }
        commonTest.dependencies { implementation(kotlin("test")) }
    }
}
