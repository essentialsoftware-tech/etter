use serde::{Deserialize, Serialize};
use chrono::{DateTime, Utc};

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct HealthData {
    pub id: String,
    pub data_type: String,
    pub value: f64,
    pub unit: String,
    pub timestamp: DateTime<Utc>,
    pub source: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub enum HealthDataType {
    Steps,
    HeartRate,
    BloodPressure,
    BloodOxygen,
    Sleep,
    Weight,
    Height,
    CaloriesBurned,
    Distance,
    ActiveTime,
    FoodIntake,
    WaterIntake,
}
