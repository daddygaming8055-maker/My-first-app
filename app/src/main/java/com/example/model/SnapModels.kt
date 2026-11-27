package com.example.model

data class ActionChecklistItem(
    val id: String,
    val text: String,
    val isCompleted: Boolean = false,
)

data class AnalyzedScreenshot(
    val title: String,
    val category: SnapCategory,
    val summary: String,
    val extractedValue: String?,
    val dueDate: String?,
    val dueDateEpochMillis: Long?,
    val autoExpire24h: Boolean,
    val actionItems: List<String>,
    val tags: List<String>,
    val isPlaceholderResponse: Boolean,
)

data class SnapItem(
    val id: Long,
    val title: String,
    val category: SnapCategory,
    val summary: String,
    val extractedValue: String?,
    val dueDate: String?,
    val dueDateEpochMillis: Long?,
    val autoExpire24h: Boolean,
    val keepForever: Boolean,
    val actionItems: List<ActionChecklistItem>,
    val tags: List<String>,
    val imagePath: String,
    val thumbnailPath: String,
    val isPlaceholderResponse: Boolean,
    val createdAtMillis: Long,
) {
    val isExpiringActive: Boolean
        get() = autoExpire24h && !keepForever
}
