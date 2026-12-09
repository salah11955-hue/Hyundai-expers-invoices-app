package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.Currency
import com.example.model.WorkshopSettings
import com.example.ui.components.OfficialFooterPreviewCard
import com.example.ui.theme.WorkshopNavy

@Composable
fun SettingsScreen(
    settings: WorkshopSettings,
    onUpdateSettings: ((WorkshopSettings) -> WorkshopSettings) -> Unit,
    onResetFooterDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var invSeqText by remember(settings.nextInvoiceSeq) { mutableStateOf(settings.nextInvoiceSeq.toString()) }
    var taxSeqText by remember(settings.nextTaxInvoiceSeq) { mutableStateOf(settings.nextTaxInvoiceSeq.toString()) }
    var quoteSeqText by remember(settings.nextQuoteSeq) { mutableStateOf(settings.nextQuoteSeq.toString()) }
    var defaultTaxText by remember(settings.defaultTaxPercent) {
        mutableStateOf(
            if (settings.defaultTaxPercent % 1.0 == 0.0) settings.defaultTaxPercent.toInt().toString()
            else settings.defaultTaxPercent.toString()
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "إعدادات الفواتير والـ PDF",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // Currency, Numbering & Tax
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("العملة الافتراضية والترقيم", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Currency.entries.forEach { curr ->
                                FilterChip(
                                    selected = settings.defaultCurrency == curr,
                                    onClick = { onUpdateSettings { it.copy(defaultCurrency = curr) } },
                                    label = { Text("${curr.nameAr} (${curr.symbol})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = WorkshopNavy,
                                        selectedLabelColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("default_currency_${curr.code.lowercase()}")
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = invSeqText,
                                onValueChange = { v ->
                                    invSeqText = v
                                    v.toIntOrNull()?.let { num ->
                                        onUpdateSettings { it.copy(nextInvoiceSeq = num) }
                                    }
                                },
                                label = { Text("تسلسل INV-") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = taxSeqText,
                                onValueChange = { v ->
                                    taxSeqText = v
                                    v.toIntOrNull()?.let { num ->
                                        onUpdateSettings { it.copy(nextTaxInvoiceSeq = num) }
                                    }
                                },
                                label = { Text("تسلسل TAX-") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = quoteSeqText,
                                onValueChange = { v ->
                                    quoteSeqText = v
                                    v.toIntOrNull()?.let { num ->
                                        onUpdateSettings { it.copy(nextQuoteSeq = num) }
                                    }
                                },
                                label = { Text("تسلسل EST-") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = defaultTaxText,
                            onValueChange = { v ->
                                defaultTaxText = v
                                val pct = v.toDoubleOrNull() ?: 0.0
                                onUpdateSettings { it.copy(defaultTaxPercent = pct) }
                            },
                            label = { Text("نسبة الضريبة الافتراضية (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // PDF Visibility Toggles
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "إعدادات الإظهار والإخفاء في الـ PDF",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        PdfToggleRow(
                            title = "إظهار الوقت في التاريخ",
                            subtitle = "عند الإيقاف يظهر التاريخ فقط بدون الساعة",
                            checked = settings.showTimeInPdf,
                            tag = "toggle_show_time",
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showTimeInPdf = v) } }
                        )
                        HorizontalDivider()
                        PdfToggleRow(
                            title = "إظهار الضريبة",
                            subtitle = "عرض سطر نسبة وقيمة الضريبة في الملخص",
                            checked = settings.showTaxInPdf,
                            tag = "toggle_show_tax",
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showTaxInPdf = v) } }
                        )
                        HorizontalDivider()
                        PdfToggleRow(
                            title = "إظهار الخصم",
                            subtitle = "عرض قيمة الخصم في ملخص الفاتورة",
                            checked = settings.showDiscountInPdf,
                            tag = "toggle_show_discount",
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showDiscountInPdf = v) } }
                        )
                        HorizontalDivider()
                        PdfToggleRow(
                            title = "إظهار بيانات السيارة",
                            subtitle = "المركبة، رقم اللوحة، رقم الشاسيه، العداد",
                            checked = settings.showVehicleDetailsInPdf,
                            tag = "toggle_show_vehicle",
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showVehicleDetailsInPdf = v) } }
                        )
                        HorizontalDivider()
                        PdfToggleRow(
                            title = "إظهار تفاصيل الدفعات",
                            subtitle = "جدول الدفعات الجزئية وطرق الدفع",
                            checked = settings.showPaymentsInPdf,
                            tag = "toggle_show_payments",
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showPaymentsInPdf = v) } }
                        )
                        HorizontalDivider()
                        PdfToggleRow(
                            title = "إظهار العلامة المائية في الخلفية",
                            subtitle = "شعار الورشة بشكل خفيف وسط كل صفحة",
                            checked = settings.showWatermarkInPdf,
                            tag = "toggle_show_watermark",
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showWatermarkInPdf = v) } }
                        )
                        HorizontalDivider()
                        PdfToggleRow(
                            title = "إظهار التوقيع الإلكتروني",
                            subtitle = "مربع توقيع المستلم أو المهندس أسفل الفاتورة",
                            checked = settings.showSignatureInPdf,
                            tag = "toggle_show_signature",
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showSignatureInPdf = v) } }
                        )
                        HorizontalDivider()
                        PdfToggleRow(
                            title = "إظهار التذييل الرسمي الثابت",
                            subtitle = "بطاقة الورشة الداكنة أسفل كل صفحة PDF",
                            checked = settings.showFooterInPdf,
                            tag = "toggle_show_footer",
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showFooterInPdf = v) } }
                        )
                    }
                }
            }

            // Editable Official Footer
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("تعديل التذييل الرسمي الثابت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            OutlinedButton(
                                onClick = {
                                    onResetFooterDefaults()
                                    Toast.makeText(context, "تمت استعادة التذييل الافتراضي", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("الافتراضي")
                            }
                        }

                        Text("معاينة مباشرة لبطاقة التذييل:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OfficialFooterPreviewCard(settings = settings)

                        OutlinedTextField(
                            value = settings.footerTitleAr,
                            onValueChange = { v -> onUpdateSettings { it.copy(footerTitleAr = v) } },
                            label = { Text("الاسم بالعربية") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = settings.footerTitleEn,
                            onValueChange = { v -> onUpdateSettings { it.copy(footerTitleEn = v) } },
                            label = { Text("الاسم بالإنجليزية") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = settings.footerDescription,
                            onValueChange = { v -> onUpdateSettings { it.copy(footerDescription = v) } },
                            label = { Text("الوصف أسفل الشعار") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = settings.footerAddress,
                            onValueChange = { v -> onUpdateSettings { it.copy(footerAddress = v) } },
                            label = { Text("العنوان") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = settings.footerPrimaryPhone,
                            onValueChange = { v -> onUpdateSettings { it.copy(footerPrimaryPhone = v) } },
                            label = { Text("الهاتف الأساسي") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = settings.footerExtraPhones,
                            onValueChange = { v -> onUpdateSettings { it.copy(footerExtraPhones = v) } },
                            label = { Text("الأرقام الإضافية") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = settings.footerEmail,
                            onValueChange = { v -> onUpdateSettings { it.copy(footerEmail = v) } },
                            label = { Text("البريد الإلكتروني") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}
