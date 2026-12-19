plugins { kotlin("multiplatform") }

kotlin {
    listOf(linuxX64(), linuxArm64()).forEach { target ->
        target.binaries.sharedLib {
            baseName = "sparrow"
            // Ktor bundles curl and nghttp2 archives. Keep their symbols local to
            // this DSO, including when the application also links system curl.
            linkerOpts("--exclude-libs=ALL")
        }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":sparrow-extensions"))
        }
        commonTest.dependencies { implementation(kotlin("test")) }
    }
}
