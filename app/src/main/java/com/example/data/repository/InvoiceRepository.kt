package com.example.data.repository

import com.example.data.local.CatalogDao
import com.example.data.local.CatalogItemEntity
import com.example.data.local.InvoiceDao
import com.example.data.local.InvoiceEntity
import com.example.data.local.InvoiceItemEntity
import com.example.data.local.InvoicePaymentEntity
import com.example.data.local.InvoiceWithDetails
import com.example.data.local.NoteTemplateDao
import com.example.data.local.NoteTemplateEntity
import com.example.data.local.WorkshopSettingsRepository
import com.example.model.DocumentType
import com.example.model.ItemType
import kotlinx.coroutines.flow.Flow

class InvoiceRepository(
    private val invoiceDao: InvoiceDao,
    private val catalogDao: CatalogDao,
    private val noteTemplateDao: NoteTemplateDao,
    private val settingsRepo: WorkshopSettingsRepository
) {
    val allInvoices: Flow<List<InvoiceWithDetails>> = invoiceDao.observeAllInvoicesWithDetails()
    val allCatalogItems: Flow<List<CatalogItemEntity>> = catalogDao.observeAllCatalogItems()
    val allNoteTemplates: Flow<List<NoteTemplateEntity>> = noteTemplateDao.observeAllTemplates()

    fun observeInvoice(id: Long): Flow<InvoiceWithDetails?> = invoiceDao.observeInvoiceWithDetails(id)

    suspend fun getInvoiceOnce(id: Long): InvoiceWithDetails? = invoiceDao.getInvoiceWithDetailsOnce(id)

    suspend fun saveInvoice(
        invoice: InvoiceEntity,
        items: List<InvoiceItemEntity>,
        payments: List<InvoicePaymentEntity>
    ): Long {
        val now = System.currentTimeMillis()
        val isNew = invoice.id == 0L
        val docType = DocumentType.fromName(invoice.documentType)
        val finalNumber = invoice.documentNumber.trim().ifEmpty {
            settingsRepo.consumeNextNumber(docType)
        }
        if (isNew && invoice.documentNumber.isNotBlank()) {
            settingsRepo.incrementCounterIfMatches(docType, finalNumber)
        }
        val toSave = invoice.copy(
            documentNumber = finalNumber,
            createdAtMillis = if (isNew) now else invoice.createdAtMillis,
            updatedAtMillis = now
        )
        return invoiceDao.saveFullInvoice(toSave, items, payments)
    }

    suspend fun deleteInvoice(id: Long) = invoiceDao.deleteInvoiceById(id)

    suspend fun convertQuoteToInvoice(quoteId: Long, targetType: DocumentType = DocumentType.MAINTENANCE_INVOICE): Long? {
        val existing = invoiceDao.getInvoiceWithDetailsOnce(quoteId) ?: return null
        val newNumber = settingsRepo.consumeNextNumber(targetType)
        val now = System.currentTimeMillis()
        val updated = existing.invoice.copy(
            documentType = targetType.name,
            documentNumber = newNumber,
            updatedAtMillis = now
        )
        return invoiceDao.saveFullInvoice(updated, existing.sortedItems, existing.payments)
    }

    suspend fun duplicateInvoice(sourceId: Long): Long? {
        val existing = invoiceDao.getInvoiceWithDetailsOnce(sourceId) ?: return null
        val docType = existing.docType
        val newNumber = settingsRepo.consumeNextNumber(docType)
        val now = System.currentTimeMillis()
        val cloned = existing.invoice.copy(
            id = 0,
            documentNumber = newNumber,
            timestampMillis = now,
            signaturePointsJson = "",
            signerName = "",
            createdAtMillis = now,
            updatedAtMillis = now
        )
        return invoiceDao.saveFullInvoice(cloned, existing.sortedItems, emptyList())
    }

    suspend fun upsertCatalogItem(item: CatalogItemEntity) {
        catalogDao.insertCatalogItem(item)
    }

    suspend fun deleteCatalogItem(item: CatalogItemEntity) {
        catalogDao.deleteCatalogItem(item)
    }

    suspend fun upsertNoteTemplate(template: NoteTemplateEntity) {
        noteTemplateDao.insertTemplate(template)
    }

    suspend fun deleteNoteTemplate(template: NoteTemplateEntity) {
        noteTemplateDao.deleteTemplate(template)
    }

    suspend fun ensureSeededDefaults() {
        if (settingsRepo.isSeedCompleted()) return

        if (catalogDao.count() == 0) {
            catalogDao.insertAll(
                listOf(
                    CatalogItemEntity(name = "فحص كمبيوتر شامل بأحدث الأجهزة", itemType = ItemType.SERVICE.name, defaultPrice = 5000.0),
                    CatalogItemEntity(name = "تغيير زيت المحرك مع الفلتر الأصلي", itemType = ItemType.SERVICE.name, defaultPrice = 12000.0),
                    CatalogItemEntity(name = "تنظيف بخاخات وحساسات الهواء (GDI)", itemType = ItemType.SERVICE.name, defaultPrice = 8000.0),
                    CatalogItemEntity(name = "فحص كهرباء وضفيرة كاملة", itemType = ItemType.SERVICE.name, defaultPrice = 6000.0),
                    CatalogItemEntity(name = "طقم فحمات فرامل أمامية أصلي", itemType = ItemType.PART.name, defaultPrice = 22000.0),
                    CatalogItemEntity(name = "فلتر هواء محرك أصلي", itemType = ItemType.PART.name, defaultPrice = 4500.0),
                    CatalogItemEntity(name = "بواجي إيريديوم (طقم)", itemType = ItemType.PART.name, defaultPrice = 18000.0),
                    CatalogItemEntity(name = "تغيير زيت القير الأوتوماتيك + البرمجة", itemType = ItemType.SERVICE.name, defaultPrice = 15000.0)
                )
            )
        }

        if (noteTemplateDao.count() == 0) {
            noteTemplateDao.insertAll(
                listOf(
                    NoteTemplateEntity(
                        title = "ضمان الصيانة وأجور اليد (30 يوماً)",
                        content = "تشمل الفاتورة ضماناً لمدة 30 يوماً على أجور اليد والأعطال التي تم إصلاحها، ولا يشمل الضمان القطع الكهربائية أو سوء الاستخدام."
                    ),
                    NoteTemplateEntity(
                        title = "شروط عرض السعر",
                        content = "عرض السعر ساري لمدة 7 أيام من تاريخ الإصدار، وتخضع أسعار قطع الغيار للتوفر في السوق وقت التنفيذ."
                    ),
                    NoteTemplateEntity(
                        title = "ملاحظة فحص واستلام المركبة",
                        content = "تم فحص المركبة وتجربتها بعد الصيانة والتأكد من سلامة التشغيل. الورشة غير مسؤولة عن المقتنيات الشخصية داخل المركبة."
                    )
                )
            )
        }

        settingsRepo.markSeedCompleted()
    }
}
