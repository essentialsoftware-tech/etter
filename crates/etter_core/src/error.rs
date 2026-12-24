use std::fmt::{Display, Formatter};

#[derive(Debug)]
pub struct EtterError(pub String);

pub type Result<T> = std::result::Result<T, EtterError>;

impl EtterError {
    pub fn new(message: impl Into<String>) -> Self {
        Self(message.into())
    }
}

impl Display for EtterError {
    fn fmt(&self, f: &mut Formatter<'_>) -> std::fmt::Result {
        f.write_str(&self.0)
    }
}

impl std::error::Error for EtterError {}

impl From<std::io::Error> for EtterError {
    fn from(value: std::io::Error) -> Self {
        Self(value.to_string())
    }
}

impl From<serde_json::Error> for EtterError {
    fn from(value: serde_json::Error) -> Self {
        Self(value.to_string())
    }
}
