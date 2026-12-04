plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.ktlint)
    `maven-publish`
}

ktlint {
    version.set(libs.versions.ktlint.get())
    filter {
        exclude { element ->
            element.file.invariantSeparatorsPath.contains("/build/generated/")
        }
    }
}

group = "moe.styx"
version = "0.7.3"

kotlin {
    applyDefaultHierarchyTemplate()
    jvmToolchain(17)
    jvm { withSourcesJar() }
    android {
        namespace = "moe.styx.common"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        optimization {
            consumerKeepRules.apply {
                publish = true
                file("consumer-rules.pro")
            }
        }
        withHostTest {}
    }
    iosX64()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        getByName("commonMain") {
            dependencies {
                api(libs.ktor.client.core)
                api(libs.ktor.client.websockets)
                api(libs.kotlin.serialization.json)
                api(libs.kotlin.serialization.cbor)
                api(libs.kotlinx.datetime)
                api(libs.kotlinx.coroutines.core)
                api(libs.okio)
                api(libs.tomlkt)

                implementation(libs.ktor.client.contentNegotiation)
                implementation(libs.ktor.client.serialization.json)
                implementation(libs.ktor.client.encoding)
                implementation(libs.string.similarity)
            }
        }
        getByName("commonTest") {
            dependencies {
                implementation(kotlin("test"))
            }
        }
        getByName("androidMain") {
            dependencies {
                implementation(libs.ktor.client.okhttp)
                implementation(libs.okhttp.zstd)
            }
        }
        getByName("iosMain") {
            dependencies {
                implementation(libs.ktor.client.darwin)
            }
        }
        getByName("jvmMain") {
            dependencies {
                implementation(libs.ktor.client.okhttp)
                implementation(libs.jvm.mordant)
                implementation(libs.okhttp.zstd)
            }
        }
    }
}

publishing {
    repositories {
        maven {
            name = "Styx"
            url = if (version.toString().contains("-SNAPSHOT", true)) {
                uri("https://repo.styx.moe/snapshots")
            } else {
                uri("https://repo.styx.moe/releases")
            }
            credentials {
                username = System.getenv("STYX_REPO_TOKEN")
                password = System.getenv("STYX_REPO_SECRET")
            }
            authentication {
                create<BasicAuthentication>("basic")
            }
        }
    }
}
