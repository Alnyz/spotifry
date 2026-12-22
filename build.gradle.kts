plugins {
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    id("org.jetbrains.compose") version "1.9.3" apply false
}

// GitHub's code scan (CodeQL) builds by running `testClasses`, which no module here has on its own
tasks.register("testClasses") { dependsOn(":shared:jvmTestClasses", ":app:compileDebugUnitTestKotlin") }
