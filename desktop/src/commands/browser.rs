use crate::models::browser::*;

#[tauri::command]
pub async fn navigate(url: String) -> Result<(), String> {
    // TODO: Implementar navegación
    Ok(())
}

#[tauri::command]
pub async fn screenshot() -> Result<Vec<u8>, String> {
    // TODO: Implementar captura de screenshot
    Ok(vec![])
}
