package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.Currency
import com.example.model.DocumentType
import com.example.model.WorkshopSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.workshopDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "khubara_workshop_settings"
)

class WorkshopSettingsRepository(private val context: Context) {

    private object Keys {
        val DEFAULT_CURRENCY = stringPreferencesKey("default_currency")
        val NEXT_INV_SEQ = intPreferencesKey("next_inv_seq")
        val NEXT_TAX_SEQ = intPreferencesKey("next_tax_seq")
        val NEXT_QUOTE_SEQ = intPreferencesKey("next_quote_seq")
        val DEFAULT_TAX_PERCENT = doublePreferencesKey("default_tax_percent")

        val SHOW_TIME_IN_PDF = booleanPreferencesKey("show_time_in_pdf")
        val SHOW_TAX_IN_PDF = booleanPreferencesKey("show_tax_in_pdf")
        val SHOW_DISCOUNT_IN_PDF = booleanPreferencesKey("show_discount_in_pdf")
        val SHOW_VEHICLE_IN_PDF = booleanPreferencesKey("show_vehicle_in_pdf")
        val SHOW_PAYMENTS_IN_PDF = booleanPreferencesKey("show_payments_in_pdf")
        val SHOW_WATERMARK_IN_PDF = booleanPreferencesKey("show_watermark_in_pdf")
        val SHOW_SIGNATURE_IN_PDF = booleanPreferencesKey("show_signature_in_pdf")
        val SHOW_FOOTER_IN_PDF = booleanPreferencesKey("show_footer_in_pdf")

        val FOOTER_TITLE_AR = stringPreferencesKey("footer_title_ar")
        val FOOTER_TITLE_EN = stringPreferencesKey("footer_title_en")
        val FOOTER_DESC = stringPreferencesKey("footer_desc")
        val FOOTER_ADDRESS = stringPreferencesKey("footer_address")
        val FOOTER_PRIMARY_PHONE = stringPreferencesKey("footer_primary_phone")
        val FOOTER_EXTRA_PHONES = stringPreferencesKey("footer_extra_phones")
        val FOOTER_EMAIL = stringPreferencesKey("footer_email")

        val SEED_COMPLETED = booleanPreferencesKey("seed_completed")
    }

    val settingsFlow: Flow<WorkshopSettings> = context.workshopDataStore.data.map { prefs ->
        val defaults = WorkshopSettings()
        WorkshopSettings(
            defaultCurrency = Currency.fromCode(prefs[Keys.DEFAULT_CURRENCY] ?: defaults.defaultCurrency.code),
            nextInvoiceSeq = prefs[Keys.NEXT_INV_SEQ] ?: defaults.nextInvoiceSeq,
            nextTaxInvoiceSeq = prefs[Keys.NEXT_TAX_SEQ] ?: defaults.nextTaxInvoiceSeq,
            nextQuoteSeq = prefs[Keys.NEXT_QUOTE_SEQ] ?: defaults.nextQuoteSeq,
            defaultTaxPercent = prefs[Keys.DEFAULT_TAX_PERCENT] ?: defaults.defaultTaxPercent,
            showTimeInPdf = prefs[Keys.SHOW_TIME_IN_PDF] ?: defaults.showTimeInPdf,
            showTaxInPdf = prefs[Keys.SHOW_TAX_IN_PDF] ?: defaults.showTaxInPdf,
            showDiscountInPdf = prefs[Keys.SHOW_DISCOUNT_IN_PDF] ?: defaults.showDiscountInPdf,
            showVehicleDetailsInPdf = prefs[Keys.SHOW_VEHICLE_IN_PDF] ?: defaults.showVehicleDetailsInPdf,
            showPaymentsInPdf = prefs[Keys.SHOW_PAYMENTS_IN_PDF] ?: defaults.showPaymentsInPdf,
            showWatermarkInPdf = prefs[Keys.SHOW_WATERMARK_IN_PDF] ?: defaults.showWatermarkInPdf,
            showSignatureInPdf = prefs[Keys.SHOW_SIGNATURE_IN_PDF] ?: defaults.showSignatureInPdf,
            showFooterInPdf = prefs[Keys.SHOW_FOOTER_IN_PDF] ?: defaults.showFooterInPdf,
            footerTitleAr = prefs[Keys.FOOTER_TITLE_AR] ?: defaults.footerTitleAr,
            footerTitleEn = prefs[Keys.FOOTER_TITLE_EN] ?: defaults.footerTitleEn,
            footerDescription = prefs[Keys.FOOTER_DESC] ?: defaults.footerDescription,
            footerAddress = prefs[Keys.FOOTER_ADDRESS] ?: defaults.footerAddress,
            footerPrimaryPhone = prefs[Keys.FOOTER_PRIMARY_PHONE] ?: defaults.footerPrimaryPhone,
            footerExtraPhones = prefs[Keys.FOOTER_EXTRA_PHONES] ?: defaults.footerExtraPhones,
            footerEmail = prefs[Keys.FOOTER_EMAIL] ?: defaults.footerEmail
        )
    }

