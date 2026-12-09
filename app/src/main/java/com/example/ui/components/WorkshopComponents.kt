package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.InvoiceWithDetails
import com.example.model.DocumentType
import com.example.model.SignaturePoint
import com.example.model.WorkshopSettings
import com.example.ui.theme.StatusPaid
import com.example.ui.theme.StatusPaidContainer
import com.example.ui.theme.StatusPartial
import com.example.ui.theme.StatusPartialContainer
import com.example.ui.theme.StatusQuote
import com.example.ui.theme.StatusQuoteContainer
import com.example.ui.theme.StatusUnpaid
import com.example.ui.theme.StatusUnpaidContainer
import com.example.ui.theme.WorkshopCyan
import com.example.ui.theme.WorkshopCyanGlow
import com.example.ui.theme.WorkshopNavy
import com.example.ui.theme.WorkshopNavyDeep
import java.util.Calendar

@Composable
fun DocumentTypeBadge(docType: DocumentType, modifier: Modifier = Modifier) {
    val (bg, fg) = when (docType) {
        DocumentType.MAINTENANCE_INVOICE -> WorkshopCyan.copy(alpha = 0.14f) to WorkshopNavy
        DocumentType.TAX_INVOICE -> StatusPaidContainer to StatusPaid
        DocumentType.QUOTE -> StatusQuoteContainer to StatusQuote
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Text(
            text = docType.titleAr,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PaymentStatusBadge(details: InvoiceWithDetails, modifier: Modifier = Modifier) {
    if (details.docType == DocumentType.QUOTE) {
        Surface(color = StatusQuoteContainer, shape = RoundedCornerShape(8.dp), modifier = modifier) {
            Text(
                text = "عرض سعر",
                color = StatusQuote,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
        return
    }
    val (text, bg, fg) = when {
        details.grandTotal <= 0.0 -> Triple("مسودة", Color(0xFFE2E8F0), Color(0xFF475569))
        details.remainingBalance <= 0.01 -> Triple("مدفوعة بالكامل", StatusPaidContainer, StatusPaid)
        details.totalPaid > 0.0 -> Triple("مدفوعة جزئياً", StatusPartialContainer, StatusPartial)
        else -> Triple("غير مدفوعة", StatusUnpaidContainer, StatusUnpaid)
    }
    Surface(color = bg, shape = RoundedCornerShape(8.dp), modifier = modifier) {
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun OfficialFooterPreviewCard(
    settings: WorkshopSettings,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(WorkshopNavyDeep, Color(0xFF06253E), WorkshopNavyDeep)
                )
            )
            .border(1.dp, WorkshopCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        // Keep physical left/right matching the user's footer blueprint
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Right column in RTL (appears first on start/right side)
            Column(
                modifier = Modifier.weight(1.15f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                FooterContactLine(
                    icon = Icons.Default.LocationOn,
                    text = settings.footerAddress,
                    highlight = false
                )
                FooterContactLine(
                    icon = Icons.Default.Call,
                    text = settings.footerPrimaryPhone,
                    highlight = true
                )
                FooterContactLine(
                    icon = Icons.Default.PhoneAndroid,
                    text = settings.footerExtraPhones,
                    highlight = false
                )
                FooterContactLine(
                    icon = Icons.Default.Email,
                    text = settings.footerEmail,
                    highlight = false
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(84.dp)
                    .background(WorkshopCyan.copy(alpha = 0.3f))
            )

            // Left brand side in RTL (appears at end/left)
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.workshop_logo),
                    contentDescription = stringResource(id = R.string.cd_workshop_logo),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
                Text(
                    text = settings.footerTitleAr,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = settings.footerTitleEn,
                    color = WorkshopCyanGlow,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = settings.footerDescription,
                    color = Color(0xFFCBD5E1),
                    fontSize = 8.sp,
                    lineHeight = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun FooterContactLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    highlight: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(WorkshopCyan.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = WorkshopCyanGlow,
                modifier = Modifier.size(12.dp)
            )
        }
        Text(
            text = text,
            color = if (highlight) Color.White else Color(0xFFE2E8F0),
            fontSize = if (highlight) 12.sp else 9.5.sp,
            fontWeight = if (highlight) FontWeight.ExtraBold else FontWeight.Normal,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SignaturePreviewBox(
    strokes: List<List<SignaturePoint>>,
    signerName: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .padding(8.dp)
    ) {
        if (strokes.isEmpty()) {
            Text(
                text = "اضغط هنا لإضافة التوقيع الإلكتروني باليد",
                color = Color(0xFF64748B),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                strokes.forEach { pts ->
                    if (pts.isNotEmpty()) {
                        val path = Path()
                        path.moveTo(pts.first().x * size.width, pts.first().y * size.height)
                        for (i in 1 until pts.size) {
                            path.lineTo(pts[i].x * size.width, pts[i].y * size.height)
                        }
                        drawPath(
                            path = path,
                            color = WorkshopNavyDeep,
                            style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
            }
            if (signerName.isNotBlank()) {
                Text(
                    text = signerName,
                    color = WorkshopNavy,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.align(Alignment.BottomStart)
                )
            }
        }
    }
}

@Composable
fun SignaturePadDialog(
    initialStrokes: List<List<SignaturePoint>>,
    initialSignerName: String,
    onDismiss: () -> Unit,
    onConfirm: (List<List<SignaturePoint>>, String) -> Unit
) {
    val strokes = remember {
        mutableStateListOf<List<SignaturePoint>>().apply { addAll(initialStrokes) }
    }
    var currentStroke by remember { mutableStateOf<List<SignaturePoint>>(emptyList()) }
    var signerName by remember { mutableStateOf(initialSignerName) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("التوقيع الإلكتروني باليد", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = signerName,
                    onValueChange = { signerName = it },
                    label = { Text("اسم المستلم أو المهندس (اختياري)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("signer_name_input")
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(1.5.dp, WorkshopNavy, RoundedCornerShape(12.dp))
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                    val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                    val pt = SignaturePoint(
                                        (offset.x / w).coerceIn(0f, 1f),
                                        (offset.y / h).coerceIn(0f, 1f)
                                    )
                                    currentStroke = listOf(pt)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                    val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                    val pt = SignaturePoint(
                                        (change.position.x / w).coerceIn(0f, 1f),
                                        (change.position.y / h).coerceIn(0f, 1f)
                                    )
                                    currentStroke = currentStroke + pt
                                },
                                onDragEnd = {
                                    if (currentStroke.isNotEmpty()) {
                                        strokes.add(currentStroke)
                                        currentStroke = emptyList()
                                    }
                                },
                                onDragCancel = {
                                    currentStroke = emptyList()
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Subtle baseline guide
                        drawLine(
                            color = Color(0xFFE2E8F0),
                            start = Offset(24f, size.height * 0.78f),
                            end = Offset(size.width - 24f, size.height * 0.78f),
                            strokeWidth = 2f
                        )
                        val all = strokes + if (currentStroke.isNotEmpty()) listOf(currentStroke) else emptyList()
                        all.forEach { pts ->
                            if (pts.isNotEmpty()) {
                                val path = Path()
                                path.moveTo(pts.first().x * size.width, pts.first().y * size.height)
                                for (i in 1 until pts.size) {
                                    path.lineTo(pts[i].x * size.width, pts[i].y * size.height)
                                }
                                drawPath(
                                    path = path,
                                    color = WorkshopNavyDeep,
                                    style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            strokes.clear()
                            currentStroke = emptyList()
                        },
                        modifier = Modifier.testTag("clear_signature_button")
                    ) {
                        Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("مسح التوقيع")
                    }
                    Text(
                        text = "وقّع داخل الإطار",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(strokes.toList(), signerName) },
                modifier = Modifier.testTag("save_signature_button")
            ) {
                Text("اعتماد التوقيع")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceDatePickerModal(
    initialMillis: Long,
    onDismiss: () -> Unit,
    onDateSelected: (Long) -> Unit
) {
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(onClick = {
                val pickedUtc = datePickerState.selectedDateMillis ?: initialMillis
                val pickedCal = Calendar.getInstance().apply { timeInMillis = pickedUtc }
                val origCal = Calendar.getInstance().apply { timeInMillis = initialMillis }
                origCal.set(
                    pickedCal.get(Calendar.YEAR),
                    pickedCal.get(Calendar.MONTH),
                    pickedCal.get(Calendar.DAY_OF_MONTH)
                )
                onDateSelected(origCal.timeInMillis)
            }) {
                Text("اختيار التاريخ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceTimePickerModal(
    initialMillis: Long,
    onDismiss: () -> Unit,
    onTimeSelected: (Long) -> Unit
) {
    val initCal = remember(initialMillis) {
        Calendar.getInstance().apply { timeInMillis = initialMillis }
    }
    val timePickerState = rememberTimePickerState(
        initialHour = initCal.get(Calendar.HOUR_OF_DAY),
        initialMinute = initCal.get(Calendar.MINUTE),
        is24Hour = false
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تحديد وقت الفاتورة", fontWeight = FontWeight.Bold) },
        text = {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TimePicker(state = timePickerState)
            }
        },
        confirmButton = {
            Button(onClick = {
                val cal = Calendar.getInstance().apply {
                    timeInMillis = initialMillis
                    set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                    set(Calendar.MINUTE, timePickerState.minute)
                    set(Calendar.SECOND, 0)
                }
                onTimeSelected(cal.timeInMillis)
            }) {
                Text("اعتماد الوقت")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
