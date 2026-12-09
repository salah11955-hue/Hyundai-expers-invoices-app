package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CatalogItemEntity
import com.example.data.local.InvoiceItemEntity
import com.example.data.local.NoteTemplateEntity
import com.example.data.local.WorkshopSettingsRepository
import com.example.data.repository.InvoiceRepository
import com.example.model.Currency
import com.example.model.DocumentType
import com.example.model.FormatUtils
import com.example.model.ItemType
import com.example.model.PaymentMethod
import com.example.model.WorkshopSettings
import com.example.ui.components.InvoiceDatePickerModal
import com.example.ui.components.InvoiceTimePickerModal
import com.example.ui.components.SignaturePadDialog
import com.example.ui.components.SignaturePreviewBox
import com.example.ui.theme.StatusPaid
import com.example.ui.theme.StatusUnpaid
import com.example.ui.theme.WorkshopCyan
import com.example.ui.theme.WorkshopNavy
import com.example.ui.theme.WorkshopNavyDeep
import com.example.ui.viewmodel.InvoiceEditorForm
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceEditorScreen(
    invoiceId: Long?,
    initialDocType: DocumentType,
    settings: WorkshopSettings,
    catalogItems: List<CatalogItemEntity>,
    noteTemplates: List<NoteTemplateEntity>,
    repository: InvoiceRepository,
    settingsRepo: WorkshopSettingsRepository,
    onBack: () -> Unit,
    onSavedAndPreviewPdf: (Long) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var form by remember {
        mutableStateOf(
            InvoiceEditorForm.newBlank(settings, "", initialDocType)
        )
    }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(invoiceId, initialDocType) {
        if (invoiceId != null && invoiceId > 0L) {
            val details = repository.getInvoiceOnce(invoiceId)
            if (details != null) {
                form = InvoiceEditorForm.fromDetails(details)
            }
        } else {
            val nextNum = settingsRepo.peekNextNumber(initialDocType)
            form = InvoiceEditorForm.newBlank(settings, nextNum, initialDocType)
        }
        loaded = true
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showItemDialog by remember { mutableStateOf(false) }
    var editingItemIndex by remember { mutableIntStateOf(-1) }
    var editingItemInitial by remember { mutableStateOf<InvoiceItemEntity?>(null) }
    var showCatalogSheet by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showNoteTemplatesSheet by remember { mutableStateOf(false) }
    var showSignatureDialog by remember { mutableStateOf(false) }

    fun switchDocumentType(newType: DocumentType) {
        scope.launch {
            val nextNum = settingsRepo.peekNextNumber(newType)
            val newTax = when {
                newType == DocumentType.TAX_INVOICE && form.taxRatePercent == 0.0 -> {
                    if (settings.defaultTaxPercent > 0.0) settings.defaultTaxPercent.toString() else "15"
                }
                else -> form.taxRateText
            }
            form = form.copy(
                documentType = newType,
                documentNumber = if (form.id == 0L || form.documentNumber.startsWith("EST-") || form.documentNumber.startsWith("INV-") || form.documentNumber.startsWith("TAX-")) {
                    nextNum
                } else {
                    form.documentNumber
                },
                taxRateText = newTax
            )
        }
    }

    fun saveDocument(openPdfAfter: Boolean) {
        scope.launch {
            val (inv, items, payments) = form.toEntities()
            val savedId = repository.saveInvoice(inv, items, payments)
            val refreshed = repository.getInvoiceOnce(savedId)
            if (refreshed != null) {
                form = InvoiceEditorForm.fromDetails(refreshed)
            }
            Toast.makeText(context, "تم حفظ المستند بنجاح", Toast.LENGTH_SHORT).show()
            if (openPdfAfter) {
                onSavedAndPreviewPdf(savedId)
            } else {
                onBack()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (form.id == 0L) "إنشاء ${form.documentType.titleAr}" else "تعديل ${form.documentNumber}",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    if (form.documentType == DocumentType.QUOTE) {
                        TextButton(
                            onClick = { switchDocumentType(DocumentType.MAINTENANCE_INVOICE) },
                            modifier = Modifier.testTag("editor_convert_to_invoice_btn")
                        ) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = WorkshopCyan)
                            Spacer(Modifier.width(4.dp))
                            Text("تحويل لفاتورة", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = WorkshopNavyDeep,
                    titleContentColor = Color.White
                )
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("الإجمالي النهائي", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = FormatUtils.formatMoney(form.grandTotal, form.currency),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = WorkshopNavy
                            )
                        }
                        if (form.documentType != DocumentType.QUOTE || form.totalPaid > 0.0) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text("المتبقي", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = FormatUtils.formatMoney(form.remainingBalance, form.currency),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (form.remainingBalance > 0.01) StatusUnpaid else StatusPaid
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { saveDocument(openPdfAfter = false) },
                            enabled = loaded,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_invoice_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("حفظ", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { saveDocument(openPdfAfter = true) },
                            enabled = loaded,
                            colors = ButtonDefaults.buttonColors(containerColor = WorkshopNavy),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("save_and_preview_pdf_button")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("حفظ ومعاينة PDF", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Document Type, Number, Date/Time, Currency
                item {
                    SectionCard(title = "بيانات المستند والترقيم") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(DocumentType.entries) { type ->
                                FilterChip(
                                    selected = form.documentType == type,
                                    onClick = { switchDocumentType(type) },
                                    label = { Text(type.titleAr, fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = WorkshopNavy,
                                        selectedLabelColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("doc_type_${type.name.lowercase()}")
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = form.documentNumber,
                                onValueChange = { form = form.copy(documentNumber = it) },
                                label = { Text("رقم الفاتورة / العرض") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("doc_number_input")
                            )
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        val auto = settingsRepo.peekNextNumber(form.documentType)
                                        form = form.copy(documentNumber = auto)
                                    }
                                },
                                modifier = Modifier.testTag("refresh_doc_number_btn")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "توليد تلقائي")
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showDatePicker = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("pick_date_button")
                            ) {
                                Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(FormatUtils.formatDate(form.timestampMillis))
                            }
                            OutlinedButton(
                                onClick = { showTimePicker = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("pick_time_button")
                            ) {
                                Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(FormatUtils.formatTime(form.timestampMillis))
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("العملة:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Currency.entries.forEach { curr ->
                                FilterChip(
                                    selected = form.currency == curr,
                                    onClick = { form = form.copy(currency = curr) },
                                    label = { Text("${curr.nameAr} (${curr.symbol})") },
                                    modifier = Modifier.testTag("currency_${curr.code.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // 2. Customer & Vehicle Details
                item {
                    SectionCard(title = "بيانات العميل والمركبة") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = form.customerName,
                                onValueChange = { form = form.copy(customerName = it) },
                                label = { Text("اسم العميل") },
                                singleLine = true,
                                modifier = Modifier.weight(1.2f).testTag("customer_name_input")
                            )
                            OutlinedTextField(
                                value = form.customerPhone,
                                onValueChange = { form = form.copy(customerPhone = it) },
                                label = { Text("الجوال") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("customer_phone_input")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = form.vehicleModel,
                                onValueChange = { form = form.copy(vehicleModel = it) },
                                label = { Text("نوع وموديل السيارة") },
                                singleLine = true,
                                modifier = Modifier.weight(1.2f).testTag("vehicle_model_input")
                            )
                            OutlinedTextField(
                                value = form.plateNumber,
                                onValueChange = { form = form.copy(plateNumber = it) },
                                label = { Text("رقم اللوحة") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("plate_number_input")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = form.vinNumber,
                                onValueChange = { form = form.copy(vinNumber = it) },
                                label = { Text("رقم الشاسيه (VIN)") },
                                singleLine = true,
                                modifier = Modifier.weight(1.3f).testTag("vin_input")
                            )
                            OutlinedTextField(
                                value = form.odometer,
                                onValueChange = { form = form.copy(odometer = it) },
                                label = { Text("العداد (كم)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(0.9f).testTag("odometer_input")
                            )
                        }
                    }
                }

                // 3. Items & Services
                item {
                    SectionCard(title = "البنود وقطع الغيار والخدمات (${form.items.size})") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    editingItemIndex = -1
                                    editingItemInitial = null
                                    showItemDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = WorkshopNavy),
                                modifier = Modifier.weight(1f).testTag("add_manual_item_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("إضافة بند")
                            }
                            OutlinedButton(
                                onClick = { showCatalogSheet = true },
                                modifier = Modifier.weight(1f).testTag("add_from_catalog_button")
                            ) {
                                Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("من الكتالوج")
                            }
                        }
                    }
                }

                itemsIndexed(form.items) { index, item ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${ItemType.fromName(item.itemType).labelAr} • الكمية: ${FormatUtils.formatAmount(item.quantity)} × ${FormatUtils.formatMoney(item.unitPrice, form.currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = FormatUtils.formatMoney(item.lineTotal, form.currency),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = WorkshopNavy
                            )
                            IconButton(onClick = {
                                editingItemIndex = index
                                editingItemInitial = item
                                showItemDialog = true
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.cd_edit))
                            }
                            IconButton(onClick = {
                                form = form.copy(items = form.items.filterIndexed { i, _ -> i != index })
                            }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = stringResource(R.string.cd_delete), tint = StatusUnpaid)
                            }
                        }
                    }
                }

                // 4. Labor, Discount & Tax
                item {
                    SectionCard(title = "أجور اليد والخصم والضريبة") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = form.laborCostText,
                                onValueChange = { form = form.copy(laborCostText = it) },
                                label = { Text("أجور اليد (${form.currency.symbol})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("labor_cost_input")
                            )
                            OutlinedTextField(
                                value = form.discountText,
                                onValueChange = { form = form.copy(discountText = it) },
                                label = { Text("الخصم (${form.currency.symbol})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("discount_input")
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = form.taxRateText,
                                onValueChange = { form = form.copy(taxRateText = it) },
                                label = { Text("نسبة الضريبة %") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("tax_rate_input")
                            )
                            listOf("0", "5", "15").forEach { pct ->
                                FilterChip(
                                    selected = form.taxRateText.trim() == pct || (pct == "0" && form.taxRateText.isBlank()),
                                    onClick = { form = form.copy(taxRateText = if (pct == "0") "" else pct) },
                                    label = { Text("$pct%") }
                                )
                            }
                        }
                        if (form.taxAmount > 0.0) {
                            Text(
                                text = "قيمة الضريبة المحتسبة: ${FormatUtils.formatMoney(form.taxAmount, form.currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = WorkshopNavy,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // 5. Partial Payments
                item {
                    SectionCard(title = "الدفعات المستلمة (${form.payments.size})") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "إجمالي المحصّل: ${FormatUtils.formatMoney(form.totalPaid, form.currency)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = StatusPaid
                            )
                            OutlinedButton(
                                onClick = { showPaymentDialog = true },
                                modifier = Modifier.testTag("add_payment_button")
                            ) {
                                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("إضافة دفعة")
                            }
                        }

                        form.payments.forEachIndexed { idx, payment ->
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${FormatUtils.formatMoney(payment.amount, form.currency)} (${PaymentMethod.fromName(payment.method).labelAr})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val sub = listOfNotNull(
                                        FormatUtils.formatDate(payment.paymentDateMillis),
                                        payment.note.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ")
                                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = {
                                    form = form.copy(payments = form.payments.filterIndexed { i, _ -> i != idx })
                                }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = stringResource(R.string.cd_delete), tint = StatusUnpaid)
                                }
                            }
                        }
                    }
                }

                // 6. Notes & Warranty + Electronic Signature
                item {
                    SectionCard(title = "الملاحظات والضمان والتوقيع") {
                        OutlinedButton(
                            onClick = { showNoteTemplatesSheet = true },
                            modifier = Modifier.fillMaxWidth().testTag("pick_note_template_button")
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("إدراج من قوالب الملاحظات والضمان الجاهزة")
                        }
                        OutlinedTextField(
                            value = form.notes,
                            onValueChange = { form = form.copy(notes = it) },
                            label = { Text("ملاحظات وشروط الضمان") },
                            minLines = 2,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth().testTag("notes_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("التوقيع الإلكتروني باليد", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (form.signatureStrokes.isNotEmpty() || form.signerName.isNotBlank()) {
                                OutlinedButton(onClick = {
                                    form = form.copy(signatureStrokes = emptyList(), signerName = "")
                                }) {
                                    Text("إزالة التوقيع", color = StatusUnpaid)
                                }
                            }
                        }

                        SignaturePreviewBox(
                            strokes = form.signatureStrokes,
                            signerName = form.signerName,
                            modifier = Modifier
                                .clickable { showSignatureDialog = true }
                                .testTag("open_signature_pad_box")
                        )
                        OutlinedButton(
                            onClick = { showSignatureDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (form.signatureStrokes.isEmpty()) "فتح لوحة التوقيع باليد" else "تعديل التوقيع")
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        InvoiceDatePickerModal(
            initialMillis = form.timestampMillis,
            onDismiss = { showDatePicker = false },
            onDateSelected = { newMillis ->
                form = form.copy(timestampMillis = newMillis)
                showDatePicker = false
            }
        )
    }

    if (showTimePicker) {
        InvoiceTimePickerModal(
            initialMillis = form.timestampMillis,
            onDismiss = { showTimePicker = false },
            onTimeSelected = { newMillis ->
                form = form.copy(timestampMillis = newMillis)
                showTimePicker = false
            }
        )
    }

    if (showItemDialog) {
        InvoiceItemEditorDialog(
            initial = editingItemInitial,
            currency = form.currency,
            onDismiss = { showItemDialog = false },
            onConfirm = { newItem ->
                val list = form.items.toMutableList()
                if (editingItemIndex >= 0 && editingItemIndex < list.size) {
                    list[editingItemIndex] = newItem
                } else {
                    list.add(newItem)
                }
                form = form.copy(items = list)
                showItemDialog = false
            }
        )
    }

    if (showCatalogSheet) {
        CatalogPickerBottomSheet(
            catalogItems = catalogItems,
            currency = form.currency,
            onDismiss = { showCatalogSheet = false },
            onSelectCatalogItem = { cat ->
                val item = InvoiceItemEntity(
                    name = cat.name,
                    itemType = cat.itemType,
                    quantity = 1.0,
                    unitPrice = cat.defaultPrice
                )
                form = form.copy(items = form.items + item)
                showCatalogSheet = false
            }
        )
    }

    if (showPaymentDialog) {
        AddPaymentDialog(
            currency = form.currency,
            remainingBalance = form.remainingBalance,
            onDismiss = { showPaymentDialog = false },
            onConfirm = { pay ->
                form = form.copy(payments = form.payments + pay)
                showPaymentDialog = false
            }
        )
    }

    if (showNoteTemplatesSheet) {
        NoteTemplatePickerBottomSheet(
            templates = noteTemplates,
            onDismiss = { showNoteTemplatesSheet = false },
            onSelectTemplate = { tpl ->
                val merged = if (form.notes.isBlank()) tpl.content else "${form.notes.trim()}\n${tpl.content}"
                form = form.copy(notes = merged)
                showNoteTemplatesSheet = false
            }
        )
    }

    if (showSignatureDialog) {
        SignaturePadDialog(
            initialStrokes = form.signatureStrokes,
            initialSignerName = form.signerName,
            onDismiss = { showSignatureDialog = false },
            onConfirm = { strokes, signer ->
                form = form.copy(signatureStrokes = strokes, signerName = signer)
                showSignatureDialog = false
            }
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = WorkshopNavy
            )
            content()
        }
    }
}
