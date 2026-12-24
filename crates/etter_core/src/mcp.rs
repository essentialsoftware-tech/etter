use std::collections::HashMap;
use std::io::{BufRead, BufReader, BufWriter, Write};
use std::process::{Child, ChildStdin, Command, Stdio};
use std::sync::mpsc::{channel, Receiver, Sender};
use std::sync::{Arc, Mutex};
use std::time::Duration;

use serde::{Deserialize, Serialize};
use serde_json::{json, Value};

use crate::config::McpServerConfig;
use crate::{EtterError, Result};

pub const MCP_PROTOCOL_VERSION: &str = "2025-03-26";

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct Tool {
    pub name: String,
    #[serde(default)]
    pub description: String,
    #[serde(rename = "inputSchema", default = "empty_schema")]
    pub input_schema: Value,
}

fn empty_schema() -> Value {
    json!({"type": "object", "properties": {}})
}

pub trait McpClient: Send {
    fn list_tools(&mut self) -> Result<Vec<Tool>>;
    fn call_tool(&mut self, name: &str, arguments: Value) -> Result<Value>;
}

pub struct StdioMcpClient {
    child: Child,
    writer: BufWriter<ChildStdin>,
    pending: Arc<Mutex<HashMap<u64, Sender<Result<Value>>>>>,
    next_id: u64,
}

impl StdioMcpClient {
    pub fn spawn(config: &McpServerConfig) -> Result<Self> {
        let mut command = Command::new(&config.command);
        command
            .args(&config.args)
            .envs(&config.env)
            .stdin(Stdio::piped())
            .stdout(Stdio::piped())
            .stderr(Stdio::inherit());
        let mut child = command.spawn().map_err(|error| {
            EtterError::new(format!(
                "No se pudo iniciar el servidor MCP '{}': {error}",
                config.name
            ))
        })?;
        let stdin = child
            .stdin
            .take()
            .ok_or_else(|| EtterError::new("El servidor MCP no expuso stdin"))?;
        let stdout = child
            .stdout
            .take()
            .ok_or_else(|| EtterError::new("El servidor MCP no expuso stdout"))?;
        let pending: Arc<Mutex<HashMap<u64, Sender<Result<Value>>>>> =
            Arc::new(Mutex::new(HashMap::new()));
        let reader_pending = Arc::clone(&pending);
        std::thread::spawn(move || read_responses(stdout, reader_pending));
        let mut client = Self {
            child,
            writer: BufWriter::new(stdin),
            pending,
            next_id: 1,
        };
        client.initialize()?;
        Ok(client)
    }

    fn initialize(&mut self) -> Result<()> {
        self.request(
            "initialize",
            json!({
                "protocolVersion": MCP_PROTOCOL_VERSION,
                "capabilities": {"tools": {}},
                "clientInfo": {"name": "etter", "version": env!("CARGO_PKG_VERSION")}
            }),
        )?;
        self.notify("notifications/initialized", json!({}))?;
        Ok(())
    }

    fn notify(&mut self, method: &str, params: Value) -> Result<()> {
        let message = json!({"jsonrpc": "2.0", "method": method, "params": params});
        self.write_message(&message)
    }

    fn write_message(&mut self, message: &Value) -> Result<()> {
        serde_json::to_writer(&mut self.writer, message)?;
        self.writer.write_all(b"\n")?;
        self.writer.flush()?;
        Ok(())
    }

    fn request(&mut self, method: &str, params: Value) -> Result<Value> {
        let id = self.next_id;
        self.next_id += 1;
        let (sender, receiver) = channel();
        self.pending
            .lock()
            .map_err(|_| EtterError::new("El registro MCP está bloqueado"))?
            .insert(id, sender);
        let message = json!({
            "jsonrpc": "2.0",
            "id": id,
            "method": method,
            "params": params
        });
        if let Err(error) = self.write_message(&message) {
            self.pending
                .lock()
                .map_err(|_| EtterError::new("El registro MCP está bloqueado"))?
                .remove(&id);
            return Err(error);
        }
        wait_response(receiver)
    }
}

impl McpClient for StdioMcpClient {
    fn list_tools(&mut self) -> Result<Vec<Tool>> {
        let result = self.request("tools/list", json!({}))?;
        let tools = result.get("tools").cloned().unwrap_or_else(|| json!([]));
        Ok(serde_json::from_value(tools)?)
    }

    fn call_tool(&mut self, name: &str, arguments: Value) -> Result<Value> {
        self.request("tools/call", json!({"name": name, "arguments": arguments}))
    }
}

impl Drop for StdioMcpClient {
    fn drop(&mut self) {
        let _ = self.child.kill();
        let _ = self.child.wait();
    }
}

fn read_responses(
    stdout: std::process::ChildStdout,
    pending: Arc<Mutex<HashMap<u64, Sender<Result<Value>>>>>,
) {
    let mut reader = BufReader::new(stdout);
    let mut line = String::new();
    loop {
        line.clear();
        match reader.read_line(&mut line) {
            Ok(0) | Err(_) => break,
            Ok(_) => {}
        }
        let Ok(message) = serde_json::from_str::<Value>(&line) else {
            continue;
        };
        let Some(id) = message.get("id").and_then(Value::as_u64) else {
            continue;
        };
        let sender = pending
            .lock()
            .ok()
            .and_then(|mut pending| pending.remove(&id));
        let Some(sender) = sender else {
            continue;
        };
        let response = match message.get("error") {
            Some(error) => Err(EtterError::new(error.to_string())),
            None => Ok(message.get("result").cloned().unwrap_or(Value::Null)),
        };
        let _ = sender.send(response);
    }
}

fn wait_response(receiver: Receiver<Result<Value>>) -> Result<Value> {
    receiver
        .recv_timeout(Duration::from_secs(45))
        .map_err(|_| EtterError::new("El servidor MCP no respondió a tiempo"))?
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn deserializes_standard_tool_schema() {
        let tool: Tool = serde_json::from_value(json!({
            "name": "matrix_send",
            "description": "Send a Matrix message",
            "inputSchema": {"type": "object", "properties": {"body": {"type": "string"}}}
        }))
        .unwrap();
        assert_eq!(tool.name, "matrix_send");
        assert_eq!(tool.input_schema["properties"]["body"]["type"], "string");
    }

    #[test]
    fn speaks_mcp_over_stdio() {
        let script = r#"
while IFS= read -r line; do
  case "$line" in
    *'"initialize"'*) printf '%s\n' '{"jsonrpc":"2.0","id":1,"result":{"protocolVersion":"2025-03-26","capabilities":{"tools":{}},"serverInfo":{"name":"mock","version":"1"}}}' ;;
    *'"tools/list"'*) printf '%s\n' '{"jsonrpc":"2.0","id":2,"result":{"tools":[{"name":"matrix_send","description":"Send","inputSchema":{"type":"object"}}]}}' ;;
    *'"tools/call"'*) printf '%s\n' '{"jsonrpc":"2.0","id":3,"result":{"content":[{"type":"text","text":"sent"}]}}' ;;
  esac
done
"#;
        let config = McpServerConfig {
            name: "mock".into(),
            command: "sh".into(),
            args: vec!["-c".into(), script.into()],
            env: Default::default(),
            enabled: true,
        };
        let mut client = StdioMcpClient::spawn(&config).unwrap();
        let tools = client.list_tools().unwrap();
        assert_eq!(tools.len(), 1);
        let result = client
            .call_tool("matrix_send", json!({"body": "hola"}))
            .unwrap();
        assert_eq!(result["content"][0]["text"], "sent");
    }
}
