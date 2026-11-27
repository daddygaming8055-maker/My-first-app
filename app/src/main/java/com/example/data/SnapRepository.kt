package com.example.data

import android.net.Uri
import com.example.ai.AiRepository
import com.example.ai.SamplePreset
import com.example.model.ActionChecklistItem
import com.example.model.SnapItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class SnapRepository(
    private val dao: SnapItemDao,
    private val imageStorage: ImageStorageHelper,
    private val aiRepository: AiRepository,
) {
    companion object {
        private const val TWENTY_FOUR_HOURS_MS = 24L * 60L * 60L * 1000L
    }

    val allItems: Flow<List<SnapItem>> = dao.observeAllItems().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun pruneExpiredItems() {
        val cutoff = System.currentTimeMillis() - TWENTY_FOUR_HOURS_MS
        val expired = dao.getExpiredItems(cutoff)
        expired.forEach { entity ->
            imageStorage.deleteFiles(entity.imagePath, entity.thumbnailPath)
        }
        dao.deleteExpiredItems(cutoff)
    }

    suspend fun processUploadedUri(uri: Uri): SnapItem {
        val stored = imageStorage.saveFromUri(uri)
        val analyzed = try {
            aiRepository.analyzeScreenshot(stored.fullImageFile, samplePreset = null)
        } catch (e: Exception) {
            imageStorage.deleteFiles(stored.fullImageFile.absolutePath, stored.thumbnailFile.absolutePath)
            throw e
        }
        return persistAnalyzedItem(analyzed, stored)
    }

    suspend fun processSamplePreset(preset: SamplePreset): SnapItem {
        val stored = imageStorage.saveFromDrawable(preset.drawableRes)
        val analyzed = try {
            aiRepository.analyzeScreenshot(stored.fullImageFile, samplePreset = preset)
        } catch (e: Exception) {
            imageStorage.deleteFiles(stored.fullImageFile.absolutePath, stored.thumbnailFile.absolutePath)
            throw e
        }
        return persistAnalyzedItem(analyzed, stored)
    }

    suspend fun toggleActionItem(snapId: Long, actionItemId: String) {
        val entity = dao.getById(snapId) ?: return
        val updated = SnapItemEntity.parseActionItems(entity.actionItemsJson).map { item ->
            if (item.id == actionItemId) item.copy(isCompleted = !item.isCompleted) else item
        }
        dao.updateActionItems(snapId, SnapItemEntity.encodeActionItems(updated))
    }

    suspend fun toggleKeepForever(snapId: Long) {
        val entity = dao.getById(snapId) ?: return
        dao.updateKeepForever(snapId, !entity.keepForever)
    }

    suspend fun deleteItem(item: SnapItem) {
        dao.deleteById(item.id)
        imageStorage.deleteFiles(item.imagePath, item.thumbnailPath)
    }

    private suspend fun persistAnalyzedItem(
        analyzed: com.example.model.AnalyzedScreenshot,
        stored: StoredScreenshotFiles,
    ): SnapItem {
        val checklist = analyzed.actionItems.mapIndexed { index, text ->
            ActionChecklistItem(
                id = "${UUID.randomUUID()}_$index",
                text = text,
                isCompleted = false,
            )
        }
        val entity = SnapItemEntity(
            title = analyzed.title,
            category = analyzed.category.name,
            summary = analyzed.summary,
            extractedValue = analyzed.extractedValue,
            dueDate = analyzed.dueDate,
            dueDateEpochMillis = analyzed.dueDateEpochMillis,
            autoExpire24h = analyzed.autoExpire24h,
            keepForever = false,
            actionItemsJson = SnapItemEntity.encodeActionItems(checklist),
            tagsCsv = analyzed.tags.joinToString(","),
            imagePath = stored.fullImageFile.absolutePath,
            thumbnailPath = stored.thumbnailFile.absolutePath,
            isPlaceholderResponse = analyzed.isPlaceholderResponse,
            createdAtMillis = System.currentTimeMillis(),
        )
        val insertedId = dao.insertItem(entity)
        return entity.copy(id = insertedId).toDomain()
    }
}
