// Top-level build file where you can add configuration options common to all sub-projects/modules.
buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        // Workaround for AGP 9.5.3 bundling R8 9.5.29 (b/580760674, b/590522657):
        // fixed in R8 9.5.30+. Remove once AGP bundles R8 9.5.30 or newer.
        classpath("com.android.tools:r8:9.5.34")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
}