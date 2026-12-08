package com.aha.wealth.presentation.history.report

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.core.designsystem.rememberMoneyFormatter
import com.aha.wealth.domain.report.CostValueLine
import com.aha.wealth.presentation.asset.AssetFormat
import java.math.BigDecimal

/** P4's colour of a gain: `gain`, `loss`, or `onSurfaceVariant` for none; the sign is always written too. */
enum class GainTone {
    GAIN,
    LOSS,
    EVEN,
    ;

    companion object {
        fun of(gain: BigDecimal): GainTone =
            when (gain.signum()) {
                1 -> GAIN
                -1 -> LOSS
                else -> EVEN
            }
    }
}

/**
 * One line of the cost and value card: [title], "Vốn … · Giá trị …" under it, the gain and its percent on the right.
 * [dot] is the group's colour; [indent] puts an asset under its group; [bold] marks "Tổng".
 */
@Composable
internal fun CostValueRow(
    title: String,
    line: CostValueLine,
    modifier: Modifier = Modifier,
    dot: Color? = null,
    indent: Boolean = false,
    bold: Boolean = false,
) {
    val money = rememberSignedMoney()
    val plain = rememberMoneyFormatter()
    val weight = if (bold) FontWeight.Bold else null
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = AhaSize.touchTarget)
            .then(if (indent) Modifier.padding(start = AhaSpace.lg) else Modifier)
            .padding(vertical = AhaSpace.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm),
    ) {
        dot?.let { Box(Modifier.size(AhaSize.iconSm / 2).background(it, CircleShape)) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AhaSpace.xxs)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = weight)
            Text(
                stringResource(R.string.report_cost_line, plain(line.cost), plain(line.value)),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val color = toneColor(GainTone.of(line.gain))
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(AhaSpace.xxs)) {
            Text(
                money(line.gain),
                style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = weight ?: FontWeight.SemiBold,
                color = color,
                textAlign = TextAlign.End,
            )
            line.percent?.let {
                Text(percentText(it), style = MaterialTheme.typography.bodySmall, color = color)
            }
        }
    }
}

/** "+6,3%", "−0,6%", "0,0%": the sign is written, so the colour is never the only cue. */
private fun percentText(percent: BigDecimal): String {
    val sign =
        when (percent.signum()) {
            1 -> "+"
            -1 -> "−"
            else -> ""
        }
    return "$sign${AssetFormat.percent(percent.abs())}%"
}

@Composable
private fun toneColor(tone: GainTone): Color =
    when (tone) {
        GainTone.GAIN -> AhaTheme.extendedColors.gain
        GainTone.LOSS -> AhaTheme.extendedColors.loss
        GainTone.EVEN -> MaterialTheme.colorScheme.onSurfaceVariant
    }
