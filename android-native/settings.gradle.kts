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

// Populate shared NewBlackbox properties on rootProject AND every subproject BEFORE
// any build.gradle/build.gradle.kts runs (fixes `:Bcore` extra property lookup failures).
gradle.beforeProject {
    val sharedExt = mapOf<String, Any>(
        "compileSdkVersion" to 35,
        "targetSdkVersion" to 28,
        "minSdk" to 21,
        "minSdkVersion" to 21,
        "buildToolsVersion" to "35.0.0",
        "versionCode" to 400,
        "versionName" to "4.0.0",
        "xVersion" to "1.1.0",
        "hiddenApiBypass" to "4.3"
    )
    sharedExt.forEach { (key, value) ->
        project.extensions.extraProperties.set(key, value)
    }
}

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
