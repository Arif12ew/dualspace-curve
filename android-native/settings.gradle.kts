pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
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
val blackboxCoreDir = file("third_party/NewBlackbox/Bcore")
if (blackboxCoreDir.exists()) {
    include(":Bcore")
    project(":Bcore").projectDir = blackboxCoreDir
}
