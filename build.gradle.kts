plugins {
    id("java")
    application
    // Fat jars
    id("com.gradleup.shadow") version "9.2.2"
    // JSpecify, adds package-info.java with @NullMarked
    id("io.github.malczuuu.nullmarked") version "1.0.0"
}

group = "org.antoniskalou.chip8"
version = "0.3.2"

repositories {
    mavenCentral()
}

application {
    mainClass = "com.antoniskalou.chip8.Main"

    // use SerialGC and limited max memory. SerialGC should work better
    // for our workloads.
    applicationDefaultJvmArgs = listOf(
        "-XX:+UseSerialGC",
        "-Xms32M",
        "-Xmx128M"
    )
}

tasks.jar {
    manifest {
        attributes(
            "Main-Class" to application.mainClass
        )
    }
}

dependencies {
    val jlineVersion = "4.7.1"

    // arg parsing
    implementation("net.sf.jopt-simple:jopt-simple:5.0.4")
    // terminal key handling
    implementation("org.jline:jline-terminal:$jlineVersion")
    implementation("org.jline:jline-terminal-ffm:$jlineVersion")

    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}