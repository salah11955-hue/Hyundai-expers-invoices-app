package com.example.ui.navigation

import android.widget.Toast
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.model.DocumentType
import com.example.ui.screens.ArchiveScreen
import com.example.ui.screens.CatalogAndTemplatesScreen
import com.example.ui.screens.InvoiceEditorScreen
import com.example.ui.screens.PdfPreviewScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.WorkshopCyan
import com.example.ui.theme.WorkshopNavy
import com.example.ui.viewmodel.MainViewModel

object Routes {
    const val ARCHIVE = "archive"
    const val CATALOG = "catalog"
    const val REPORTS = "reports"
    const val SETTINGS = "settings"
    const val EDITOR = "editor?invoiceId={invoiceId}&docType={docType}"
    const val PDF_PREVIEW = "pdf_preview/{invoiceId}"

    fun editorRoute(invoiceId: Long = -1L, docType: DocumentType = DocumentType.MAINTENANCE_INVOICE): String =
        "editor?invoiceId=$invoiceId&docType=${docType.name}"

    fun pdfPreviewRoute(invoiceId: Long): String = "pdf_preview/$invoiceId"
}

private data class TopNavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val topTabs = listOf(
    TopNavTab(Routes.ARCHIVE, R.string.nav_archive, Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_archive"),
    TopNavTab(Routes.CATALOG, R.string.nav_catalog, Icons.Filled.Inventory2, Icons.Outlined.Inventory2, "nav_catalog"),
    TopNavTab(Routes.REPORTS, R.string.nav_reports, Icons.Filled.Assessment, Icons.Outlined.Assessment, "nav_reports"),
    TopNavTab(Routes.SETTINGS, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
)

@Composable
fun WorkshopApp(mainViewModel: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.ARCHIVE

    val settings by mainViewModel.settings.collectAsStateWithLifecycle()
    val allInvoices by mainViewModel.allInvoices.collectAsStateWithLifecycle()
    val filteredInvoices by mainViewModel.filteredInvoices.collectAsStateWithLifecycle()
    val searchQuery by mainViewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedDocFilter by mainViewModel.selectedDocFilter.collectAsStateWithLifecycle()
    val catalogItems by mainViewModel.catalogItems.collectAsStateWithLifecycle()
    val noteTemplates by mainViewModel.noteTemplates.collectAsStateWithLifecycle()
    val reportPeriod by mainViewModel.reportPeriod.collectAsStateWithLifecycle()
    val filteredReportInvoices by mainViewModel.filteredReportInvoices.collectAsStateWithLifecycle()
    val salesSummaries by mainViewModel.salesSummaries.collectAsStateWithLifecycle()

    val isTopLevelRoute = topTabs.any { it.route == currentRoute }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 700.dp

            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (isTopLevelRoute && !useNavigationRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets(0, 0, 0, 0)
                        ) {
                            topTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val label = stringResource(tab.labelRes)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (currentRoute == Routes.ARCHIVE) {
                        FloatingActionButton(
                            onClick = {
                                navController.navigate(Routes.editorRoute(-1L, DocumentType.MAINTENANCE_INVOICE))
                            },
                            containerColor = WorkshopNavy,
                            contentColor = Color.White,
                            modifier = Modifier.testTag("archive_fab_new")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.action_new_document))
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isTopLevelRoute && useNavigationRail) {
                        NavigationRail(
                            header = {
                                FloatingActionButton(
                                    onClick = {
                                        navController.navigate(Routes.editorRoute(-1L, DocumentType.MAINTENANCE_INVOICE))
                                    },
                                    containerColor = WorkshopCyan,
                                    contentColor = Color.White,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.action_new_document))
                                }
                            }
                        ) {
                            topTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val label = stringResource(tab.labelRes)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = Routes.ARCHIVE,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(Routes.ARCHIVE) {
                            ArchiveScreen(
                                invoices = filteredInvoices,
                                totalCount = allInvoices.size,
                                searchQuery = searchQuery,
                                selectedFilter = selectedDocFilter,
                                settings = settings,
                                onSearchChange = mainViewModel::setSearchQuery,
                                onFilterChange = mainViewModel::setDocFilter,
                                onCreateNew = { type ->
                                    navController.navigate(Routes.editorRoute(-1L, type))
                                },
                                onEditInvoice = { id ->
                                    navController.navigate(Routes.editorRoute(id))
                                },
                                onPreviewPdf = { id ->
                                    navController.navigate(Routes.pdfPreviewRoute(id))
                                },
                                onDuplicateInvoice = { id ->
                                    mainViewModel.duplicateInvoice(id) { newId ->
                                        Toast.makeText(context, "تم تكرار المستند كمسودة جديدة", Toast.LENGTH_SHORT).show()
                                        navController.navigate(Routes.editorRoute(newId))
                                    }
                                },
                                onConvertQuote = { id ->
                                    mainViewModel.convertQuoteToInvoice(id) {
                                        Toast.makeText(context, "تم تحويل عرض السعر إلى فاتورة صيانة", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onDeleteInvoice = mainViewModel::deleteInvoice
                            )
                        }

                        composable(Routes.CATALOG) {
                            CatalogAndTemplatesScreen(
                                catalogItems = catalogItems,
                                noteTemplates = noteTemplates,
                                defaultCurrency = settings.defaultCurrency,
                                onSaveCatalogItem = mainViewModel::upsertCatalogItem,
                                onDeleteCatalogItem = mainViewModel::deleteCatalogItem,
                                onSaveNoteTemplate = mainViewModel::upsertNoteTemplate,
                                onDeleteNoteTemplate = mainViewModel::deleteNoteTemplate
                            )
                        }

                        composable(Routes.REPORTS) {
                            ReportsScreen(
                                period = reportPeriod,
                                summaries = salesSummaries,
                                filteredInvoices = filteredReportInvoices,
                                allInvoices = allInvoices,
                                db = mainViewModel.db,
                                settingsRepo = mainViewModel.settingsRepo,
                                onPeriodChange = mainViewModel::setReportPeriod,
                                onExportJsonString = mainViewModel::exportJsonBackupString,
                                onRestoreJsonBackup = mainViewModel::restoreJsonBackup
                            )
                        }

                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                onUpdateSettings = mainViewModel::updateSettings,
                                onResetFooterDefaults = mainViewModel::resetOfficialFooterDefaults
                            )
                        }

                        composable(
                            route = Routes.EDITOR,
                            arguments = listOf(
                                navArgument("invoiceId") {
                                    type = NavType.LongType
                                    defaultValue = -1L
                                },
                                navArgument("docType") {
                                    type = NavType.StringType
                                    defaultValue = DocumentType.MAINTENANCE_INVOICE.name
                                }
                            )
                        ) { entry ->
                            val invId = entry.arguments?.getLong("invoiceId")?.takeIf { it > 0L }
                            val typeName = entry.arguments?.getString("docType") ?: DocumentType.MAINTENANCE_INVOICE.name
                            InvoiceEditorScreen(
                                invoiceId = invId,
                                initialDocType = DocumentType.fromName(typeName),
                                settings = settings,
                                catalogItems = catalogItems,
                                noteTemplates = noteTemplates,
                                repository = mainViewModel.repository,
                                settingsRepo = mainViewModel.settingsRepo,
                                onBack = { navController.popBackStack() },
                                onSavedAndPreviewPdf = { savedId ->
                                    navController.navigate(Routes.pdfPreviewRoute(savedId)) {
                                        popUpTo(Routes.ARCHIVE) { inclusive = false }
                                    }
                                }
                            )
                        }

                        composable(
                            route = Routes.PDF_PREVIEW,
                            arguments = listOf(
                                navArgument("invoiceId") { type = NavType.LongType }
                            )
                        ) { entry ->
                            val invId = entry.arguments?.getLong("invoiceId") ?: 0L
                            val details = allInvoices.firstOrNull { it.invoice.id == invId }
                            PdfPreviewScreen(
                                details = details,
                                settings = settings,
                                onBack = { navController.popBackStack() },
                                onEditInvoice = { editId ->
                                    navController.navigate(Routes.editorRoute(editId))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
