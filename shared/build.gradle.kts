plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room)
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    androidTarget {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "shared"
            isStatic = true
            freeCompilerArgs += listOf("-Xbinary=bundleId=it.sparetimedevlabs.myschooldiary.shared")
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(compose.components.uiToolingPreview)

            implementation(libs.room.runtime)
            implementation(libs.sqlite.bundled)

            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)

            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.coroutines.core)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }

        androidMain.dependencies {
            implementation(libs.androidx.core.ktx)
            implementation(libs.androidx.biometric)
            implementation(libs.androidx.activity.compose)
            implementation(libs.ktor.client.okhttp)
        }

        androidUnitTest.dependencies {
            implementation("androidx.sqlite:sqlite-bundled-jvm:2.5.1")
            implementation(libs.okhttp.mockwebserver)
        }

        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
    }
}

android {
    namespace = "it.sparetimedevlabs.myschooldiary.shared"
    compileSdk = 36
    defaultConfig {
        minSdk = 26
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests.all {
            it.testLogging {
                events("passed", "skipped", "failed")
            }
        }
    }
}

tasks.withType<Test>().configureEach {
    outputs.upToDateWhen { false }
    testLogging {
        events(
            org.gradle.api.tasks.testing.logging.TestLogEvent.PASSED,
            org.gradle.api.tasks.testing.logging.TestLogEvent.SKIPPED,
            org.gradle.api.tasks.testing.logging.TestLogEvent.FAILED
        )
        info.events = events
        showStandardStreams = true
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

tasks.withType<com.google.devtools.ksp.gradle.KspTaskNative>().configureEach {
    val compileTaskName = name.replaceFirst("ksp", "compile")
    val compileTask = tasks.named<org.jetbrains.kotlin.gradle.tasks.KotlinNativeCompile>(compileTaskName)
    @Suppress("UNCHECKED_CAST")
    val getter = org.jetbrains.kotlin.gradle.tasks.KotlinNativeCompile::class.java
        .getMethod("getKotlinNativeProvider\$kotlin_gradle_plugin_common")
    @Suppress("UNCHECKED_CAST")
    val kspProp = getter.invoke(this) as org.gradle.api.provider.Property<Any>
    kspProp.set(compileTask.flatMap {
        @Suppress("UNCHECKED_CAST")
        getter.invoke(it) as org.gradle.api.provider.Property<Any>
    })
}

gradle.taskGraph.whenReady {
    tasks.matching { it.name.startsWith("kspKotlinIos") || it.name.startsWith("kspTestKotlinIos") }.forEach { task ->
        task.setOnlyIf { true }
    }
}

dependencies {
    add("kspAndroid", libs.room.compiler)
    add("kspIosArm64", libs.room.compiler)
    add("kspIosSimulatorArm64", libs.room.compiler)
}
