package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.InvoiceWithDetails
import com.example.model.DocumentType
import com.example.model.FormatUtils
import com.example.model.WorkshopSettings
import com.example.ui.components.DocumentTypeBadge
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.theme.StatusPaid
import com.example.ui.theme.StatusUnpaid
import com.example.ui.theme.WorkshopCyan
import com.example.ui.theme.WorkshopCyanGlow
import com.example.ui.theme.WorkshopNavy
import com.example.ui.theme.WorkshopNavyDeep

@Composable
fun ArchiveScreen(
    invoices: List<InvoiceWithDetails>,
    totalCount: Int,
    searchQuery: String,
    selectedFilter: DocumentType?,
    settings: WorkshopSettings,
    onSearchChange: (String) -> Unit,
    onFilterChange: (DocumentType?) -> Unit,
    onCreateNew: (DocumentType) -> Unit,
    onEditInvoice: (Long) -> Unit,
    onPreviewPdf: (Long) -> Unit,
    onDuplicateInvoice: (Long) -> Unit,
    onConvertQuote: (Long) -> Unit,
    onDeleteInvoice: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDelete by remember { mutableStateOf<InvoiceWithDetails?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                WorkshopHeroHeader(
                    totalCount = totalCount,
                    onQuickNewInvoice = { onCreateNew(DocumentType.MAINTENANCE_INVOICE) },
                    onQuickNewQuote = { onCreateNew(DocumentType.QUOTE) }
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("ابحث باسم العميل، رقم الفاتورة، اللوحة، أو الجوال...") },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = stringResource(R.string.cd_search))
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("archive_search_input")
                )
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = selectedFilter == null,
                            onClick = { onFilterChange(null) },
                            label = { Text("الكل ($totalCount)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = WorkshopNavy,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("filter_all")
                        )
                    }
                    items(DocumentType.entries) { type ->
                        FilterChip(
                            selected = selectedFilter == type,
                            onClick = { onFilterChange(if (selectedFilter == type) null else type) },
                            label = { Text(type.titleAr) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = WorkshopNavy,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("filter_${type.name.lowercase()}")
                        )
                    }
                }
            }

            if (invoices.isEmpty()) {
                item {
                    EmptyArchiveCard(
                        hasSearch = searchQuery.isNotBlank() || selectedFilter != null,
                        onCreateInvoice = { onCreateNew(DocumentType.MAINTENANCE_INVOICE) }
                    )
                }
            } else {
                items(invoices, key = { it.invoice.id }) { details ->
                    InvoiceArchiveCard(
                        details = details,
                        showTime = settings.showTimeInPdf,
                        onEdit = { onEditInvoice(details.invoice.id) },
                        onPreviewPdf = { onPreviewPdf(details.invoice.id) },
                        onDuplicate = { onDuplicateInvoice(details.invoice.id) },
                        onConvertQuote = { onConvertQuote(details.invoice.id) },
                        onDelete = { pendingDelete = details }
                    )
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("حذف المستند", fontWeight = FontWeight.Bold) },
            text = {
                Text("هل أنت متأكد من حذف ${target.docType.titleAr} رقم ${target.invoice.documentNumber}؟ لا يمكن التراجع عن هذه العملية.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteInvoice(target.invoice.id)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusUnpaid)
                ) {
                    Text("حذف نهائي")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun WorkshopHeroHeader(
    totalCount: Int,
    onQuickNewInvoice: () -> Unit,
    onQuickNewQuote: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(WorkshopNavyDeep, WorkshopNavy, Color(0xFF0A3A5C))
                )
            )
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.workshop_logo),
                    contentDescription = stringResource(R.string.cd_workshop_logo),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(width = 104.dp, height = 66.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.workshop_name_ar),
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.workshop_name_en),
                        color = WorkshopCyanGlow,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "أرشيف الفواتير وعروض الأسعار ($totalCount مستند)",
                        color = Color(0xFFCBD5E1),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onQuickNewInvoice,
                    colors = ButtonDefaults.buttonColors(containerColor = WorkshopCyan),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hero_new_invoice_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("فاتورة جديدة", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onQuickNewQuote,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, WorkshopCyanGlow.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hero_new_quote_button")
                ) {
                    Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("عرض سعر جديد", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun InvoiceArchiveCard(
    details: InvoiceWithDetails,
    showTime: Boolean,
    onEdit: () -> Unit,
    onPreviewPdf: () -> Unit,
    onDuplicate: () -> Unit,
    onConvertQuote: () -> Unit,
    onDelete: () -> Unit
) {
    val inv = details.invoice
    Card(
        onClick = onEdit,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("invoice_card_${inv.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DocumentTypeBadge(details.docType)
                    Text(
                        text = inv.documentNumber,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                PaymentStatusBadge(details)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = inv.customerName.ifBlank { "عميل نقدي" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val carInfo = listOfNotNull(
                        inv.vehicleModel.takeIf { it.isNotBlank() },
                        inv.plateNumber.takeIf { it.isNotBlank() }?.let { "لوحة: $it" }
                    ).joinToString(" • ")
                    if (carInfo.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.DirectionsCar,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = carInfo,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = FormatUtils.formatDateTime(inv.timestampMillis, showTime),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = FormatUtils.formatMoney(details.grandTotal, details.currency),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (details.docType != DocumentType.QUOTE && details.remainingBalance > 0.01) {
                        Text(
                            text = "متبقي: ${FormatUtils.formatMoney(details.remainingBalance, details.currency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusUnpaid,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else if (details.totalPaid > 0.0) {
                        Text(
                            text = "محصّل: ${FormatUtils.formatMoney(details.totalPaid, details.currency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusPaid,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(
                        onClick = onPreviewPdf,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("preview_pdf_btn_${inv.id}")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF", style = MaterialTheme.typography.labelMedium)
                    }
                    if (details.docType == DocumentType.QUOTE) {
                        OutlinedButton(
                            onClick = onConvertQuote,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("convert_quote_btn_${inv.id}")
                        ) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تحويل لفاتورة", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_btn_${inv.id}")) {
                        Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.cd_edit))
                    }
                    IconButton(onClick = onDuplicate, modifier = Modifier.testTag("duplicate_btn_${inv.id}")) {
                        Icon(Icons.Default.ContentCopy, contentDescription = stringResource(R.string.cd_duplicate))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_btn_${inv.id}")) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete),
                            tint = StatusUnpaid
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyArchiveCard(
    hasSearch: Boolean,
    onCreateInvoice: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ReceiptLong,
                contentDescription = null,
                tint = WorkshopCyan,
                modifier = Modifier.size(52.dp)
            )
            Text(
                text = if (hasSearch) "لا توجد نتائج مطابقة للبحث" else "لا توجد فواتير أو عروض أسعار بعد",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (hasSearch) {
                    "جرّب البحث باسم عميل آخر أو رقم لوحة أو امسح الفلتر."
                } else {
                    "أنشئ أول فاتورة صيانة أو عرض سعر للورشة وصدّرها بصيغة PDF الاحترافية."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!hasSearch) {
                Button(onClick = onCreateInvoice) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("إنشاء فاتورة الآن")
                }
            }
        }
    }
}
