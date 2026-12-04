import org.gradle.api.tasks.testing.logging.TestExceptionFormat

plugins {
    java
    jacoco
    checkstyle
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spotless)
}

val javaVersion = libs.versions.java.get()

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(javaVersion))
    }
}

dependencies {
    // BOM Spring Boot cho mọi cấu hình gốc; compileOnly, testImplementation kế thừa implementation
    listOf("implementation", "annotationProcessor", "testAnnotationProcessor").forEach {
        add(it, platform(libs.spring.boot.dependencies))
    }

    implementation(libs.spring.boot.starter.web)
    implementation(libs.spring.boot.starter.validation)
    implementation(libs.spring.boot.starter.data.jpa)
    implementation(libs.spring.boot.starter.security)
    implementation(libs.spring.boot.starter.oauth2.resource.server)
    implementation(libs.spring.boot.starter.actuator)
    implementation(libs.flyway.core)
    implementation(libs.flyway.mysql)
    implementation(libs.springdoc.openapi.webmvc.ui)
    runtimeOnly(libs.mariadb.java.client)

    // Lombok: @Getter/@Setter cho entity, DTO; @RequiredArgsConstructor, @Slf4j. Luật ở lombok.config
    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)
    annotationProcessor(libs.spring.boot.configuration.processor)

    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.spring.security.test)
    testImplementation(libs.bundles.mariadb.it)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(javaVersion.toInt())
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(
        listOf("-parameters", "-Xlint:deprecation,removal")
    )
}

tasks.withType<Test>().configureEach {
    systemProperty("user.timezone", "UTC")
    maxHeapSize = "1g"
    testLogging {
        events("failed")
        exceptionFormat = TestExceptionFormat.FULL
    }
}

// Test nghiệm thu bài học (tag "gate") không chạy trong build thường vì học viên chưa làm xong.
// Giai đoạn 0 chưa có; từ giai đoạn 2 chạy bằng: gradlew gateTest
tasks.test {
    useJUnitPlatform { excludeTags("gate") }
    finalizedBy(tasks.jacocoTestReport)
}

val gateTest by tasks.registering(Test::class) {
    description = "Chạy bộ test nghiệm thu của bài học (tag gate)"
    group = "verification"
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform { includeTags("gate") }
}

tasks.jacocoTestReport {
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
}

tasks.jacocoTestCoverageVerification {
    violationRules {
        rule {
            limit {
                counter = "LINE"
                minimum = providers.gradleProperty("training.coverage.line").get().toBigDecimal()
            }
        }
    }
}

tasks.check {
    dependsOn(tasks.jacocoTestCoverageVerification)
}

tasks.bootJar {
    archiveFileName.set("${project.name}.jar")
}

tasks.jar {
    enabled = false
}

spotless {
    lineEndings = com.diffplug.spotless.LineEnding.UNIX
    java {
        target("src/*/java/**/*.java")
        googleJavaFormat(libs.versions.google.java.format.get()).aosp()
        trimTrailingWhitespace()
        endWithNewline()
    }
}

checkstyle {
    configDirectory.set(layout.projectDirectory.dir("config/checkstyle"))
    maxWarnings = 0
}

// Cấu hình thêm của bài học từng giai đoạn: file lesson-gd3.gradle.kts... ở thư mục này
// (thư viện Redis, Kafka, task riêng). Giai đoạn 0 không có file nào.
file(".")
    .listFiles { f -> f.name.startsWith("lesson-") && f.name.endsWith(".gradle.kts") }
    ?.sortedBy { it.name }
    ?.forEach { apply(from = it) }
