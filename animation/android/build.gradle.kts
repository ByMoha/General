plugins {
    // Kotlin support is built into the Android Gradle plugin 9; only the Compose compiler plugin is added.
    id("com.android.application") version "9.5.3" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10" apply false
}
