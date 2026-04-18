// Top-level build file. Plugins werden per Version-Catalog (kommt spaeter)
// oder hier hart versioniert. Gerade MVP: hart.

plugins {
    id("com.android.application") version "8.5.2" apply false
    id("org.jetbrains.kotlin.android") version "2.0.10" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.10" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.0.10" apply false
}
