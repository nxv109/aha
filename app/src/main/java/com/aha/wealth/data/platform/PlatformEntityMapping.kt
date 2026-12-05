package com.aha.wealth.data.platform

import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.domain.platform.Platform

fun Platform.toEntity() =
    PlatformEntity(
        id = id,
        name = name,
        nameKey = NameNormalizer.key(name),
        type = type,
        note = note,
        status = status,
        archivedAt = archivedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun PlatformEntity.toDomain() =
    Platform(
        id = id,
        name = name,
        type = type,
        note = note,
        status = status,
        archivedAt = archivedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