    suspend fun getSettingsOnce(): WorkshopSettings = settingsFlow.first()

    suspend fun updateSettings(transform: (WorkshopSettings) -> WorkshopSettings) {
        context.workshopDataStore.edit { prefs ->
            val current = WorkshopSettings(
                defaultCurrency = Currency.fromCode(prefs[Keys.DEFAULT_CURRENCY] ?: Currency.YER.code),
                nextInvoiceSeq = prefs[Keys.NEXT_INV_SEQ] ?: 1000,
                nextTaxInvoiceSeq = prefs[Keys.NEXT_TAX_SEQ] ?: 1000,
                nextQuoteSeq = prefs[Keys.NEXT_QUOTE_SEQ] ?: 1000,
                defaultTaxPercent = prefs[Keys.DEFAULT_TAX_PERCENT] ?: 0.0,
                showTimeInPdf = prefs[Keys.SHOW_TIME_IN_PDF] ?: true,
                showTaxInPdf = prefs[Keys.SHOW_TAX_IN_PDF] ?: true,
                showDiscountInPdf = prefs[Keys.SHOW_DISCOUNT_IN_PDF] ?: true,
                showVehicleDetailsInPdf = prefs[Keys.SHOW_VEHICLE_IN_PDF] ?: true,
                showPaymentsInPdf = prefs[Keys.SHOW_PAYMENTS_IN_PDF] ?: true,
                showWatermarkInPdf = prefs[Keys.SHOW_WATERMARK_IN_PDF] ?: true,
                showSignatureInPdf = prefs[Keys.SHOW_SIGNATURE_IN_PDF] ?: true,
                showFooterInPdf = prefs[Keys.SHOW_FOOTER_IN_PDF] ?: true,
                footerTitleAr = prefs[Keys.FOOTER_TITLE_AR] ?: "خبراء هونداي وفورد",
                footerTitleEn = prefs[Keys.FOOTER_TITLE_EN] ?: "HYUNDAI & FORD EXPERTS",
                footerDescription = prefs[Keys.FOOTER_DESC] ?: "لصيانة وفحص السيارات بأحدث الأجهزة الإلكترونية",
                footerAddress = prefs[Keys.FOOTER_ADDRESS] ?: "صنعاء - بيت معياد - شارع 45 - قبل مطعم الخطيب",
                footerPrimaryPhone = prefs[Keys.FOOTER_PRIMARY_PHONE] ?: "775008077",
                footerExtraPhones = prefs[Keys.FOOTER_EXTRA_PHONES] ?: "775254589 - 775001082",
                footerEmail = prefs[Keys.FOOTER_EMAIL] ?: "khobara.hy@gmail.com"
            )
            val updated = transform(current)
            prefs[Keys.DEFAULT_CURRENCY] = updated.defaultCurrency.code
            prefs[Keys.NEXT_INV_SEQ] = updated.nextInvoiceSeq.coerceAtLeast(1)
            prefs[Keys.NEXT_TAX_SEQ] = updated.nextTaxInvoiceSeq.coerceAtLeast(1)
            prefs[Keys.NEXT_QUOTE_SEQ] = updated.nextQuoteSeq.coerceAtLeast(1)
            prefs[Keys.DEFAULT_TAX_PERCENT] = updated.defaultTaxPercent.coerceIn(0.0, 100.0)
            prefs[Keys.SHOW_TIME_IN_PDF] = updated.showTimeInPdf
            prefs[Keys.SHOW_TAX_IN_PDF] = updated.showTaxInPdf
            prefs[Keys.SHOW_DISCOUNT_IN_PDF] = updated.showDiscountInPdf
            prefs[Keys.SHOW_VEHICLE_IN_PDF] = updated.showVehicleDetailsInPdf
            prefs[Keys.SHOW_PAYMENTS_IN_PDF] = updated.showPaymentsInPdf
            prefs[Keys.SHOW_WATERMARK_IN_PDF] = updated.showWatermarkInPdf
            prefs[Keys.SHOW_SIGNATURE_IN_PDF] = updated.showSignatureInPdf
            prefs[Keys.SHOW_FOOTER_IN_PDF] = updated.showFooterInPdf
            prefs[Keys.FOOTER_TITLE_AR] = updated.footerTitleAr
            prefs[Keys.FOOTER_TITLE_EN] = updated.footerTitleEn
            prefs[Keys.FOOTER_DESC] = updated.footerDescription
            prefs[Keys.FOOTER_ADDRESS] = updated.footerAddress
            prefs[Keys.FOOTER_PRIMARY_PHONE] = updated.footerPrimaryPhone
            prefs[Keys.FOOTER_EXTRA_PHONES] = updated.footerExtraPhones
            prefs[Keys.FOOTER_EMAIL] = updated.footerEmail
        }
    }

