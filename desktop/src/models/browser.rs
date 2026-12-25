use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct BrowserTab {
    pub id: String,
    pub url: String,
    pub title: String,
    pub is_active: bool,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct BrowserState {
    pub current_url: String,
    pub can_go_back: bool,
    pub can_go_forward: bool,
    pub is_loading: bool,
    pub tabs: Vec<BrowserTab>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(tag = "type", content = "data")]
pub enum BrowserAction {
    Navigate { url: String },
    GoBack,
    GoForward,
    Reload,
    Click { x: f32, y: f32 },
    TypeText { text: String },
    ScrollDown,
    ScrollUp,
    SwitchTab { tab_id: String },
    CloseTab,
    NewTab,
}
