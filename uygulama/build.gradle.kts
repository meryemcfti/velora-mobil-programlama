// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
}


allprojects {
    if (System.getProperty("os.name").contains("Mac", ignoreCase = true)) {
        val veloraBuildRoot = java.io.File(
            System.getProperty("user.home"),
            "Library/Caches/Velora/android-build"
        )
        layout.buildDirectory.set(
            java.io.File(
                veloraBuildRoot,
                if (path == ":") "root" else path.removePrefix(":").replace(":", "/")
            )
        )
    }
}
