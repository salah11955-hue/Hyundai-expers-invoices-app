package com.example.model

data class WorkshopSettings(
    val defaultCurrency: Currency = Currency.YER,
    val nextInvoiceSeq: Int = 1000,
    val nextTaxInvoiceSeq: Int = 1000,
    val nextQuoteSeq: Int = 1000,
    val defaultTaxPercent: Double = 0.0,
    // PDF visibility controls
    val showTimeInPdf: Boolean = true,
    val showTaxInPdf: Boolean = true,
    val showDiscountInPdf: Boolean = true,
    val showVehicleDetailsInPdf: Boolean = true,
    val showPaymentsInPdf: Boolean = true,
    val showWatermarkInPdf: Boolean = true,
    val showSignatureInPdf: Boolean = true,
    val showFooterInPdf: Boolean = true,
    // Editable Official Footer
    val footerTitleAr: String = "خبراء هونداي وفورد",
    val footerTitleEn: String = "HYUNDAI & FORD EXPERTS",
    val footerDescription: String = "لصيانة وفحص السيارات بأحدث الأجهزة الإلكترونية",
    val footerAddress: String = "صنعاء - بيت معياد - شارع 45 - قبل مطعم الخطيب",
    val footerPrimaryPhone: String = "775008077",
    val footerExtraPhones: String = "775254589 - 775001082",
    val footerEmail: String = "khobara.hy@gmail.com"
)
