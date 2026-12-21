plugins {
    java
    id("com.gradleup.shadow") version "9.2.2"
}

group = "dev.cyrna"
version = "1.0.0"

repositories {
    maven("https://repo.papermc.io/repository/maven-public/")
    mavenCentral()
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.3.build.+")
    implementation("org.mindrot:jbcrypt:0.4")
    implementation("org.xerial:sqlite-jdbc:3.50.3.0")
    testImplementation("org.junit.jupiter:junit-jupiter:5.12.2")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(25)
}

tasks.test { useJUnitPlatform() }

tasks.shadowJar {
    archiveBaseName.set("CyrnaLogin")
    archiveClassifier.set("")
    relocate("org.mindrot", "dev.cyrna.libs.bcrypt")
    relocate("org.sqlite", "dev.cyrna.libs.sqlite")
}

tasks.build { dependsOn(tasks.shadowJar) }
