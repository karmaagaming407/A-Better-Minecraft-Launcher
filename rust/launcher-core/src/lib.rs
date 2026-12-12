//! Native foundation for A Better Minecraft Launcher.
//!
//! Kotlin/Compose owns Android UI and platform APIs. Rust owns portable
//! launcher-engine models, metadata parsing, validation and launch planning.

mod download;
mod instances;
mod launch;
mod model;
mod version_manifest;

use jni::objects::{JObject, JString};
use jni::sys::{jint, jstring};
use jni::JNIEnv;

pub use download::{is_safe_relative_path, DownloadArtifact, DownloadPlan};
pub use instances::{InstanceCatalog, InstanceDescriptor};
pub use launch::{JavaLaunchPlan, JavaLaunchRequest};
pub use model::{validate_memory_budget, GameEdition, MemoryBudget, VersionId};
pub use version_manifest::{VersionManifest, VersionManifestSummary};

pub const CORE_VERSION: &str = env!("CARGO_PKG_VERSION");

fn java_string(env: &mut JNIEnv<'_>, value: &str) -> jstring {
    env.new_string(value)
        .expect("JNI should be able to allocate a string")
        .into_raw()
}

fn read_java_string(env: &mut JNIEnv<'_>, value: &JString<'_>) -> Result<String, String> {
    env.get_string(value)
        .map(|value| value.into())
        .map_err(|error| format!("Could not read Java string: {error}"))
}

#[no_mangle]
pub extern "system" fn Java_com_abetterminecraftlauncher_bridge_NativeBridge_nativeCoreVersion(
    mut env: JNIEnv<'_>,
    _this: JObject<'_>,
) -> jstring {
    java_string(&mut env, CORE_VERSION)
}

#[no_mangle]
pub extern "system" fn Java_com_abetterminecraftlauncher_bridge_NativeBridge_nativeCapabilities(
    mut env: JNIEnv<'_>,
    _this: JObject<'_>,
) -> jstring {
    java_string(
        &mut env,
        "jni|version-manifest-parser|download-path-validation|download-planning|instance-catalog|java-launch-plan|memory-budget-validation",
    )
}

#[no_mangle]
pub extern "system" fn Java_com_abetterminecraftlauncher_bridge_NativeBridge_nativeValidateMemory(
    mut env: JNIEnv<'_>,
    _this: JObject<'_>,
    requested_mib: jint,
    available_mib: jint,
) -> jstring {
    let result = if requested_mib < 0 || available_mib < 0 {
        "invalid|Memory values must not be negative".to_owned()
    } else {
        match validate_memory_budget(requested_mib as u32, available_mib as u32) {
            Ok(budget) => format!("ok|{} MiB", budget.requested_mib),
            Err(error) => format!("invalid|{error}"),
        }
    };
    java_string(&mut env, &result)
}

#[no_mangle]
pub extern "system" fn Java_com_abetterminecraftlauncher_bridge_NativeBridge_nativeParseVersionManifest(
    mut env: JNIEnv<'_>,
    _this: JObject<'_>,
    input: JString<'_>,
) -> jstring {
    let result = match read_java_string(&mut env, &input) {
        Ok(json) => match VersionManifest::parse(&json) {
            Ok(manifest) => serde_json::to_string(&manifest.summary())
                .unwrap_or_else(|error| format!(r#"{{"error":"Could not encode manifest: {error}"}}"#)),
            Err(error) => serde_json::json!({"error": error}).to_string(),
        },
        Err(error) => serde_json::json!({"error": error}).to_string(),
    };
    java_string(&mut env, &result)
}

#[no_mangle]
pub extern "system" fn Java_com_abetterminecraftlauncher_bridge_NativeBridge_nativeValidateVersionId(
    mut env: JNIEnv<'_>,
    _this: JObject<'_>,
    input: JString<'_>,
) -> jstring {
    let result = match read_java_string(&mut env, &input) {
        Ok(value) => match VersionId::parse(&value) {
            Ok(version) => format!("ok|{}", version.as_str()),
            Err(error) => format!("invalid|{error}"),
        },
        Err(error) => format!("invalid|{error}"),
    };
    java_string(&mut env, &result)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn core_version_is_not_empty() {
        assert!(!CORE_VERSION.trim().is_empty());
    }

    #[test]
    fn java_and_bedrock_are_distinct_editions() {
        assert_ne!(GameEdition::Java, GameEdition::Bedrock);
    }

    #[test]
    fn memory_budget_rejects_more_than_available() {
        assert!(validate_memory_budget(4096, 3072).is_err());
    }

    #[test]
    fn memory_budget_accepts_a_reasonable_request() {
        let budget = validate_memory_budget(2048, 4096).expect("valid allocation");
        assert_eq!(budget.requested_mib, 2048);
    }

    #[test]
    fn version_id_rejects_path_traversal() {
        assert!(VersionId::parse("../outside").is_err());
        assert!(VersionId::parse("1.21.11").is_ok());
    }
}
