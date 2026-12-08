plugins { kotlin("jvm"); application }
kotlin { jvmToolchain(25) }
dependencies { implementation(project(":sparrow-extensions")) }
application { mainClass.set("com.sidpatchy.sparrow.examples.MainKt") }
