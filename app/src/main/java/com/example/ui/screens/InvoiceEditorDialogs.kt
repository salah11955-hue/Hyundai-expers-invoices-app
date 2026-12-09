package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.CatalogItemEntity
import com.example.data.local.InvoiceItemEntity
import com.example.data.local.InvoicePaymentEntity
import com.example.data.local.NoteTemplateEntity
import com.example.model.Currency
import com.example.model.FormatUtils
import com.example.model.ItemType
import com.example.model.PaymentMethod
import com.example.ui.theme.WorkshopCyan
import com.example.ui.theme.WorkshopNavy

@Composable
fun InvoiceItemEditorDialog(
    initial: InvoiceItemEntity?,
    currency: Currency,
    onDismiss: () -> Unit,
    onConfirm: (InvoiceItemEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var type by remember { mutableStateOf(ItemType.fromName(initial?.itemType ?: ItemType.PART.name)) }
    var qtyText by remember {
        mutableStateOf(
            initial?.quantity?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "1"
        )
    }
    var priceText by remember {
        mutableStateOf(
            initial?.unitPrice?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: ""
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "إضافة بند / قطعة / خدمة" else "تعديل البند", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم القطعة أو الخدمة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("item_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ItemType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(t.labelAr) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text("الكمية") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("item_qty_input")
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("السعر (${currency.symbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1.4f).testTag("item_price_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val q = qtyText.toDoubleOrNull()?.coerceAtLeast(0.01) ?: 1.0
                    val p = priceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    onConfirm(
                        InvoiceItemEntity(
                            id = initial?.id ?: 0L,
                            invoiceId = initial?.invoiceId ?: 0L,
                            name = name.trim(),
                            itemType = type.name,
                            quantity = q,
                            unitPrice = p,
                            sortOrder = initial?.sortOrder ?: 0
                        )
                    )
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_item_button")
            ) {
                Text("حفظ البند")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
fun AddPaymentDialog(
    currency: Currency,
    remainingBalance: Double,
    onDismiss: () -> Unit,
    onConfirm: (InvoicePaymentEntity) -> Unit
) {
    var amountText by remember {
        mutableStateOf(
            if (remainingBalance > 0.0) {
                if (remainingBalance % 1.0 == 0.0) remainingBalance.toLong().toString()
                else remainingBalance.toString()
            } else ""
        )
    }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تسجيل دفعة مستلمة", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("المبلغ (${currency.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("payment_amount_input")
                )
                if (remainingBalance > 0.0) {
                    OutlinedButton(
                        onClick = {
                            amountText = if (remainingBalance % 1.0 == 0.0) {
                                remainingBalance.toLong().toString()
                            } else remainingBalance.toString()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("تعبئة المتبقي بالكامل (${FormatUtils.formatMoney(remainingBalance, currency)})")
                    }
                }
                Text("طريقة الدفع:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethod.entries.forEach { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = { Text(m.labelAr) },
                            modifier = Modifier.testTag("pay_method_${m.name.lowercase()}")
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("ملاحظة / رقم مرجع التحويل (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    if (amt > 0.0) {
                        onConfirm(
                            InvoicePaymentEntity(
                                amount = amt,
                                method = method.name,
                                paymentDateMillis = System.currentTimeMillis(),
                                note = note.trim()
                            )
                        )
                    }
                },
                enabled = (amountText.toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier.testTag("confirm_payment_button")
            ) {
                Text("إضافة الدفعة")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogPickerBottomSheet(
    catalogItems: List<CatalogItemEntity>,
    currency: Currency,
    onDismiss: () -> Unit,
    onSelectCatalogItem: (CatalogItemEntity) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(catalogItems, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) catalogItems else catalogItems.filter { it.name.lowercase().contains(q) }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("اختر من الكتالوج السريع", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("ابحث عن قطعة أو خدمة...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectCatalogItem(item) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${ItemType.fromName(item.itemType).labelAr} • ${FormatUtils.formatMoney(item.defaultPrice, currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = WorkshopNavy)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteTemplatePickerBottomSheet(
    templates: List<NoteTemplateEntity>,
    onDismiss: () -> Unit,
    onSelectTemplate: (NoteTemplateEntity) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("اختر قالب ملاحظات أو ضمان", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(templates, key = { it.id }) { tpl ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectTemplate(tpl) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(tpl.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = WorkshopNavy)
                            HorizontalDivider(color = WorkshopCyan.copy(alpha = 0.25f))
                            Text(tpl.content, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
