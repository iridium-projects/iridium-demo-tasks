plugins {
    id("io.iridium4j") version "27.0.0"
}

group = "io.iridium4j.demo.tasks"
version = "27.0.0"

iridium {
    openApi {
        inputSpec.set(layout.projectDirectory.file("src/main/resources/openapi/tasks-api.yaml"))
        basePackage.set("io.iridium4j.demo.tasks")
        openApiAnnotations.set(true)
    }
}

dependencies {
    implementation("io.iridium4j:iridium-openapi")
    implementation("io.iridium4j:iridium-actuator")

    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}
