plugins {
    id("com.android.kotlin.multiplatform.library") version "9.2.1" apply false
    kotlin("multiplatform") version "2.4.20" apply false
    kotlin("plugin.serialization") version "2.4.20" apply false
}
allprojects {
    group = "com.sidpatchy.sparrow"
    version = "0.1.0-SNAPSHOT"
}

subprojects {
    pluginManager.withPlugin("maven-publish") {
        extensions.configure<PublishingExtension> {
            publications.withType<MavenPublication>().configureEach {
                pom.licenses {
                    license {
                        name.set("LGPL-3.0-only")
                        url.set("https://www.gnu.org/licenses/lgpl-3.0.html")
                        distribution.set("repo")
                    }
                }
            }
        }
        val licenseFiles = rootProject.files("LICENSE", "docs/gpl-3.0.txt")
        val licenseDir = "META-INF/sparrow-sdk/${project.name}"
        tasks.withType<Jar>().configureEach {
            from(licenseFiles) { into(licenseDir) }
        }
    }
}
