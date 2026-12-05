package com.aha.wealth.domain.platform

data class Platform(
    val id: String,
    val name: String,
    val type: PlatformType,
    val note: String?,
    val status: PlatformStatus,
    val archivedAt: Long?,
    val createdAt: Long,
    val updatedAt: Long,
)

enum class PlatformType { BANK, SECURITIES, FUND, E_WALLET, CASH, GOLD_VAULT, OTHER }

enum class PlatformStatus { ACTIVE, ARCHIVED }

data class PlatformInput(
    val name: String,
    val type: PlatformType,
    val note: String?,
)
