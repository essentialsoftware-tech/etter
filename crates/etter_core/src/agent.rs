use std::collections::HashMap;

use serde_json::{json, Value};

use crate::config::AppConfig;
use crate::mcp::{McpClient, StdioMcpClient, Tool};
use crate::model::{ChatMessage, ChatResponse, LocalModel, Ollama, ToolCall};
use crate::{EtterError, Result};

const MAX_TOOL_ROUNDS: usize = 8;
const SYSTEM_PROMPT: &str = "Eres Etter, un asistente local de tareas diarias. Usa las herramientas MCP disponibles cuando sean necesarias. No inventes acciones: llama a la herramienta y espera su resultado. Responde en el idioma del usuario y sé breve.";

pub struct Agent {
    model: Box<dyn LocalModel>,
    model_name: String,
    clients: Vec<Box<dyn McpClient>>,
    tools: Vec<Tool>,
    owners: HashMap<String, usize>,
}

impl Agent {
    pub fn from_config(config: AppConfig) -> Result<Self> {
        config.validate()?;
        let model = Ollama::new(config.model_url);
        let mut clients: Vec<Box<dyn McpClient>> = Vec::new();
        for server in config.servers.iter().filter(|server| server.enabled) {
            clients.push(Box::new(StdioMcpClient::spawn(server)?));
        }
        Self::with_parts(Box::new(model), config.model, clients)
    }

    fn with_parts(
        model: Box<dyn LocalModel>,
        model_name: String,
        mut clients: Vec<Box<dyn McpClient>>,
    ) -> Result<Self> {
        let mut tools = Vec::new();
        let mut owners = HashMap::new();
        for (index, client) in clients.iter_mut().enumerate() {
            for tool in client.list_tools()? {
                owners.insert(tool.name.clone(), index);
                tools.push(tool);
            }
        }
        Ok(Self {
            model,
            model_name,
            clients,
            tools,
            owners,
        })
    }

    pub fn tools(&self) -> &[Tool] {
        &self.tools
    }

    pub fn chat(&mut self, input: &str) -> Result<String> {
        let mut messages = vec![
            ChatMessage::new("system", SYSTEM_PROMPT),
            ChatMessage::new("user", input),
        ];
        for _ in 0..MAX_TOOL_ROUNDS {
            let response = self.model.chat(&self.model_name, &messages, &self.tools)?;
            if response.tool_calls.is_empty() {
                return Ok(response.content);
            }
            messages.push(assistant_message(&response));
            for call in response.tool_calls {
                let result = self.execute(&call);
                messages.push(ChatMessage::tool_result(call.id, result));
            }
        }
        Err(EtterError::new(
            "El modelo superó el límite de rondas de herramientas",
        ))
    }

    fn execute(&mut self, call: &ToolCall) -> String {
        let Some(index) = self.owners.get(&call.name).copied() else {
            return format!("Error: la herramienta '{}' no está disponible", call.name);
        };
        match self.clients[index].call_tool(&call.name, call.arguments.clone()) {
            Ok(result) => tool_result_text(&result),
            Err(error) => format!("Error de la herramienta '{}': {error}", call.name),
        }
    }
}

fn assistant_message(response: &ChatResponse) -> ChatMessage {
    let calls: Vec<Value> = response
        .tool_calls
        .iter()
        .map(|call| {
            json!({
                "id": call.id,
                "function": {"name": call.name, "arguments": call.arguments}
            })
        })
        .collect();
    ChatMessage {
        role: "assistant".into(),
        content: response.content.clone(),
        tool_calls: calls,
        tool_call_id: None,
    }
}

fn tool_result_text(result: &Value) -> String {
    if let Some(content) = result.get("content").and_then(Value::as_array) {
        let text: Vec<&str> = content
            .iter()
            .filter_map(|item| item.get("text").and_then(Value::as_str))
            .collect();
        if !text.is_empty() {
            return text.join("\n");
        }
    }
    result.to_string()
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::model::ChatResponse;

    struct MockModel {
        calls: usize,
    }

    impl LocalModel for MockModel {
        fn chat(
            &mut self,
            _model: &str,
            _messages: &[ChatMessage],
            _tools: &[Tool],
        ) -> Result<ChatResponse> {
            self.calls += 1;
            if self.calls == 1 {
                Ok(ChatResponse {
                    content: String::new(),
                    tool_calls: vec![ToolCall {
                        id: "1".into(),
                        name: "matrix_send".into(),
                        arguments: json!({"body": "hola"}),
                    }],
                })
            } else {
                Ok(ChatResponse {
                    content: "Mensaje enviado".into(),
                    tool_calls: vec![],
                })
            }
        }
    }

    struct MockClient;

    impl McpClient for MockClient {
        fn list_tools(&mut self) -> Result<Vec<Tool>> {
            Ok(vec![Tool {
                name: "matrix_send".into(),
                description: "Send".into(),
                input_schema: json!({"type": "object"}),
            }])
        }

        fn call_tool(&mut self, _name: &str, _arguments: Value) -> Result<Value> {
            Ok(json!({"content": [{"type": "text", "text": "sent"}]}))
        }
    }

    #[test]
    fn runs_tool_round_trip() {
        let mut agent = Agent::with_parts(
            Box::new(MockModel { calls: 0 }),
            "mock".into(),
            vec![Box::new(MockClient)],
        )
        .unwrap();
        assert_eq!(agent.chat("Envíame un mensaje").unwrap(), "Mensaje enviado");
        assert_eq!(agent.tools().len(), 1);
    }
}
