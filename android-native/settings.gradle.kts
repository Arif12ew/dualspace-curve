pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "DualSpaceCurve"
include(":app")

// Automatically attaches BlackBox's real virtualization engine (:Bcore) when cloned
// into android-native/third_party/NewBlackbox by GitHub Actions or Termux.
val blackboxDir = file("third_party/NewBlackbox")
if (file("$blackboxDir/Bcore").exists()) {
    listOf("Bcore", "black-reflection", "compiler").forEach { module ->
        val moduleDir = file("$blackboxDir/$module")
        if (moduleDir.exists()) {
            include(":$module")
            project(":$module").projectDir = moduleDir
        }
    }
}
