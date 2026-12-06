package com.aha.wealth.presentation.asset

import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object AssetFormat {
    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    private fun viSymbols() =
        DecimalFormatSymbols().apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }

    fun quantity(value: BigDecimal): String = DecimalFormat("#,##0.######", viSymbols()).format(value)

    fun percent(value: BigDecimal): String = DecimalFormat("0.0", viSymbols()).format(value)

    fun date(value: LocalDate): String = value.format(dateFormatter)

    fun dateOf(
        epochMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): String = date(Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate())
}
