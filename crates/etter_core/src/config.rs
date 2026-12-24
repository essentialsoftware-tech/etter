use serde::{Deserialize, Serialize};
use std::collections::BTreeMap;
use std::path::Path;

use crate::{EtterError, Result};

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct McpServerConfig {
    pub name: String,
    pub command: String,
    #[serde(default)]
    pub args: Vec<String>,
    #[serde(default)]
    pub env: BTreeMap<String, String>,
    #[serde(default = "default_enabled")]
    pub enabled: bool,
}

fn default_enabled() -> bool {
    true
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct AppConfig {
    #[serde(default = "default_model_url")]
    pub model_url: String,
    #[serde(default = "default_model")]
    pub model: String,
    #[serde(default)]
    pub servers: Vec<McpServerConfig>,
}

fn default_model_url() -> String {
    "http://127.0.0.1:11434".to_string()
}

pub const DEFAULT_MODEL: &str = "qwen2.5:1.5b";

fn default_model() -> String {
    DEFAULT_MODEL.to_string()
}

impl Default for AppConfig {
    fn default() -> Self {
        Self {
            model_url: default_model_url(),
            model: default_model(),
            servers: Vec::new(),
        }
    }
}

impl AppConfig {
    pub fn load(path: impl AsRef<Path>) -> Result<Self> {
        let path = path.as_ref();
        if !path.exists() {
            return Ok(Self::default());
        }
        let data = std::fs::read_to_string(path)?;
        let config: Self = serde_json::from_str(&data)?;
        config.validate()?;
        Ok(config)
    }

    pub fn validate(&self) -> Result<()> {
        if !self.model_url.starts_with("http://127.0.0.1:")
            && !self.model_url.starts_with("http://localhost:")
        {
            return Err(EtterError::new(
                "El modelo local solo admite URLs HTTP en 127.0.0.1 o localhost",
            ));
        }
        if !self.model.to_ascii_lowercase().contains("qwen") {
            return Err(EtterError::new(
                "El modelo local debe ser de la familia Qwen",
            ));
        }
        let mut names = std::collections::BTreeSet::new();
        for server in &self.servers {
            if server.command.is_empty() {
                return Err(EtterError::new(format!(
                    "El servidor MCP '{}' no tiene comando",
                    server.name
                )));
            }
            if !names.insert(&server.name) {
                return Err(EtterError::new(format!(
                    "Nombre de servidor MCP duplicado: {}",
                    server.name
                )));
            }
        }
        Ok(())
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn rejects_remote_model_urls() {
        let config = AppConfig {
            model_url: "https://example.com".into(),
            ..AppConfig::default()
        };
        assert!(config.validate().is_err());
    }

    #[test]
    fn accepts_loopback_model_urls() {
        let config = AppConfig::default();
        assert!(config.validate().is_ok());
        assert_eq!(config.model, DEFAULT_MODEL);
    }

    #[test]
    fn rejects_non_qwen_models() {
        let config = AppConfig {
            model: "llama3.2:1b".into(),
            ..AppConfig::default()
        };
        assert!(config.validate().is_err());
    }
}
