package com.example.backup

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.CatalogItemEntity
import com.example.data.local.InvoiceEntity
import com.example.data.local.InvoiceItemEntity
import com.example.data.local.InvoicePaymentEntity
import com.example.data.local.InvoiceWithDetails
import com.example.data.local.NoteTemplateEntity
import com.example.data.local.WorkshopSettingsRepository
import com.example.model.Currency
import com.example.model.FormatUtils
import com.example.model.WorkshopSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object CsvAndJsonBackupManager {

    fun buildSalesCsv(invoices: List<InvoiceWithDetails>): String {
        val sb = StringBuilder()
        // UTF-8 BOM for clean Arabic rendering in Excel
        sb.append('\uFEFF')
        sb.appendLine("رقم المستند,النوع,التاريخ,العملة,اسم العميل,الجوال,المركبة,رقم اللوحة,الشاسيه,العداد,مجموع البنود,أجور اليد,الخصم,الضريبة,الإجمالي النهائي,المحصل,المتبقي,الملاحظات")
        invoices.forEach { d ->
            val inv = d.invoice
            val row = listOf(
                inv.documentNumber,
                d.docType.titleAr,
                FormatUtils.formatDateTime(inv.timestampMillis, true),
                d.currency.nameAr,
                inv.customerName,
                inv.customerPhone,
                inv.vehicleModel,
                inv.plateNumber,
                inv.vinNumber,
                inv.odometer,
                FormatUtils.formatAmount(d.itemsTotal),
                FormatUtils.formatAmount(inv.laborCost),
                FormatUtils.formatAmount(inv.discountAmount),
                FormatUtils.formatAmount(d.taxAmount),
                FormatUtils.formatAmount(d.grandTotal),
                FormatUtils.formatAmount(d.totalPaid),
                FormatUtils.formatAmount(d.remainingBalance),
                inv.notes
            ).joinToString(",") { escapeCsv(it) }
            sb.appendLine(row)
        }
        return sb.toString()
    }

    suspend fun writeCsvToCacheFile(context: Context, invoices: List<InvoiceWithDetails>): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "khubara_sales_${System.currentTimeMillis()}.csv")
            file.writeText(buildSalesCsv(invoices), Charsets.UTF_8)
            file
        }

    suspend fun exportFullJsonBackup(
        db: AppDatabase,
        settingsRepo: WorkshopSettingsRepository
    ): String = withContext(Dispatchers.IO) {
        val invoices = db.invoiceDao().getAllInvoicesWithDetailsOnce()
        val catalog = db.catalogDao().getAllCatalogItemsOnce()
        val templates = db.noteTemplateDao().getAllTemplatesOnce()
        val settings = settingsRepo.getSettingsOnce()

        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAtMillis", System.currentTimeMillis())

        root.put("settings", JSONObject().apply {
            put("defaultCurrency", settings.defaultCurrency.code)
            put("nextInvoiceSeq", settings.nextInvoiceSeq)
            put("nextTaxInvoiceSeq", settings.nextTaxInvoiceSeq)
            put("nextQuoteSeq", settings.nextQuoteSeq)
            put("defaultTaxPercent", settings.defaultTaxPercent)
            put("showTimeInPdf", settings.showTimeInPdf)
            put("showTaxInPdf", settings.showTaxInPdf)
            put("showDiscountInPdf", settings.showDiscountInPdf)
            put("showVehicleDetailsInPdf", settings.showVehicleDetailsInPdf)
            put("showPaymentsInPdf", settings.showPaymentsInPdf)
            put("showWatermarkInPdf", settings.showWatermarkInPdf)
            put("showSignatureInPdf", settings.showSignatureInPdf)
            put("showFooterInPdf", settings.showFooterInPdf)
            put("footerTitleAr", settings.footerTitleAr)
            put("footerTitleEn", settings.footerTitleEn)
            put("footerDescription", settings.footerDescription)
            put("footerAddress", settings.footerAddress)
            put("footerPrimaryPhone", settings.footerPrimaryPhone)
            put("footerExtraPhones", settings.footerExtraPhones)
            put("footerEmail", settings.footerEmail)
        })

        val invArr = JSONArray()
        invoices.forEach { d ->
            val inv = d.invoice
            val obj = JSONObject().apply {
                put("documentType", inv.documentType)
                put("documentNumber", inv.documentNumber)
                put("timestampMillis", inv.timestampMillis)
                put("currencyCode", inv.currencyCode)
                put("customerName", inv.customerName)
                put("customerPhone", inv.customerPhone)
                put("vehicleModel", inv.vehicleModel)
                put("plateNumber", inv.plateNumber)
                put("vinNumber", inv.vinNumber)
                put("odometer", inv.odometer)
                put("laborCost", inv.laborCost)
                put("discountAmount", inv.discountAmount)
                put("taxRatePercent", inv.taxRatePercent)
                put("notes", inv.notes)
                put("signaturePointsJson", inv.signaturePointsJson)
                put("signerName", inv.signerName)
                put("createdAtMillis", inv.createdAtMillis)
                put("updatedAtMillis", inv.updatedAtMillis)
            }
            val itemsArr = JSONArray()
            d.sortedItems.forEach { item ->
                itemsArr.put(JSONObject().apply {
                    put("name", item.name)
                    put("itemType", item.itemType)
                    put("quantity", item.quantity)
                    put("unitPrice", item.unitPrice)
                    put("sortOrder", item.sortOrder)
                })
            }
            obj.put("items", itemsArr)

            val payArr = JSONArray()
            d.payments.forEach { p ->
                payArr.put(JSONObject().apply {
                    put("amount", p.amount)
                    put("method", p.method)
                    put("paymentDateMillis", p.paymentDateMillis)
                    put("note", p.note)
                })
            }
            obj.put("payments", payArr)
            invArr.put(obj)
        }
        root.put("invoices", invArr)

        val catArr = JSONArray()
        catalog.forEach { c ->
            catArr.put(JSONObject().apply {
                put("name", c.name)
                put("itemType", c.itemType)
                put("defaultPrice", c.defaultPrice)
            })
        }
        root.put("catalogItems", catArr)

        val tplArr = JSONArray()
        templates.forEach { t ->
            tplArr.put(JSONObject().apply {
                put("title", t.title)
                put("content", t.content)
            })
        }
        root.put("noteTemplates", tplArr)

        root.toString(2)
    }

    suspend fun writeBackupToCacheFile(
        context: Context,
        db: AppDatabase,
        settingsRepo: WorkshopSettingsRepository
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "khubara_backup_${System.currentTimeMillis()}.json")
        file.writeText(exportFullJsonBackup(db, settingsRepo), Charsets.UTF_8)
        file
    }

    suspend fun restoreFullJsonBackup(
        jsonString: String,
        replaceExisting: Boolean,
        db: AppDatabase,
        settingsRepo: WorkshopSettingsRepository
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(jsonString)
            if (replaceExisting) {
                db.invoiceDao().deleteAllInvoices()
                db.catalogDao().deleteAll()
                db.noteTemplateDao().deleteAll()
            }

            root.optJSONObject("settings")?.let { s ->
                val defaults = WorkshopSettings()
                settingsRepo.updateSettings {
                    WorkshopSettings(
                        defaultCurrency = Currency.fromCode(s.optString("defaultCurrency", defaults.defaultCurrency.code)),
                        nextInvoiceSeq = s.optInt("nextInvoiceSeq", defaults.nextInvoiceSeq),
                        nextTaxInvoiceSeq = s.optInt("nextTaxInvoiceSeq", defaults.nextTaxInvoiceSeq),
                        nextQuoteSeq = s.optInt("nextQuoteSeq", defaults.nextQuoteSeq),
                        defaultTaxPercent = s.optDouble("defaultTaxPercent", defaults.defaultTaxPercent),
                        showTimeInPdf = s.optBoolean("showTimeInPdf", defaults.showTimeInPdf),
                        showTaxInPdf = s.optBoolean("showTaxInPdf", defaults.showTaxInPdf),
                        showDiscountInPdf = s.optBoolean("showDiscountInPdf", defaults.showDiscountInPdf),
                        showVehicleDetailsInPdf = s.optBoolean("showVehicleDetailsInPdf", defaults.showVehicleDetailsInPdf),
                        showPaymentsInPdf = s.optBoolean("showPaymentsInPdf", defaults.showPaymentsInPdf),
                        showWatermarkInPdf = s.optBoolean("showWatermarkInPdf", defaults.showWatermarkInPdf),
                        showSignatureInPdf = s.optBoolean("showSignatureInPdf", defaults.showSignatureInPdf),
                        showFooterInPdf = s.optBoolean("showFooterInPdf", defaults.showFooterInPdf),
                        footerTitleAr = s.optString("footerTitleAr", defaults.footerTitleAr),
                        footerTitleEn = s.optString("footerTitleEn", defaults.footerTitleEn),
                        footerDescription = s.optString("footerDescription", defaults.footerDescription),
                        footerAddress = s.optString("footerAddress", defaults.footerAddress),
                        footerPrimaryPhone = s.optString("footerPrimaryPhone", defaults.footerPrimaryPhone),
                        footerExtraPhones = s.optString("footerExtraPhones", defaults.footerExtraPhones),
                        footerEmail = s.optString("footerEmail", defaults.footerEmail)
                    )
                }
            }

            var restoredInvoices = 0
            val invArr = root.optJSONArray("invoices") ?: JSONArray()
            for (i in 0 until invArr.length()) {
                val obj = invArr.getJSONObject(i)
                val entity = InvoiceEntity(
                    documentType = obj.optString("documentType"),
                    documentNumber = obj.optString("documentNumber"),
                    timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis()),
                    currencyCode = obj.optString("currencyCode", Currency.YER.code),
                    customerName = obj.optString("customerName"),
                    customerPhone = obj.optString("customerPhone"),
                    vehicleModel = obj.optString("vehicleModel"),
                    plateNumber = obj.optString("plateNumber"),
                    vinNumber = obj.optString("vinNumber"),
                    odometer = obj.optString("odometer"),
                    laborCost = obj.optDouble("laborCost", 0.0),
                    discountAmount = obj.optDouble("discountAmount", 0.0),
                    taxRatePercent = obj.optDouble("taxRatePercent", 0.0),
                    notes = obj.optString("notes"),
                    signaturePointsJson = obj.optString("signaturePointsJson"),
                    signerName = obj.optString("signerName"),
                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                    updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                )
                val itemsArr = obj.optJSONArray("items") ?: JSONArray()
                val items = buildList {
                    for (j in 0 until itemsArr.length()) {
                        val it = itemsArr.getJSONObject(j)
                        add(
                            InvoiceItemEntity(
                                name = it.optString("name"),
                                itemType = it.optString("itemType", "PART"),
                                quantity = it.optDouble("quantity", 1.0),
                                unitPrice = it.optDouble("unitPrice", 0.0),
                                sortOrder = it.optInt("sortOrder", j)
                            )
                        )
                    }
                }
                val payArr = obj.optJSONArray("payments") ?: JSONArray()
                val payments = buildList {
                    for (j in 0 until payArr.length()) {
                        val p = payArr.getJSONObject(j)
                        add(
                            InvoicePaymentEntity(
                                amount = p.optDouble("amount", 0.0),
                                method = p.optString("method", "CASH"),
                                paymentDateMillis = p.optLong("paymentDateMillis", System.currentTimeMillis()),
                                note = p.optString("note")
                            )
                        )
                    }
                }
                db.invoiceDao().saveFullInvoice(entity, items, payments)
                restoredInvoices++
            }

            val catArr = root.optJSONArray("catalogItems") ?: JSONArray()
            val catalogItems = buildList {
                for (i in 0 until catArr.length()) {
                    val c = catArr.getJSONObject(i)
                    add(
                        CatalogItemEntity(
                            name = c.optString("name"),
                            itemType = c.optString("itemType", "PART"),
                            defaultPrice = c.optDouble("defaultPrice", 0.0)
                        )
                    )
                }
            }
            if (catalogItems.isNotEmpty()) db.catalogDao().insertAll(catalogItems)

            val tplArr = root.optJSONArray("noteTemplates") ?: JSONArray()
            val templates = buildList {
                for (i in 0 until tplArr.length()) {
                    val t = tplArr.getJSONObject(i)
                    add(
                        NoteTemplateEntity(
                            title = t.optString("title"),
                            content = t.optString("content")
                        )
                    )
                }
            }
            if (templates.isNotEmpty()) db.noteTemplateDao().insertAll(templates)

            restoredInvoices
        }
    }

    private fun escapeCsv(value: String): String {
        val cleaned = value.replace("\r", " ").replace("\n", " ")
        return if (cleaned.contains(",") || cleaned.contains("\"")) {
            "\"${cleaned.replace("\"", "\"\"")}\""
        } else {
            cleaned
        }
    }
}
