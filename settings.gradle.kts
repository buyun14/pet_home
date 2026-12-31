pluginManagement {
  repositories {
    maven("https://maven.fabricmc.net/") {
      content { includeGroupByRegex("net[.]fabricmc.*") }
    }
    maven("https://maven.neoforged.net/releases")
    mavenCentral()
    gradlePluginPortal()
  }
}

rootProject.name = "pet-home-root"

include(":common", ":neoforge")

if (providers.gradleProperty("enableFabric").orNull.toBoolean()) {
    include(":fabric")
}
