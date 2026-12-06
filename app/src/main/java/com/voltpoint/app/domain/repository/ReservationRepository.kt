package com.voltpoint.app.domain.repository

import com.voltpoint.app.core.AppResult
import com.voltpoint.app.domain.model.*
import java.time.Instant
import java.time.LocalDate

interface ReservationRepository {
    suspend fun estimate(input: BookingInput): AppResult<ChargingEstimate>
    suspend fun availability(input: BookingInput, date: LocalDate): AppResult<BookingAvailability>
    suspend fun create(input: BookingInput, start: Instant, tariffId: Long): AppResult<Reservation>
    suspend fun reservations(admin: Boolean, query: ReservationQuery, page: Int): AppResult<ReservationPage>
    suspend fun reservation(id: Long, admin: Boolean): AppResult<Reservation>
    suspend fun cancel(id: Long, admin: Boolean, reason: String): AppResult<Reservation>
}
