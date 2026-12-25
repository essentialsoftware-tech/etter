use crate::models::mcp::*;
use serde_json::Value;

#[tauri::command]
pub async fn list_tools(server_id: String) -> Result<Vec<McpTool>, String> {
    // TODO: Implementar listado de tools MCP
    Ok(vec![])
}

#[tauri::command]
pub async fn call_tool(server_id: String, tool_name: String, arguments: Value) -> Result<Value, String> {
    // TODO: Implementar llamada a tool MCP
    Ok(Value::Null)
}
