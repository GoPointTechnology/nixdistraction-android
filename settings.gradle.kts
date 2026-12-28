import java.io.File
import java.util.Properties

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

fun resolveMavenCredential(propName: String, envName: String): String {
    val localPropsFile = File(rootDir, "local.properties")
    if (localPropsFile.exists()) {
        val props = Properties()
        localPropsFile.inputStream().use { props.load(it) }
        props.getProperty(propName)?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
    }
    System.getenv(envName)?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
    providers.gradleProperty(propName).orNull?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
    error("Missing $propName — set $propName in local.properties, $envName in the environment, or $propName in ~/.gradle/gradle.properties")
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven {
            url = uri("https://maven.nixdistraction.com/releases")
            credentials {
                username = resolveMavenCredential("nixMavenUser", "NIX_MAVEN_USER")
                password = resolveMavenCredential("nixMavenToken", "NIX_MAVEN_TOKEN")
            }
        }
    }
}

rootProject.name = "NixHelloAndroid"

include(":sample")
