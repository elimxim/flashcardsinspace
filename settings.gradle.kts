pluginManagement {
    repositories {
        gradlePluginPortal()
    }
}

rootProject.name = "flashcardsinspace"
gradle.rootProject {
    group = "com.github.elimxim"
    version = "1.28.0"
}

// the Docker image is built without it
if (file("e2e").exists()) include("e2e")
