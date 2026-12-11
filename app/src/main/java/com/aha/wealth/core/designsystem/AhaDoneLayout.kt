package com.aha.wealth.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import com.aha.wealth.R

/**
 * The last screen of a flow ("Đã thêm tài sản", "Đã ghi giao dịch"): a check badge, the title, one line about
 * what was saved, a [card] with the result, and two pinned buttons.
 */
@Composable
fun AhaDoneLayout(
    title: String,
    subtitle: @Composable () -> Unit,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String,
    onSecondary: () -> Unit,
    modifier: Modifier = Modifier,
    card: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            StepBottomBar {
                Button(onClick = onPrimary, modifier = Modifier.fillMaxWidth().heightIn(min = AhaSize.buttonHeight)) {
                    Text(primaryLabel)
                }
                OutlinedButton(
                    onClick = onSecondary,
                    modifier = Modifier.fillMaxWidth().heightIn(min = AhaSize.buttonHeight),
                ) {
                    Text(secondaryLabel)
                }
            }
        },
    ) { padding ->
        DoneBody(title, subtitle, card, Modifier.padding(padding))
    }
}

@Composable
private fun DoneBody(
    title: String,
    subtitle: @Composable () -> Unit,
    card: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AhaSpace.screenPadding, vertical = AhaSpace.xxxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AhaSpace.md, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier.size(AhaSize.doneBadge).background(colors.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = colors.onPrimaryContainer,
                modifier = Modifier.size(AhaSize.doneBadge / 2),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = AhaSpace.sm),
        )
        subtitle()
        Column(
            modifier =
                Modifier
                    .padding(top = AhaSpace.md)
                    .fillMaxWidth()
                    .background(colors.surface, RoundedCornerShape(AhaRadius.card))
                    .padding(AhaSpace.cardPadding),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.xs),
            content = card,
        )
    }
}
