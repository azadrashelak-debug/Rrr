package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.domain.FarmerJsonCodec
import com.example.domain.XlsxExporter
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.ExportBackupTab
import com.example.ui.components.FarmerEditDialog
import com.example.ui.components.FarmerListContent
import com.example.ui.components.OcrEntryTab
import com.example.ui.components.RestorePreviewDialog

@Composable
fun MainScreen(viewModel: FarmerViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = state.selectedTab != AppTab.RECORDS) {
        viewModel.selectTab(AppTab.RECORDS)
    }

    // SAF zero-permission launchers
    val createXlsxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(XlsxExporter.MIME_TYPE)
    ) { uri ->
        if (uri != null) viewModel.exportSelectedToXlsxUri(uri)
    }

    val createBackupJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackupJsonToUri(uri)
    }

    val openBackupJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importBackupJsonFromUri(uri)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (state.selectedTab == AppTab.RECORDS) {
                    ExtendedFloatingActionButton(
                        onClick = { viewModel.openAddModal() },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.PersonAdd,
                                contentDescription = null
                            )
                        },
                        text = { Text(stringResource(R.string.action_add_farmer)) },
                        modifier = Modifier.testTag("fab_add_farmer")
                    )
                }
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        NavigationBarItem(
                            selected = state.selectedTab == AppTab.RECORDS,
                            onClick = { viewModel.selectTab(AppTab.RECORDS) },
                            icon = {
                                Icon(
                                    imageVector = if (state.selectedTab == AppTab.RECORDS) Icons.Rounded.People else Icons.Outlined.PeopleOutline,
                                    contentDescription = null
                                )
                            },
                            label = { Text(stringResource(R.string.nav_records)) },
                            modifier = Modifier.testTag("nav_records")
                        )
                        NavigationBarItem(
                            selected = state.selectedTab == AppTab.OCR,
                            onClick = { viewModel.selectTab(AppTab.OCR) },
                            icon = {
                                Icon(
                                    imageVector = if (state.selectedTab == AppTab.OCR) Icons.Rounded.DocumentScanner else Icons.Outlined.DocumentScanner,
                                    contentDescription = null
                                )
                            },
                            label = { Text(stringResource(R.string.nav_ocr)) },
                            modifier = Modifier.testTag("nav_ocr")
                        )
                        NavigationBarItem(
                            selected = state.selectedTab == AppTab.EXPORT,
                            onClick = { viewModel.selectTab(AppTab.EXPORT) },
                            icon = {
                                Icon(
                                    imageVector = if (state.selectedTab == AppTab.EXPORT) Icons.Rounded.FileDownload else Icons.Outlined.FileDownload,
                                    contentDescription = null
                                )
                            },
                            label = { Text(stringResource(R.string.nav_export)) },
                            modifier = Modifier.testTag("nav_export")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.width(8.dp))
                        NavigationRailItem(
                            selected = state.selectedTab == AppTab.RECORDS,
                            onClick = { viewModel.selectTab(AppTab.RECORDS) },
                            icon = {
                                Icon(
                                    imageVector = if (state.selectedTab == AppTab.RECORDS) Icons.Rounded.People else Icons.Outlined.PeopleOutline,
                                    contentDescription = null
                                )
                            },
                            label = { Text(stringResource(R.string.nav_records)) }
                        )
                        NavigationRailItem(
                            selected = state.selectedTab == AppTab.OCR,
                            onClick = { viewModel.selectTab(AppTab.OCR) },
                            icon = {
                                Icon(
                                    imageVector = if (state.selectedTab == AppTab.OCR) Icons.Rounded.DocumentScanner else Icons.Outlined.DocumentScanner,
                                    contentDescription = null
                                )
                            },
                            label = { Text(stringResource(R.string.nav_ocr)) }
                        )
                        NavigationRailItem(
                            selected = state.selectedTab == AppTab.EXPORT,
                            onClick = { viewModel.selectTab(AppTab.EXPORT) },
                            icon = {
                                Icon(
                                    imageVector = if (state.selectedTab == AppTab.EXPORT) Icons.Rounded.FileDownload else Icons.Outlined.FileDownload,
                                    contentDescription = null
                                )
                            },
                            label = { Text(stringResource(R.string.nav_export)) }
                        )
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = if (state.selectedTab == AppTab.RECORDS) {
                        Modifier.widthIn(max = 920.dp)
                    } else {
                        Modifier.widthIn(max = 640.dp)
                    }

                    Crossfade(
                        targetState = state.selectedTab,
                        label = "tab_crossfade",
                        modifier = contentModifier
                    ) { tab ->
                        when (tab) {
                            AppTab.RECORDS -> FarmerListContent(
                                state = state,
                                onSearchChange = viewModel::updateSearchQuery,
                                onViewModeChange = viewModel::setViewMode,
                                onToggleSelectAll = viewModel::toggleSelectAll,
                                onToggleSelection = viewModel::toggleSelection,
                                onEditRecord = viewModel::openEditModal,
                                onAddClick = { viewModel.openAddModal() },
                                onOcrClick = { viewModel.selectTab(AppTab.OCR) }
                            )

                            AppTab.OCR -> OcrEntryTab(
                                hasDuplicateNid = { nid -> viewModel.hasDuplicateNid(nid) },
                                onSaveFarmer = { record -> viewModel.saveRecord(record, navigateToList = true) }
                            )

                            AppTab.EXPORT -> ExportBackupTab(
                                state = state,
                                onToggleColumn = viewModel::toggleExportColumn,
                                onSelectAllColumns = viewModel::selectAllExportColumns,
                                onSelectCoreColumns = viewModel::selectCoreExportColumns,
                                onExportXlsxSave = {
                                    createXlsxLauncher.launch(XlsxExporter.DEFAULT_FILENAME)
                                },
                                onExportXlsxShare = { viewModel.shareSelectedXlsx(context) },
                                onBackupJsonSave = {
                                    createBackupJsonLauncher.launch(FarmerJsonCodec.defaultBackupFilename())
                                },
                                onBackupJsonShare = { viewModel.shareBackupJson(context) },
                                onToggleMergeMode = viewModel::setRestoreMergeMode,
                                onRestoreJsonPick = {
                                    openBackupJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Add / Edit / Verify Modal
    val editing = state.editingRecord
    if (state.showEditModal && editing != null) {
        FarmerEditDialog(
            initialRecord = editing,
            hasDuplicateNid = viewModel::hasDuplicateNid,
            onSave = { updated -> viewModel.saveRecord(updated) },
            onDeleteRequest = viewModel::requestDelete,
            onDismiss = viewModel::closeEditModal
        )
    }

    // Delete Confirmation Dialog
    val pendingDelete = state.recordToDelete
    if (pendingDelete != null) {
        DeleteConfirmDialog(
            record = pendingDelete,
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::cancelDelete
        )
    }

    // JSON Restore Preview Dialog
    val preview = state.restorePreview
    if (preview != null) {
        RestorePreviewDialog(
            preview = preview,
            onConfirmUnique = { viewModel.commitPendingRestore(uniqueOnly = true) },
            onConfirmAll = { viewModel.commitPendingRestore(uniqueOnly = false) },
            onDismiss = viewModel::closeRestorePreview
        )
    }
}
