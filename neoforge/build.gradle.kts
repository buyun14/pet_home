plugins {
    `java-library`
    eclipse
    idea
    `maven-publish`
    id("net.neoforged.moddev")
    id("me.modmuss50.mod-publish-plugin")
}

val minecraft_version = property("minecraft_version") as String
val minecraft_version_range = property("minecraft_version_range") as String
val neo_version = property("neo_version") as String
val mod_id = property("mod_id") as String
val mod_group_id = property("mod_group_id") as String
val mod_name = property("mod_name") as String
val mod_license = property("mod_license") as String
val mod_version = property("mod_version") as String
val mod_authors = property("mod_authors") as String
val mod_description = property("mod_description") as String

val mainSourceSet = sourceSets.main.get()
// Compile the same sources against the patched game so dev runs and the distributable
// load a single mod, with the same classes, resources and access transformers.
val common = rootProject.file("common/src")
tasks.compileJava { source(common.resolve("main/java"), common.resolve("loader/java")) }
tasks.test { dependsOn(":common:test") }

val gameTests = sourceSets.create("gameTest") {
    java.srcDir(common.resolve("gameTest/java"))
    compileClasspath += mainSourceSet.output
    runtimeClasspath += mainSourceSet.output
}

version = "$mod_version-neoforge-$minecraft_version"
group = mod_group_id

base {
    archivesName = mod_id
}


java.toolchain.languageVersion = JavaLanguageVersion.of(25)

neoForge {
    version = neo_version
    addModdingDependenciesTo(gameTests)

    mods {
        create(mod_id) {
            sourceSet(mainSourceSet)
        }
        create("pet_home_tests") {
            sourceSet(mainSourceSet)
            sourceSet(gameTests)
        }
    }

    runs {
        configureEach { loadedMods.set(setOf(mods.getByName(mod_id))) }
        create("client") {
            client()
            gameDirectory = file("run/client")
            programArguments = listOf(
                "--username", "steve"
            )
            systemProperty("neoforge.enabledGameTestNamespaces", mod_id)
        }

        create("server") {
            server()
            gameDirectory = file("run/server")
            programArgument("--nogui")
            systemProperty("neoforge.enabledGameTestNamespaces", mod_id)
        }

        create("gameTestServer") {
            type = "gameTestServer"
            sourceSet = gameTests
            gameDirectory = file(providers.gradleProperty("gameTestDir").getOrElse("run/gameTest"))
            loadedMods.set(setOf(mods.getByName("pet_home_tests")))
            systemProperty("neoforge.enabledGameTestNamespaces", mod_id)
        }

        create("data") {
            clientData()
            gameDirectory = file("run/data")
            programArguments.addAll(
                "--mod", mod_id, "--all",
                "--output", common.resolve("generated/resources").absolutePath,
                "--existing", common.resolve("main/resources").absolutePath
            )
        }

        configureEach {
            jvmArguments = listOf(
                "-XX:+IgnoreUnrecognizedVMOptions",
                "-XX:+AllowEnhancedClassRedefinition"
            )
            systemProperty("forge.logging.markers", "REGISTRIES")
            logLevel = org.slf4j.event.Level.INFO
        }
    }


}


repositories {
    maven("https://api.modrinth.com/maven") {
        content { includeGroup("maven.modrinth") }
    }
    maven("https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/") {
        content { includeGroup("com.geckolib") }
    }
}

dependencies {
    // IDEs see common as a project dependency, without assigning its source roots to two modules.
    compileOnly(project(":common"))
    compileOnly("maven.modrinth:jade:26.3.5+neoforge")
    compileOnly("com.geckolib:geckolib-neoforge-$minecraft_version:5.5.7")
}

val generateModMetadata = tasks.register<ProcessResources>("generateModMetadata") {
    val replaceProperties = mapOf(
        "minecraft_version" to minecraft_version,
        "minecraft_version_range" to minecraft_version_range,
        "neo_version" to neo_version,
        "mod_id" to mod_id,
        "mod_name" to mod_name,
        "mod_license" to mod_license,
        "mod_version" to mod_version,
        "mod_authors" to mod_authors,
        "mod_description" to mod_description
    )
    inputs.properties(replaceProperties)
    expand(replaceProperties)
    from("src/main/templates")
    into("build/generated/sources/modMetadata")
}
mainSourceSet.resources.srcDir(generateModMetadata)
neoForge.ideSyncTask(generateModMetadata)

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
        }
    }
    repositories {
        maven {
            url = uri(file("repo"))
        }
    }
}
publishMods {
    file.set(tasks.named<Jar>("jar").flatMap { it.archiveFile })

    type.set(BETA)
    modLoaders.add("neoforge")
    changelog.set("")
    curseforge {
        projectId.set("1255343")
        accessToken.set(providers.environmentVariable("CURSEFORGE_TOKEN"))
        minecraftVersions.add(minecraft_version)
        client.set(true)

        server.set(true)
    }
    modrinth {
        projectId.set("euYoe1uE")
        accessToken.set(providers.environmentVariable("MODRINTH_TOKEN"))
        minecraftVersions.add(minecraft_version)
    }

}
tasks.processResources {
    from(common.resolve("main/resources"), common.resolve("generated/resources"))
    from(rootProject.file("LICENSE"))
    // Datagen's incremental cache is not part of the mod and must not ship in the jar.
    exclude(".cache/**")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-Xmaxerrs", "10000", "-Xmaxwarns", "10000"))
}

idea {
    module {
        isDownloadSources = true
        isDownloadJavadoc = true
    }
}
