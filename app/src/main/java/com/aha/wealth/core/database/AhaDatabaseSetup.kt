package com.aha.wealth.core.database

import androidx.room3.RoomDatabase

fun RoomDatabase.Builder<AhaDatabase>.withAhaSetup(): RoomDatabase.Builder<AhaDatabase> =
    addMigrations(Migration1To2).addCallback(DefaultCategorySeed)
