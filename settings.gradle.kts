pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
// downloads a JDK a build asks for and the computer lacks (the desktop app runs on Java 25)
plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }
dependencyResolutionManagement {
    repositories {
        google(); mavenCentral()
        // only NewPipe comes from JitPack (it builds any GitHub repo, so nothing else may be taken from it)
        maven("https://jitpack.io") { content { includeGroup("com.github.teamnewpipe"); includeGroup("com.github.TeamNewPipe") } }
    }
}
rootProject.name = "music"
include(":app", ":shared", ":desktop", ":ios")
