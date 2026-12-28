plugins {
    id("org.jetbrains.kotlin.jvm")
}

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
    }
    sourceSets {
        named("main") {
            kotlin.exclude("**/PrisonEscapeSession.kt")
            kotlin.exclude("**/MissionLocalization.kt")
        }
    }
}

sourceSets {
    named("main") {
        java.exclude("**/PrisonEscapeSession.kt")
        java.exclude("**/MissionLocalization.kt")
    }
}

dependencies {
    api(project(":core:common"))
    api(project(":core:physics"))
    api(project(":core:ai"))
    api(project(":core:animation"))
    testImplementation("junit:junit:4.13.2")
}
