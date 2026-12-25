use crate::models::contacts::*;

#[tauri::command]
pub async fn search(query: String) -> Result<Vec<Contact>, String> {
    // TODO: Implementar búsqueda de contactos
    Ok(vec![])
}
