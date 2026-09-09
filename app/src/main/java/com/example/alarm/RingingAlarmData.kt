package com.example.alarm

data class RingingAlarmData(
    val jobId: Long,
    val jobTitle: String,
    val reason: String,
    val scheduledTimeMillis: Long
)
