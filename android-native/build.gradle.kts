plugins {
    id("com.android.application") version "8.7.2" apply false
    id("com.android.library") version "8.7.2" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
}

// Shared extra properties required by ALEX5402/NewBlackbox :Bcore module
extra["compileSdkVersion"] = 35
extra["targetSdkVersion"] = 28
extra["minSdk"] = 21
extra["minSdkVersion"] = 21
extra["buildToolsVersion"] = "35.0.0"
extra["versionCode"] = 400
extra["versionName"] = "4.0.0"
extra["xVersion"] = "1.1.0"
extra["hiddenApiBypass"] = "4.3"
