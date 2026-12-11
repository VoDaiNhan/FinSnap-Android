package com.finsnap.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [TransactionEntity::class, ExchangeRateEntity::class],
    version = 2,
    exportSchema = false
)
abstract class FinSnapDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun exchangeRateDao(): ExchangeRateDao
}
