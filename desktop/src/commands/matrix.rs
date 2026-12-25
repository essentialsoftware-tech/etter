use crate::models::matrix::*;

#[tauri::command]
pub async fn connect(connection: MatrixConnection) -> Result<String, String> {
    // TODO: Implementar conexión a Matrix
    Ok("connected".to_string())
}

#[tauri::command]
pub async fn send_message(room_id: String, body: String) -> Result<String, String> {
    // TODO: Implementar envío de mensaje
    Ok("sent".to_string())
}

#[tauri::command]
pub async fn list_rooms() -> Result<Vec<MatrixRoom>, String> {
    // TODO: Implementar listado de salas
    Ok(vec![])
}
