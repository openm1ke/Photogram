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
            googleJavaFormat("1.22.0")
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
    }
}
