package com.aha.wealth.domain.platform

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.NameNormalizer
import javax.inject.Inject

class UpdatePlatformUseCase @Inject constructor(
    private val repository: PlatformRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(
        id: String,
        input: PlatformInput,
    ): PlatformResult {
        val current = repository.getById(id) ?: return PlatformResult.Invalid(PlatformError.NotFound)
        val name = NameNormalizer.displayName(input.name)
        PlatformValidation.validate(name, input.note)?.let { return PlatformResult.Invalid(it) }

        repository.findByNameKey(NameNormalizer.key(name))?.takeIf { it.id != id }?.let { other ->
            return PlatformResult.Invalid(other.asNameConflict())
        }

        repository.update(
            current.copy(
                name = name,
                type = input.type,
                note = input.note?.let { it.trim().ifEmpty { null } },
                updatedAt = clock.nowMillis(),
            ),
        )
        return PlatformResult.Saved(id)
    }
}
