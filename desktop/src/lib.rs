pub mod commands;
pub mod models;
pub mod services;

use tauri::Manager;

#[cfg_attr(mobile, tauri::mobile_entry_point)]
pub fn run() {
    tauri::Builder::default()
        .plugin(tauri_plugin_opener::init())
        .setup(|app| {
            #[cfg(debug_assertions)]
            {
                let window = app.get_webview_window("main").unwrap();
                window.open_devtools();
            }
            Ok(())
        })
        .invoke_handler(tauri::generate_handler![
            commands::ai::chat_completion,
            commands::ai::list_providers,
            commands::matrix::connect,
            commands::matrix::send_message,
            commands::matrix::list_rooms,
            commands::email::send_email,
            commands::email::list_messages,
            commands::calendar::list_events,
            commands::calendar::create_event,
            commands::contacts::search,
            commands::health::get_today_data,
            commands::browser::navigate,
            commands::browser::screenshot,
            commands::mcp::list_tools,
            commands::mcp::call_tool,
        ])
        .run(tauri::generate_context!())
        .expect("error while running tauri application");
}
