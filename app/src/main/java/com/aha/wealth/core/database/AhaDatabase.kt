package com.aha.wealth.core.database

import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.aha.wealth.data.asset.AssetCategoryEntity
import com.aha.wealth.data.asset.AssetDao
import com.aha.wealth.data.asset.AssetEntity
import com.aha.wealth.data.asset.CategoryDao
import com.aha.wealth.data.asset.ValuationEntity
import com.aha.wealth.data.platform.PlatformDao
import com.aha.wealth.data.platform.PlatformEntity
import com.aha.wealth.data.quickupdate.QuickUpdateDao
import com.aha.wealth.data.quickupdate.QuickUpdateEntity

@Database(
    entities = [
        PlatformEntity::class,
        AssetCategoryEntity::class,
        AssetEntity::class,
        ValuationEntity::class,
        QuickUpdateEntity::class,
    ],
    version = 4,
    exportSchema = true,
)
abstract class AhaDatabase : RoomDatabase() {
    abstract fun platformDao(): PlatformDao

    abstract fun assetDao(): AssetDao

    abstract fun categoryDao(): CategoryDao

    abstract fun quickUpdateDao(): QuickUpdateDao
}
