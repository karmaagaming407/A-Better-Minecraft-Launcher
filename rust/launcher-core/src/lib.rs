//! Native foundation for A Better Minecraft Launcher.
//!
//! This small JNI surface is intentionally limited to status and capability
//! information. Game authentication, downloads and runtime launching are
//! separate roadmap items and are not represented as working features yet.

use jni::objects::JObject;
use jni::sys::jstring;
use jni::JNIEnv;

pub const CORE_VERSION: &str = env!("CARGO_PKG_VERSION");

#[no_mangle]
pub extern "system" fn Java_com_abetterminecraftlauncher_bridge_NativeBridge_nativeCoreVersion(
    mut env: JNIEnv<'_>,
    _this: JObject<'_>,
) -> jstring {
    env.new_string(CORE_VERSION)
        .expect("JNI should be able to allocate the version string")
        .into_raw()
}

#[no_mangle]
pub extern "system" fn Java_com_abetterminecraftlauncher_bridge_NativeBridge_nativeCapabilities(
    mut env: JNIEnv<'_>,
    _this: JObject<'_>,
) -> jstring {
    env.new_string("native-status|native-version|jni-bridge")
        .expect("JNI should be able to allocate the capabilities string")
        .into_raw()
}

#[cfg(test)]
mod tests {
    use super::CORE_VERSION;

    #[test]
    fn core_version_is_not_empty() {
        assert!(!CORE_VERSION.trim().is_empty());
    }
}
