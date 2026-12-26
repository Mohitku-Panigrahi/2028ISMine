package com.futureme.core.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

object TimezoneDateRange {
    fun safeZoneId(zoneId: String): ZoneId =
        runCatching { ZoneId.of(zoneId) }.getOrElse { ZoneOffset.UTC }

    fun toLocalDate(occurredAtUtc: Long, zoneId: String): LocalDate =
        Instant.ofEpochMilli(occurredAtUtc)
            .atZone(safeZoneId(zoneId))
            .toLocalDate()

    fun inclusiveDaysBetween(start: LocalDate, end: LocalDate): Long =
        if (end.isBefore(start)) 0L else ChronoUnit.DAYS.between(start, end) + 1L
}
