plugins {
    id("com.android.application") version "8.7.2" apply false
    id("com.android.library") version "8.7.2" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
}

// Shared extra properties required by ALEX5402/NewBlackbox :Bcore module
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
    rootProject.extensions.extraProperties.set(key, value)
}

subprojects {
    val sub = this
    sharedExt.forEach { (key, value) ->
        sub.extensions.extraProperties.set(key, value)
    }
}
