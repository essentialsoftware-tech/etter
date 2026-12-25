package com.sameerasw.overcast.health

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant

data class HealthData(
    val id: String,
    val type: HealthDataType,
    val value: Double,
    val unit: String,
    val timestamp: Instant,
    val source: String
)

enum class HealthDataType {
    STEPS, HEART_RATE, BLOOD_PRESSURE, BLOOD_OXYGEN, SLEEP, WEIGHT, HEIGHT,
    CALORIES_BURNED, DISTANCE, ACTIVE_TIME, FOOD_INTAKE, WATER_INTAKE
}

interface HealthClient {
    val available: Flow<Boolean>
    val todayData: Flow<List<HealthData>>

    suspend fun checkAvailability(): Boolean
    suspend fun fetchTodayData(): List<HealthData>
    suspend fun fetchData(type: HealthDataType, startTime: Instant, endTime: Instant): List<HealthData>
    suspend fun writeData(data: HealthData)
}

class HealthClientImpl : HealthClient {
    private val _available = MutableStateFlow(false)
    override val available = _available.asStateFlow()

    private val _todayData = MutableStateFlow<List<HealthData>>(emptyList())
    override val todayData = _todayData.asStateFlow()

    override suspend fun checkAvailability(): Boolean {
        // TODO: Verificar Health Connect o Google Fit
        _available.value = true
        return true
    }

    override suspend fun fetchTodayData(): List<HealthData> {
        // TODO: Implementar fetch de Health Connect
        return emptyList()
    }

    override suspend fun fetchData(type: HealthDataType, startTime: Instant, endTime: Instant): List<HealthData> {
        // TODO: Implementar fetch rango de fechas
        return emptyList()
    }

    override suspend fun writeData(data: HealthData) {
        // TODO: Implementar escritura
    }
}
