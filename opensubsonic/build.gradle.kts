plugins {
    id("com.android.kotlin.multiplatform.library")
    kotlin("multiplatform")
    kotlin("plugin.serialization")
    `maven-publish`
}
kotlin {
    jvm()
    android {
        namespace = "com.sidpatchy.sparrow.opensubsonic"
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
            api("io.ktor:ktor-client-core:3.5.0")
            api("org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0")
        }
        wasmJsMain.dependencies {
            implementation("io.ktor:ktor-client-js:3.5.0")
            implementation("com.appmattus.crypto:cryptohash:2.0.0")
        }
        jvmMain.dependencies { implementation("io.ktor:ktor-client-cio:3.5.0") }
        androidMain.dependencies { implementation("io.ktor:ktor-client-android:3.5.0") }
        appleMain.dependencies {
            implementation("io.ktor:ktor-client-darwin:3.5.0")
            implementation("com.appmattus.crypto:cryptohash:2.0.0")
        }
        linuxMain.dependencies {
            implementation("io.ktor:ktor-client-curl:3.5.0")
            implementation("com.appmattus.crypto:cryptohash:2.0.0")
        }
        commonTest.dependencies { implementation(kotlin("test")) }
        jvmTest.dependencies { implementation("io.ktor:ktor-client-mock:3.5.0") }
    }
}
