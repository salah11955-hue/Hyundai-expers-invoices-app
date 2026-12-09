package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.backup.CsvAndJsonBackupManager
import com.example.data.local.AppDatabase
import com.example.data.local.InvoiceWithDetails
import com.example.data.local.WorkshopSettingsRepository
import com.example.model.FormatUtils
import com.example.pdf.PdfPreviewAndPrintHelper
import com.example.ui.theme.StatusPaid
import com.example.ui.theme.StatusUnpaid
import com.example.ui.theme.WorkshopCyan
import com.example.ui.theme.WorkshopNavy
import com.example.ui.viewmodel.CurrencySalesSummary
import com.example.ui.viewmodel.ReportPeriod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ReportsScreen(
    period: ReportPeriod,
    summaries: List<CurrencySalesSummary>,
    filteredInvoices: List<InvoiceWithDetails>,
    allInvoices: List<InvoiceWithDetails>,
    db: AppDatabase,
    settingsRepo: WorkshopSettingsRepository,
    onPeriodChange: (ReportPeriod) -> Unit,
    onExportJsonString: suspend () -> String,
    onRestoreJsonBackup: suspend (String, Boolean) -> Result<Int>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val csv = CsvAndJsonBackupManager.buildSalesCsv(filteredInvoices)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
                }
                Toast.makeText(context, "تم حفظ جدول المبيعات CSV بنجاح", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val saveJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = onExportJsonString()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                }
                Toast.makeText(context, "تم حفظ النسخة الاحتياطية JSON بنجاح", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val openJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }
                if (!text.isNullOrBlank()) {
                    pendingRestoreJson = text
                } else {
                    Toast.makeText(context, "تعذر قراءة الملف المختار", Toast.LENGTH_SHORT).show()
                }
            }
        }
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
                    text = "ملخص المبيعات والتقارير",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReportPeriod.entries.forEach { p ->
                        FilterChip(
                            selected = period == p,
                            onClick = { onPeriodChange(p) },
                            label = { Text(p.labelAr, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = WorkshopNavy,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("report_period_${p.name.lowercase()}")
                        )
                    }
                }
            }

            items(summaries, key = { it.currency.code }) { summary ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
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
                            Text(
                                text = "عملة ${summary.currency.nameAr} (${summary.currency.symbol})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = WorkshopNavy
                            )
                            Text(
                                text = "${summary.invoiceCount} فاتورة • ${summary.quoteCount} عرض سعر",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SummaryMetricTile(
                                title = "إجمالي المبيعات",
                                value = FormatUtils.formatMoney(summary.totalSales, summary.currency),
                                color = WorkshopNavy,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryMetricTile(
                                title = "المحصّل",
                                value = FormatUtils.formatMoney(summary.totalCollected, summary.currency),
                                color = StatusPaid,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryMetricTile(
                                title = "المتبقي",
                                value = FormatUtils.formatMoney(summary.totalRemaining, summary.currency),
                                color = StatusUnpaid,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.TableChart, contentDescription = null, tint = WorkshopCyan)
                            Text("تصدير جدول المبيعات (CSV)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "تصدير الفواتير وعروض الأسعار للفترة المحددة (${filteredInvoices.size} مستند) بصيغة CSV متوافقة مع Excel باللغة العربية.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { saveCsvLauncher.launch("khubara_sales_${period.name.lowercase()}.csv") },
                                enabled = filteredInvoices.isNotEmpty(),
                                modifier = Modifier.weight(1f).testTag("export_csv_save_btn")
                            ) {
                                Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("حفظ CSV")
                            }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val f = CsvAndJsonBackupManager.writeCsvToCacheFile(context, filteredInvoices)
                                        PdfPreviewAndPrintHelper.shareFile(context, f, "text/csv", "مشاركة جدول CSV")
                                    }
                                },
                                enabled = filteredInvoices.isNotEmpty(),
                                modifier = Modifier.weight(1f).testTag("export_csv_share_btn")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("مشاركة")
                            }
                        }
                    }
                }
            }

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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Backup, contentDescription = null, tint = WorkshopNavy)
                            Text("النسخ الاحتياطي والاستعادة (JSON)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "حفظ أو استعادة نسخة كاملة تشمل جميع الفواتير (${allInvoices.size}) والبنود والدفعات والكتالوج والقوالب والإعدادات.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { saveJsonLauncher.launch("khubara_backup_${System.currentTimeMillis()}.json") },
                                modifier = Modifier.weight(1f).testTag("backup_json_save_btn")
                            ) {
                                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("حفظ نسخة JSON")
                            }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val f = CsvAndJsonBackupManager.writeBackupToCacheFile(context, db, settingsRepo)
                                        PdfPreviewAndPrintHelper.shareFile(context, f, "application/json", "مشاركة النسخة الاحتياطية")
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("backup_json_share_btn")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("مشاركة")
                            }
                        }
                        OutlinedButton(
                            onClick = { openJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            modifier = Modifier.fillMaxWidth().testTag("restore_json_btn")
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("استعادة من ملف JSON")
                        }
                    }
                }
            }
        }
    }

    pendingRestoreJson?.let { jsonText ->
        AlertDialog(
            onDismissRequest = { pendingRestoreJson = null },
            title = { Text("طريقة الاستعادة من النسخة الاحتياطية", fontWeight = FontWeight.Bold) },
            text = {
                Text("هل تريد دمج الفواتير المستعادة مع البيانات الحالية أم استبدال البيانات الحالية بالكامل؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val res = onRestoreJsonBackup(jsonText, true)
                            val msg = res.fold(
                                onSuccess = { "تمت الاستعادة والاستبدال بنجاح ($it فاتورة)" },
                                onFailure = { "فشل قراءة النسخة: ${it.localizedMessage}" }
                            )
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            pendingRestoreJson = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusUnpaid)
                ) {
                    Text("استبدال الكل")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { pendingRestoreJson = null }) { Text("إلغاء") }
                    Button(
                        onClick = {
                            scope.launch {
                                val res = onRestoreJsonBackup(jsonText, false)
                                val msg = res.fold(
                                    onSuccess = { "تم الدمج والاستعادة بنجاح ($it فاتورة)" },
                                    onFailure = { "فشل قراءة النسخة: ${it.localizedMessage}" }
                                )
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                pendingRestoreJson = null
                            }
                        }
                    ) {
                        Text("دمج مع الحالي")
                    }
                }
            }
        )
    }
}

@Composable
private fun SummaryMetricTile(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.08f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = color)
        }
    }
}
