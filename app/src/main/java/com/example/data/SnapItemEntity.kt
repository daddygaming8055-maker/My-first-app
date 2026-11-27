package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.ActionChecklistItem
import com.example.model.SnapCategory
import com.example.model.SnapItem

@Entity(tableName = "snap_items")
data class SnapItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val summary: String,
    val extractedValue: String?,
    val dueDate: String?,
    val dueDateEpochMillis: Long?,
    val autoExpire24h: Boolean,
    val keepForever: Boolean,
    val actionItemsJson: String,
    val tagsCsv: String,
    val imagePath: String,
    val thumbnailPath: String,
    val isPlaceholderResponse: Boolean,
    val createdAtMillis: Long,
) {
    fun toDomain(): SnapItem {
        return SnapItem(
            id = id,
            title = title,
            category = SnapCategory.fromStoredName(category),
            summary = summary,
            extractedValue = extractedValue,
            dueDate = dueDate,
            dueDateEpochMillis = dueDateEpochMillis,
            autoExpire24h = autoExpire24h,
            keepForever = keepForever,
            actionItems = parseActionItems(actionItemsJson),
            tags = tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
            imagePath = imagePath,
            thumbnailPath = thumbnailPath,
            isPlaceholderResponse = isPlaceholderResponse,
            createdAtMillis = createdAtMillis,
        )
    }

    companion object {
        private const val FIELD_SEPARATOR = "\u001F"
        private const val RECORD_SEPARATOR = "\u001E"

        fun encodeActionItems(items: List<ActionChecklistItem>): String {
            return items.joinToString(separator = RECORD_SEPARATOR) { item ->
                listOf(
                    escapeField(item.id),
                    if (item.isCompleted) "1" else "0",
                    escapeField(item.text),
                ).joinToString(separator = FIELD_SEPARATOR)
            }
        }

        fun parseActionItems(rawEncoded: String): List<ActionChecklistItem> {
            if (rawEncoded.isBlank()) return emptyList()
            return rawEncoded.split(RECORD_SEPARATOR).mapIndexedNotNull { index, record ->
                if (record.isBlank()) return@mapIndexedNotNull null
                val parts = record.split(FIELD_SEPARATOR)
                if (parts.size < 3) return@mapIndexedNotNull null
                val id = unescapeField(parts[0]).ifBlank { "task_$index" }
                val completed = parts[1] == "1"
                val text = unescapeField(parts[2])
                if (text.isBlank()) null else ActionChecklistItem(id = id, text = text, isCompleted = completed)
            }
        }

        private fun escapeField(value: String): String =
            value.replace("\\", "\\\\")
                .replace(FIELD_SEPARATOR, "\\u001F")
                .replace(RECORD_SEPARATOR, "\\u001E")

        private fun unescapeField(value: String): String =
            value.replace("\\u001E", RECORD_SEPARATOR)
                .replace("\\u001F", FIELD_SEPARATOR)
                .replace("\\\\", "\\")
    }
}
