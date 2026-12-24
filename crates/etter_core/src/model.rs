use serde::{Deserialize, Serialize};
use serde_json::{json, Value};

use crate::http::post_json;
use crate::mcp::Tool;
use crate::{EtterError, Result};

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct ChatMessage {
    pub role: String,
    pub content: String,
    #[serde(default, skip_serializing_if = "Vec::is_empty")]
    pub tool_calls: Vec<Value>,
    #[serde(default, skip_serializing_if = "Option::is_none")]
    pub tool_call_id: Option<String>,
}

impl ChatMessage {
    pub fn new(role: impl Into<String>, content: impl Into<String>) -> Self {
        Self {
            role: role.into(),
            content: content.into(),
            tool_calls: Vec::new(),
            tool_call_id: None,
        }
    }

    pub fn tool_result(call_id: impl Into<String>, content: impl Into<String>) -> Self {
        Self {
            role: "tool".into(),
            content: content.into(),
            tool_calls: Vec::new(),
            tool_call_id: Some(call_id.into()),
        }
    }
}

#[derive(Debug, Clone)]
pub struct ToolCall {
    pub id: String,
    pub name: String,
    pub arguments: Value,
}

#[derive(Debug, Clone)]
pub struct ChatResponse {
    pub content: String,
    pub tool_calls: Vec<ToolCall>,
}

pub trait LocalModel: Send {
    fn chat(
        &mut self,
        model: &str,
        messages: &[ChatMessage],
        tools: &[Tool],
    ) -> Result<ChatResponse>;
}

pub struct Ollama {
    base_url: String,
}

impl Ollama {
    pub fn new(base_url: impl Into<String>) -> Self {
        Self {
            base_url: base_url.into(),
        }
    }
}

impl LocalModel for Ollama {
    fn chat(
        &mut self,
        model: &str,
        messages: &[ChatMessage],
        tools: &[Tool],
    ) -> Result<ChatResponse> {
        let tools: Vec<Value> = tools
            .iter()
            .map(|tool| {
                json!({
                    "type": "function",
                    "function": {
                        "name": tool.name,
                        "description": tool.description,
                        "parameters": tool.input_schema
                    }
                })
            })
            .collect();
        let request = json!({
            "model": model,
            "messages": messages,
            "tools": tools,
            "stream": false
        });
        let url = format!("{}/api/chat", self.base_url.trim_end_matches('/'));
        let response = post_json(&url, &request)?;
        parse_chat_response(&response)
    }
}

fn parse_chat_response(response: &Value) -> Result<ChatResponse> {
    let message = response
        .get("message")
        .ok_or_else(|| EtterError::new("Ollama no devolvió un mensaje"))?;
    let content = message
        .get("content")
        .and_then(Value::as_str)
        .unwrap_or_default()
        .to_string();
    let mut tool_calls = Vec::new();
    if let Some(calls) = message.get("tool_calls").and_then(Value::as_array) {
        for (index, call) in calls.iter().enumerate() {
            let function = call.get("function").unwrap_or(call);
            let name = function
                .get("name")
                .and_then(Value::as_str)
                .ok_or_else(|| EtterError::new("La llamada local no tiene nombre de herramienta"))?
                .to_string();
            let arguments = match function.get("arguments") {
                Some(Value::String(arguments)) => serde_json::from_str(arguments)?,
                Some(arguments) => arguments.clone(),
                None => json!({}),
            };
            let id = call
                .get("id")
                .and_then(Value::as_str)
                .map(str::to_string)
                .unwrap_or_else(|| format!("call_{index}"));
            tool_calls.push(ToolCall {
                id,
                name,
                arguments,
            });
        }
    }
    Ok(ChatResponse {
        content,
        tool_calls,
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn parses_ollama_tool_calls() {
        let response = json!({
            "message": {
                "role": "assistant",
                "content": "",
                "tool_calls": [{"function": {"name": "matrix_send", "arguments": {"body": "hola"}}}]
            }
        });
        let parsed = parse_chat_response(&response).unwrap();
        assert_eq!(parsed.tool_calls[0].name, "matrix_send");
        assert_eq!(parsed.tool_calls[0].arguments["body"], "hola");
    }

    #[test]
    fn parses_string_arguments() {
        let response = json!({
            "message": {"tool_calls": [{"function": {"name": "browser_open", "arguments": "{\"url\":\"https://example.com\"}"}}]}
        });
        let parsed = parse_chat_response(&response).unwrap();
        assert_eq!(parsed.tool_calls[0].arguments["url"], "https://example.com");
    }
}
