package com.example.data

import com.example.model.SnapItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object IcsGenerator {

    fun suggestedFileName(item: SnapItem): String {
        val slug = item.title
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(36)
            .ifBlank { "reminder" }
        return "snapaction_$slug.ics"
    }

    fun buildIcsContent(item: SnapItem): String {
        val startMillis = item.dueDateEpochMillis ?: (System.currentTimeMillis() + 3_600_000L)
        val endMillis = startMillis + 3_600_000L // 1 hour default duration

        val utcFormatter = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val dtStamp = utcFormatter.format(Date())
        val dtStart = utcFormatter.format(Date(startMillis))
        val dtEnd = utcFormatter.format(Date(endMillis))

        val checklistText = if (item.actionItems.isNotEmpty()) {
            "\\n\\nAction items:\\n" + item.actionItems.joinToString("\\n") { "- ${it.text}" }
        } else {
            ""
        }
        val valueText = item.extractedValue?.let { "\\nReference: $it" }.orEmpty()
        val description = escapeIcsText("${item.summary}$valueText$checklistText")
        val summary = escapeIcsText(item.title)

        return buildString {
            appendLine("BEGIN:VCALENDAR")
            appendLine("VERSION:2.0")
            appendLine("PRODID:-//SnapAction//Android App//EN")
            appendLine("CALSCALE:GREGORIAN")
            appendLine("METHOD:PUBLISH")
            appendLine("BEGIN:VEVENT")
            appendLine("UID:snapaction-${item.id}-${item.createdAtMillis}@snapaction.app")
            appendLine("DTSTAMP:$dtStamp")
            appendLine("DTSTART:$dtStart")
            appendLine("DTEND:$dtEnd")
            appendLine("SUMMARY:$summary")
            appendLine("DESCRIPTION:$description")
            appendLine("BEGIN:VALARM")
            appendLine("TRIGGER:-PT30M")
            appendLine("ACTION:DISPLAY")
            appendLine("DESCRIPTION:Reminder: $summary")
            appendLine("END:VALARM")
            appendLine("END:VEVENT")
            appendLine("END:VCALENDAR")
        }
    }

    private fun escapeIcsText(input: String): String {
        return input
            .replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace("\r\n", "\\n")
            .replace("\n", "\\n")
    }
}
