package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.FarmerColumn
import com.example.data.FarmerRecord
import com.example.data.FarmerRepository
import com.example.domain.FarmerJsonCodec
import com.example.domain.JsonParseResult
import com.example.domain.NidOcrParser
import com.example.domain.RestorePreview
import com.example.domain.XlsxExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class AppTab { RECORDS, OCR, EXPORT }
enum class RecordsViewMode { CARDS, TABLE }

data class FarmerUiState(
    val records: List<FarmerRecord> = emptyList(),
    val filteredRecords: List<FarmerRecord> = emptyList(),
    val duplicateNids: Set<String> = emptySet(),
    val searchQuery: String = "",
    val selectedTab: AppTab = AppTab.RECORDS,
    val viewMode: RecordsViewMode = RecordsViewMode.CARDS,
    val exportColumns: Set<FarmerColumn> = FarmerColumn.entries.toSet(),
    val restoreMergeMode: Boolean = true,
    val editingRecord: FarmerRecord? = null,
    val showEditModal: Boolean = false,
    val recordToDelete: FarmerRecord? = null,
    val restorePreview: RestorePreview? = null,
    val isBusy: Boolean = false
) {
    val totalCount: Int get() = records.size
    val selectedCount: Int get() = records.count { it.selected }
    val duplicateGroupCount: Int get() = duplicateNids.size
    val allSelected: Boolean get() = records.isNotEmpty() && selectedCount == records.size
}

class FarmerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: FarmerRepository =
        FarmerRepository(AppDatabase.getInstance(application).farmerDao())

    private val _localState = MutableStateFlow(FarmerUiState())
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val uiState: StateFlow<FarmerUiState> = combine(
        repository.allRecords,
        _localState
    ) { records, local ->
        val filtered = if (local.searchQuery.isBlank()) {
            records
        } else {
            records.filter { it.matchesQuery(local.searchQuery) }
        }
        val nidCounts = mutableMapOf<String, Int>()
        records.forEach { rec ->
            val key = rec.normalizedNid()
            if (key.isNotEmpty()) {
                nidCounts[key] = (nidCounts[key] ?: 0) + 1
            }
        }
        val dupNids = nidCounts.filterValues { it > 1 }.keys
        local.copy(
            records = records,
            filteredRecords = filtered,
            duplicateNids = dupNids
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FarmerUiState()
    )

    fun selectTab(tab: AppTab) {
        _localState.update { it.copy(selectedTab = tab) }
    }

    fun setViewMode(mode: RecordsViewMode) {
        _localState.update { it.copy(viewMode = mode) }
    }

    fun updateSearchQuery(query: String) {
        _localState.update { it.copy(searchQuery = query) }
    }

    fun toggleExportColumn(column: FarmerColumn) {
        _localState.update { state ->
            val next = state.exportColumns.toMutableSet()
            if (column in next) {
                if (next.size > 1) next.remove(column)
            } else {
                next.add(column)
            }
            state.copy(exportColumns = next)
        }
    }

    fun selectAllExportColumns() {
        _localState.update { it.copy(exportColumns = FarmerColumn.entries.toSet()) }
    }

    fun selectCoreExportColumns() {
        _localState.update {
            it.copy(
                exportColumns = setOf(
                    FarmerColumn.FARMER_NAME,
                    FarmerColumn.FATHER_NAME,
                    FarmerColumn.DOB,
                    FarmerColumn.NID,
                    FarmerColumn.MOBILE,
                    FarmerColumn.VILLAGE
                )
            )
        }
    }

    fun setRestoreMergeMode(merge: Boolean) {
        _localState.update { it.copy(restoreMergeMode = merge) }
    }

    fun openAddModal(prefillOcrText: String = "") {
        val parsed = NidOcrParser.parse(prefillOcrText)
        val draft = FarmerRecord(
            selected = true,
            farmerName = parsed.farmerName,
            fatherName = parsed.fatherName,
            motherName = parsed.motherName,
            dob = parsed.dob,
            nid = parsed.nid
        )
        _localState.update { it.copy(editingRecord = draft, showEditModal = true) }
    }

    fun openEditModal(record: FarmerRecord) {
        _localState.update { it.copy(editingRecord = record, showEditModal = true) }
    }

    fun closeEditModal() {
        _localState.update { it.copy(editingRecord = null, showEditModal = false) }
    }

    fun requestDelete(record: FarmerRecord) {
        _localState.update { it.copy(recordToDelete = record) }
    }

    fun cancelDelete() {
        _localState.update { it.copy(recordToDelete = null) }
    }

    fun confirmDelete() {
        val target = _localState.value.recordToDelete ?: return
        _localState.update { it.copy(recordToDelete = null, showEditModal = false, editingRecord = null) }
        viewModelScope.launch {
            repository.deleteById(target.id)
            _messages.emit("রেকর্ডটি মুছে ফেলা হয়েছে।")
        }
    }

    fun saveRecord(record: FarmerRecord, navigateToList: Boolean = false) {
        viewModelScope.launch {
            repository.save(record)
            _localState.update { state ->
                state.copy(
                    showEditModal = false,
                    editingRecord = null,
                    selectedTab = if (navigateToList) AppTab.RECORDS else state.selectedTab
                )
            }
            val msg = if (record.id == 0L) "নতুন কৃষক তালিকায় যুক্ত হয়েছে।" else "কৃষকের তথ্য আপডেট হয়েছে।"
            _messages.emit(msg)
        }
    }

    fun toggleSelection(record: FarmerRecord, selected: Boolean) {
        viewModelScope.launch {
            repository.setSelected(record.id, selected)
        }
    }

    fun toggleSelectAll(selectAll: Boolean) {
        viewModelScope.launch {
            repository.setAllSelected(selectAll)
        }
    }

    fun exportSelectedToXlsxUri(uri: Uri) {
        val snapshot = uiState.value
        val selectedRows = snapshot.records.filter { it.selected }
        if (selectedRows.isEmpty()) {
            emitMessage("আগে অন্তত একটি সারি বাছাই করুন।")
            return
        }
        val columns = FarmerColumn.entries.filter { it in snapshot.exportColumns }
        viewModelScope.launch {
            _localState.update { it.copy(isBusy = true) }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = getApplication<Application>().contentResolver
                    resolver.openOutputStream(uri)?.use { out ->
                        XlsxExporter.writeXlsx(out, selectedRows, columns)
                    } ?: error("ফাইল খোলা যায়নি")
                }
            }
            _localState.update { it.copy(isBusy = false) }
            result.onSuccess {
                _messages.emit("${selectedRows.size}টি রেকর্ড XLSX ফাইলে সংরক্ষিত হয়েছে।")
            }.onFailure {
                _messages.emit("XLSX সংরক্ষণ ব্যর্থ হয়েছে: ${it.localizedMessage ?: "অজানা ত্রুটি"}")
            }
        }
    }

    fun shareSelectedXlsx(context: Context) {
        val snapshot = uiState.value
        val selectedRows = snapshot.records.filter { it.selected }
        if (selectedRows.isEmpty()) {
            emitMessage("আগে অন্তত একটি সারি বাছাই করুন।")
            return
        }
        val columns = FarmerColumn.entries.filter { it in snapshot.exportColumns }
        viewModelScope.launch {
            _localState.update { it.copy(isBusy = true) }
            val shareUriResult = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                    val file = File(dir, XlsxExporter.DEFAULT_FILENAME)
                    FileOutputStream(file).use { out ->
                        XlsxExporter.writeXlsx(out, selectedRows, columns)
                    }
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                }
            }
            _localState.update { it.copy(isBusy = false) }
            shareUriResult.onSuccess { uri ->
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = XlsxExporter.MIME_TYPE
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "XLSX ফাইল শেয়ার করুন"))
            }.onFailure {
                _messages.emit("শেয়ার করতে সমস্যা হয়েছে।")
            }
        }
    }

    fun exportBackupJsonToUri(uri: Uri) {
        val records = uiState.value.records
        viewModelScope.launch {
            _localState.update { it.copy(isBusy = true) }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = FarmerJsonCodec.exportBackupJson(records)
                    val resolver = getApplication<Application>().contentResolver
                    resolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("ফাইল খোলা যায়নি")
                }
            }
            _localState.update { it.copy(isBusy = false) }
            result.onSuccess {
                _messages.emit("${records.size}টি রেকর্ডের JSON ব্যাকআপ সংরক্ষিত হয়েছে।")
            }.onFailure {
                _messages.emit("ব্যাকআপ সংরক্ষণ ব্যর্থ হয়েছে: ${it.localizedMessage ?: "অজানা ত্রুটি"}")
            }
        }
    }

    fun shareBackupJson(context: Context) {
        val records = uiState.value.records
        viewModelScope.launch {
            _localState.update { it.copy(isBusy = true) }
            val shareUriResult = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                    val file = File(dir, FarmerJsonCodec.defaultBackupFilename())
                    val json = FarmerJsonCodec.exportBackupJson(records)
                    file.writeText(json, Charsets.UTF_8)
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                }
            }
            _localState.update { it.copy(isBusy = false) }
            shareUriResult.onSuccess { uri ->
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "JSON ব্যাকআপ শেয়ার করুন"))
            }.onFailure {
                _messages.emit("ব্যাকআপ শেয়ার করতে সমস্যা হয়েছে।")
            }
        }
    }

    fun importBackupJsonFromUri(uri: Uri) {
        val merge = _localState.value.restoreMergeMode
        viewModelScope.launch {
            _localState.update { it.copy(isBusy = true) }
            val parseResult = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = getApplication<Application>().contentResolver
                    val rawText = resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: return@runCatching JsonParseResult.InvalidJson
                    val existing = repository.getAllSnapshot()
                    FarmerJsonCodec.buildRestorePreview(rawText, existing, merge)
                }.getOrElse { JsonParseResult.InvalidJson }
            }
            _localState.update { it.copy(isBusy = false) }
            when (parseResult) {
                is JsonParseResult.Success -> {
                    _localState.update { it.copy(restorePreview = parseResult.preview) }
                }
                JsonParseResult.InvalidJson -> emitMessage("সঠিক JSON ফাইল নয়।")
                JsonParseResult.MissingRecordsArray -> emitMessage("ব্যাকআপ ফাইলে records অ্যারে পাওয়া যায়নি।")
            }
        }
    }

    fun closeRestorePreview() {
        _localState.update { it.copy(restorePreview = null) }
    }

    fun commitPendingRestore(uniqueOnly: Boolean) {
        val preview = _localState.value.restorePreview ?: return
        val target = if (uniqueOnly) preview.uniqueRecords else preview.allRecords
        _localState.update { it.copy(restorePreview = null, isBusy = true) }
        viewModelScope.launch {
            repository.restoreRecords(target, merge = preview.merge)
            _localState.update { it.copy(isBusy = false, selectedTab = AppTab.RECORDS) }
            val message = if (uniqueOnly) {
                "${target.size}টি ইউনিক রেকর্ড রিস্টোর হয়েছে (${preview.duplicateSkippedCount}টি বাদ)।"
            } else {
                "${target.size}টি রেকর্ড রিস্টোর হয়েছে।"
            }
            _messages.emit(message)
        }
    }

    fun hasDuplicateNid(nid: String, excludeId: Long = 0L): Boolean {
        val key = nid.replace(Regex("\\s+"), "").trim()
        if (key.isEmpty()) return false
        return uiState.value.records.any { it.id != excludeId && it.normalizedNid() == key }
    }

    private fun emitMessage(message: String) {
        viewModelScope.launch { _messages.emit(message) }
    }
}
