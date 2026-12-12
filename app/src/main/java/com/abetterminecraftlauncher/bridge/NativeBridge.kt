package com.abetterminecraftlauncher.bridge

/**
 * JNI facade for the Rust launcher core.
 *
 * The Android UI remains usable if the native library is missing. Operations
 * requiring Rust return an explicit error instead of pretending they worked.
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
    private external fun nativeParseVersionManifest(json: String): String
    private external fun nativeValidateVersionId(value: String): String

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

    fun parseVersionManifest(json: String): String = if (loaded) {
        runCatching { nativeParseVersionManifest(json) }
            .getOrElse { """{"error":"Native manifest parsing failed"}""" }
    } else {
        """{"error":"Rust core is not packaged"}"""
    }

    fun validateVersionId(value: String): String = if (loaded) {
        runCatching { nativeValidateVersionId(value) }
            .getOrDefault("invalid|Native version validation failed")
    } else {
        "unavailable|Rust core is not loaded"
    }
}
