use crate::models::health::*;

#[tauri::command]
pub async fn get_today_data(data_type: Option<String>) -> Result<Vec<HealthData>, String> {
    // TODO: Implementar fetch de datos de salud
    Ok(vec![])
}
