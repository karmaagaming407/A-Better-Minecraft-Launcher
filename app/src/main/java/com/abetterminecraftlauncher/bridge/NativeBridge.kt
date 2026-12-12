package com.abetterminecraftlauncher.bridge

/**
 * Optional JNI bridge. The Android UI remains usable while the Rust library
 * is not yet cross-compiled and packaged for the device ABI.
 */
object NativeBridge {
    private val loaded: Boolean = try {
        System.loadLibrary("launcher_core")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    } catch (_: SecurityException) {
        false
    }

    private external fun nativeCoreVersion(): String

    fun statusLine(): String = if (loaded) {
        runCatching { "Rust core " + nativeCoreVersion() }
            .getOrDefault("Rust core connected")
    } else {
        "Rust core not packaged yet"
    }
}
