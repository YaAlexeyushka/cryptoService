package ru.samsung.itacademy.mdev.getusdrate

data class RateHistoryItem(
    val date: String,
    val time: String,
    val rateUsd: Double,
    val rateJpy: Double,
    val rateRub: Double
)
