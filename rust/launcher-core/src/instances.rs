//! In-memory instance catalogue with strict ID uniqueness and path-safe IDs.

use crate::{GameEdition, VersionId};

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct InstanceDescriptor {
    pub id: String,
    pub display_name: String,
    pub edition: GameEdition,
    pub version: VersionId,
}

impl InstanceDescriptor {
    pub fn validate(&self) -> Result<(), &'static str> {
        if self.id.is_empty() || self.id.len() > 80 {
            return Err("Instance ID must contain 1 to 80 characters");
        }
        if self.display_name.trim().is_empty() || self.display_name.len() > 80 {
            return Err("Instance name must contain 1 to 80 characters");
        }
        if self.id.contains('/') || self.id.contains('\\') || self.id == "." || self.id == ".." {
            return Err("Instance ID must not contain path separators");
        }
        if self.id.chars().any(char::is_control) {
            return Err("Instance ID contains control characters");
        }
        Ok(())
    }
}

#[derive(Debug, Default)]
pub struct InstanceCatalog {
    instances: Vec<InstanceDescriptor>,
}

impl InstanceCatalog {
    pub fn add(&mut self, instance: InstanceDescriptor) -> Result<(), String> {
        instance.validate().map_err(str::to_owned)?;
        if self.instances.iter().any(|existing| existing.id == instance.id) {
            return Err(format!("Instance '{}' already exists", instance.id));
        }
        self.instances.push(instance);
        Ok(())
    }

    pub fn remove(&mut self, id: &str) -> bool {
        let old_len = self.instances.len();
        self.instances.retain(|instance| instance.id != id);
        old_len != self.instances.len()
    }

    pub fn get(&self, id: &str) -> Option<&InstanceDescriptor> {
        self.instances.iter().find(|instance| instance.id == id)
    }

    pub fn all(&self) -> &[InstanceDescriptor] {
        &self.instances
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn sample(id: &str) -> InstanceDescriptor {
        InstanceDescriptor {
            id: id.into(),
            display_name: "Survival".into(),
            edition: GameEdition::Java,
            version: VersionId::parse("1.21.11").unwrap(),
        }
    }

    #[test]
    fn catalog_adds_and_finds_instance() {
        let mut catalog = InstanceCatalog::default();
        catalog.add(sample("survival")).unwrap();
        assert_eq!(catalog.get("survival").unwrap().display_name, "Survival");
    }

    #[test]
    fn catalog_rejects_duplicate_id() {
        let mut catalog = InstanceCatalog::default();
        catalog.add(sample("survival")).unwrap();
        assert!(catalog.add(sample("survival")).is_err());
    }

    #[test]
    fn catalog_removes_instance() {
        let mut catalog = InstanceCatalog::default();
        catalog.add(sample("survival")).unwrap();
        assert!(catalog.remove("survival"));
        assert!(catalog.get("survival").is_none());
    }
}
