package com.example

import com.example.data.IcsGenerator
import com.example.data.SnapItemEntity
import com.example.model.ActionChecklistItem
import com.example.model.SnapCategory
import com.example.model.SnapItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun icsGenerator_producesValidCalendarEvent() {
        val item = SnapItem(
            id = 42L,
            title = "IndiGo Flight 6E-2145 Boarding",
            category = SnapCategory.TICKETS_PASSES,
            summary = "Flight from DEL to BLR at Gate 14B",
            extractedValue = "X7K9M2",
            dueDate = "Nov 30, 2026 at 5:00 PM",
            dueDateEpochMillis = 1_796_058_000_000L,
            autoExpire24h = false,
            keepForever = false,
            actionItems = listOf(
                ActionChecklistItem("1", "Arrive 45 mins prior", false),
            ),
            tags = listOf("flight", "pnr"),
            imagePath = "/tmp/snap.jpg",
            thumbnailPath = "/tmp/thumb.jpg",
            isPlaceholderResponse = true,
            createdAtMillis = 1_795_700_000_000L,
        )

        val ics = IcsGenerator.buildIcsContent(item)
        assertTrue(ics.contains("BEGIN:VCALENDAR"))
        assertTrue(ics.contains("BEGIN:VEVENT"))
        assertTrue(ics.contains("SUMMARY:IndiGo Flight 6E-2145 Boarding"))
        assertTrue(ics.contains("Reference: X7K9M2"))
        assertTrue(ics.contains("END:VCALENDAR"))
        assertEquals("snapaction_indigo_flight_6e_2145_boarding.ics", IcsGenerator.suggestedFileName(item))
    }

    @Test
    fun actionItems_jsonRoundTripPreservesState() {
        val original = listOf(
            ActionChecklistItem("a1", "Check Gate 14B", true),
            ActionChecklistItem("a2", "Keep ID ready", false),
        )
        val encoded = SnapItemEntity.encodeActionItems(original)
        val decoded = SnapItemEntity.parseActionItems(encoded)
        assertEquals(original, decoded)
    }
}
