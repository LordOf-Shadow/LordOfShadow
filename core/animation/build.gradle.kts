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
        named("test") {
            kotlin.exclude("**/AnimationGraphTest.kt")
        }
    }
}

sourceSets {
    named("test") {
        java.exclude("**/AnimationGraphTest.kt")
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
