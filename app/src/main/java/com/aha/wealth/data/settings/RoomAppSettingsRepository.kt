package com.aha.wealth.data.settings

import com.aha.wealth.domain.settings.AppSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomAppSettingsRepository
    @Inject
    constructor(
        private val dao: AppSettingDao,
    ) : AppSettingsRepository {
        // A missing row, or a value that is not "true", means the default: amounts are shown.
        override fun observeHideAmounts(): Flow<Boolean> =
            dao.observe(HIDE_AMOUNTS).map { it == true.toString() }.distinctUntilChanged()

        override suspend fun setHideAmounts(hide: Boolean) = dao.upsert(AppSettingEntity(HIDE_AMOUNTS, hide.toString()))

        private companion object {
            const val HIDE_AMOUNTS = "hide_amounts"
        }
    }
