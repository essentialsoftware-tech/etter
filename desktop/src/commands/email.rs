use crate::models::email::*;

#[tauri::command]
pub async fn send_email(request: SendEmailRequest) -> Result<String, String> {
    // TODO: Implementar envío de email via SMTP
    Ok("sent".to_string())
}

#[tauri::command]
pub async fn list_messages(account_id: String, limit: u32) -> Result<Vec<EmailMessage>, String> {
    // TODO: Implementar fetch de messages via IMAP
    Ok(vec![])
}
