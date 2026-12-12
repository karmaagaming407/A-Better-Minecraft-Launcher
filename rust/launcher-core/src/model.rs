//! Core data models and validation rules shared by launcher subsystems.

use std::fmt;

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum GameEdition {
    Java,
    Bedrock,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct VersionId(String);

impl VersionId {
    pub fn parse(value: &str) -> Result<Self, &'static str> {
        let value = value.trim();
        if value.is_empty() || value.len() > 96 {
            return Err("Version identifier must contain 1 to 96 characters");
        }
        if !value
            .chars()
            .all(|character| character.is_ascii_alphanumeric() || ".-_+".contains(character))
        {
            return Err("Version identifier contains unsupported characters");
        }
        Ok(Self(value.to_owned()))
    }

    pub fn as_str(&self) -> &str {
        &self.0
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct MemoryBudget {
    pub requested_mib: u32,
    pub available_mib: u32,
}

impl MemoryBudget {
    pub fn fraction_of_available(&self) -> f32 {
        if self.available_mib == 0 {
            0.0
        } else {
            self.requested_mib as f32 / self.available_mib as f32
        }
    }
}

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
        Ok(())
    }
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct ValidationError(pub String);

impl fmt::Display for ValidationError {
    fn fmt(&self, formatter: &mut fmt::Formatter<'_>) -> fmt::Result {
        formatter.write_str(&self.0)
    }
}

pub fn validate_memory_budget(
    requested_mib: u32,
    available_mib: u32,
) -> Result<MemoryBudget, ValidationError> {
    if requested_mib < 512 {
        return Err(ValidationError("At least 512 MiB must be allocated".into()));
    }
    if available_mib < 512 {
        return Err(ValidationError("The device reports less than 512 MiB available".into()));
    }
    if requested_mib > available_mib {
        return Err(ValidationError(
            "Requested memory exceeds the available memory budget".into(),
        ));
    }
    if requested_mib as f32 / available_mib as f32 > 0.85 {
        return Err(ValidationError(
            "Keep at least 15% of available memory for Android and background services".into(),
        ));
    }

    Ok(MemoryBudget {
        requested_mib,
        available_mib,
    })
}
