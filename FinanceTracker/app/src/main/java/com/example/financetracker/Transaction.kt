package com.example.financetracker

import java.util.Date

data class Transaction(
    val id: Int = 0,
    val type: String,
    val detail: String,
    val value: Double,
    val date: Date,
    val category: String
) {
    fun getCompositeKey(): String {
        return "$type$detail$value${date.time}$category"
    }
}