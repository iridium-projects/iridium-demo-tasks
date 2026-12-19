plugins {
    id("cc.asylum.iridium") version "27.0.0"
}

group = "cc.asylum.iridium.demo.tasks"
version = "27.0.0"

dependencies {
    implementation("cc.asylum:iridium-event")
    annotationProcessor("cc.asylum:iridium-event")
    implementation("cc.asylum:iridium-openapi")
    implementation("cc.asylum:iridium-actuator")

    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}
