plugins {
    id("net.fabricmc.fabric-loom") version "1.20.2"
}

val mc = property("minecraft_version") as String
val loader = property("fabric_loader_version") as String
val api = property("fabric_api_version") as String
val modVersion = property("mod_version") as String
version = "$modVersion-fabric-$mc"
group = property("mod_group_id") as String
base.archivesName = property("mod_id") as String
java.toolchain.languageVersion = JavaLanguageVersion.of(25)

repositories {
    maven("https://api.modrinth.com/maven") {
        content { includeGroup("maven.modrinth") }
    }
    maven("https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/") {
        content { includeGroup("com.geckolib") }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$mc")
    implementation("net.fabricmc:fabric-loader:$loader")
    implementation("net.fabricmc.fabric-api:fabric-api:$api")
    compileOnly("org.jetbrains:annotations:26.1.0")
    compileOnly("com.google.code.findbugs:jsr305:3.0.2")
    compileOnly(project(":common"))
    compileOnly("maven.modrinth:jade:26.3.5+fabric")
    compileOnly("com.geckolib:geckolib-fabric-$mc:5.5.7")
}

val common = rootProject.file("common/src")
tasks.compileJava { source(common.resolve("main/java"), common.resolve("loader/java")) }
tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}
tasks.processResources {
    from(common.resolve("main/resources"), common.resolve("generated/resources"))
    from(rootProject.file("LICENSE"))
    exclude(".cache/**", "data/*/loot_modifiers/**")
    val props = mapOf("version" to modVersion, "mc" to mc, "loader" to loader, "api" to api)
    inputs.properties(props)
    filesMatching("fabric.mod.json") { expand(props) }
}

loom {
    accessWidenerPath.set(file("src/main/resources/pet_home.classtweaker"))
}

fabricApi {
    configureTests {
        createSourceSet = true
        modId = "pet_home_test"
        enableGameTests = true
        enableClientGameTests = providers.gradleProperty("clientTests").map(String::toBoolean).orElse(false)
    }
}

sourceSets.named("gametest") {
    java.srcDir(common.resolve("gameTest/java"))
}
