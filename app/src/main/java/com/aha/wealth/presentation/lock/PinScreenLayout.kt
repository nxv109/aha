package com.aha.wealth.presentation.lock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTheme

/**
 * The layout the three PIN screens share (L1, L2, L3): wordmark, title, subtitle, six dots, an error line that
 * keeps its place so the layout does not jump, [actions] under it, then the pad. The PIN screens replace the whole
 * app tree, so this draws its own background and keeps clear of the system bars. Inside the app tree (L3) the
 * caller passes a [topBar] and turns [systemBarInsets] off: the app scaffold already keeps clear of the bars.
 */
@Composable
fun PinScreenLayout(
    title: String,
    subtitle: String?,
    entered: Int,
    error: String?,
    errorCount: Int,
    onDigit: (Int) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    padEnabled: Boolean = true,
    topBar: (@Composable () -> Unit)? = null,
    systemBarInsets: Boolean = true,
    bottomStart: (@Composable () -> Unit)? = null,
    actions: @Composable () -> Unit = {},
    footer: (@Composable () -> Unit)? = null,
) {
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier
                .fillMaxSize()
                .then(if (systemBarInsets) Modifier.windowInsetsPadding(WindowInsets.safeDrawing) else Modifier),
        ) {
            topBar?.invoke()
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(AhaSpace.screenPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AhaSpace.sm),
            ) {
                Wordmark()
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = AhaSpace.xl).semantics { heading() },
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                PinDots(entered = entered, errorCount = errorCount, modifier = Modifier.padding(vertical = AhaSpace.lg))
                Text(
                    text = error.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    minLines = 2,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                actions()
                PinPad(
                    onDigit = onDigit,
                    onDelete = onDelete,
                    enabled = padEnabled,
                    bottomStart = bottomStart,
                    modifier = Modifier.weight(1f),
                )
                footer?.invoke()
            }
        }
    }
}

@Composable
private fun Wordmark() {
    val accent = AhaTheme.extendedColors.accentText
    Text(
        text =
            buildAnnotatedString {
                append(stringResource(R.string.dashboard_wordmark))
                withStyle(SpanStyle(color = accent)) { append(".") }
            },
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
        color = MaterialTheme.colorScheme.onSurface,
    )
}
