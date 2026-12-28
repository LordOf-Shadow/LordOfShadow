plugins { id("org.jetbrains.kotlin.jvm") }
kotlin { jvmToolchain(21) }
dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:physics"))
    implementation(project(":core:ai"))
    implementation(project(":core:animation"))
    testImplementation(kotlin("test"))
    testImplementation("junit:junit:4.13.2")
}
tasks.test { useJUnit() }
