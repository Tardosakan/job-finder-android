// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.baselineprofile) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.hilt.android) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.spotless)
}

// Formatting and style checks (like `ruff format` + `ruff check`): `spotlessCheck` / `spotlessApply`.
spotless {
    kotlin {
        // Only the source folders: a "**" pattern walks build/ too, and fails when lint writes
        // there at the same time (targetExclude filters only after the walk).
        target("app/src/**/*.kt", "baselineprofile/src/**/*.kt")
        ktlint(libs.versions.ktlint.get())
    }
    kotlinGradle {
        target("*.gradle.kts", "app/*.gradle.kts", "baselineprofile/*.gradle.kts")
        ktlint(libs.versions.ktlint.get())
    }
}
