//! Safe launch-plan validation. This creates argument vectors, never shell strings.

use crate::{validate_memory_budget, MemoryBudget};

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct JavaLaunchRequest {
    pub min_memory_mib: u32,
    pub max_memory_mib: u32,
    pub available_memory_mib: u32,
    pub game_directory: String,
    pub library_directory: String,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct JavaLaunchPlan {
    pub memory: MemoryBudget,
    pub jvm_arguments: Vec<String>,
}

impl JavaLaunchRequest {
    pub fn build_plan(&self) -> Result<JavaLaunchPlan, String> {
        if self.min_memory_mib < 256 {
            return Err("Minimum heap must be at least 256 MiB".into());
        }
        if self.max_memory_mib < self.min_memory_mib {
            return Err("Maximum heap must not be smaller than minimum heap".into());
        }
        if self.game_directory.trim().is_empty()
            || self.library_directory.trim().is_empty()
            || self.game_directory.contains('\0')
            || self.library_directory.contains('\0')
        {
            return Err("Game and library directories must be valid paths".into());
        }

        let memory = validate_memory_budget(self.max_memory_mib, self.available_memory_mib)
            .map_err(|error| error.to_string())?;
        let arguments = vec![
            format!("-Xms{}M", self.min_memory_mib),
            format!("-Xmx{}M", self.max_memory_mib),
            "-Dfile.encoding=UTF-8".into(),
            format!("-Djava.library.path={}", self.library_directory),
            format!("-Duser.dir={}", self.game_directory),
        ];

        Ok(JavaLaunchPlan {
            memory,
            jvm_arguments: arguments,
        })
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn builds_separate_jvm_arguments() {
        let request = JavaLaunchRequest {
            min_memory_mib: 512,
            max_memory_mib: 2048,
            available_memory_mib: 4096,
            game_directory: "/data/user/0/game".into(),
            library_directory: "/data/user/0/game/natives".into(),
        };
        let plan = request.build_plan().unwrap();
        assert!(plan.jvm_arguments.contains(&"-Xmx2048M".to_string()));
        assert!(plan.jvm_arguments.contains(&"-Dfile.encoding=UTF-8".to_string()));
    }

    #[test]
    fn rejects_heap_that_consumes_too_much_memory() {
        let request = JavaLaunchRequest {
            min_memory_mib: 512,
            max_memory_mib: 3500,
            available_memory_mib: 4096,
            game_directory: "/game".into(),
            library_directory: "/game/natives".into(),
        };
        assert!(request.build_plan().is_err());
    }
}
