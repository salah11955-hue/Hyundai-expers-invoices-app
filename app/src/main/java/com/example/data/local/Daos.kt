package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface InvoiceDao {
    @Transaction
    @Query("SELECT * FROM invoices ORDER BY timestampMillis DESC, id DESC")
    fun observeAllInvoicesWithDetails(): Flow<List<InvoiceWithDetails>>

    @Transaction
    @Query("SELECT * FROM invoices ORDER BY timestampMillis DESC, id DESC")
    suspend fun getAllInvoicesWithDetailsOnce(): List<InvoiceWithDetails>

    @Transaction
    @Query("SELECT * FROM invoices WHERE id = :id")
    fun observeInvoiceWithDetails(id: Long): Flow<InvoiceWithDetails?>

    @Transaction
    @Query("SELECT * FROM invoices WHERE id = :id")
    suspend fun getInvoiceWithDetailsOnce(id: Long): InvoiceWithDetails?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: InvoiceEntity): Long

    @Update
    suspend fun updateInvoice(invoice: InvoiceEntity)

    @Query("DELETE FROM invoices WHERE id = :id")
    suspend fun deleteInvoiceById(id: Long)

    @Query("DELETE FROM invoices")
    suspend fun deleteAllInvoices()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<InvoiceItemEntity>)

    @Query("DELETE FROM invoice_items WHERE invoiceId = :invoiceId")
    suspend fun deleteItemsByInvoiceId(invoiceId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(payments: List<InvoicePaymentEntity>)

    @Query("DELETE FROM invoice_payments WHERE invoiceId = :invoiceId")
    suspend fun deletePaymentsByInvoiceId(invoiceId: Long)

    @Transaction
    suspend fun saveFullInvoice(
        invoice: InvoiceEntity,
        items: List<InvoiceItemEntity>,
        payments: List<InvoicePaymentEntity>
    ): Long {
        val savedId = if (invoice.id == 0L) {
            insertInvoice(invoice)
        } else {
            updateInvoice(invoice)
            invoice.id
        }
        deleteItemsByInvoiceId(savedId)
        if (items.isNotEmpty()) {
            insertItems(items.mapIndexed { idx, item ->
                item.copy(id = 0, invoiceId = savedId, sortOrder = idx)
            })
        }
        deletePaymentsByInvoiceId(savedId)
        if (payments.isNotEmpty()) {
            insertPayments(payments.map { payment ->
                payment.copy(id = 0, invoiceId = savedId)
            })
        }
        return savedId
    }
}

@Dao
interface CatalogDao {
    @Query("SELECT * FROM catalog_items ORDER BY itemType ASC, name ASC")
    fun observeAllCatalogItems(): Flow<List<CatalogItemEntity>>

    @Query("SELECT * FROM catalog_items ORDER BY itemType ASC, name ASC")
    suspend fun getAllCatalogItemsOnce(): List<CatalogItemEntity>

    @Query("SELECT COUNT(*) FROM catalog_items")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCatalogItem(item: CatalogItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CatalogItemEntity>)

    @Delete
    suspend fun deleteCatalogItem(item: CatalogItemEntity)

    @Query("DELETE FROM catalog_items")
    suspend fun deleteAll()
}

@Dao
interface NoteTemplateDao {
    @Query("SELECT * FROM note_templates ORDER BY id ASC")
    fun observeAllTemplates(): Flow<List<NoteTemplateEntity>>

    @Query("SELECT * FROM note_templates ORDER BY id ASC")
    suspend fun getAllTemplatesOnce(): List<NoteTemplateEntity>

    @Query("SELECT COUNT(*) FROM note_templates")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: NoteTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(templates: List<NoteTemplateEntity>)

    @Delete
    suspend fun deleteTemplate(template: NoteTemplateEntity)

    @Query("DELETE FROM note_templates")
    suspend fun deleteAll()
}
