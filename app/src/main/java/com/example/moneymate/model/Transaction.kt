package com.example.moneymate.model

data class Transaction(
    val id: String,
    val title: String,
    val amount: Double,
    val category: String,
    val date: String,
    val type: String // "income" or "expense"
)