package com.crustyoldhuman.feelfile.model

data class FeelEntry(
    val id: Long,
    val timestampMillis: Long,
    val emotionIds: List<String>
)