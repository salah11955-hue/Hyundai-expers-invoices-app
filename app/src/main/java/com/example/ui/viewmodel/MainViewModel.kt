package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.backup.CsvAndJsonBackupManager
import com.example.data.local.AppDatabase
import com.example.data.local.CatalogItemEntity
import com.example.data.local.InvoiceWithDetails
import com.example.data.local.NoteTemplateEntity
import com.example.data.local.WorkshopSettingsRepository
import com.example.data.repository.InvoiceRepository
import com.example.model.Currency
import com.example.model.DocumentType
import com.example.model.WorkshopSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class ReportPeriod(val labelAr: String) {
    TODAY("اليوم"),
    MONTH("هذا الشهر"),
    ALL("الكل")
}

data class CurrencySalesSummary(
    val currency: Currency,
    val invoiceCount: Int,
    val quoteCount: Int,
    val totalSales: Double,
    val totalCollected: Double,
    val totalRemaining: Double
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    val db: AppDatabase = AppDatabase.getInstance(application)
    val settingsRepo = WorkshopSettingsRepository(application)
    val repository = InvoiceRepository(
        invoiceDao = db.invoiceDao(),
        catalogDao = db.catalogDao(),
        noteTemplateDao = db.noteTemplateDao(),
        settingsRepo = settingsRepo
    )

    val settings: StateFlow<WorkshopSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WorkshopSettings())

    val allInvoices: StateFlow<List<InvoiceWithDetails>> = repository.allInvoices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val catalogItems: StateFlow<List<CatalogItemEntity>> = repository.allCatalogItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val noteTemplates: StateFlow<List<NoteTemplateEntity>> = repository.allNoteTemplates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedDocFilter = MutableStateFlow<DocumentType?>(null)
    val selectedDocFilter: StateFlow<DocumentType?> = _selectedDocFilter.asStateFlow()

    private val _reportPeriod = MutableStateFlow(ReportPeriod.MONTH)
    val reportPeriod: StateFlow<ReportPeriod> = _reportPeriod.asStateFlow()

    val filteredInvoices: StateFlow<List<InvoiceWithDetails>> = combine(
        allInvoices,
        _searchQuery,
        _selectedDocFilter
    ) { list, query, docFilter ->
        val q = query.trim().lowercase()
        list.filter { d ->
            val matchesType = docFilter == null || d.docType == docFilter
            val matchesQuery = q.isEmpty() ||
                d.invoice.customerName.lowercase().contains(q) ||
                d.invoice.documentNumber.lowercase().contains(q) ||
                d.invoice.plateNumber.lowercase().contains(q) ||
                d.invoice.customerPhone.lowercase().contains(q) ||
                d.invoice.vehicleModel.lowercase().contains(q)
            matchesType && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredReportInvoices: StateFlow<List<InvoiceWithDetails>> = combine(
        allInvoices,
        _reportPeriod
    ) { list, period ->
        filterByPeriod(list, period)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val salesSummaries: StateFlow<List<CurrencySalesSummary>> = combine(
        filteredReportInvoices,
        settings
    ) { list, currentSettings ->
        val grouped = list.groupBy { it.currency }
        val currenciesToShow = if (grouped.isEmpty()) {
            listOf(currentSettings.defaultCurrency)
        } else {
            Currency.entries.filter { grouped.containsKey(it) }
        }
        currenciesToShow.map { curr ->
            val docs = grouped[curr].orEmpty()
            val invoicesOnly = docs.filter { it.docType != DocumentType.QUOTE }
            val quotesOnly = docs.filter { it.docType == DocumentType.QUOTE }
            CurrencySalesSummary(
                currency = curr,
                invoiceCount = invoicesOnly.size,
                quoteCount = quotesOnly.size,
                totalSales = invoicesOnly.sumOf { it.grandTotal },
                totalCollected = invoicesOnly.sumOf { it.totalPaid },
                totalRemaining = invoicesOnly.sumOf { it.remainingBalance }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureSeededDefaults()
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setDocFilter(type: DocumentType?) {
        _selectedDocFilter.value = type
    }

    fun setReportPeriod(period: ReportPeriod) {
        _reportPeriod.value = period
    }

    fun deleteInvoice(id: Long) {
        viewModelScope.launch { repository.deleteInvoice(id) }
    }

    fun convertQuoteToInvoice(
        quoteId: Long,
        targetType: DocumentType = DocumentType.MAINTENANCE_INVOICE,
        onConverted: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val id = repository.convertQuoteToInvoice(quoteId, targetType)
            if (id != null) onConverted(id)
        }
    }

    fun duplicateInvoice(sourceId: Long, onDuplicated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val newId = repository.duplicateInvoice(sourceId)
            if (newId != null) onDuplicated(newId)
        }
    }

    fun upsertCatalogItem(item: CatalogItemEntity) {
        viewModelScope.launch { repository.upsertCatalogItem(item) }
    }

    fun deleteCatalogItem(item: CatalogItemEntity) {
        viewModelScope.launch { repository.deleteCatalogItem(item) }
    }

    fun upsertNoteTemplate(template: NoteTemplateEntity) {
        viewModelScope.launch { repository.upsertNoteTemplate(template) }
    }

    fun deleteNoteTemplate(template: NoteTemplateEntity) {
        viewModelScope.launch { repository.deleteNoteTemplate(template) }
    }

    fun updateSettings(transform: (WorkshopSettings) -> WorkshopSettings) {
        viewModelScope.launch { settingsRepo.updateSettings(transform) }
    }

    fun resetOfficialFooterDefaults() {
        val def = WorkshopSettings()
        updateSettings {
            it.copy(
                footerTitleAr = def.footerTitleAr,
                footerTitleEn = def.footerTitleEn,
                footerDescription = def.footerDescription,
                footerAddress = def.footerAddress,
                footerPrimaryPhone = def.footerPrimaryPhone,
                footerExtraPhones = def.footerExtraPhones,
                footerEmail = def.footerEmail
            )
        }
    }

    suspend fun exportJsonBackupString(): String {
        return CsvAndJsonBackupManager.exportFullJsonBackup(db, settingsRepo)
    }

    suspend fun restoreJsonBackup(json: String, replaceExisting: Boolean): Result<Int> {
        return CsvAndJsonBackupManager.restoreFullJsonBackup(json, replaceExisting, db, settingsRepo)
    }

    private fun filterByPeriod(list: List<InvoiceWithDetails>, period: ReportPeriod): List<InvoiceWithDetails> {
        if (period == ReportPeriod.ALL) return list
        val cal = Calendar.getInstance()
        if (period == ReportPeriod.TODAY) {
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
        } else {
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
        }
        val startMillis = cal.timeInMillis
        return list.filter { it.invoice.timestampMillis >= startMillis }
    }
}
