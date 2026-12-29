plugins {
    id("com.android.library") version "8.7.0"
    kotlin("android") version "1.9.23"
    `maven-publish`
    signing
}

android {
    namespace = "dev.k9o.barbican"
    compileSdk = 36

    defaultConfig {
        minSdk = 23
        targetSdk = 36
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    publishing {
        singleVariant("release") {
            withSourcesJar()
            withJavadocJar()
        }
    }

    // The per-ABI compiled core (libk9o_keep_core_ffi_uniffi.so) is dropped into
    // src/main/jniLibs/<abi>/ at build time (gitignored; see README "Native artifact").
    sourceSets["main"].jniLibs.srcDirs("src/main/jniLibs")

    testOptions {
        unitTests.all { it.systemProperty("k9o.pkg.dir", projectDir.absolutePath) }
    }
}

dependencies {
    // uniffi runtime: JNA (Android aar variant). Barbican is fully synchronous: no coroutines needed.
    implementation("net.java.dev.jna:jna:5.14.0@aar")

    testImplementation(kotlin("test"))
    testImplementation("junit:junit:4.13.2")
    // Host-JVM unit tests load the engine through the plain JNA jar (the aar is Android-only).
    testImplementation("net.java.dev.jna:jna:5.14.0")
}

afterEvaluate {
    publishing {
        // The release job zips this directory and uploads it to the Central Portal.
        repositories {
            maven {
                name = "bundle"
                url = uri(layout.buildDirectory.dir("central-bundle"))
            }
        }
        publications {
            create<MavenPublication>("release") {
                from(components["release"])
                groupId = "dev.k9o"
                artifactId = "barbican"
                version = "1.6.0"
                pom {
                    name.set("K9OBarbican Android SDK")
                    description.set("Barbican, the free embeddable L2 guardrail for Android: a thin Kotlin wrapper over the keep-core Rust engine bound via uniffi. The wrapper does no cryptography and holds no key.")
                    url.set("https://kilimanjaro.dev")
                    licenses {
                        license {
                            name.set("Apache License 2.0")
                            url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                        }
                    }
                    developers {
                        developer {
                            name.set("Kilimanjaro Engineering")
                            email.set("engineering@kilimanjaro.dev")
                        }
                    }
                    scm {
                        connection.set("scm:git:https://github.com/k9o-platform/sdk-barbican-kotlin.git")
                        developerConnection.set("scm:git:ssh://git@github.com/k9o-platform/sdk-barbican-kotlin.git")
                        url.set("https://github.com/k9o-platform/sdk-barbican-kotlin")
                    }
                }
            }
        }
    }

    // Signed only when a key is supplied (CI release job); local builds and tests are unaffected.
    signing {
        val key = providers.environmentVariable("K9O_SIGNING_KEY").orNull
        val passphrase = providers.environmentVariable("K9O_SIGNING_PASSPHRASE").orNull
        if (key != null) {
            useInMemoryPgpKeys(key, passphrase)
            sign(publishing.publications)
        }
    }
}

// Tests that the main code calls no platform API above minSdk 23 and that consumer-rules.pro matches the classes. They
// are in ../api-floor, part of the source repository only; where that directory is absent, nothing is added.
android.sourceSets.getByName("test").java.srcDir("../api-floor/src")

tasks.withType<Test>().configureEach {
    val variant = name.removePrefix("test").removeSuffix("UnitTest").replaceFirstChar { it.lowercase() }
    systemProperty("k9o.mainClasses", layout.buildDirectory.dir("tmp/kotlin-classes/$variant").get().asFile.path)
    systemProperty("k9o.apiVersions", "${android.sdkDirectory}/platforms/${android.compileSdkVersion}/data/api-versions.xml")
    systemProperty("k9o.consumerRules", file("consumer-rules.pro").path)
}
