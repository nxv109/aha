package com.aha.wealth.domain.platform

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.IdGenerator
import com.aha.wealth.core.common.NameNormalizer
import javax.inject.Inject

class CreatePlatformUseCase @Inject constructor(
    private val repository: PlatformRepository,
    private val idGenerator: IdGenerator,
    private val clock: Clock,
) {
    suspend operator fun invoke(input: PlatformInput): PlatformResult {
        val name = NameNormalizer.displayName(input.name)
        PlatformValidation.validate(name, input.note)?.let { return PlatformResult.Invalid(it) }

        repository.findByNameKey(NameNormalizer.key(name))?.let { existing ->
            return PlatformResult.Invalid(
                if (existing.status == PlatformStatus.ARCHIVED) {
                    PlatformError.NameTakenByArchived(existing.id, existing.name)
                } else {
                    PlatformError.NameTaken
                },
            )
        }

        val now = clock.nowMillis()
        val platform =
            Platform(
                id = idGenerator.newId(),
                name = name,
                type = input.type,
                note = input.note?.let { it.trim().ifEmpty { null } },
                status = PlatformStatus.ACTIVE,
                archivedAt = null,
                createdAt = now,
                updatedAt = now,
            )
        repository.insert(platform)
        return PlatformResult.Saved(platform.id)
    }
}
