package com.example.model

enum class DocumentType(
    val titleAr: String,
    val titleEn: String,
    val defaultPrefix: String
) {
    MAINTENANCE_INVOICE(
        titleAr = "فاتورة صيانة",
        titleEn = "MAINTENANCE INVOICE",
        defaultPrefix = "INV"
    ),
    TAX_INVOICE(
        titleAr = "فاتورة ضريبية",
        titleEn = "TAX INVOICE",
        defaultPrefix = "TAX"
    ),
    QUOTE(
        titleAr = "عرض سعر",
        titleEn = "QUOTATION",
        defaultPrefix = "EST"
    );

    companion object {
        fun fromName(name: String): DocumentType =
            entries.firstOrNull { it.name == name } ?: MAINTENANCE_INVOICE
    }
}

enum class Currency(
    val code: String,
    val nameAr: String,
    val symbol: String
) {
    YER(code = "YER", nameAr = "ريال يمني", symbol = "ر.ي"),
    SAR(code = "SAR", nameAr = "ريال سعودي", symbol = "ر.س"),
    USD(code = "USD", nameAr = "دولار أمريكي", symbol = "$");

    companion object {
        fun fromCode(code: String): Currency =
            entries.firstOrNull { it.code == code } ?: YER
    }
}

enum class PaymentMethod(val labelAr: String) {
    CASH("نقدي"),
    CARD_NETWORK("شبكة"),
    BANK_TRANSFER("تحويل بنكي");

    companion object {
        fun fromName(name: String): PaymentMethod =
            entries.firstOrNull { it.name == name } ?: CASH
    }
}

enum class ItemType(val labelAr: String) {
    PART("قطعة غيار"),
    SERVICE("خدمة");

    companion object {
        fun fromName(name: String): ItemType =
            entries.firstOrNull { it.name == name } ?: PART
    }
}
