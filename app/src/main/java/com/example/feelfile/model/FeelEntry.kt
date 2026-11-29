package com.example.feelfile.model

data class FeelEntry(
    val id: Long,
    val timestampMillis: Long,
    val emotionIds: List<String>
)