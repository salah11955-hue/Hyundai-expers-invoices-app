package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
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
import com.example.pdf.InvoicePdfGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches brand identity`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("فواتير خبراء هونداي", appName)
    }

    @Test
    fun `invoice calculations and pdf generation succeed`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val strokes = listOf(listOf(SignaturePoint(0.1f, 0.2f), SignaturePoint(0.8f, 0.7f)))
        val details = InvoiceWithDetails(
            invoice = InvoiceEntity(
                id = 1L,
                documentType = DocumentType.TAX_INVOICE.name,
                documentNumber = "TAX-1000",
                currencyCode = Currency.SAR.code,
                customerName = "أحمد محمد",
                customerPhone = "775008077",
                vehicleModel = "هونداي سوناتا 2022",
                plateNumber = "أ ب ج 1234",
                vinNumber = "KMHL14JA8NA123456",
                odometer = "85000",
                laborCost = 200.0,
                discountAmount = 50.0,
                taxRatePercent = 15.0,
                notes = "ضمان 30 يوم على أجور اليد",
                signaturePointsJson = SignatureCodec.encode(strokes),
                signerName = "م. خالد"
            ),
            items = listOf(
                InvoiceItemEntity(id = 1, invoiceId = 1, name = "طقم فحمات أمامي", itemType = "PART", quantity = 1.0, unitPrice = 300.0, sortOrder = 0),
                InvoiceItemEntity(id = 2, invoiceId = 1, name = "فحص كمبيوتر", itemType = "SERVICE", quantity = 1.0, unitPrice = 50.0, sortOrder = 1)
            ),
            payments = listOf(
                InvoicePaymentEntity(id = 1, invoiceId = 1, amount = 300.0, method = PaymentMethod.CARD_NETWORK.name)
            )
        )

        // itemsTotal = 350, + labor 200 = 550, - discount 50 = 500, + 15% tax = 575, paid = 300, remaining = 275
        assertEquals(350.0, details.itemsTotal, 0.01)
        assertEquals(575.0, details.grandTotal, 0.01)
        assertEquals(275.0, details.remainingBalance, 0.01)

        val csv = CsvAndJsonBackupManager.buildSalesCsv(listOf(details))
        assertTrue(csv.contains("TAX-1000"))
        assertTrue(csv.contains("أحمد محمد"))

        val pdfFile = InvoicePdfGenerator.generateInvoicePdf(context, details, WorkshopSettings())
        assertTrue(pdfFile.exists())
        assertTrue(pdfFile.length() > 500L)
    }
}
