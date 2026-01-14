buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        classpath("io.realm:realm-gradle-plugin:10.16.1")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
}