    suspend fun peekNextNumber(docType: DocumentType): String {
        val settings = getSettingsOnce()
        return when (docType) {
            DocumentType.MAINTENANCE_INVOICE -> "${docType.defaultPrefix}-${settings.nextInvoiceSeq}"
            DocumentType.TAX_INVOICE -> "${docType.defaultPrefix}-${settings.nextTaxInvoiceSeq}"
            DocumentType.QUOTE -> "${docType.defaultPrefix}-${settings.nextQuoteSeq}"
        }
    }

    suspend fun consumeNextNumber(docType: DocumentType): String {
        var assigned = ""
        updateSettings { settings ->
            when (docType) {
                DocumentType.MAINTENANCE_INVOICE -> {
                    assigned = "${docType.defaultPrefix}-${settings.nextInvoiceSeq}"
                    settings.copy(nextInvoiceSeq = settings.nextInvoiceSeq + 1)
                }
                DocumentType.TAX_INVOICE -> {
                    assigned = "${docType.defaultPrefix}-${settings.nextTaxInvoiceSeq}"
                    settings.copy(nextTaxInvoiceSeq = settings.nextTaxInvoiceSeq + 1)
                }
                DocumentType.QUOTE -> {
                    assigned = "${docType.defaultPrefix}-${settings.nextQuoteSeq}"
                    settings.copy(nextQuoteSeq = settings.nextQuoteSeq + 1)
                }
            }
        }
        return assigned
    }

    suspend fun incrementCounterIfMatches(docType: DocumentType, usedNumber: String) {
        val settings = getSettingsOnce()
        val expected = when (docType) {
            DocumentType.MAINTENANCE_INVOICE -> "${docType.defaultPrefix}-${settings.nextInvoiceSeq}"
            DocumentType.TAX_INVOICE -> "${docType.defaultPrefix}-${settings.nextTaxInvoiceSeq}"
            DocumentType.QUOTE -> "${docType.defaultPrefix}-${settings.nextQuoteSeq}"
        }
        if (usedNumber.trim() == expected) {
            consumeNextNumber(docType)
        }
    }

    suspend fun isSeedCompleted(): Boolean {
        return context.workshopDataStore.data.first()[Keys.SEED_COMPLETED] ?: false
    }

    suspend fun markSeedCompleted() {
        context.workshopDataStore.edit { prefs ->
            prefs[Keys.SEED_COMPLETED] = true
        }
    }
}
