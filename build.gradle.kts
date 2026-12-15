plugins {
    id("com.android.application") version "8.11.0" apply false
    id("org.jetbrains.kotlin.android") version "1.9.22" apply false
    // Milestone 4: KSP generates Room DAO/database implementations for filter rules.
    id("com.google.devtools.ksp") version "1.9.22-1.0.17" apply false
}
