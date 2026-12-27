import com.github.gradle.node.npm.task.NpmTask

plugins {
    val kotlinVersion = "2.4.21"
    kotlin("jvm") version kotlinVersion
    kotlin("plugin.spring") version kotlinVersion
    kotlin("plugin.jpa") version kotlinVersion
    id("org.springframework.boot") version "4.1.2"
    id("io.spring.dependency-management") version "1.1.7"
    id("com.github.node-gradle.node") version "7.1.0"
    id("application")
    id("idea")
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        freeCompilerArgs.addAll("-Xjsr305=strict", "-Xemit-jvm-type-annotations")
    }
}

repositories {
    mavenCentral()
}

fun SourceSet.useTestFolder(name: String) {
    java.setSrcDirs(emptyList<String>())
    kotlin.setSrcDirs(listOf("src/test/$name/kotlin"))
    resources.setSrcDirs(listOf("src/test/$name/resources"))
}

sourceSets.test {
    useTestFolder("unit")
}

val integrationTest: SourceSet = sourceSets.create("integrationTest") {
    useTestFolder("integration")
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}

val boundariesTest: SourceSet = sourceSets.create("boundariesTest") {
    useTestFolder("boundaries")
    compileClasspath += sourceSets.main.get().output.classesDirs
    runtimeClasspath += sourceSets.main.get().output.classesDirs
}

val integrationTestImplementation = configurations.named("integrationTestImplementation") {
    extendsFrom(configurations.implementation.get())
}

val integrationTestRuntimeOnly = configurations.named("integrationTestRuntimeOnly") {
    extendsFrom(configurations.runtimeOnly.get())
}

val boundariesTestImplementation = configurations.named("boundariesTestImplementation") {
    extendsFrom(configurations.implementation.get())
}

val boundariesTestRuntimeOnly = configurations.named("boundariesTestRuntimeOnly")

idea {
    module {
        testSources.from(integrationTest.kotlin.srcDirs, boundariesTest.kotlin.srcDirs)
        testResources.from(integrationTest.resources.srcDirs)
    }
}

dependencies {
    implementation("org.jetbrains.kotlin:kotlin-stdlib")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-thymeleaf")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-cache")
    implementation("org.springframework.boot:spring-boot-starter-liquibase")
    implementation("tools.jackson.module:jackson-module-kotlin")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("io.jsonwebtoken:jjwt-api:0.13.0")
    runtimeOnly("io.jsonwebtoken:jjwt-impl:0.13.0")
    runtimeOnly("io.jsonwebtoken:jjwt-jackson:0.13.0")
    implementation("com.brevo:brevo:1.1.11")
    implementation("com.googlecode.owasp-java-html-sanitizer:owasp-java-html-sanitizer:20261107.1")
    implementation("com.github.ben-manes.caffeine:caffeine:3.3.1")
    implementation("com.github.usefulness:webp-imageio:0.11.0")

    runtimeOnly("org.postgresql:postgresql")

    testImplementation("org.jetbrains.kotlin:kotlin-test")
    testImplementation("io.mockk:mockk:1.14.12")
    testImplementation("org.mockito.kotlin:mockito-kotlin:6.4.0")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.boot:spring-boot-starter-security-test")

    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    boundariesTestImplementation("org.springframework.boot:spring-boot-starter-test")
    boundariesTestRuntimeOnly("org.junit.platform:junit-platform-launcher")

    integrationTestImplementation("org.springframework.boot:spring-boot-starter-test")
    integrationTestImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    integrationTestImplementation("org.springframework.boot:spring-boot-starter-security-test")
    integrationTestImplementation("org.springframework.boot:spring-boot-testcontainers")
    integrationTestImplementation("org.testcontainers:testcontainers-postgresql")
    integrationTestRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application {
    mainClass.set("com.github.elimxim.flashcardsinspace.AppKt")
    applicationName = "flash"
    applicationDefaultJvmArgs = listOf(
        "-Xmx800m",
        "-Xms800m",
        "-XX:+UseSerialGC",
        "-XX:+UseCompactObjectHeaders",
        "--enable-native-access=ALL-UNNAMED",
        "-XX:+ExitOnOutOfMemoryError",
        "-XX:+HeapDumpOnOutOfMemoryError",
        "-XX:HeapDumpPath=/tmp/flashcardsinspace.hprof",
    )
}

springBoot {
    mainClass.set("com.github.elimxim.flashcardsinspace.AppKt")
}

node {
    version = "26.8.1"
    npmVersion = "11.19.0"
    download = true
    nodeProjectDir = file("frontend")
}

tasks.register<NpmTask>("npmRunBuild") {
    description = "Builds the frontend into the static resources of the app"
    dependsOn("npmInstall")
    npmCommand.set(listOf("run", "build"))
    inputs.dir("frontend")
    outputs.dir(project.layout.buildDirectory.dir("resources/main/static/").get().asFile.toString())
}

tasks.register<NpmTask>("npmRunTest") {
    description = "Runs the frontend tests"
    dependsOn("npmInstall")
    npmCommand.set(listOf("run", "test", "--", "--run"))
    inputs.dir("frontend/src")
}

tasks.register<NpmTask>("npmRunLint") {
    description = "Checks the frontend code with ESLint"
    dependsOn("npmInstall")
    npmCommand.set(listOf("run", "lint"))
    inputs.dir("frontend/src")
}

tasks.register<NpmTask>("npmRunTypeCheck") {
    description = "Checks the types of the frontend code"
    dependsOn("npmInstall")
    npmCommand.set(listOf("run", "type-check"))
    inputs.dir("frontend/src")
}

tasks.named("processResources") {
    dependsOn("npmRunBuild")
}

tasks.withType<Test> {
    useJUnitPlatform()
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}

tasks.register<Test>("boundariesTest") {
    description = "Checks domain boundaries and code structure"
    group = "verification"
    testClassesDirs = boundariesTest.output.classesDirs
    classpath = boundariesTest.runtimeClasspath
    inputs.dir("src/main/kotlin")
}

tasks.test {
    dependsOn("npmRunTest")
    shouldRunAfter("boundariesTest")
}

tasks.register<Test>("integrationTest") {
    description = "Runs the tests with a real database, needs Docker"
    group = "verification"
    testClassesDirs = integrationTest.output.classesDirs
    classpath = integrationTest.runtimeClasspath
    shouldRunAfter(tasks.test)
}

tasks.check {
    dependsOn("boundariesTest", "integrationTest")
}
