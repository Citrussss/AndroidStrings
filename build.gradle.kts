plugins {
    kotlin("jvm") version "1.9.25"
    id("org.jetbrains.intellij") version "1.17.4"
}

group = providers.gradleProperty("pluginGroup").get()
version = providers.gradleProperty("pluginVersion").get()

repositories {
    maven("https://maven.aliyun.com/repository/public")
    maven("https://maven.aliyun.com/repository/google")
    mavenCentral()
    google()
}

intellij {
    version.set(providers.gradleProperty("ideaVersion"))
    type.set("IC")
}

kotlin {
    jvmToolchain(17)
}

tasks {
    patchPluginXml {
        sinceBuild.set("241")
        untilBuild.set("253.*")
        pluginDescription.set(
            """
            Tools for Android string resources:
            <ul>
              <li>Sort <code>strings.xml</code> resources by name</li>
              <li>Import and export string resources as CSV</li>
            </ul>
            """.trimIndent()
        )
    }

    test {
        useJUnitPlatform()
    }
}

dependencies {
    testImplementation(kotlin("test"))
}
