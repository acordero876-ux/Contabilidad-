package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "account_settings")
data class AccountSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val ledgerName: String = "Libro Principal",
    val currencyCode: String = "USD",
    val currencySymbol: String = "$",
    val initialBalanceCents: Long = 0L,
    val notes: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)
