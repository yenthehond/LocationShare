package com.example.locationshare

data class LocationEntry(
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val timestamp: Long = 0L,
    val name: String = ""
)
