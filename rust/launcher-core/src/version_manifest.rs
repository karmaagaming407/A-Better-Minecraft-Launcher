//! Parser and validator for the official Minecraft version manifest schema.
//! Network transport is deliberately kept separate from parsing.

use std::collections::HashSet;

use serde::{Deserialize, Serialize};

use crate::VersionId;

#[derive(Debug, Clone, Deserialize)]
pub struct LatestVersions {
    pub release: String,
    pub snapshot: String,
}

#[derive(Debug, Clone, Deserialize)]
pub struct VersionManifestEntry {
    pub id: String,
    #[serde(rename = "type")]
    pub version_type: String,
    pub url: String,
    pub time: String,
    #[serde(rename = "releaseTime")]
    pub release_time: String,
    pub sha1: String,
    #[serde(rename = "complianceLevel", default)]
    pub compliance_level: Option<u8>,
}

#[derive(Debug, Clone, Deserialize)]
pub struct VersionManifest {
    pub latest: LatestVersions,
    pub versions: Vec<VersionManifestEntry>,
}

#[derive(Debug, Clone, Serialize)]
pub struct VersionManifestSummary {
    pub latest_release: String,
    pub latest_snapshot: String,
    pub version_count: usize,
    pub versions: Vec<VersionManifestSummaryEntry>,
}

#[derive(Debug, Clone, Serialize)]
pub struct VersionManifestSummaryEntry {
    pub id: String,
    pub version_type: String,
    pub url: String,
    pub sha1: String,
}

impl VersionManifest {
    pub fn parse(json: &str) -> Result<Self, String> {
        let manifest: Self = serde_json::from_str(json)
            .map_err(|error| format!("Manifest JSON is invalid: {error}"))?;
        manifest.validate()?;
        Ok(manifest)
    }

    pub fn validate(&self) -> Result<(), String> {
        if self.versions.is_empty() {
            return Err("The version manifest contains no versions".into());
        }

        let mut ids = HashSet::with_capacity(self.versions.len());
        for entry in &self.versions {
            VersionId::parse(&entry.id)
                .map_err(|error| format!("Invalid version ID '{}': {error}", entry.id))?;

            if !ids.insert(entry.id.as_str()) {
                return Err(format!("Duplicate version ID '{}'", entry.id));
            }

            if !entry.url.starts_with("https://")
                || entry.url.len() > 2048
                || entry.url.contains('@')
                || entry.url.chars().any(char::is_whitespace)
            {
                return Err(format!("Version '{}' has an unsafe download URL", entry.id));
            }

            if entry.sha1.len() != 40
                || !entry.sha1.chars().all(|character| character.is_ascii_hexdigit())
            {
                return Err(format!("Version '{}' has an invalid SHA-1 value", entry.id));
            }

            if !matches!(
                entry.version_type.as_str(),
                "release" | "snapshot" | "old_beta" | "old_alpha"
            ) {
                return Err(format!("Version '{}' has an unknown type", entry.id));
            }
        }

        if !ids.contains(self.latest.release.as_str()) {
            return Err("Latest release is missing from the version list".into());
        }
        if !ids.contains(self.latest.snapshot.as_str()) {
            return Err("Latest snapshot is missing from the version list".into());
        }
        Ok(())
    }

    pub fn summary(&self) -> VersionManifestSummary {
        VersionManifestSummary {
            latest_release: self.latest.release.clone(),
            latest_snapshot: self.latest.snapshot.clone(),
            version_count: self.versions.len(),
            versions: self
                .versions
                .iter()
                .map(|entry| VersionManifestSummaryEntry {
                    id: entry.id.clone(),
                    version_type: entry.version_type.clone(),
                    url: entry.url.clone(),
                    sha1: entry.sha1.clone(),
                })
                .collect(),
        }
    }

    pub fn latest_release(&self) -> Option<&VersionManifestEntry> {
        self.versions
            .iter()
            .find(|version| version.id == self.latest.release)
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    const VALID: &str = r#"{
      "latest":{"release":"1.21.11","snapshot":"26w01a"},
      "versions":[
        {"id":"1.21.11","type":"release","url":"https://piston-meta.mojang.com/release.json","time":"2026-01-01T00:00:00+00:00","releaseTime":"2026-01-01T00:00:00+00:00","sha1":"0123456789012345678901234567890123456789"},
        {"id":"26w01a","type":"snapshot","url":"https://piston-meta.mojang.com/snapshot.json","time":"2026-01-02T00:00:00+00:00","releaseTime":"2026-01-02T00:00:00+00:00","sha1":"abcdefabcdefabcdefabcdefabcdefabcdefabcd"}
      ]
    }"#;

    #[test]
    fn parses_latest_release_and_snapshot() {
        let manifest = VersionManifest::parse(VALID).expect("valid manifest");
        assert_eq!(manifest.latest_release().unwrap().id, "1.21.11");
        assert_eq!(manifest.summary().version_count, 2);
    }

    #[test]
    fn rejects_http_manifest_urls() {
        let json = VALID.replace("https://", "http://");
        assert!(VersionManifest::parse(&json).is_err());
    }

    #[test]
    fn rejects_duplicate_version_ids() {
        let json = VALID.replace(
            r#"{"id":"26w01a","type":"snapshot""#,
            r#"{"id":"1.21.11","type":"snapshot""#,
        );
        assert!(VersionManifest::parse(&json).is_err());
    }

    #[test]
    fn rejects_bad_hashes() {
        let json = VALID.replace("0123456789012345678901234567890123456789", "not-a-hash");
        assert!(VersionManifest::parse(&json).is_err());
    }
}
