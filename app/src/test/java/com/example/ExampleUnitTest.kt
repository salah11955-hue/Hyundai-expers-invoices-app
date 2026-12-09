package com.example

import com.example.backup.CsvAndJsonBackupManager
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun invoiceFinancialCalculationsAreAccurate() {
        val details = InvoiceWithDetails(
            invoice = InvoiceEntity(
                id = 1L,
                documentType = DocumentType.TAX_INVOICE.name,
                documentNumber = "TAX-1000",
                currencyCode = Currency.SAR.code,
                customerName = "أحمد محمد",
                laborCost = 200.0,
                discountAmount = 50.0,
                taxRatePercent = 15.0
            ),
            items = listOf(
                InvoiceItemEntity(name = "طقم فحمات أمامي", itemType = "PART", quantity = 2.0, unitPrice = 150.0),
                InvoiceItemEntity(name = "فحص كمبيوتر", itemType = "SERVICE", quantity = 1.0, unitPrice = 50.0)
            ),
            payments = listOf(
                InvoicePaymentEntity(amount = 300.0, method = PaymentMethod.CARD_NETWORK.name)
            )
        )

        // itemsTotal = 350, + labor 200 = 550, - discount 50 = 500, + 15% tax = 575, paid = 300, remaining = 275
        assertEquals(350.0, details.itemsTotal, 0.01)
        assertEquals(550.0, details.subtotal, 0.01)
        assertEquals(500.0, details.afterDiscount, 0.01)
        assertEquals(75.0, details.taxAmount, 0.01)
        assertEquals(575.0, details.grandTotal, 0.01)
        assertEquals(275.0, details.remainingBalance, 0.01)

        val csv = CsvAndJsonBackupManager.buildSalesCsv(listOf(details))
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("TAX-1000"))
        assertTrue(csv.contains("أحمد محمد"))
    }

    @Test
    fun signatureCodecRoundTripPreservesStrokes() {
        val strokes = listOf(
            listOf(SignaturePoint(0.1f, 0.2f), SignaturePoint(0.8f, 0.7f)),
            listOf(SignaturePoint(0.3f, 0.4f))
        )
        val encoded = SignatureCodec.encode(strokes)
        val decoded = SignatureCodec.decode(encoded)
        assertEquals(2, decoded.size)
        assertEquals(2, decoded[0].size)
        assertEquals(0.1f, decoded[0][0].x, 0.001f)
        assertEquals(0.7f, decoded[0][1].y, 0.001f)
    }

    @Test
    fun workshopSettingsDefaultFooterMatchesSpecification() {
        val defaults = WorkshopSettings()
        assertEquals("خبراء هونداي وفورد", defaults.footerTitleAr)
        assertEquals("HYUNDAI & FORD EXPERTS", defaults.footerTitleEn)
        assertEquals("775008077", defaults.footerPrimaryPhone)
        assertEquals("775254589 - 775001082", defaults.footerExtraPhones)
        assertEquals("khobara.hy@gmail.com", defaults.footerEmail)
        assertEquals("صنعاء - بيت معياد - شارع 45 - قبل مطعم الخطيب", defaults.footerAddress)
    }
}
