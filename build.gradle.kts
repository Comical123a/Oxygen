import org.gradle.api.tasks.JavaExec
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.language.jvm.tasks.ProcessResources
import org.gradle.api.publish.maven.MavenPublication

plugins {
    id("net.fabricmc.fabric-loom") version "1.19.4"
    id("maven-publish")
    idea
}

base {
    archivesName = "oxygen"
}

repositories {
    mavenCentral()
    maven {
        url = uri("https://pkgs.dev.azure.com/djtheredstoner/DevAuth/_packaging/public/maven/v1")
        content { includeGroup("me.djtheredstoner") }
    }
    maven {
        url = uri("https://api.modrinth.com/maven")
        content { includeGroup("maven.modrinth") }
    }
    maven {
        url = uri("https://maven.meteordev.org/snapshots")
        content { includeGroup("meteordevelopment") }
    }
}

configurations {
    create("entityCullingDistribution") { isTransitive = false }
}

fun nestedLibraries(configuration: org.gradle.api.artifacts.Configuration, configure: org.gradle.api.tasks.util.PatternFilterable.() -> Unit): FileCollection {
    return files(providers.provider {
        zipTree(configuration.singleFile).matching(configure).files
    })
}

dependencies {
    minecraft("com.mojang:minecraft:${property("minecraft_version")}")
    implementation("net.fabricmc:fabric-loader:${property("loader_version")}")
    implementation("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")

    compileOnly("maven.modrinth:lithium:Lal8mJGR")
    compileOnly("maven.modrinth:immediatelyfast:3MP9UR23")
    compileOnly("maven.modrinth:sodium:tFcTKXDx")
    compileOnly("maven.modrinth:xaeros-minimap:MfxfgXaO")
    compileOnly("maven.modrinth:entityculling:42iHT1ru")
    localRuntime("maven.modrinth:entityculling:42iHT1ru")
    localRuntime("me.djtheredstoner:DevAuth-fabric:1.2.2")
    compileOnly("org.jetbrains:annotations:26.0.2")

    testImplementation(platform("org.junit:junit-bom:5.13.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testCompileOnly("org.jetbrains:annotations:26.0.2")

    add("entityCullingDistribution", "maven.modrinth:entityculling:42iHT1ru")

    compileOnly("meteordevelopment:baritone:26.3-SNAPSHOT")
    localRuntime(nestedLibraries(configurations["entityCullingDistribution"]) {
        include("META-INF/jars/*.jar")
    })
    runtimeOnly("dev.kastle.webrtc:webrtc-java:1.0.3:macos-x86_64")
}

loom {
    accessWidenerPath = file("src/main/resources/oxygen.accesswidener")
    runs {
        named("client") {
            client()
            name = "Oxygen Source"
            runDir = "run"
            ideConfigGenerated(true)
        }
    }
}

tasks.named<ProcessResources>("processResources") {
    val modVersion = project.version
    inputs.property("version", modVersion)
    filesMatching("fabric.mod.json") {
        expand("version" to modVersion)
    }
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 25
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-proc:none", "-Xmaxerrs", "5000"))
    options.isFork = true
    options.forkOptions.memoryMaximumSize = if (providers.environmentVariable("CI").isPresent) "384m" else "4g"
}

tasks.jar {
    manifest {
        attributes["Main-Class"] = "dev.oxygen.launcher.StandaloneLauncher"
    }
}

// Unit tests live in src/test/java and cover pure logic that does not need a running Minecraft.
tasks.named<Test>("test") {
    useJUnitPlatform()
    testLogging {
        events("failed", "skipped")
    }
}

tasks.named<JavaExec>("runClient") {
    javaLauncher = javaToolchains.launcherFor {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

idea.module {
    excludeDirs = excludeDirs + files("run", ".gradle")
    isDownloadSources = true
}

publishing {
    publications {
        create<MavenPublication>("github") {
            artifactId = "oxygen"
            artifact(tasks.named("jar"))
        }
    }
    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/Comical123a/Oxygen")
            credentials {
                username = System.getenv("USERNAME") ?: ""
                password = System.getenv("TOKEN") ?: ""
            }
        }
    }
}
