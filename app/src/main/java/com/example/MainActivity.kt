package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.data.IcsGenerator
import com.example.ui.SnapActionScreen
import com.example.ui.SnapActionViewModel
import com.example.ui.theme.SnapActionTheme

class MainActivity : ComponentActivity() {

    private val viewModel: SnapActionViewModel by viewModels {
        SnapActionViewModel.Factory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            SnapActionTheme {
                val context = LocalContext.current
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val snackbarMessage by viewModel.snackbarEvent.collectAsStateWithLifecycle()
                val pendingIcsItem by viewModel.pendingIcsItem.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }

                val photoPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia(),
                ) { uri ->
                    if (uri != null) {
                        viewModel.onUploadUriSelected(uri)
                    }
                }

                val createIcsLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("text/calendar"),
                ) { uri ->
                    viewModel.onIcsDestinationChosen(context, uri)
                }

                LaunchedEffect(pendingIcsItem) {
                    val item = pendingIcsItem ?: return@LaunchedEffect
                    createIcsLauncher.launch(IcsGenerator.suggestedFileName(item))
                }

                LaunchedEffect(snackbarMessage) {
                    val message = snackbarMessage ?: return@LaunchedEffect
                    snackbarHostState.showSnackbar(message)
                    viewModel.onSnackbarShown()
                }

                SnapActionScreen(
                    uiState = uiState,
                    snackbarHostState = snackbarHostState,
                    onUploadClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    onOpenSampleSheet = { viewModel.onShowSampleSheet(true) },
                    onCloseSampleSheet = { viewModel.onShowSampleSheet(false) },
                    onSelectSamplePreset = viewModel::onLoadSamplePreset,
                    onLoadAllSamples = viewModel::onLoadAllSamples,
                    onSearchQueryChange = viewModel::onSearchQueryChanged,
                    onCategorySelected = viewModel::onCategorySelected,
                    onPreviewItem = viewModel::onOpenFullScreen,
                    onClosePreview = viewModel::onCloseFullScreen,
                    onCopyValue = { value ->
                        copyTextToClipboard(context, value)
                        viewModel.onCopiedValue(value)
                    },
                    onDownloadIcs = viewModel::onRequestDownloadIcs,
                    onToggleChecklistItem = viewModel::onToggleActionItem,
                    onToggleKeepForever = viewModel::onToggleKeepForever,
                    onDeleteItem = viewModel::onDeleteItem,
                    onShowAiInfo = viewModel::onShowAiInfoDialog,
                    onDismissError = viewModel::onDismissAnalysisError,
                )
            }
        }
    }

    private fun copyTextToClipboard(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("SnapAction Value", text))
    }
}
