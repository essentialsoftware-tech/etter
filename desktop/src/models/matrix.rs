use serde::{Deserialize, Serialize};
use chrono::{DateTime, Utc};

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct MatrixRoom {
    pub id: String,
    pub name: String,
    pub is_direct: bool,
    pub last_event: Option<MatrixEvent>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct MatrixEvent {
    pub id: String,
    pub sender: String,
    pub body: String,
    pub timestamp: DateTime<Utc>,
    pub event_type: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct MatrixConnection {
    pub homeserver: String,
    pub user_id: String,
    pub access_token: String,
}
