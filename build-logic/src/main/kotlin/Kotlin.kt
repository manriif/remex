import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

fun KotlinMultiplatformExtension.optInGeneratedApi() {
    sourceSets.configureEach {
        languageSettings {
            optIn("remex.annotation.RemexGeneratedApi")
        }
    }
}
