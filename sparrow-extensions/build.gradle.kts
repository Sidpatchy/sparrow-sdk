plugins {
    id("com.android.kotlin.multiplatform.library")
    kotlin("multiplatform")
    kotlin("plugin.serialization")
    `maven-publish`
}
kotlin {
    jvm()
    android {
        namespace = "com.sidpatchy.sparrow.extensions"
        compileSdk = 37
        minSdk = 26
    }
    iosArm64()
    iosSimulatorArm64()
    tvosArm64()
    tvosSimulatorArm64()
    linuxX64()
    linuxArm64()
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
        jvmTest.dependencies { implementation("io.ktor:ktor-client-mock:3.5.0") }
    }
}
