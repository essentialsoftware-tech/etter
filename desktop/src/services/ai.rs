use crate::models::ai::*;
use reqwest::Client;
use std::collections::HashMap;

pub struct AiService {
    client: Client,
}

impl AiService {
    pub fn new() -> Self {
        Self {
            client: Client::new(),
        }
    }

    pub async fn complete(&self, request: &ChatRequest) -> Result<ChatResponse, String> {
        match request.provider.as_str() {
            "openai" => self.openai_complete(request).await,
            "anthropic" => self.anthropic_complete(request).await,
            "gemini" => self.gemini_complete(request).await,
            "ollama" | "lmstudio" | "localai" => self.openai_compatible_complete(request).await,
            _ => Err(format!("Unsupported provider: {}", request.provider)),
        }
    }

    async fn openai_complete(&self, request: &ChatRequest) -> Result<ChatResponse, String> {
        let base_url = request.base_url.as_deref().unwrap_or("https://api.openai.com/v1");
        let url = format!("{}/chat/completions", base_url.trim_end_matches('/'));

        let api_key = request.api_key.as_deref().ok_or("API key required")?;

        let body = serde_json::json!({
            "model": request.model,
            "messages": request.messages.iter().map(|m| serde_json::json!({
                "role": m.role,
                "content": m.content
            })).collect::<Vec<_>>(),
            "temperature": request.temperature.unwrap_or(0.6),
            "max_tokens": request.max_tokens.unwrap_or(300),
        });

        let response = self.client
            .post(&url)
            .header("Authorization", format!("Bearer {}", api_key))
            .header("Content-Type", "application/json")
            .json(&body)
            .send()
            .await
            .map_err(|e| e.to_string())?;

        let json: serde_json::Value = response.json().await.map_err(|e| e.to_string())?;

        let content = json["choices"][0]["message"]["content"]
            .as_str()
            .ok_or("Invalid response")?
            .to_string();

        Ok(ChatResponse {
            content,
            provider: request.provider.clone(),
            model: request.model.clone(),
        })
    }

    async fn anthropic_complete(&self, request: &ChatRequest) -> Result<ChatResponse, String> {
        let base_url = request.base_url.as_deref().unwrap_or("https://api.anthropic.com/v1");
        let url = format!("{}/messages", base_url.trim_end_matches('/'));

        let api_key = request.api_key.as_deref().ok_or("API key required")?;

        // Convert messages to Anthropic format
        let mut system = String::new();
        let mut messages = Vec::new();
        for msg in &request.messages {
            if msg.role == "system" {
                system = msg.content.clone();
            } else {
                messages.push(serde_json::json!({
                    "role": if msg.role == "user" { "user" } else { "assistant" },
                    "content": msg.content
                }));
            }
        }

        let mut body = serde_json::json!({
            "model": request.model,
            "messages": messages,
            "max_tokens": request.max_tokens.unwrap_or(300),
        });
        if !system.is_empty() {
            body["system"] = serde_json::json!(system);
        }

        let response = self.client
            .post(&url)
            .header("x-api-key", api_key)
            .header("anthropic-version", "2023-06-01")
            .header("Content-Type", "application/json")
            .json(&body)
            .send()
            .await
            .map_err(|e| e.to_string())?;

        let json: serde_json::Value = response.json().await.map_err(|e| e.to_string())?;

        let content = json["content"][0]["text"]
            .as_str()
            .ok_or("Invalid response")?
            .to_string();

        Ok(ChatResponse {
            content,
            provider: request.provider.clone(),
            model: request.model.clone(),
        })
    }

    async fn gemini_complete(&self, request: &ChatRequest) -> Result<ChatResponse, String> {
        let api_key = request.api_key.as_deref().ok_or("API key required")?;
        let url = format!(
            "https://generativelanguage.googleapis.com/v1beta/models/{}:generateContent",
            request.model
        );

        // Convert messages to Gemini format
        let contents: Vec<_> = request.messages.iter().map(|m| {
            serde_json::json!({
                "parts": [{"text": m.content}],
                "role": if m.role == "user" { "user" } else { "model" }
            })
        }).collect();

        let mut body = serde_json::json!({
            "contents": contents,
        });

        // Extract system instruction
        if let Some(system_msg) = request.messages.iter().find(|m| m.role == "system") {
            body["systemInstruction"] = serde_json::json!({
                "parts": [{"text": system_msg.content}]
            });
        }

        let response = self.client
            .post(&url)
            .header("x-goog-api-key", api_key)
            .header("Content-Type", "application/json")
            .json(&body)
            .send()
            .await
            .map_err(|e| e.to_string())?;

        let json: serde_json::Value = response.json().await.map_err(|e| e.to_string())?;

        let content = json["candidates"][0]["content"]["parts"][0]["text"]
            .as_str()
            .ok_or("Invalid response")?
            .to_string();

        Ok(ChatResponse {
            content,
            provider: request.provider.clone(),
            model: request.model.clone(),
        })
    }

    async fn openai_compatible_complete(&self, request: &ChatRequest) -> Result<ChatResponse, String> {
        // Same as OpenAI but no auth required for local providers
        let base_url = request.base_url.as_deref().ok_or("Base URL required")?;
        let url = format!("{}/chat/completions", base_url.trim_end_matches('/'));

        let body = serde_json::json!({
            "model": request.model,
            "messages": request.messages.iter().map(|m| serde_json::json!({
                "role": m.role,
                "content": m.content
            })).collect::<Vec<_>>(),
            "temperature": request.temperature.unwrap_or(0.6),
            "max_tokens": request.max_tokens.unwrap_or(300),
        });

        let mut req = self.client
            .post(&url)
            .header("Content-Type", "application/json")
            .json(&body);

        if let Some(api_key) = &request.api_key {
            req = req.header("Authorization", format!("Bearer {}", api_key));
        }

        let response = req.send().await.map_err(|e| e.to_string())?;
        let json: serde_json::Value = response.json().await.map_err(|e| e.to_string())?;

        let content = json["choices"][0]["message"]["content"]
            .as_str()
            .ok_or("Invalid response")?
            .to_string();

        Ok(ChatResponse {
            content,
            provider: request.provider.clone(),
            model: request.model.clone(),
        })
    }
}
