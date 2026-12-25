use crate::models::ai::*;
use tauri::State;

#[tauri::command]
pub async fn chat_completion(request: ChatRequest) -> Result<ChatResponse, String> {
    // TODO: Implementar llamada a API de IA
    // Soportará OpenAI, Anthropic, Gemini, Ollama, LM Studio, etc.
    Ok(ChatResponse {
        content: "Hello from Overcast Desktop AI".to_string(),
        provider: request.provider,
        model: request.model,
    })
}

#[tauri::command]
pub async fn list_providers() -> Result<Vec<AiProvider>, String> {
    Ok(vec![
        AiProvider {
            id: "openai".to_string(),
            display_name: "OpenAI".to_string(),
            default_model: "gpt-4o-mini".to_string(),
            default_base_url: Some("https://api.openai.com/v1".to_string()),
            requires_api_key: true,
            is_local: false,
        },
        AiProvider {
            id: "anthropic".to_string(),
            display_name: "Anthropic".to_string(),
            default_model: "claude-3-5-haiku-latest".to_string(),
            default_base_url: Some("https://api.anthropic.com/v1".to_string()),
            requires_api_key: true,
            is_local: false,
        },
        AiProvider {
            id: "gemini".to_string(),
            display_name: "Gemini".to_string(),
            default_model: "gemini-3.5-flash-lite".to_string(),
            default_base_url: None,
            requires_api_key: true,
            is_local: false,
        },
        AiProvider {
            id: "ollama".to_string(),
            display_name: "Ollama (Local)".to_string(),
            default_model: "llama3.2".to_string(),
            default_base_url: Some("http://localhost:11434/v1".to_string()),
            requires_api_key: false,
            is_local: true,
        },
        AiProvider {
            id: "lmstudio".to_string(),
            display_name: "LM Studio (Local)".to_string(),
            default_model: "local-model".to_string(),
            default_base_url: Some("http://localhost:1234/v1".to_string()),
            requires_api_key: false,
            is_local: true,
        },
    ])
}
