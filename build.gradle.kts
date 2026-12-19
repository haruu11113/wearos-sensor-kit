// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.com.android.application) apply false
    alias(libs.plugins.com.android.library) apply false
    alias(libs.plugins.org.jetbrains.kotlin.android) apply false
    alias(libs.plugins.org.jetbrains.kotlin.multiplatform) apply false
    alias(libs.plugins.org.jetbrains.kotlin.compose) apply false
}

// group / version は git submodule + includeBuild の dependencySubstitution で参照される
allprojects {
    group = "com.github.haruu11113.wearos-sensor-kit"
    version = "2.0.0"
}

// ライブラリは、利用するアプリが古めの Kotlin（2.1）でも読めるように、言語と標準ライブラリの版を 2.1 に合わせる。
// コンパイラ自体は新しいもの（KMP と iOS 向けのビルドのため）を使う。
val consumerKotlinVersion = org.jetbrains.kotlin.gradle.dsl.KotlinVersion.KOTLIN_2_1
subprojects {
    if (name == "app") return@subprojects
    listOf("org.jetbrains.kotlin.multiplatform", "org.jetbrains.kotlin.android").forEach { id ->
        plugins.withId(id) {
            extensions.configure<org.jetbrains.kotlin.gradle.dsl.KotlinProjectExtension> {
                coreLibrariesVersion = "2.1.0"
            }
            tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask<*>>().configureEach {
                compilerOptions {
                    languageVersion.set(consumerKotlinVersion)
                    apiVersion.set(consumerKotlinVersion)
                }
            }
        }
    }
}
