package com.aha.wealth.presentation.goal

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.navigation.GoalRoutes
import com.aha.wealth.domain.goal.ChangeGoalStatusUseCase
import com.aha.wealth.domain.goal.DeleteGoalUseCase
import com.aha.wealth.domain.goal.GoalDetail
import com.aha.wealth.domain.goal.GoalStatus
import com.aha.wealth.domain.goal.ObserveGoalDetailUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface GoalDetailUiState {
    data object Loading : GoalDetailUiState

    /** The goal is gone, deleted here or elsewhere: the screen goes back. */
    data object Missing : GoalDetailUiState

    data class Loaded(
        val detail: GoalDetail,
    ) : GoalDetailUiState
}

/** The snackbar of G-S2: after a status change, after the goal is created and opened here, or after an edit. */
sealed interface GoalDetailMessage {
    data class Paused(
        val name: String,
    ) : GoalDetailMessage

    data class Completed(
        val name: String,
    ) : GoalDetailMessage

    data class Resumed(
        val name: String,
    ) : GoalDetailMessage

    data class Created(
        val name: String,
    ) : GoalDetailMessage

    data object Saved : GoalDetailMessage

    /** G-S4: "Đã phân bổ {p}% {tên tài sản} vào {tên mục tiêu}". */
    data class Allocated(
        val percent: Int,
        val assetName: String,
        val goalName: String,
    ) : GoalDetailMessage

    /** G-S5: "Đã gỡ phân bổ". */
    data object Unallocated : GoalDetailMessage
}

@HiltViewModel
class GoalDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeDetail: ObserveGoalDetailUseCase,
    private val changeGoalStatus: ChangeGoalStatusUseCase,
    private val deleteGoal: DeleteGoalUseCase,
) : ViewModel() {
    private val goalId: String = checkNotNull(savedStateHandle[GoalRoutes.ARG_ID])

    val uiState: StateFlow<GoalDetailUiState> =
        observeDetail(goalId)
            .map { it?.let(GoalDetailUiState::Loaded) ?: GoalDetailUiState.Missing }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GoalDetailUiState.Loading)

    private val _message = MutableStateFlow<GoalDetailMessage?>(null)
    val message: StateFlow<GoalDetailMessage?> = _message.asStateFlow()

    private val _confirmingDelete = MutableStateFlow(false)
    val confirmingDelete: StateFlow<Boolean> = _confirmingDelete.asStateFlow()

    private val _deletedName = MutableStateFlow<String?>(null)

    /** Set once the goal is deleted here, so G-S1 can say so. */
    val deletedName: StateFlow<String?> = _deletedName.asStateFlow()

    fun changeStatus(status: GoalStatus) {
        val name =
            (uiState.value as? GoalDetailUiState.Loaded)
                ?.detail
                ?.summary
                ?.goal
                ?.name ?: return
        viewModelScope.launch {
            if (!changeGoalStatus(goalId, status)) return@launch
            _message.value =
                when (status) {
                    GoalStatus.PAUSED -> GoalDetailMessage.Paused(name)
                    GoalStatus.COMPLETED -> GoalDetailMessage.Completed(name)
                    GoalStatus.ACTIVE -> GoalDetailMessage.Resumed(name)
                }
        }
    }

    /** A message from elsewhere: G-S3 after an edit here, or the navigation after a goal was created. */
    fun show(message: GoalDetailMessage) {
        _message.value = message
    }

    fun onMessageShown() {
        _message.value = null
    }

    fun requestDelete() {
        _confirmingDelete.value = true
    }

    fun dismissDelete() {
        _confirmingDelete.value = false
    }

    /**
     * The name is read before deleting, so the screen leaves with "Đã xoá mục tiêu {tên}" rather than silently. It is
     * set only once the goal is gone: leaving clears this view model, which would cancel a delete still running.
     */
    fun confirmDelete() {
        val name =
            (uiState.value as? GoalDetailUiState.Loaded)
                ?.detail
                ?.summary
                ?.goal
                ?.name ?: return
        _confirmingDelete.value = false
        viewModelScope.launch {
            deleteGoal(goalId)
            _deletedName.value = name
        }
    }
}
