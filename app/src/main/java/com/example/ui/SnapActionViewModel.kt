package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiAiRepository
import com.example.ai.SamplePreset
import com.example.data.IcsGenerator
import com.example.data.ImageStorageHelper
import com.example.data.SnapDatabase
import com.example.data.SnapRepository
import com.example.model.SnapCategory
import com.example.model.SnapItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "SnapActionViewModel"

data class SnapActionUiState(
    val items: List<SnapItem> = emptyList(),
    val totalItemCount: Int = 0,
    val categoryCounts: Map<SnapCategory, Int> = emptyMap(),
    val searchQuery: String = "",
    val selectedCategory: SnapCategory? = null,
    val isAnalyzing: Boolean = false,
    val analyzingLabel: String = "",
    val analysisError: String? = null,
    val fullScreenItem: SnapItem? = null,
    val showSampleSheet: Boolean = false,
    val showAiInfoDialog: Boolean = false,
)

class SnapActionViewModel(
    private val repository: SnapRepository,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow<SnapCategory?>(null)
    private val _isAnalyzing = MutableStateFlow(false)
    private val _analyzingLabel = MutableStateFlow("")
    private val _analysisError = MutableStateFlow<String?>(null)
    private val _fullScreenItemId = MutableStateFlow<Long?>(null)
    private val _showSampleSheet = MutableStateFlow(false)
    private val _showAiInfoDialog = MutableStateFlow(false)

    private val _snackbarEvent = MutableStateFlow<String?>(null)
    val snackbarEvent: StateFlow<String?> = _snackbarEvent.asStateFlow()

    private val _pendingIcsItem = MutableStateFlow<SnapItem?>(null)
    val pendingIcsItem: StateFlow<SnapItem?> = _pendingIcsItem.asStateFlow()

    val uiState: StateFlow<SnapActionUiState> = combine(
        repository.allItems,
        _searchQuery,
        _selectedCategory,
        _isAnalyzing,
        _analyzingLabel,
        _analysisError,
        _fullScreenItemId,
        _showSampleSheet,
        _showAiInfoDialog,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val allItems = values[0] as List<SnapItem>
        val query = values[1] as String
        val selectedCat = values[2] as SnapCategory?
        val analyzing = values[3] as Boolean
        val analyzingText = values[4] as String
        val error = values[5] as String?
        val fullScreenId = values[6] as Long?
        val showSamples = values[7] as Boolean
        val showAiInfo = values[8] as Boolean

        val counts = SnapCategory.entries.associateWith { cat ->
            allItems.count { it.category == cat }
        }

        val normalizedQuery = query.trim().lowercase()
        val filtered = allItems.filter { item ->
            val matchesCategory = selectedCat == null || item.category == selectedCat
            val matchesQuery = if (normalizedQuery.isEmpty()) {
                true
            } else {
                item.title.lowercase().contains(normalizedQuery) ||
                    item.summary.lowercase().contains(normalizedQuery) ||
                    item.category.displayName.lowercase().contains(normalizedQuery) ||
                    (item.extractedValue?.lowercase()?.contains(normalizedQuery) == true) ||
                    (item.dueDate?.lowercase()?.contains(normalizedQuery) == true) ||
                    item.tags.any { it.lowercase().contains(normalizedQuery) } ||
                    item.actionItems.any { it.text.lowercase().contains(normalizedQuery) }
            }
            matchesCategory && matchesQuery
        }

        SnapActionUiState(
            items = filtered,
            totalItemCount = allItems.size,
            categoryCounts = counts,
            searchQuery = query,
            selectedCategory = selectedCat,
            isAnalyzing = analyzing,
            analyzingLabel = analyzingText,
            analysisError = error,
            fullScreenItem = fullScreenId?.let { id -> allItems.firstOrNull { it.id == id } },
            showSampleSheet = showSamples,
            showAiInfoDialog = showAiInfo,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SnapActionUiState(),
    )

    init {
        viewModelScope.launch {
            runCatching { repository.pruneExpiredItems() }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onCategorySelected(category: SnapCategory?) {
        _selectedCategory.value = category
    }

    fun onUploadUriSelected(uri: Uri) {
        viewModelScope.launch {
            _analysisError.value = null
            _isAnalyzing.value = true
            _analyzingLabel.value = "Analyzing screenshot with Gemini Vision…"
            try {
                val created = repository.processUploadedUri(uri)
                _selectedCategory.value = null
                _snackbarEvent.value = "Saved \"${created.title}\""
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Screenshot upload analysis failed", e)
                _analysisError.value = e.localizedMessage ?: "Failed to analyze screenshot."
            } finally {
                _isAnalyzing.value = false
                _analyzingLabel.value = ""
            }
        }
    }

    fun onLoadSamplePreset(preset: SamplePreset) {
        _showSampleSheet.value = false
        viewModelScope.launch {
            _analysisError.value = null
            _isAnalyzing.value = true
            _analyzingLabel.value = "Analyzing ${preset.label} with Gemini…"
            try {
                val created = repository.processSamplePreset(preset)
                _selectedCategory.value = null
                _snackbarEvent.value = "Analyzed: ${created.title}"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Sample preset analysis failed", e)
                _analysisError.value = e.localizedMessage ?: "Failed to analyze sample screenshot."
            } finally {
                _isAnalyzing.value = false
                _analyzingLabel.value = ""
            }
        }
    }

    fun onLoadAllSamples() {
        _showSampleSheet.value = false
        viewModelScope.launch {
            _analysisError.value = null
            _isAnalyzing.value = true
            _analyzingLabel.value = "Analyzing 3 sample screenshots with Gemini…"
            try {
                SamplePreset.entries.forEach { preset ->
                    repository.processSamplePreset(preset)
                }
                _selectedCategory.value = null
                _snackbarEvent.value = "Analyzed 3 sample screenshots"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Batch sample analysis failed", e)
                _analysisError.value = e.localizedMessage ?: "Failed to analyze sample screenshots."
            } finally {
                _isAnalyzing.value = false
                _analyzingLabel.value = ""
            }
        }
    }

    fun onDismissAnalysisError() {
        _analysisError.value = null
    }

    fun onToggleActionItem(snapId: Long, actionItemId: String) {
        viewModelScope.launch {
            repository.toggleActionItem(snapId, actionItemId)
        }
    }

    fun onToggleKeepForever(snapId: Long) {
        viewModelScope.launch {
            repository.toggleKeepForever(snapId)
        }
    }

    fun onDeleteItem(item: SnapItem) {
        viewModelScope.launch {
            if (_fullScreenItemId.value == item.id) {
                _fullScreenItemId.value = null
            }
            repository.deleteItem(item)
            _snackbarEvent.value = "Deleted \"${item.title}\""
        }
    }

    fun onOpenFullScreen(item: SnapItem) {
        _fullScreenItemId.value = item.id
    }

    fun onCloseFullScreen() {
        _fullScreenItemId.value = null
    }

    fun onShowSampleSheet(show: Boolean) {
        _showSampleSheet.value = show
    }

    fun onShowAiInfoDialog(show: Boolean) {
        _showAiInfoDialog.value = show
    }

    fun onRequestDownloadIcs(item: SnapItem) {
        _pendingIcsItem.value = item
    }

    fun onIcsDestinationChosen(context: Context, destinationUri: Uri?) {
        val item = _pendingIcsItem.getAndSetNull() ?: return
        if (destinationUri == null) return

        viewModelScope.launch {
            try {
                val icsContent = IcsGenerator.buildIcsContent(item)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(destinationUri)?.use { output ->
                        output.write(icsContent.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("Could not open calendar file for writing.")
                }
                _snackbarEvent.value = "Saved calendar reminder (.ics)"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to write .ics file", e)
                _snackbarEvent.value = e.localizedMessage ?: "Failed to save .ics reminder."
            }
        }
    }

    fun onCopiedValue(value: String) {
        _snackbarEvent.value = "Copied \"$value\" to clipboard"
    }

    fun onSnackbarShown() {
        _snackbarEvent.value = null
    }

    private fun <T> MutableStateFlow<T?>.getAndSetNull(): T? {
        var captured: T? = null
        update { current ->
            captured = current
            null
        }
        return captured
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appContext = context.applicationContext
            val dao = SnapDatabase.getInstance(appContext).snapItemDao()
            val storage = ImageStorageHelper(appContext)
            val aiRepository = GeminiAiRepository()
            val repository = SnapRepository(dao, storage, aiRepository)
            return SnapActionViewModel(repository) as T
        }
    }
}
