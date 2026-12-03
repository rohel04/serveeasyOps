package com.example.serveeasyops.domain

import com.example.serveeasyops.domain.model.BookingStatus
import com.example.serveeasyops.domain.model.BookingStatus.CANCELLED
import com.example.serveeasyops.domain.model.BookingStatus.COMPLETED
import com.example.serveeasyops.domain.model.BookingStatus.CONFIRMED
import com.example.serveeasyops.domain.model.BookingStatus.IN_PROGRESS
import com.example.serveeasyops.domain.model.BookingStatus.PENDING
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BookingStatusTest {

    @Test
    fun pendingCanBeConfirmedOrCancelled() {
        assertEquals(listOf(CONFIRMED, CANCELLED), PENDING.next)
    }

    @Test
    fun confirmedCanStartOrCancel() {
        assertEquals(listOf(IN_PROGRESS, CANCELLED), CONFIRMED.next)
    }

    @Test
    fun inProgressCanOnlyComplete() {
        assertEquals(listOf(COMPLETED), IN_PROGRESS.next)
        assertFalse(IN_PROGRESS.canMoveTo(CANCELLED))
    }

    @Test
    fun finalStatusesHaveNoNextStatus() {
        assertTrue(COMPLETED.isFinal)
        assertTrue(CANCELLED.isFinal)
        assertTrue(COMPLETED.next.isEmpty())
        assertTrue(CANCELLED.next.isEmpty())
    }

    @Test
    fun skippingAStepIsNotAllowed() {
        assertFalse(PENDING.canMoveTo(IN_PROGRESS))
        assertFalse(PENDING.canMoveTo(COMPLETED))
        assertFalse(CONFIRMED.canMoveTo(COMPLETED))
    }

    @Test
    fun movingBackwardsIsNotAllowed() {
        assertFalse(CONFIRMED.canMoveTo(PENDING))
        assertFalse(COMPLETED.canMoveTo(IN_PROGRESS))
    }

    @Test
    fun fromParsesKnownNamesOnly() {
        assertEquals(IN_PROGRESS, BookingStatus.from("IN_PROGRESS"))
        assertNull(BookingStatus.from("UNKNOWN"))
    }
}
