package com.example.serveeasyops

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.serveeasyops.data.model.Booking
import com.example.serveeasyops.features.bookings.components.BookingItem
import com.example.serveeasyops.ui.theme.ServeEasyOpsTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class BookingItemTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val booking = Booking(
        id = "b-01",
        customerName = "Anita Sharma",
        serviceName = "AC Repair",
        slot = "2026-12-02T09:00",
        address = "Baneshwor",
        lat = 27.69,
        lng = 85.34,
        status = "IN_PROGRESS"
    )

    @Test
    fun showsCustomerServiceAndStatus() {
        composeRule.setContent {
            ServeEasyOpsTheme { BookingItem(booking = booking, onClick = {}) }
        }

        composeRule.onNodeWithText("Anita Sharma").assertExists()
        composeRule.onNodeWithText("AC Repair").assertExists()
        composeRule.onNodeWithText("In progress").assertExists()
    }

    @Test
    fun clickingTheCardCallsOnClick() {
        var clicks = 0
        composeRule.setContent {
            ServeEasyOpsTheme { BookingItem(booking = booking, onClick = { clicks++ }) }
        }

        composeRule.onNodeWithText("Anita Sharma").performClick()

        assertEquals(1, clicks)
    }
}
