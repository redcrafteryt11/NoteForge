plugins {
    java
    application
    id("org.openjfx.javafxplugin") version "0.1.0"
}

group = "net.craftlabsx"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

application {
    mainModule.set("net.craftlabsx.noteforge")
    mainClass.set("net.craftlabsx.noteforge.app.Launcher")
}

javafx {
    version = "25"
    modules = listOf("javafx.controls")
}

dependencies {
    implementation("org.kordamp.ikonli:ikonli-javafx:12.3.1")
    implementation("org.kordamp.ikonli:ikonli-materialdesign2-pack:12.3.1")
    testImplementation("org.junit.jupiter:junit-jupiter:5.12.1")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}