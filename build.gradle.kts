import org.jetbrains.dokka.gradle.formats.DokkaFormatPlugin
import org.jetbrains.dokka.gradle.internal.InternalDokkaGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.getKotlinPluginVersion

group = "com.workos"
version = "8.0.0" // x-release-please-version

if (!project.hasProperty("release")) {
  version = "$version-SNAPSHOT"
}

plugins {
  id("org.jetbrains.kotlin.jvm") version "2.4.21"

  id("org.jlleitschuh.gradle.ktlint") version "14.2.0"

  id("org.jetbrains.dokka") version "2.3.0"

  id("org.jetbrains.dokka-javadoc") version "2.3.0"

  id("com.vanniktech.maven.publish") version "0.37.0"

  `java-library`
}

repositories {
  mavenCentral()
  mavenLocal()
}

val kotlinVersion = getKotlinPluginVersion()

dependencies {
  implementation(platform("org.jetbrains.kotlin:kotlin-bom:$kotlinVersion"))

  implementation("org.jetbrains.kotlin:kotlin-stdlib:$kotlinVersion")

  implementation("com.fasterxml.jackson.module:jackson-module-kotlin:2.23.0")

  implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.23.0")

  implementation("com.squareup.okhttp3:okhttp:5.5.1")

  // JWT verification + JWKS handling for session helpers (hand-maintained).
  implementation("com.nimbusds:nimbus-jose-jwt:10.11.1")

  implementation("org.jetbrains.kotlin:kotlin-reflect:$kotlinVersion")

  implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")

  testImplementation(platform("org.junit:junit-bom:6.1.3"))

  testImplementation(kotlin("test-junit5"))

  testImplementation("org.junit.jupiter:junit-jupiter-api")

  testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine")

  testRuntimeOnly("org.junit.platform:junit-platform-launcher")

  testImplementation("org.wiremock:wiremock:3.13.2")
}

val generatedVersionDir = layout.buildDirectory.dir("generated-version")

sourceSets {
  main {
    kotlin {
      output.dir(generatedVersionDir)
    }
  }
}

// The file has one line and no timestamp. `Properties.store` writes the
// current time as a comment, which made a different jar on each Gradle run.
// The release workflow attests the jar in one Gradle run and publishes it in
// the next run, so the jar must stay the same between the two.
tasks.register("generateVersionProperties") {
  val versionString = version.toString()
  val propertiesFile = generatedVersionDir.map { it.file("version.properties") }
  inputs.property("version", versionString)
  outputs.file(propertiesFile)
  doLast {
    val file = propertiesFile.get().asFile
    file.parentFile.mkdirs()
    file.writeText("version=$versionString\n")
  }
}

tasks.named("processResources") {
  dependsOn("generateVersionProperties")
}

tasks.named("build") {
  finalizedBy("dokkaGeneratePublicationJavadoc")
}

tasks.named("javadoc") {
  finalizedBy("dokkaGeneratePublicationJavadoc")
}

dokka {
  dokkaPublications.javadoc {
    outputDirectory.set(layout.buildDirectory.dir("docs/javadoc"))
  }

  dokkaPublications.configureEach {
    failOnWarning.set(true)
  }

  dokkaSourceSets.configureEach {
    reportUndocumented.set(true)
  }
}

// GFM (GitHub-Flavored Markdown) output via the official DokkaFormatPlugin
// extension point. DGP v2 doesn't ship a built-in markdown format, but the
// gfm-plugin artifacts are still published, and JetBrains documents this
// pattern as the supported way to wire them in. Produces a `dokkaGenerateMarkdown`
// task whose output lands in build/dokka/markdown/.
@OptIn(InternalDokkaGradlePluginApi::class)
abstract class DokkaMarkdownPlugin : DokkaFormatPlugin(formatName = "markdown") {
  override fun DokkaFormatPlugin.DokkaFormatPluginContext.configure() {
    project.dependencies {
      dokkaPlugin(dokka("gfm-plugin"))
      formatDependencies
        .dokkaPublicationPluginClasspathApiOnly
        .dependencies
        .addLater(dokka("gfm-template-processing-plugin"))
    }
  }
}

apply<DokkaMarkdownPlugin>()

tasks.jar {
  manifest {
    attributes(
      mapOf(
        "Implementation-Title" to project.name,
        "Implementation-Version" to project.version
      )
    )
  }
}

java {
  sourceCompatibility = JavaVersion.VERSION_17
  targetCompatibility = JavaVersion.VERSION_17
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile>().configureEach {
  compilerOptions {
    jvmTarget.set(JvmTarget.JVM_17)
  }
}

tasks.withType<Test>().configureEach {
  useJUnitPlatform()
  // The workload identity conformance tests (WIF-19, WIF-20) assert that a
  // client built with credentials never sends the environment's API key. A
  // JVM cannot set its own environment, so the test JVM is started with one.
  environment("WORKOS_API_KEY", "sk_test_env")
  // WIF-02 and WIF-22 assert that workload identity credentials read no
  // environment variable, so the test JVM is started with these four set.
  environment("WORKOS_CLIENT_ID", "client_env")
  environment("WORKOS_WIF_TOKEN_URL", "https://ignored.example.test/oauth2/token")
  environment("WORKOS_WIF_SCOPE", "scope_env")
  environment("WORKOS_ENVIRONMENT_ID", "environment_env")
}

mavenPublishing {
  publishToMavenCentral(automaticRelease = true)
  signAllPublications()

  coordinates("com.workos", "workos", version.toString())

  pom {
    name.set("WorkOS SDK")
    description.set(
      "The WorkOS Kotlin library provides convenient access to the WorkOS API " +
        "from applications written in JVM compatible languages."
    )
    url.set("https://github.com/workos/workos-kotlin")
    licenses {
      license {
        name.set("MIT License")
        url.set("https://github.com/workos/workos-kotlin/blob/main/LICENSE")
      }
    }
    developers {
      developer {
        id.set("workos")
        name.set("WorkOS")
        email.set("sdk@workos.com")
        organization.set("WorkOS")
        organizationUrl.set("https://workos.com")
      }
    }
    scm {
      connection.set("scm:git:git://github.com/workos/workos-kotlin.git")
      developerConnection.set("scm:git:git@github.com:workos/workos-kotlin.git")
      url.set("https://github.com/workos/workos-kotlin")
    }
  }
}
