package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.InvoiceWithDetails
import com.example.model.WorkshopSettings
import com.example.pdf.InvoicePdfGenerator
import com.example.pdf.PdfPreviewAndPrintHelper
import com.example.ui.theme.WorkshopCyan
import com.example.ui.theme.WorkshopNavy
import com.example.ui.theme.WorkshopNavyDeep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfPreviewScreen(
    details: InvoiceWithDetails?,
    settings: WorkshopSettings,
    onBack: () -> Unit,
    onEditInvoice: (Long) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pdfFile by remember { mutableStateOf<File?>(null) }
    var pageBitmaps by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var zoomScale by remember { mutableFloatStateOf(1f) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val file = pdfFile ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        file.inputStream().use { input -> input.copyTo(out) }
                    }
                }
                Toast.makeText(context, "تم حفظ ملف PDF بنجاح", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(details, settings) {
        if (details == null) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        val generated = withContext(Dispatchers.IO) {
            InvoicePdfGenerator.generateInvoicePdf(context, details, settings)
        }
        val rendered = PdfPreviewAndPrintHelper.renderPdfPages(generated)
        pdfFile = generated
        pageBitmaps = rendered
        isLoading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "معاينة PDF",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (details != null) {
                            Text(
                                text = "${details.docType.titleAr} • ${details.invoice.documentNumber} (${pageBitmaps.size} صفحة)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("pdf_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { zoomScale = (zoomScale - 0.25f).coerceAtLeast(1f) }) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "تصغير", tint = Color.White)
                    }
                    IconButton(onClick = { zoomScale = (zoomScale + 0.25f).coerceAtMost(2.5f) }) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "تكبير", tint = Color.White)
                    }
                    if (details != null) {
                        IconButton(onClick = { onEditInvoice(details.invoice.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.cd_edit), tint = Color.White)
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
            BottomAppBar(containerColor = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            pdfFile?.let { file ->
                                PdfPreviewAndPrintHelper.shareFile(
                                    context,
                                    file,
                                    "application/pdf",
                                    "مشاركة الفاتورة PDF عبر واتساب أو التطبيقات"
                                )
                            }
                        },
                        enabled = pdfFile != null,
                        colors = ButtonDefaults.buttonColors(containerColor = WorkshopNavy),
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("pdf_share_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("مشاركة / واتساب", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            val num = details?.invoice?.documentNumber ?: "invoice"
                            savePdfLauncher.launch("${num}.pdf")
                        },
                        enabled = pdfFile != null,
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("pdf_save_button")
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("حفظ")
                    }
                    IconButton(
                        onClick = {
                            pdfFile?.let { file ->
                                PdfPreviewAndPrintHelper.printPdf(
                                    context,
                                    file,
                                    details?.invoice?.documentNumber ?: "فاتورة"
                                )
                            }
                        },
                        enabled = pdfFile != null,
                        modifier = Modifier.testTag("pdf_print_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = stringResource(R.string.action_print_pdf), tint = WorkshopCyan)
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFCBD5E1))
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            when {
                isLoading -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = WorkshopNavy)
                        Text("جاري تجهيز ملف الـ PDF...", fontWeight = FontWeight.SemiBold, color = WorkshopNavyDeep)
                    }
                }
                pageBitmaps.isEmpty() -> {
                    Text("تعذر تحميل معاينة الفاتورة", color = WorkshopNavyDeep)
                }
                else -> {
                    val transformState = rememberTransformableState { zoomChange, _, _ ->
                        zoomScale = (zoomScale * zoomChange).coerceIn(1f, 2.5f)
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .transformable(state = transformState)
                            .graphicsLayer(
                                scaleX = zoomScale,
                                scaleY = zoomScale
                            ),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        itemsIndexed(pageBitmaps) { index, bmp ->
                            Card(
                                shape = RoundedCornerShape(8.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(bmp.width.toFloat() / bmp.height.toFloat())
                            ) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "صفحة ${index + 1}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
