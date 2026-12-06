package com.aha.wealth.presentation.goal.form

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** G-S3 over the screen that opened it: the sheet while the form is open, then [onSaved] once per save. */
@Composable
fun GoalFormRoute(
    viewModel: GoalFormViewModel,
    onSaved: (GoalFormSaved) -> Unit,
) {
    val form by viewModel.form.collectAsStateWithLifecycle()
    val saved by viewModel.saved.collectAsStateWithLifecycle()
    LaunchedEffect(saved) {
        saved?.let {
            onSaved(it)
            viewModel.onSavedHandled()
        }
    }
    val actions =
        remember(viewModel) {
            GoalFormActions(
                onNameChange = viewModel::onNameChange,
                onTargetChange = viewModel::onTargetChange,
                onMonthChange = viewModel::onMonthChange,
                onDescriptionChange = viewModel::onDescriptionChange,
                onSave = viewModel::save,
                onRequestClose = viewModel::requestClose,
                onConfirmDiscard = viewModel::confirmDiscard,
                onDismissDiscard = viewModel::dismissDiscard,
            )
        }
    form?.let { GoalFormSheet(it, actions) }
}
