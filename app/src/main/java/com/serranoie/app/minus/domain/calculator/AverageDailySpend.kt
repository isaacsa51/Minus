package com.serranoie.app.minus.domain.calculator

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit

fun averageSpendDays(start: LocalDate, end: LocalDate, today: LocalDate = LocalDate.now()): Int =
    (ChronoUnit.DAYS.between(start, minOf(end, today)) + 1).toInt().coerceAtLeast(1)

fun averageDailySpend(amounts: List<BigDecimal>, days: Int): BigDecimal? {
    val spends = amounts.filter { it > BigDecimal.ZERO }
    if (spends.isEmpty()) return null
    return spends.sumOf { it }.divide(days.coerceAtLeast(1).toBigDecimal(), 2, RoundingMode.HALF_EVEN)
}
