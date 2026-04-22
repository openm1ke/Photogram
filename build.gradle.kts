import org.gradle.testing.jacoco.tasks.JacocoCoverageVerification
import org.gradle.testing.jacoco.tasks.JacocoReport

plugins {
    base
    id("com.diffplug.spotless") version "8.4.0" apply false
    id("org.springframework.boot") version "4.0.5" apply false
    id("io.spring.dependency-management") version "1.1.7" apply false
}

group = "ru.school21"
version = "0.0.1-SNAPSHOT"
description = "Photogram"

subprojects {
    apply(plugin = "java")
    apply(plugin = "checkstyle")
    apply(plugin = "pmd")
    apply(plugin = "com.diffplug.spotless")
    apply(plugin = "org.springframework.boot")
    apply(plugin = "io.spring.dependency-management")
    apply(plugin = "jacoco")

    group = rootProject.group
    version = rootProject.version

    repositories {
        mavenCentral()
    }

    extensions.configure<JavaPluginExtension> {
        toolchain {
            languageVersion = JavaLanguageVersion.of(21)
        }
    }

    extensions.configure<CheckstyleExtension> {
        toolVersion = "13.4.0"
        config = resources.text.fromArchiveEntry(
            configurations.named("checkstyle").get()
                .filter { it.name.startsWith("checkstyle-") }
                .singleFile,
            "google_checks.xml",
        )
    }

    extensions.configure<PmdExtension> {
        toolVersion = "7.23.0"
        ruleSets = listOf(
            "category/java/bestpractices.xml",
            "category/java/errorprone.xml",
        )
    }

    extensions.configure<com.diffplug.gradle.spotless.SpotlessExtension> {
        java {
            googleJavaFormat("1.25.2")
            removeUnusedImports()
            trimTrailingWhitespace()
            endWithNewline()
        }
    }

    dependencies {
        add("implementation", "org.springframework.boot:spring-boot-starter-webmvc")
        add("implementation", "org.springframework.boot:spring-boot-starter-thymeleaf")
        add("testImplementation", "org.springframework.boot:spring-boot-starter-webmvc-test")
        add("testRuntimeOnly", "org.junit.platform:junit-platform-launcher")
    }

    tasks.withType<Checkstyle>().configureEach {
        maxWarnings = 0

        reports {
            xml.required = true
            html.required = true
        }
    }

    tasks.withType<Pmd>().configureEach {
        reports {
            xml.required = true
            html.required = true
        }
    }

    tasks.withType<Test> {
        useJUnitPlatform()
        finalizedBy(tasks.named("jacocoTestReport"), tasks.named("jacocoTestCoverageVerification"))
    }

    tasks.named<JacocoReport>("jacocoTestReport") {
        dependsOn(tasks.named<Test>("test"))
        classDirectories.setFrom(
            files(
                classDirectories.files.map {
                    fileTree(it) {
                        exclude("**/dto/**")
                        exclude("**/entity/**")
                        exclude("**/*Application.class")
                    }
                },
            ),
        )
        reports {
            xml.required = true
            html.required = true
        }
    }

    tasks.named<JacocoCoverageVerification>("jacocoTestCoverageVerification") {
        dependsOn(tasks.named<Test>("test"))
        classDirectories.setFrom(tasks.named<JacocoReport>("jacocoTestReport").get().classDirectories)
        violationRules {
            rule {
                limit {
                    counter = "LINE"
                    value = "COVEREDRATIO"
                    minimum = "0.80".toBigDecimal()
                }
            }
        }
    }

    tasks.check {
        dependsOn(tasks.named("jacocoTestCoverageVerification"))
    }
}
