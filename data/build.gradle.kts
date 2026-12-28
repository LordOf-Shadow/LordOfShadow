plugins { id("org.jetbrains.kotlin.jvm") }
kotlin { jvmToolchain(21) }
sourceSets {
    main { resources.srcDir(rootProject.file("production")) }
}
dependencies {
    implementation(project(":core:assets"))
    testImplementation(kotlin("test"))
    testImplementation("junit:junit:4.13.2")
}
tasks.test { useJUnit() }
