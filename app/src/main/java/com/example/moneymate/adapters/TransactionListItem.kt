package com.example.moneymate.adapters

import com.example.moneymate.model.Transaction

sealed class TransactionListItem {
    data class DateHeader(val date: String) : TransactionListItem()
    data class TransactionItem(val transaction: Transaction) : TransactionListItem()
}