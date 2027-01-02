import com.github.gradle.node.NodeExtension
import com.github.gradle.node.npm.task.NpmTask
import org.springframework.boot.gradle.plugin.SpringBootPlugin

plugins {
    kotlin("jvm")
    id("io.spring.dependency-management")
    id("com.github.node-gradle.node")
    id("application")
    kotlin("plugin.spring")
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        freeCompilerArgs.add("-Xjsr305=strict")
        // Spring reads the names of request and query parameters
        javaParameters = true
    }
}

repositories {
    mavenCentral()
}

sourceSets.main {
    java.setSrcDirs(emptyList<String>())
    kotlin.setSrcDirs(listOf("app/kotlin"))
    resources.setSrcDirs(listOf("app/resources"))
}

dependencyManagement {
    imports {
        mavenBom(SpringBootPlugin.BOM_COORDINATES)
    }
}

dependencies {
    implementation(rootProject)
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-testcontainers")
    implementation("org.testcontainers:testcontainers-postgresql")
    testImplementation(kotlin("test"))
}

application {
    mainClass = "com.github.elimxim.flashcardsinspace.E2eAppKt"
    applicationName = "e2e-app"
    applicationDefaultJvmArgs = listOf("--enable-native-access=ALL-UNNAMED")
}

tasks.distTar { enabled = false }
tasks.distZip { enabled = false }

node {
    val rootNode = rootProject.the<NodeExtension>()
    version = rootNode.version
    npmVersion = rootNode.npmVersion
    download = true
}

tasks.register<NpmTask>("installBrowser") {
    description = "Downloads the browser for the end-to-end tests, does nothing if it is there"
    dependsOn("npmInstall")
    npmCommand.set(listOf("exec", "--", "playwright", "install", "chromium"))
    if (providers.environmentVariable("CI").isPresent) {
        args.add("--with-deps")
    }
}

tasks.register<NpmTask>("npmRunLint") {
    description = "Checks the end-to-end tests with ESLint"
    dependsOn("npmInstall")
    npmCommand.set(listOf("run", "lint"))
}

tasks.register<NpmTask>("npmRunTypeCheck") {
    description = "Checks the types of the end-to-end tests"
    dependsOn("npmInstall")
    npmCommand.set(listOf("run", "type-check"))
}

tasks.register<NpmTask>("playwright") {
    description = "Runs the tests of the whole app in a browser"
    group = "verification"
    dependsOn("installDist", "installBrowser", "npmRunTypeCheck")
    npmCommand.set(listOf("exec", "--", "playwright", "test"))
    // -Pshard=1/4 runs the first quarter of the tests
    providers.gradleProperty("shard").orNull?.let { args.add("--shard=$it") }
}
