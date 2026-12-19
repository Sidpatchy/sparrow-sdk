pluginManagement { repositories { gradlePluginPortal(); mavenCentral(); google() } }
dependencyResolutionManagement { repositories { mavenCentral(); google() } }
rootProject.name = "sparrow-sdk"
include(":opensubsonic", ":sparrow-extensions", ":examples", ":native")
