plugins {
    id("cc.asylum.iridium") version "27.0.0"
}

group = "cc.asylum.iridium.demo.tasks"
version = "27.0.0"

iridium {
    openApi {
        inputSpec.set(layout.projectDirectory.file("src/main/resources/openapi/tasks-api.yaml"))
        basePackage.set("cc.asylum.iridium.demo.tasks")
        openApiAnnotations.set(true)
    }
}

dependencies {
    implementation("cc.asylum:iridium-openapi")
    implementation("cc.asylum:iridium-actuator")

    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}
