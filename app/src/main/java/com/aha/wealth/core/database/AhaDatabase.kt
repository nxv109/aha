package com.aha.wealth.core.database

import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.aha.wealth.data.platform.PlatformDao
import com.aha.wealth.data.platform.PlatformEntity

@Database(entities = [PlatformEntity::class], version = 1, exportSchema = true)
abstract class AhaDatabase : RoomDatabase() {
    abstract fun platformDao(): PlatformDao
}
