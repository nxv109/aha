package com.aha.wealth.presentation.platform.form

import androidx.lifecycle.SavedStateHandle
import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.IdGenerator
import com.aha.wealth.core.navigation.PlatformRoutes
import com.aha.wealth.domain.platform.CreatePlatformUseCase
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.platform.PlatformError
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import com.aha.wealth.domain.platform.RestorePlatformUseCase
import com.aha.wealth.domain.platform.UpdatePlatformUseCase
import com.aha.wealth.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PlatformFormViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock =
        object : Clock {
            override fun nowMillis() = 100L
        }
    private val ids =
        object : IdGenerator {
            override fun newId() = "id-new"
        }

    private fun existing(
        id: String,
        name: String,
        status: PlatformStatus,
    ) = Platform(id, name, PlatformType.BANK, null, status, null, 1L, 1L)

    private fun viewModel(
        repository: InMemoryPlatformRepository = InMemoryPlatformRepository(),
        editingId: String? = null,
    ) = PlatformFormViewModel(
        SavedStateHandle(listOfNotNull(editingId?.let { PlatformRoutes.ARG_ID to it }).toMap()),
        CreatePlatformUseCase(repository, ids, clock),
        UpdatePlatformUseCase(repository, clock),
        RestorePlatformUseCase(repository, clock),
        repository,
    )

    private val momo = Platform("m", "Ví MoMo", PlatformType.E_WALLET, "Ví phụ", PlatformStatus.ACTIVE, null, 1L, 1L)

    @Test
    fun editingPrefillsTheStoredPlatformWithNoChanges() {
        val state = viewModel(InMemoryPlatformRepository(listOf(momo)), editingId = "m").state

        assertTrue(state.isEditing)
        assertEquals("Ví MoMo", state.name)
        assertEquals(PlatformType.E_WALLET, state.type)
        assertEquals("Ví phụ", state.note)
        assertFalse(state.hasChanges)
    }

    @Test
    fun editingSavesThroughUpdateAndKeepsTheId() {
        val repository = InMemoryPlatformRepository(listOf(momo))
        val viewModel = viewModel(repository, editingId = "m")

        viewModel.onNameChange("VÍ MOMO")
        viewModel.save()

        assertEquals("m", viewModel.state.savedPlatformId)
        assertEquals(momo.copy(name = "VÍ MOMO", updatedAt = 100L), repository.all.single())
    }

    @Test
    fun editingToAnotherPlatformsNameIsTaken() {
        val repository =
            InMemoryPlatformRepository(listOf(momo, existing("v", "Vietcombank", PlatformStatus.ACTIVE)))
        val viewModel = viewModel(repository, editingId = "m")

        viewModel.onNameChange("vietcombank")
        viewModel.save()

        assertEquals(PlatformError.NameTaken, viewModel.state.nameError)
        assertNull(viewModel.state.savedPlatformId)
    }

    @Test
    fun editingAPlatformThatIsGoneLeaves() {
        val viewModel = viewModel(InMemoryPlatformRepository(), editingId = "m")

        assertTrue(viewModel.state.exitRequested)
    }

    @Test
    fun editingCountsChangesAgainstTheStoredValues() {
        val viewModel = viewModel(InMemoryPlatformRepository(listOf(momo)), editingId = "m")

        viewModel.requestExit()
        assertTrue(viewModel.state.exitRequested)

        val changed = viewModel(InMemoryPlatformRepository(listOf(momo)), editingId = "m")
        changed.onNoteChange("")
        changed.requestExit()
        assertTrue(changed.state.showDiscardDialog)
    }

    private val PlatformFormViewModel.state get() = uiState.value

    @Test
    fun startsEmptyWithBankTypeAndNoChanges() {
        val state = viewModel().state

        assertEquals(PlatformType.BANK, state.type)
        assertFalse(state.hasChanges)
        assertEquals(0, state.nameCount)
    }

    @Test
    fun savingAValidPlatformStoresItAndHandsBackItsId() {
        val repository = InMemoryPlatformRepository()
        val viewModel = viewModel(repository)

        viewModel.onNameChange("Vietcombank")
        viewModel.onTypeChange(PlatformType.SECURITIES)
        viewModel.save()

        assertEquals("id-new", viewModel.state.savedPlatformId)
        val saved = repository.all.single()
        assertEquals("Vietcombank", saved.name)
        assertEquals(PlatformType.SECURITIES, saved.type)
        assertNull(saved.note)
    }

    @Test
    fun blankNameShowsNameEmptyUnderNameAndStoresNothing() {
        val repository = InMemoryPlatformRepository()
        val viewModel = viewModel(repository)

        viewModel.onNameChange("   ")
        viewModel.save()

        assertEquals(PlatformError.NameEmpty, viewModel.state.nameError)
        assertNull(viewModel.state.noteError)
        assertNull(viewModel.state.savedPlatformId)
        assertTrue(repository.all.isEmpty())
    }

    @Test
    fun nameOfAnActivePlatformIsReportedAsTaken() {
        val viewModel =
            viewModel(InMemoryPlatformRepository(listOf(existing("v", "Vietcombank", PlatformStatus.ACTIVE))))

        viewModel.onNameChange("  vietcombank  ")
        viewModel.save()

        assertEquals(PlatformError.NameTaken, viewModel.state.nameError)
    }

    @Test
    fun nameOfAnArchivedPlatformPointsToIt() {
        val viewModel = viewModel(InMemoryPlatformRepository(listOf(existing("m", "MoMo", PlatformStatus.ARCHIVED))))

        viewModel.onNameChange("momo")
        viewModel.save()

        assertEquals(PlatformError.NameTakenByArchived("m", "MoMo"), viewModel.state.nameError)
    }

    @Test
    fun restoringTheArchivedNamesakeReactivatesItAndOpensIt() {
        val repository = InMemoryPlatformRepository(listOf(existing("m", "MoMo", PlatformStatus.ARCHIVED)))
        val viewModel = viewModel(repository)
        viewModel.onNameChange("momo")
        viewModel.save()

        viewModel.restoreArchived()

        assertEquals(PlatformStatus.ACTIVE, repository.all.single().status)
        assertEquals("m", viewModel.state.restoredPlatformId)
        assertNull(viewModel.state.savedPlatformId)
    }

    @Test
    fun restoreDoesNothingWithoutAnArchivedNamesake() {
        val repository = InMemoryPlatformRepository(listOf(existing("v", "Vietcombank", PlatformStatus.ACTIVE)))
        val viewModel = viewModel(repository)
        viewModel.onNameChange("vietcombank")
        viewModel.save()

        viewModel.restoreArchived()

        assertNull(viewModel.state.restoredPlatformId)
        assertEquals(PlatformError.NameTaken, viewModel.state.nameError)
    }

    @Test
    fun archivedNamesakeDeletedMeanwhileClearsTheErrorSoTheNameCanBeSaved() {
        val repository = InMemoryPlatformRepository(listOf(existing("m", "MoMo", PlatformStatus.ARCHIVED)))
        val viewModel = viewModel(repository)
        viewModel.onNameChange("momo")
        viewModel.save()
        kotlinx.coroutines.runBlocking { repository.delete("m") }

        viewModel.restoreArchived()

        assertNull(viewModel.state.restoredPlatformId)
        assertNull(viewModel.state.nameError)
    }

    @Test
    fun tooLongNoteIsShownUnderNoteNotName() {
        val viewModel = viewModel()

        viewModel.onNameChange("Vietcombank")
        viewModel.onNoteChange("a".repeat(501))
        viewModel.save()

        assertEquals(PlatformError.NoteTooLong, viewModel.state.noteError)
        assertNull(viewModel.state.nameError)
        assertEquals(501, viewModel.state.noteCount)
    }

    @Test
    fun editingAFieldClearsItsError() {
        val viewModel = viewModel()
        viewModel.onNameChange("Vietcombank")
        viewModel.onNoteChange("a".repeat(501))
        viewModel.save()
        assertEquals(PlatformError.NoteTooLong, viewModel.state.noteError)
        viewModel.onNameChange("")
        viewModel.onNoteChange("")
        viewModel.save()
        assertEquals(PlatformError.NameEmpty, viewModel.state.nameError)

        viewModel.onNameChange("V")

        assertNull(viewModel.state.nameError)
        assertEquals(1, viewModel.state.nameCount)
    }

    @Test
    fun leavingWithoutChangesExitsRightAway() {
        val viewModel = viewModel()

        viewModel.requestExit()

        assertTrue(viewModel.state.exitRequested)
        assertFalse(viewModel.state.showDiscardDialog)
    }

    @Test
    fun leavingWithChangesAsksFirstAndKeepEditingStays() {
        val viewModel = viewModel()
        viewModel.onNoteChange("x")

        viewModel.requestExit()
        assertTrue(viewModel.state.showDiscardDialog)
        assertFalse(viewModel.state.exitRequested)

        viewModel.dismissDiscard()
        assertFalse(viewModel.state.showDiscardDialog)
        assertFalse(viewModel.state.exitRequested)
        assertEquals("x", viewModel.state.note)
    }

    @Test
    fun discardingChangesExits() {
        val viewModel = viewModel()
        viewModel.onTypeChange(PlatformType.CASH)

        viewModel.requestExit()
        viewModel.confirmDiscard()

        assertTrue(viewModel.state.exitRequested)
        assertFalse(viewModel.state.showDiscardDialog)
    }
}
