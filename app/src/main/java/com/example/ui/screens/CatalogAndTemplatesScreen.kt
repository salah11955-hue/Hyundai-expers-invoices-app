package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MiscellaneousServices
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CatalogItemEntity
import com.example.data.local.NoteTemplateEntity
import com.example.model.Currency
import com.example.model.FormatUtils
import com.example.model.ItemType
import com.example.ui.theme.StatusUnpaid
import com.example.ui.theme.WorkshopCyan
import com.example.ui.theme.WorkshopNavy

@Composable
fun CatalogAndTemplatesScreen(
    catalogItems: List<CatalogItemEntity>,
    noteTemplates: List<NoteTemplateEntity>,
    defaultCurrency: Currency,
    onSaveCatalogItem: (CatalogItemEntity) -> Unit,
    onDeleteCatalogItem: (CatalogItemEntity) -> Unit,
    onSaveNoteTemplate: (NoteTemplateEntity) -> Unit,
    onDeleteNoteTemplate: (NoteTemplateEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var editingCatalog by remember { mutableStateOf<CatalogItemEntity?>(null) }
    var showCatalogDialog by remember { mutableStateOf(false) }
    var editingTemplate by remember { mutableStateOf<NoteTemplateEntity?>(null) }
    var showTemplateDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("الكتالوج السريع (${catalogItems.size})", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("tab_catalog")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("قوالب الملاحظات والضمان (${noteTemplates.size})", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("tab_templates")
                )
            }

            if (selectedTab == 0) {
                val filtered = remember(catalogItems, search) {
                    val q = search.trim().lowercase()
                    if (q.isEmpty()) catalogItems else catalogItems.filter { it.name.lowercase().contains(q) }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text("ابحث في القطع والخدمات...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    items(filtered, key = { it.id }) { item ->
                        val type = ItemType.fromName(item.itemType)
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    color = WorkshopCyan.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (type == ItemType.PART) Icons.Default.Build else Icons.Default.MiscellaneousServices,
                                        contentDescription = null,
                                        tint = WorkshopNavy,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${type.labelAr} • ${FormatUtils.formatMoney(item.defaultPrice, defaultCurrency)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = {
                                    editingCatalog = item
                                    showCatalogDialog = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.cd_edit))
                                }
                                IconButton(onClick = { onDeleteCatalogItem(item) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = stringResource(R.string.cd_delete), tint = StatusUnpaid)
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(noteTemplates, key = { it.id }) { tpl ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    color = WorkshopCyan.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = null,
                                        tint = WorkshopNavy,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tpl.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = tpl.content,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = {
                                    editingTemplate = tpl
                                    showTemplateDialog = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.cd_edit))
                                }
                                IconButton(onClick = { onDeleteNoteTemplate(tpl) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = stringResource(R.string.cd_delete), tint = StatusUnpaid)
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                if (selectedTab == 0) {
                    editingCatalog = null
                    showCatalogDialog = true
                } else {
                    editingTemplate = null
                    showTemplateDialog = true
                }
            },
            containerColor = WorkshopNavy,
            contentColor = androidx.compose.ui.graphics.Color.White,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(18.dp)
                .testTag("catalog_add_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.cd_add))
        }
    }

    if (showCatalogDialog) {
        CatalogItemEditorDialog(
            initial = editingCatalog,
            currency = defaultCurrency,
            onDismiss = { showCatalogDialog = false },
            onSave = { item ->
                onSaveCatalogItem(item)
                showCatalogDialog = false
            }
        )
    }

    if (showTemplateDialog) {
        NoteTemplateEditorDialog(
            initial = editingTemplate,
            onDismiss = { showTemplateDialog = false },
            onSave = { tpl ->
                onSaveNoteTemplate(tpl)
                showTemplateDialog = false
            }
        )
    }
}

@Composable
private fun CatalogItemEditorDialog(
    initial: CatalogItemEntity?,
    currency: Currency,
    onDismiss: () -> Unit,
    onSave: (CatalogItemEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var itemType by remember { mutableStateOf(ItemType.fromName(initial?.itemType ?: ItemType.PART.name)) }
    var priceText by remember {
        mutableStateOf(
            initial?.defaultPrice?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: ""
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "إضافة للكتالوج السريع" else "تعديل البند", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم القطعة أو الخدمة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ItemType.entries.forEach { t ->
                        FilterChip(
                            selected = itemType == t,
                            onClick = { itemType = t },
                            label = { Text(t.labelAr) }
                        )
                    }
                }
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("السعر الافتراضي (${currency.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toDoubleOrNull() ?: 0.0
                    onSave(
                        CatalogItemEntity(
                            id = initial?.id ?: 0L,
                            name = name.trim(),
                            itemType = itemType.name,
                            defaultPrice = price.coerceAtLeast(0.0)
                        )
                    )
                },
                enabled = name.isNotBlank()
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
private fun NoteTemplateEditorDialog(
    initial: NoteTemplateEntity?,
    onDismiss: () -> Unit,
    onSave: (NoteTemplateEntity) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var content by remember { mutableStateOf(initial?.content ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "إضافة قالب ملاحظات" else "تعديل القالب", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان القالب (مثلاً: ضمان 30 يوم)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("نص الملاحظة أو الضمان") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        NoteTemplateEntity(
                            id = initial?.id ?: 0L,
                            title = title.trim(),
                            content = content.trim()
                        )
                    )
                },
                enabled = title.isNotBlank() && content.isNotBlank()
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
