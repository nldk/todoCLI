plugins {
    kotlin("jvm") version "2.3.0"
    application
    kotlin("plugin.serialization") version "2.3.10"
    id("io.github.goooler.shadow") version "8.1.8"
}

group = "org.example"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    implementation("io.ktor:ktor-client-core:3.4.0")
    implementation("io.ktor:ktor-client-cio:3.4.0")
    implementation("io.ktor:ktor-client-auth:3.4.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.10.0")
    implementation("com.typesafe:config:1.4.2")
    implementation("com.github.ajalt.clikt:clikt:5.1.0")
    implementation("org.slf4j:slf4j-simple:2.0.7")
    testImplementation(kotlin("test"))
}

kotlin {
    jvmToolchain(25)
}

application {
    mainClass.set("org.example.MainKt")
}

tasks.shadowJar {
    archiveBaseName.set("todo-cli")
    archiveClassifier.set("")
    archiveVersion.set("1.0.0")
    manifest {
        attributes["Main-Class"] = "org.example.MainKt"
    }
}

tasks.register("fatJar") {
    dependsOn("shadowJar")
    group = "build"
    description = "Alias for shadowJar task"
}

tasks.test {
    useJUnitPlatform()
}
