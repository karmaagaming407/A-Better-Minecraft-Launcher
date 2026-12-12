//! Safe download plan models. Transport and file writes are provided by the
//! platform layer; Rust validates the remote metadata and destination paths.

use std::collections::HashSet;

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct DownloadArtifact {
    pub id: String,
    pub url: String,
    pub relative_path: String,
    pub expected_size: u64,
    pub sha1: String,
}

impl DownloadArtifact {
    pub fn validate(&self) -> Result<(), String> {
        if self.id.trim().is_empty() || self.id.len() > 160 {
            return Err("Download artifact ID must contain 1 to 160 characters".into());
        }
        if !self.url.starts_with("https://")
            || self.url.len() > 2048
            || self.url.contains('@')
            || self.url.chars().any(char::is_whitespace)
        {
            return Err("Download URL must be a safe HTTPS URL".into());
        }
        if !is_safe_relative_path(&self.relative_path) {
            return Err("Download destination must be a safe relative path".into());
        }
        if self.sha1.len() != 40
            || !self.sha1.chars().all(|character| character.is_ascii_hexdigit())
        {
            return Err("Download artifact has an invalid SHA-1 value".into());
        }
        if self.expected_size == 0 {
            return Err("Download artifact size must be greater than zero".into());
        }
        Ok(())
    }
}

pub fn is_safe_relative_path(value: &str) -> bool {
    if value.is_empty()
        || value.len() > 1024
        || value.starts_with('/')
        || value.starts_with('\\')
        || value.contains('\\')
        || value.contains(':')
        || value.contains('\0')
    {
        return false;
    }

    let components: Vec<&str> = value.split('/').collect();
    !components.is_empty()
        && components.iter().all(|component| {
            !component.is_empty()
                && *component != "."
                && *component != ".."
                && !component.chars().any(char::is_control)
        })
}

#[derive(Debug, Default)]
pub struct DownloadPlan {
    artifacts: Vec<DownloadArtifact>,
    ids: HashSet<String>,
    paths: HashSet<String>,
    total_bytes: u64,
}

impl DownloadPlan {
    pub fn add(&mut self, artifact: DownloadArtifact) -> Result<(), String> {
        artifact.validate()?;
        if !self.ids.insert(artifact.id.clone()) {
            return Err(format!("Duplicate download ID '{}'", artifact.id));
        }
        if !self.paths.insert(artifact.relative_path.clone()) {
            self.ids.remove(&artifact.id);
            return Err(format!(
                "Multiple downloads target '{}'",
                artifact.relative_path
            ));
        }
        let next_total = match self.total_bytes.checked_add(artifact.expected_size) {
            Some(total) => total,
            None => {
                self.ids.remove(&artifact.id);
                self.paths.remove(&artifact.relative_path);
                return Err("Download plan size overflow".into());
            }
        };
        self.total_bytes = next_total;
        self.artifacts.push(artifact);
        Ok(())
    }

    pub fn artifacts(&self) -> &[DownloadArtifact] {
        &self.artifacts
    }

    pub fn total_bytes(&self) -> u64 {
        self.total_bytes
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn artifact(id: &str, path: &str) -> DownloadArtifact {
        DownloadArtifact {
            id: id.into(),
            url: "https://launcher.mojang.com/file".into(),
            relative_path: path.into(),
            expected_size: 1024,
            sha1: "0123456789012345678901234567890123456789".into(),
        }
    }

    #[test]
    fn blocks_path_traversal() {
        for path in ["../secret", "assets/../../secret", "/absolute", "C:/file", "a\\b"] {
            assert!(!is_safe_relative_path(path), "accepted unsafe path: {path}");
        }
    }

    #[test]
    fn accepts_normal_relative_paths() {
        assert!(is_safe_relative_path("libraries/example/library.jar"));
    }

    #[test]
    fn plan_tracks_total_download_size() {
        let mut plan = DownloadPlan::default();
        plan.add(artifact("a", "libraries/a.jar")).unwrap();
        plan.add(artifact("b", "libraries/b.jar")).unwrap();
        assert_eq!(plan.total_bytes(), 2048);
        assert_eq!(plan.artifacts().len(), 2);
    }

    #[test]
    fn plan_rejects_duplicate_destination() {
        let mut plan = DownloadPlan::default();
        plan.add(artifact("a", "libraries/a.jar")).unwrap();
        assert!(plan.add(artifact("b", "libraries/a.jar")).is_err());
    }
}
