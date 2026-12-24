plugins {
    alias(libs.plugins.indra)
}

indra {
    javaVersions {
        target(25)
    }
}

dependencies {
    compileOnly(project(":paper", configuration = "shadow"))
    compileOnly(libs.paper)

    compileOnly(libs.apiguardian)
    compileOnly(libs.immutables.value.annotations)
}

tasks.processResources {
    val props = mapOf(
        "version" to project.version,
        "apiversion" to libs.versions.apiversion.get()
    )
    inputs.properties(props)
    filesMatching("paper-plugin.yml") {
        expand(props)
    }
}

tasks.compileJava {
    dependsOn(":bukkit:shadowJar", ":paper:shadowJar")
}
