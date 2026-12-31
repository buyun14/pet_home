plugins {
    `java-library`
    id("net.neoforged.moddev")
}

group = property("mod_group_id") as String
version = property("mod_version") as String
val modId = property("mod_id") as String
base.archivesName = "$modId-common"
java.toolchain.languageVersion = JavaLanguageVersion.of(25)

// Compile against vanilla Minecraft, without NeoForge patches or loader libraries.
neoForge {
    neoFormVersion = property("neoform_version") as String
}

repositories { mavenCentral() }

sourceSets.main { resources.srcDir("src/generated/resources") }
// Generated loot modifiers use NeoForge conditions and belong only in its mod jar.
tasks.processResources { exclude(".cache/**", "data/*/loot_modifiers/**") }

dependencies {
    compileOnly("org.jetbrains:annotations:26.1.0")
    compileOnly("com.google.code.findbugs:jsr305:3.0.2")
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test { useJUnitPlatform() }
tasks.withType<JavaCompile>().configureEach { options.encoding = "UTF-8" }
