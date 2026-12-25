use crate::models::calendar::*;
use chrono::NaiveDateTime;

#[tauri::command]
pub async fn list_events(
    calendar_id: Option<String>,
    start: Option<NaiveDateTime>,
    end: Option<NaiveDateTime>,
) -> Result<Vec<CalendarEvent>, String> {
    // TODO: Implementar fetch de eventos
    Ok(vec![])
}

#[tauri::command]
pub async fn create_event(request: CreateEventRequest) -> Result<String, String> {
    // TODO: Implementar creación de evento
    Ok("event_id".to_string())
}
