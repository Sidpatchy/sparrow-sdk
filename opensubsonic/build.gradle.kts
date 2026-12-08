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
            api("io.ktor:ktor-client-core:3.5.0")
            api("org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0")
        }
        wasmJsMain.dependencies {
            implementation("io.ktor:ktor-client-js:3.5.0")
            implementation("com.appmattus.crypto:cryptohash:2.0.0")
        }
        jvmMain.dependencies { implementation("io.ktor:ktor-client-cio:3.5.0") }
        commonTest.dependencies { implementation(kotlin("test")) }
        jvmTest.dependencies { implementation("io.ktor:ktor-client-mock:3.5.0") }
    }
}
