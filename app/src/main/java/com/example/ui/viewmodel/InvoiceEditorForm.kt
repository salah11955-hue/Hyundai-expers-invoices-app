package com.example.ui.viewmodel

import com.example.data.local.InvoiceEntity
import com.example.data.local.InvoiceItemEntity
import com.example.data.local.InvoicePaymentEntity
import com.example.data.local.InvoiceWithDetails
import com.example.model.Currency
import com.example.model.DocumentType
import com.example.model.PaymentMethod
import com.example.model.SignatureCodec
import com.example.model.SignaturePoint
import com.example.model.WorkshopSettings

data class InvoiceEditorForm(
    val id: Long = 0L,
    val documentType: DocumentType = DocumentType.MAINTENANCE_INVOICE,
    val documentNumber: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
    val currency: Currency = Currency.YER,
    val customerName: String = "",
    val customerPhone: String = "",
    val vehicleModel: String = "",
    val plateNumber: String = "",
    val vinNumber: String = "",
    val odometer: String = "",
    val laborCostText: String = "",
    val discountText: String = "",
    val taxRateText: String = "",
    val notes: String = "",
    val signerName: String = "",
    val signatureStrokes: List<List<SignaturePoint>> = emptyList(),
    val items: List<InvoiceItemEntity> = emptyList(),
    val payments: List<InvoicePaymentEntity> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val laborCost: Double get() = laborCostText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val discountAmount: Double get() = discountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val taxRatePercent: Double get() = taxRateText.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 0.0

    val itemsTotal: Double get() = items.sumOf { it.quantity * it.unitPrice }
    val subtotal: Double get() = itemsTotal + laborCost
    val afterDiscount: Double get() = (subtotal - discountAmount).coerceAtLeast(0.0)
    val taxAmount: Double get() = if (taxRatePercent > 0.0) afterDiscount * (taxRatePercent / 100.0) else 0.0
    val grandTotal: Double get() = afterDiscount + taxAmount
    val totalPaid: Double get() = payments.sumOf { it.amount }
    val remainingBalance: Double get() = (grandTotal - totalPaid).coerceAtLeast(0.0)

    fun toEntities(): Triple<InvoiceEntity, List<InvoiceItemEntity>, List<InvoicePaymentEntity>> {
        val inv = InvoiceEntity(
            id = id,
            documentType = documentType.name,
            documentNumber = documentNumber.trim(),
            timestampMillis = timestampMillis,
            currencyCode = currency.code,
            customerName = customerName.trim(),
            customerPhone = customerPhone.trim(),
            vehicleModel = vehicleModel.trim(),
            plateNumber = plateNumber.trim(),
            vinNumber = vinNumber.trim(),
            odometer = odometer.trim(),
            laborCost = laborCost,
            discountAmount = discountAmount,
            taxRatePercent = taxRatePercent,
            notes = notes.trim(),
            signaturePointsJson = SignatureCodec.encode(signatureStrokes),
            signerName = signerName.trim(),
            createdAtMillis = createdAtMillis,
            updatedAtMillis = System.currentTimeMillis()
        )
        return Triple(inv, items, payments)
    }

    companion object {
        fun newBlank(settings: WorkshopSettings, initialNumber: String, docType: DocumentType = DocumentType.MAINTENANCE_INVOICE): InvoiceEditorForm {
            val taxDefault = if (docType == DocumentType.TAX_INVOICE && settings.defaultTaxPercent == 0.0) {
                15.0
            } else {
                settings.defaultTaxPercent
            }
            return InvoiceEditorForm(
                documentType = docType,
                documentNumber = initialNumber,
                timestampMillis = System.currentTimeMillis(),
                currency = settings.defaultCurrency,
                taxRateText = if (taxDefault > 0.0) formatNumInput(taxDefault) else ""
            )
        }

        fun fromDetails(details: InvoiceWithDetails): InvoiceEditorForm {
            val inv = details.invoice
            return InvoiceEditorForm(
                id = inv.id,
                documentType = details.docType,
                documentNumber = inv.documentNumber,
                timestampMillis = inv.timestampMillis,
                currency = details.currency,
                customerName = inv.customerName,
                customerPhone = inv.customerPhone,
                vehicleModel = inv.vehicleModel,
                plateNumber = inv.plateNumber,
                vinNumber = inv.vinNumber,
                odometer = inv.odometer,
                laborCostText = if (inv.laborCost > 0) formatNumInput(inv.laborCost) else "",
                discountText = if (inv.discountAmount > 0) formatNumInput(inv.discountAmount) else "",
                taxRateText = if (inv.taxRatePercent > 0) formatNumInput(inv.taxRatePercent) else "",
                notes = inv.notes,
                signerName = inv.signerName,
                signatureStrokes = SignatureCodec.decode(inv.signaturePointsJson),
                items = details.sortedItems,
                payments = details.payments,
                createdAtMillis = inv.createdAtMillis
            )
        }

        private fun formatNumInput(v: Double): String {
            return if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
        }
    }
}
