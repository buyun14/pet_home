pluginManagement {
  repositories {
    maven("https://maven.neoforged.net/releases")
    mavenCentral()
    gradlePluginPortal()
  }
}

rootProject.name = "pet-home-root"

include(":common", ":neoforge")
