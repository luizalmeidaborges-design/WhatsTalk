// Motor de diálogo: Kotlin puro, sem dependência do Android.
// Pode ser testado na JVM (./gradlew :engine:test) e reaproveitado em outras plataformas.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.kotlin.test)
}

tasks.test { useJUnitPlatform() }

// Os testes validam também as lições reais embutidas no app.
tasks.test {
    systemProperty("packsDir", rootProject.file("app/src/main/assets/packs").absolutePath)
}
