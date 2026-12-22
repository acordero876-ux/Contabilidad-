package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    indices = [Index(value = ["dateMillis"]), Index(value = ["type"])]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // "INCOME" or "EXPENSE"
    val amountCents: Long,
    val title: String,
    val category: String,
    val paymentMethod: String,
    val department: String = "",
    val reference: String = "",
    val notes: String = "",
    val dateMillis: Long,
    val createdAtMillis: Long = System.currentTimeMillis()
)
