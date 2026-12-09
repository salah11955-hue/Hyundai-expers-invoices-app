package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.model.Currency
import com.example.model.DocumentType

@Entity(tableName = "invoices")
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val documentType: String = DocumentType.MAINTENANCE_INVOICE.name,
    val documentNumber: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
    val currencyCode: String = Currency.YER.code,
    val customerName: String = "",
    val customerPhone: String = "",
    val vehicleModel: String = "",
    val plateNumber: String = "",
    val vinNumber: String = "",
    val odometer: String = "",
    val laborCost: Double = 0.0,
    val discountAmount: Double = 0.0,
    val taxRatePercent: Double = 0.0,
    val notes: String = "",
    val signaturePointsJson: String = "",
    val signerName: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "invoice_items",
    foreignKeys = [
        ForeignKey(
            entity = InvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("invoiceId")]
)
data class InvoiceItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long = 0,
    val name: String = "",
    val itemType: String = "PART",
    val quantity: Double = 1.0,
    val unitPrice: Double = 0.0,
    val sortOrder: Int = 0
) {
    val lineTotal: Double get() = quantity * unitPrice
}

@Entity(
    tableName = "invoice_payments",
    foreignKeys = [
        ForeignKey(
            entity = InvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("invoiceId")]
)
data class InvoicePaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long = 0,
    val amount: Double = 0.0,
    val method: String = "CASH",
    val paymentDateMillis: Long = System.currentTimeMillis(),
    val note: String = ""
)

@Entity(tableName = "catalog_items")
data class CatalogItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val itemType: String = "PART",
    val defaultPrice: Double = 0.0
)

@Entity(tableName = "note_templates")
data class NoteTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String
)

data class InvoiceWithDetails(
    @Embedded val invoice: InvoiceEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "invoiceId"
    )
    val items: List<InvoiceItemEntity> = emptyList(),
    @Relation(
        parentColumn = "id",
        entityColumn = "invoiceId"
    )
    val payments: List<InvoicePaymentEntity> = emptyList()
) {
    val docType: DocumentType get() = DocumentType.fromName(invoice.documentType)
    val currency: Currency get() = Currency.fromCode(invoice.currencyCode)
    val sortedItems: List<InvoiceItemEntity> get() = items.sortedBy { it.sortOrder }
    val itemsTotal: Double get() = items.sumOf { it.lineTotal }
    val subtotal: Double get() = itemsTotal + invoice.laborCost
    val afterDiscount: Double get() = (subtotal - invoice.discountAmount).coerceAtLeast(0.0)
    val taxAmount: Double
        get() = if (invoice.taxRatePercent > 0.0) afterDiscount * (invoice.taxRatePercent / 100.0) else 0.0
    val grandTotal: Double get() = afterDiscount + taxAmount
    val totalPaid: Double get() = payments.sumOf { it.amount }
    val remainingBalance: Double get() = (grandTotal - totalPaid).coerceAtLeast(0.0)
}
