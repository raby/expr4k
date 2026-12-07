plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.maven.publish)
}

group = "com.digitalbluebird"
version = "0.2.0"

repositories {
    mavenCentral()
}

// Maven Central (Central Portal) publishing. A pushed version tag publishes through
// .github/workflows/release.yml, using the four repository secrets described in PUBLISHING.md
// (the Central credentials and the in-memory signing key). Central Portal takes releases only, so the
// version must be off -SNAPSHOT when tagged. Signing runs only on publish tasks, so `./gradlew build`
// needs no keys.
mavenPublishing {
    publishToMavenCentral() // the Central Portal; plugin 0.34+ has no other host
    signAllPublications()
    coordinates(group.toString(), "expr4k", version.toString())
    pom {
        name.set("expr4k")
        description.set("A small, safe, typed expression language for the JVM and the browser.")
        url.set("https://github.com/raby/expr4k")
        licenses {
            license {
                name.set("MIT License")
                url.set("https://opensource.org/licenses/MIT")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                id.set("raby")
                name.set("Raby Whyte")
                url.set("https://digitalbluebird.com")
            }
        }
        scm {
            url.set("https://github.com/raby/expr4k")
            connection.set("scm:git:https://github.com/raby/expr4k.git")
            developerConnection.set("scm:git:ssh://git@github.com/raby/expr4k.git")
        }
    }
}

kotlin {
    explicitApi()
    jvmToolchain(21)

    jvm()

    js {
        outputModuleName.set("expr4k")
        browser()
        binaries.executable() // webpack a browser bundle exposing the @JsExport playground API
    }

    sourceSets {
        // The library (commonMain) is pure Kotlin stdlib, so it compiles to every target.
        jvmTest.dependencies {
            implementation(kotlin("test-junit5"))
            implementation(libs.assertk)
        }
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

// The Kotlin/JS build installs npm tooling into kotlin-js-store/yarn.lock: webpack for the browser
// bundle, plus karma and mocha for JS tests (this project has none, so those never run). None of it
// ships in the library. Dependabot cannot update a lock Gradle writes, so patched versions of the
// flagged packages that sit outside their parents' ranges are pinned here; the rest come from
// regenerating the lock (kotlinUpgradeYarnLock). Each pin is the first patched version or later.
plugins.withType<org.jetbrains.kotlin.gradle.targets.js.yarn.YarnPlugin> {
    the<org.jetbrains.kotlin.gradle.targets.js.yarn.YarnRootExtension>().apply {
        resolution("ws", "8.23.1") // engine.io and socket.io-adapter ask for ~8.21
        resolution("serialize-javascript", "7.1.3") // mocha asks for ^6
        resolution("diff", "8.0.3") // mocha asks for ^7
    }
}

// The CLI is JVM-only; run it off the JVM main compilation directly. (JMH benchmarks live in :benchmark.)
val jvmMainOutput = kotlin.jvm().compilations.getByName("main")

tasks.register<JavaExec>("runCli") {
    group = "application"
    description = "Run the expr4k REPL/CLI (add --args=\"<expression>\" for one-shot mode)."
    classpath = files(jvmMainOutput.output.allOutputs, jvmMainOutput.runtimeDependencyFiles)
    mainClass.set("com.digitalbluebird.expr4k.cli.MainKt")
    standardInput = System.`in`
}
