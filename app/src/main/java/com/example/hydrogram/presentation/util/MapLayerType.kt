package com.example.hydrogram.presentation.util

enum class MapLayerType(val label: String, val serviceName: String) {
    SCHEMA("Схема", "World_Street_Map"),
    SATELLITE("Спутник", "World_Imagery"),
    HYBRID("Гибрид", "World_Imagery")
}