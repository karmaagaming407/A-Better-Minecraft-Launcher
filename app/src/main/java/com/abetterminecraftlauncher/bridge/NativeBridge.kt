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
    private external fun nativeCapabilities(): String
    private external fun nativeValidateMemory(requestedMib: Int, availableMib: Int): String

    fun statusLine(): String = if (loaded) {
        runCatching { "Rust core " + nativeCoreVersion() }
            .getOrDefault("Rust core loaded")
    } else {
        "Rust core not packaged yet"
    }

    fun capabilitiesLine(): String = if (loaded) {
        runCatching { nativeCapabilities() }.getOrDefault("Native capability query failed")
    } else {
        "Native capabilities unavailable"
    }

    fun validateMemory(requestedMib: Int, availableMib: Int): String = if (loaded) {
        runCatching { nativeValidateMemory(requestedMib, availableMib) }
            .getOrDefault("invalid|Native validation failed")
    } else {
        "unavailable|Rust core is not loaded"
    }
}
