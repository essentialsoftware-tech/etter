mod agent;
mod config;
mod error;
mod http;
mod mcp;
mod model;

pub use agent::Agent;
pub use config::{AppConfig, McpServerConfig};
pub use error::{EtterError, Result};
pub use mcp::{McpClient, StdioMcpClient, Tool};
pub use model::{ChatMessage, ChatResponse, LocalModel, Ollama, ToolCall};
