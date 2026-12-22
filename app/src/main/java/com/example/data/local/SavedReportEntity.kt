package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_reports")
data class SavedReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val periodType: String,
    val periodLabel: String,
    val startDateMillis: Long,
    val endDateMillis: Long,
    val previousBalanceCents: Long,
    val totalIncomeCents: Long,
    val totalExpenseCents: Long,
    val netChangeCents: Long,
    val currentBalanceCents: Long,
    val transactionCount: Int,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)
