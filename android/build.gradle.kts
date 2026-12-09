// Корневой build-файл проекта.
// Все плагины объявляются здесь с `apply false`: это фиксирует версии один раз
// и снимает конфликт «plugin is already on the classpath with an unknown version»
// между :app (Kotlin/Android) и :core (Kotlin/JVM).
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.ksp) apply false
}
