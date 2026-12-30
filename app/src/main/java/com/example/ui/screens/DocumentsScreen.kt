package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DriveEta
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ai.DocumentScannerService
import com.example.data.model.DigitalDocument
import com.example.data.model.DocumentAccent
import com.example.data.model.DocumentCategory
import com.example.ui.components.CEDULA_PREFIXES
import com.example.ui.components.DocumentCredentialCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.EntityLogoBadge
import com.example.ui.components.PrefixIdInput
import com.example.ui.components.RIF_PREFIXES
import com.example.ui.components.ScanAutoFillCard
import com.example.ui.components.formatPrefixedId
import com.example.ui.components.gradientColors
import com.example.ui.components.icon
import com.example.ui.components.label
import com.example.ui.components.parsePrefixedId
import com.example.ui.components.resolveEntityLogo
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.IdgitalNavy
import androidx.compose.ui.graphics.asImageBitmap
import com.example.viewmodel.DataUiState
import com.example.util.AttachmentStorageHelper
import com.example.util.DocumentImageProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class DocumentTemplate(
    val category: DocumentCategory,
    val title: String,
    val issuer: String
)

val INTT_LICENSE_GRADES = listOf("1ra", "2da", "3ra", "4ta", "5ta")
const val INTT_TITLE_CIRCULACION = "Certificado de Circulación"
const val INTT_TITLE_TITULO_VEHICULO = "Título del Vehículo"
const val INTT_TITLE_MEDICO_VIAL = "Certificado Médico Vial"

enum class InttDocumentType(
    val orderLabel: String,
    val label: String,
    val category: DocumentCategory,
    val defaultAccent: DocumentAccent
) {
    CIRCULACION("01", INTT_TITLE_CIRCULACION, DocumentCategory.VEHICULO, DocumentAccent.SLATE),
    TITULO_VEHICULO("02", INTT_TITLE_TITULO_VEHICULO, DocumentCategory.VEHICULO, DocumentAccent.NAVY),
    LICENCIA("03", "Licencia de Conducir", DocumentCategory.LICENCIA, DocumentAccent.INDIGO),
    MEDICO_VIAL("04", INTT_TITLE_MEDICO_VIAL, DocumentCategory.OTRO, DocumentAccent.EMERALD)
}

fun resolveInttDocumentType(category: DocumentCategory, title: String?): InttDocumentType {
    val norm = title?.trim()?.lowercase().orEmpty()
    return when {
        category == DocumentCategory.LICENCIA || norm.contains("licencia") -> InttDocumentType.LICENCIA
        category == DocumentCategory.OTRO || norm.contains("médico vial") || norm.contains("medico vial") -> InttDocumentType.MEDICO_VIAL
        norm.contains("título") || norm.contains("titulo") || norm.contains("propiedad") -> InttDocumentType.TITULO_VEHICULO
        else -> InttDocumentType.CIRCULACION
    }
}

fun formatInttLicenseTitle(grade: String): String {
    val normalized = if (grade in INTT_LICENSE_GRADES) grade else "3ra"
    return "Licencia de Conducir ($normalized)"
}

fun parseLicenseGrade(text: String?): String {
    val norm = text?.lowercase().orEmpty()
    return when {
        norm.contains("5ta") || norm.contains("quint") || Regex("""\b5\s*(?:ta|to|er|ra|°|º)\b""").containsMatchIn(norm) || Regex("""\b5\s+grado\b""").containsMatchIn(norm) -> "5ta"
        norm.contains("4ta") || norm.contains("cuart") || Regex("""\b4\s*(?:ta|to|er|ra|°|º)\b""").containsMatchIn(norm) || Regex("""\b4\s+grado\b""").containsMatchIn(norm) -> "4ta"
        norm.contains("3ra") || norm.contains("tercer") || Regex("""\b3\s*(?:ra|er|ro|°|º)\b""").containsMatchIn(norm) || Regex("""\b3\s+grado\b""").containsMatchIn(norm) -> "3ra"
        norm.contains("2da") || norm.contains("segund") || Regex("""\b2\s*(?:da|do|°|º)\b""").containsMatchIn(norm) || Regex("""\b2\s+grado\b""").containsMatchIn(norm) -> "2da"
        norm.contains("1ra") || norm.contains("primer") || Regex("""\b1\s*(?:ra|er|ro|°|º)\b""").containsMatchIn(norm) || Regex("""\b1\s+grado\b""").containsMatchIn(norm) -> "1ra"
        else -> "3ra"
    }
}

fun institutionAllowedCategories(issuer: String?): List<DocumentCategory>? {
    val norm = issuer?.trim()?.lowercase().orEmpty()
    return when {
        norm.contains("seniat") -> listOf(DocumentCategory.RIF)
        norm.contains("saime") -> listOf(DocumentCategory.CEDULA)
        norm.contains("intt") -> listOf(DocumentCategory.VEHICULO, DocumentCategory.LICENCIA, DocumentCategory.OTRO)
        norm.contains("saren") -> listOf(DocumentCategory.ACADEMICO)
        norm.contains("ivss") || norm.contains("seguros sociales") -> listOf(DocumentCategory.IVSS)
        norm.contains("sacs") || norm.contains("mpps") || norm.contains("contraloría") || norm.contains("contraloria") -> listOf(DocumentCategory.GREMIAL)
        else -> null
    }
}

fun canonicalInstitutionKey(issuer: String?): String? {
    val norm = issuer?.trim()?.lowercase().orEmpty()
    return when {
        norm.contains("seniat") -> "SENIAT"
        norm.contains("saime") -> "SAIME"
        norm.contains("intt") -> "INTT"
        norm.contains("saren") -> "SAREN"
        norm.contains("ivss") || norm.contains("seguros sociales") -> "IVSS"
        norm.contains("sacs") || norm.contains("mpps") || norm.contains("contraloría") || norm.contains("contraloria") -> "SACS"
        else -> null
    }
}

fun fixedDocumentTitle(
    category: DocumentCategory,
    issuer: String? = null,
    licenseGrade: String = "3ra",
    inttType: InttDocumentType? = null
): String? {
    val inst = canonicalInstitutionKey(issuer)
    return when {
        category == DocumentCategory.RIF || inst == "SENIAT" -> "Registro de Información Fiscal"
        category == DocumentCategory.CEDULA || inst == "SAIME" -> "Cédula de Identidad"
        category == DocumentCategory.IVSS || inst == "IVSS" -> "Cuenta Individual"
        category == DocumentCategory.VEHICULO && (inst == "INTT" || issuer.isNullOrBlank()) ->
            if (inttType == InttDocumentType.TITULO_VEHICULO) INTT_TITLE_TITULO_VEHICULO else INTT_TITLE_CIRCULACION
        category == DocumentCategory.LICENCIA && (inst == "INTT" || issuer.isNullOrBlank()) -> formatInttLicenseTitle(licenseGrade)
        category == DocumentCategory.OTRO && inst == "INTT" -> INTT_TITLE_MEDICO_VIAL
        else -> null
    }
}

@Composable
fun DocumentsScreen(
    documentsState: DataUiState<List<DigitalDocument>>,
    defaultHolderName: String,
    defaultDocLock: Boolean,
    openEditorSignal: Boolean,
    onConsumeEditorSignal: () -> Unit,
    onSelectDocument: (DigitalDocument) -> Unit,
    onSaveDocument: (DigitalDocument, () -> Unit) -> Unit,
    onDeleteDocument: (DigitalDocument) -> Unit = {},
    onOpenSettings: () -> Unit,
) {
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<DocumentCategory?>(null) }
    var editingDoc by remember { mutableStateOf<DigitalDocument?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    LaunchedEffect(openEditorSignal) {
        if (openEditorSignal) {
            editingDoc = null
            showEditor = true
            onConsumeEditorSignal()
        }
    }

    val allDocs = (documentsState as? DataUiState.Success)?.data.orEmpty()
    val filteredDocs = remember(allDocs, searchQuery, selectedCategory) {
        allDocs.filter { doc ->
            val matchesCat = selectedCategory == null || doc.parsedCategory == selectedCategory
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                doc.title.lowercase().contains(q) ||
                doc.documentNumber.lowercase().contains(q) ||
                doc.issuer.lowercase().contains(q) ||
                doc.holderName.lowercase().contains(q)
            matchesCat && matchesQuery
        }
    }

    val templates = remember {
        listOf(
            DocumentTemplate(DocumentCategory.OTRO, "CL · Cédula de identidad", "Registro Civil"),
            DocumentTemplate(DocumentCategory.LICENCIA, "CL · Licencia de conducir", "Municipalidad"),
            DocumentTemplate(DocumentCategory.VEHICULO, "CL · Permiso de circulación", "Municipalidad"),
            DocumentTemplate(DocumentCategory.VEHICULO, "CL · SOAP", "Aseguradora"),
            DocumentTemplate(DocumentCategory.VEHICULO, "CL · Revisión técnica", "Planta de revisión técnica"),
            DocumentTemplate(DocumentCategory.OTRO, "CL · Residencia", "Servicio Nacional de Migraciones"),
            DocumentTemplate(DocumentCategory.RIF, "Registro de Información Fiscal", "SENIAT"),
            DocumentTemplate(DocumentCategory.CEDULA, "Cédula de Identidad", "SAIME"),
            DocumentTemplate(DocumentCategory.IVSS, "Cuenta Individual", "IVSS"),
            DocumentTemplate(DocumentCategory.VEHICULO, INTT_TITLE_CIRCULACION, "INTT"),
            DocumentTemplate(DocumentCategory.ACADEMICO, "Título Universitario", "SAREN"),
            DocumentTemplate(DocumentCategory.GREMIAL, "Permiso / Carnet SACS", "SACS"),
            DocumentTemplate(DocumentCategory.FACTURA, "Factura / Recibo", "Comercio / Proveedor"),
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingDoc = null
                    showEditor = true
                },
                containerColor = IdgitalNavy,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_document_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = strings.addDocument)
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWide = maxWidth >= 600.dp
            val columns = if (isWide) 2 else 1

            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 960.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(
                    start = if (isWide) 28.dp else 16.dp,
                    end = if (isWide) 28.dp else 16.dp,
                    top = 12.dp,
                    bottom = 96.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                item(span = { GridItemSpan(columns) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.documentsTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Rounded.Settings, contentDescription = strings.settingsTitle)
                        }
                    }
                }

                // Search bar
                item(span = { GridItemSpan(columns) }) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.searchDocumentsHint) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = null)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_documents_input")
                    )
                }

                // Category filter chips
                item(span = { GridItemSpan(columns) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text(strings.filterAll) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = IdgitalNavy,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.height(48.dp)
                        )
                        DocumentCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = {
                                    selectedCategory = if (selectedCategory == cat) null else cat
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = cat.icon(),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(cat.label(strings), maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IdgitalNavy,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = Color.White
                                ),
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }

                // Quick templates with official issuing-entity logos!
                item(span = { GridItemSpan(columns) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.quickTemplates,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            templates.forEach { tpl ->
                                val logoSpec = resolveEntityLogo(tpl.category, tpl.issuer)
                                val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.45f
                                Surface(
                                    modifier = Modifier
                                        .height(52.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            editingDoc = DigitalDocument(
                                                title = tpl.title,
                                                category = tpl.category.name,
                                                issuer = tpl.issuer,
                                                holderName = defaultHolderName,
                                                locked = defaultDocLock,
                                                accentKey = tpl.category.defaultAccent.name
                                            )
                                            showEditor = true
                                        }
                                        .testTag("template_chip_${tpl.issuer.lowercase()}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    tonalElevation = 1.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (logoSpec != null) {
                                            Image(
                                                painter = painterResource(id = if (isDarkSurface) logoSpec.lightResId else logoSpec.resId),
                                                contentDescription = logoSpec.contentDescription,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .height(34.dp)
                                                    .widthIn(max = 86.dp)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = tpl.category.icon(),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = tpl.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Content
                when (documentsState) {
                    is DataUiState.Loading -> {
                        item(span = { GridItemSpan(columns) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                    is DataUiState.Error -> {
                        item(span = { GridItemSpan(columns) }) {
                            Text(
                                text = documentsState.message,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    is DataUiState.Success -> {
                        if (filteredDocs.isEmpty()) {
                            item(span = { GridItemSpan(columns) }) {
                                EmptyStateCard(
                                    icon = Icons.Rounded.Badge,
                                    title = strings.emptyDocsTitle,
                                    description = strings.emptyDocsDesc,
                                    primaryActionLabel = strings.addFirstDoc,
                                    onPrimaryAction = {
                                        editingDoc = null
                                        showEditor = true
                                    },
                                    testTag = "docs_add_first_button"
                                )
                            }
                        } else {
                            items(filteredDocs, key = { it.id }) { doc ->
                                DocumentCredentialCard(
                                    document = doc,
                                    onClick = { onSelectDocument(doc) },
                                    onDeleteClick = { onDeleteDocument(doc) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        DocumentEditorBottomSheet(
            initial = editingDoc,
            defaultHolderName = defaultHolderName,
            defaultLocked = defaultDocLock,
            onDismiss = { showEditor = false },
            onSave = { doc ->
                onSaveDocument(doc) { showEditor = false }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentEditorBottomSheet(
    initial: DigitalDocument?,
    defaultHolderName: String,
    defaultLocked: Boolean,
    onDismiss: () -> Unit,
    onSave: (DigitalDocument) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scanner = remember { DocumentScannerService() }

    val initialCategory = initial?.parsedCategory ?: DocumentCategory.RIF
    val (initPrefix, initDigits) = remember(initial?.id, initial?.documentNumber, initialCategory) {
        val allowed = if (initialCategory == DocumentCategory.CEDULA || initialCategory == DocumentCategory.IVSS) CEDULA_PREFIXES else RIF_PREFIXES
        parsePrefixedId(initial?.documentNumber.orEmpty(), allowed, "V")
    }

    var lockedInstitution by remember { mutableStateOf(canonicalInstitutionKey(initial?.issuer)) }
    var selectedInttType by remember { mutableStateOf(resolveInttDocumentType(initialCategory, initial?.title)) }
    var licenseGrade by remember { mutableStateOf(parseLicenseGrade(initial?.title)) }
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var category by remember { mutableStateOf(initialCategory) }
    var idPrefix by remember { mutableStateOf(initPrefix) }
    var idDigits by remember { mutableStateOf(initDigits) }
    var rawNumber by remember { mutableStateOf(initial?.documentNumber.orEmpty()) }
    var holderName by remember {
        mutableStateOf(
            initial?.holderName?.ifBlank {
                if (initialCategory == DocumentCategory.FACTURA) "Consumidor Final" else defaultHolderName
            } ?: if (initialCategory == DocumentCategory.FACTURA) "Consumidor Final" else defaultHolderName
        )
    }
    var issuer by remember { mutableStateOf(initial?.issuer?.ifBlank { category.defaultIssuer } ?: category.defaultIssuer) }
    var issueDate by remember { mutableStateOf(initial?.issueDate.orEmpty()) }
    var expiryDate by remember {
        mutableStateOf(
            if (initialCategory == DocumentCategory.RIF || initialCategory == DocumentCategory.IVSS) "" else initial?.expiryDate.orEmpty()
        )
    }
    var lastUpdatedDate by remember {
        mutableStateOf(
            if (initialCategory == DocumentCategory.RIF || initialCategory == DocumentCategory.IVSS) initial?.effectiveUpdateDate.orEmpty() else initial?.lastUpdatedDate.orEmpty()
        )
    }
    var verificationUrl by remember { mutableStateOf(initial?.verificationUrl.orEmpty()) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var locked by remember { mutableStateOf(initial?.locked ?: defaultLocked) }
    var accent by remember { mutableStateOf(initial?.parsedAccent ?: category.defaultAccent) }
    var attachmentUri by remember { mutableStateOf(initial?.attachmentUri) }
    var attachmentName by remember { mutableStateOf(initial?.attachmentName) }
    var attachmentMime by remember { mutableStateOf(initial?.attachmentMimeType) }
    var showError by remember { mutableStateOf(false) }

    var isScanning by remember { mutableStateOf(false) }
    var isSavingAttachment by remember { mutableStateOf(false) }
    var attachmentError by remember { mutableStateOf<String?>(null) }
    var scanStatus by remember { mutableStateOf<String?>(null) }
    var scanIsError by remember { mutableStateOf(false) }
    var scannedPreviewBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var croppedPreviewBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var originalPreviewBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var croppedAttachment by remember { mutableStateOf<com.example.util.PersistedAttachment?>(null) }
    var originalAttachment by remember { mutableStateOf<com.example.util.PersistedAttachment?>(null) }
    var showingOriginalScan by remember { mutableStateOf(false) }
    var scanWasCropped by remember { mutableStateOf(false) }
    var scannedBadgeText by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    fun runAiScan(uri: Uri) {
        scope.launch {
            isScanning = true
            isSavingAttachment = true
            attachmentError = null
            scanStatus = strings.scanCroppingStatus
            scanIsError = false
            showingOriginalScan = false

            val sourceName = queryDisplayName(context, uri)
            val processed = DocumentImageProcessor.processScannedDocument(
                context = context,
                sourceUri = uri,
                suggestedName = sourceName
            )
            if (processed == null) {
                isScanning = false
                isSavingAttachment = false
                scanIsError = true
                scanStatus = "No se pudo leer la imagen seleccionada."
                return@launch
            }

            isSavingAttachment = false
            croppedAttachment = processed.persistedAttachment
            originalAttachment = processed.originalAttachment
            croppedPreviewBitmap = processed.previewBitmap
            originalPreviewBitmap = processed.originalPreviewBitmap
            scanWasCropped = processed.wasCropped

            processed.persistedAttachment?.let { saved ->
                attachmentUri = saved.uri
                attachmentMime = saved.mimeType
                attachmentName = saved.displayName
            } ?: run {
                attachmentError = strings.attachmentSaveError
            }
            scannedPreviewBitmap = processed.previewBitmap
            val badgeLabel = if (processed.wasCropped) strings.scanAutoCroppedBadge else strings.scanEnhancedBadge
            scannedBadgeText = "$badgeLabel · ${processed.outputWidth}×${processed.outputHeight} px"

            scanStatus = strings.scanningPhoto
            val result = scanner.scanDocument(processed.aiBitmap)
            isScanning = false
            result.onSuccess { scanned ->
                category = scanned.category
                val detectedIssuer = scanned.issuer.ifBlank { scanned.category.defaultIssuer }
                issuer = detectedIssuer
                if (scanned.category == DocumentCategory.LICENCIA) {
                    licenseGrade = parseLicenseGrade("${scanned.title} ${scanned.notes}")
                }
                val detectedInttType = resolveInttDocumentType(scanned.category, scanned.title)
                if (canonicalInstitutionKey(detectedIssuer) == "INTT") {
                    selectedInttType = detectedInttType
                }
                title = fixedDocumentTitle(scanned.category, detectedIssuer, licenseGrade, detectedInttType)
                    ?: scanned.title.ifBlank { title }
                lockedInstitution = canonicalInstitutionKey(detectedIssuer)
                accent = if (scanned.category == DocumentCategory.OTRO && canonicalInstitutionKey(detectedIssuer) == "INTT") {
                    DocumentAccent.EMERALD
                } else {
                    scanned.category.defaultAccent
                }
                if (scanned.holderName.isNotBlank()) {
                    holderName = scanned.holderName
                } else if (scanned.category == DocumentCategory.FACTURA && holderName.isBlank()) {
                    holderName = "Consumidor Final"
                }
                if (scanned.issueDate.isNotBlank()) issueDate = scanned.issueDate
                if (scanned.category == DocumentCategory.RIF) {
                    expiryDate = ""
                    if (scanned.lastUpdatedDate.isNotBlank()) lastUpdatedDate = scanned.lastUpdatedDate
                    val (p, d) = parsePrefixedId(scanned.documentNumber, RIF_PREFIXES, "V")
                    idPrefix = p
                    idDigits = d
                } else if (scanned.category == DocumentCategory.IVSS) {
                    expiryDate = ""
                    if (scanned.lastUpdatedDate.isNotBlank()) lastUpdatedDate = scanned.lastUpdatedDate
                    val (p, d) = parsePrefixedId(scanned.documentNumber, CEDULA_PREFIXES, "V")
                    idPrefix = p
                    idDigits = d
                } else if (scanned.category == DocumentCategory.CEDULA) {
                    if (scanned.expiryDate.isNotBlank()) expiryDate = scanned.expiryDate
                    val (p, d) = parsePrefixedId(scanned.documentNumber, CEDULA_PREFIXES, "V")
                    idPrefix = p
                    idDigits = d
                } else {
                    if (scanned.expiryDate.isNotBlank()) expiryDate = scanned.expiryDate
                    if (scanned.documentNumber.isNotBlank()) rawNumber = scanned.documentNumber
                }
                if (scanned.verificationUrl.isNotBlank()) verificationUrl = scanned.verificationUrl
                if (scanned.notes.isNotBlank()) notes = scanned.notes
                scanIsError = false
                scanStatus = if (scanned.category == DocumentCategory.CEDULA && scanned.expiryDate.isBlank()) {
                    "Datos cargados. No se distinguió la fecha de vencimiento; complétala manualmente."
                } else {
                    strings.scanSuccess
                }
                showError = false
            }.onFailure { err ->
                scanIsError = true
                scanStatus = err.localizedMessage ?: "No se pudo analizar la foto."
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            runAiScan(uri)
        }
    }

    val scanGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runAiScan(uri)
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isSavingAttachment = true
                attachmentError = null
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                val mime = context.contentResolver.getType(uri) ?: "application/pdf"
                val name = queryDisplayName(context, uri) ?: "documento.pdf"
                val persisted = withContext(Dispatchers.IO) {
                    AttachmentStorageHelper.persistAttachmentLocally(context, uri, name, mime)
                }
                isSavingAttachment = false
                if (persisted != null) {
                    attachmentUri = persisted.uri
                    attachmentMime = persisted.mimeType
                    attachmentName = persisted.displayName
                } else {
                    attachmentError = strings.attachmentSaveError
                }
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isSavingAttachment = true
                attachmentError = null
                val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                val name = queryDisplayName(context, uri) ?: "imagen_documento.jpg"
                val persisted = withContext(Dispatchers.IO) {
                    AttachmentStorageHelper.persistAttachmentLocally(context, uri, name, mime)
                }
                isSavingAttachment = false
                if (persisted != null) {
                    attachmentUri = persisted.uri
                    attachmentMime = persisted.mimeType
                    attachmentName = persisted.displayName
                } else {
                    attachmentError = strings.attachmentSaveError
                }
            }
        }
    }

    val usesPrefix = category == DocumentCategory.RIF || category == DocumentCategory.CEDULA || category == DocumentCategory.IVSS
    val activePrefixes = if (category == DocumentCategory.RIF) RIF_PREFIXES else CEDULA_PREFIXES

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (resolveEntityLogo(category, issuer) != null) {
                        EntityLogoBadge(
                            category = category,
                            issuer = issuer,
                            compact = true,
                            onDarkBackground = false
                        )
                    }
                    Text(
                        text = if (initial?.id.isNullOrBlank()) strings.addDocument else strings.editDocument,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
                }
            }

            // Primary flow: Snap photo / pick image to auto-fill all fields via AI!
            ScanAutoFillCard(
                isScanning = isScanning,
                statusMessage = scanStatus,
                isError = scanIsError,
                onTakePhoto = {
                    val uri = DocumentScannerService.createCameraCaptureUri(context)
                    pendingCameraUri = uri
                    com.example.util.AppLockGuard.suppressNextRelock()
                    cameraLauncher.launch(uri)
                },
                onPickGallery = {
                    com.example.util.AppLockGuard.suppressNextRelock()
                    scanGalleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            )

            if (category == DocumentCategory.FACTURA) {
                Text(
                    text = strings.invoiceScanHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                        .testTag("invoice_scan_hint")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = strings.manualEntryDivider,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
            }

            // Strictly filter categories to the chosen institution!
            val allowedCategories = remember(lockedInstitution) {
                institutionAllowedCategories(lockedInstitution) ?: DocumentCategory.entries
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (lockedInstitution != null) "Documento de $lockedInstitution" else "Tipo de documento",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (lockedInstitution != null) {
                    TextButton(
                        onClick = { lockedInstitution = null },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Ver todos", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            if (lockedInstitution == "INTT") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InttDocumentType.entries.forEach { inttOpt ->
                        val iconVec = when (inttOpt) {
                            InttDocumentType.CIRCULACION -> Icons.Rounded.DirectionsCar
                            InttDocumentType.TITULO_VEHICULO -> Icons.Rounded.Description
                            InttDocumentType.LICENCIA -> Icons.Rounded.DriveEta
                            InttDocumentType.MEDICO_VIAL -> Icons.Rounded.MedicalServices
                        }
                        val testTagName = when (inttOpt) {
                            InttDocumentType.CIRCULACION -> "editor_cat_chip_vehiculo"
                            InttDocumentType.TITULO_VEHICULO -> "editor_cat_chip_titulo_vehiculo"
                            InttDocumentType.LICENCIA -> "editor_cat_chip_licencia"
                            InttDocumentType.MEDICO_VIAL -> "editor_cat_chip_otro"
                        }
                        val selected = selectedInttType == inttOpt
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) IdgitalNavy.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) IdgitalNavy else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    selectedInttType = inttOpt
                                    category = inttOpt.category
                                    issuer = "INTT"
                                    fixedDocumentTitle(inttOpt.category, "INTT", licenseGrade, inttOpt)?.let { fixed ->
                                        title = fixed
                                    }
                                    accent = inttOpt.defaultAccent
                                    showError = false
                                }
                                .testTag(testTagName)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) IdgitalNavy else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = inttOpt.orderLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Icon(
                                    imageVector = iconVec,
                                    contentDescription = inttOpt.label,
                                    tint = if (selected) IdgitalNavy else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = inttOpt.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (inttOpt == InttDocumentType.LICENCIA) {
                                        Text(
                                            text = "1ra hasta 5ta grado",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = IdgitalNavy,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    allowedCategories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                if (lockedInstitution == null && (issuer.isBlank() || DocumentCategory.entries.any { it.defaultIssuer == issuer })) {
                                    issuer = cat.defaultIssuer
                                }
                                fixedDocumentTitle(cat, issuer, licenseGrade, selectedInttType)?.let { fixed ->
                                    title = fixed
                                }
                                accent = cat.defaultAccent
                                if ((cat == DocumentCategory.CEDULA || cat == DocumentCategory.IVSS) && idPrefix !in CEDULA_PREFIXES) {
                                    idPrefix = "V"
                                }
                            },
                            label = { Text(cat.label(strings), maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = IdgitalNavy,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("editor_cat_chip_${cat.name.lowercase()}")
                        )
                    }
                }
            }

            if (category == DocumentCategory.LICENCIA && (lockedInstitution == "INTT" || canonicalInstitutionKey(issuer) == "INTT")) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Grado de la licencia",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        INTT_LICENSE_GRADES.forEach { grade ->
                            FilterChip(
                                selected = licenseGrade == grade,
                                onClick = {
                                    licenseGrade = grade
                                    title = formatInttLicenseTitle(grade)
                                    showError = false
                                },
                                label = {
                                    Text(
                                        text = grade,
                                        fontWeight = if (licenseGrade == grade) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IdgitalNavy,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("license_grade_chip_$grade")
                            )
                        }
                    }
                }
            }

            val lockedTitle = fixedDocumentTitle(category, issuer, licenseGrade, selectedInttType)
            if (lockedTitle != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("doc_fixed_title_label")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = strings.documentTitleLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = lockedTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; showError = false },
                    label = { Text(strings.documentTitleLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("doc_title_input")
                )
            }

            val isInvoice = category == DocumentCategory.FACTURA
            val usesUpdateDate = category == DocumentCategory.RIF || category == DocumentCategory.IVSS
            if (usesPrefix) {
                PrefixIdInput(
                    prefixes = activePrefixes,
                    selectedPrefix = if (idPrefix in activePrefixes) idPrefix else "V",
                    onPrefixChange = { idPrefix = it },
                    numberValue = idDigits,
                    onNumberChange = { idDigits = it; showError = false },
                    label = strings.documentNumberLabel,
                    placeholder = if (category == DocumentCategory.RIF) "123456789" else "20123456",
                    inputTestTag = "doc_number_input"
                )
            } else {
                OutlinedTextField(
                    value = rawNumber,
                    onValueChange = { rawNumber = it; showError = false },
                    label = { Text(if (isInvoice) strings.invoiceNumberLabel else strings.documentNumberLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("doc_number_input")
                )
            }

            OutlinedTextField(
                value = holderName,
                onValueChange = { holderName = it; showError = false },
                label = { Text(if (isInvoice) strings.invoiceBuyerLabel else strings.holderNameLabel) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = issuer,
                onValueChange = { issuer = it; showError = false },
                label = { Text(if (isInvoice) strings.invoiceMerchantLabel else strings.issuerLabel) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = issueDate,
                    onValueChange = { issueDate = it },
                    label = { Text(if (isInvoice) strings.invoiceDateLabel else strings.issueDateLabel) },
                    placeholder = { Text("YYYY-MM-DD") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                if (usesUpdateDate) {
                    OutlinedTextField(
                        value = lastUpdatedDate,
                        onValueChange = { lastUpdatedDate = it },
                        label = { Text(strings.lastUpdatedDateLabel) },
                        placeholder = { Text("YYYY-MM-DD") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("rif_last_updated_input")
                    )
                } else {
                    OutlinedTextField(
                        value = expiryDate,
                        onValueChange = { expiryDate = it },
                        label = { Text(if (isInvoice) strings.invoiceWarrantyLabel else strings.expiryDateLabel) },
                        placeholder = { Text("YYYY-MM-DD") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedTextField(
                value = verificationUrl,
                onValueChange = { verificationUrl = it },
                label = { Text(strings.verificationUrlLabel) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(if (isInvoice) strings.invoiceNotesLabel else strings.notesLabel) },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Attachment pickers (Zero-permission SAF PDF + Android Photo Picker!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        com.example.util.AppLockGuard.suppressNextRelock()
                        pdfLauncher.launch(arrayOf("application/pdf"))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.attachPdf, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        com.example.util.AppLockGuard.suppressNextRelock()
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.attachImage, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (isSavingAttachment) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text(
                        text = strings.savingAttachment,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            attachmentError?.let { errorText ->
                Text(
                    text = errorText,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            val currentPreviewBitmap = scannedPreviewBitmap
            val currentAttachmentName = attachmentName
            if (currentPreviewBitmap != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scanned_crop_preview_card")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            bitmap = currentPreviewBitmap.asImageBitmap(),
                            contentDescription = strings.previewAttachmentLabel,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.06f))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (showingOriginalScan) "Foto original" else (scannedBadgeText ?: strings.scanAutoCroppedBadge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    scannedPreviewBitmap = null
                                    croppedPreviewBitmap = null
                                    originalPreviewBitmap = null
                                    croppedAttachment = null
                                    originalAttachment = null
                                    scannedBadgeText = null
                                    showingOriginalScan = false
                                    scanWasCropped = false
                                    attachmentUri = null
                                    attachmentName = null
                                    attachmentMime = null
                                    attachmentError = null
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(strings.removeAttachment)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val currentUri = attachmentUri ?: return@OutlinedButton
                                    scope.launch {
                                        isSavingAttachment = true
                                        val rotated = DocumentImageProcessor.rotateSavedAttachment90(
                                            context = context,
                                            attachmentUri = currentUri,
                                            displayName = attachmentName
                                        )
                                        isSavingAttachment = false
                                        if (rotated != null) {
                                            val (saved, preview) = rotated
                                            attachmentUri = saved.uri
                                            attachmentMime = saved.mimeType
                                            attachmentName = saved.displayName
                                            scannedPreviewBitmap = preview
                                            if (showingOriginalScan) {
                                                originalAttachment = saved
                                                originalPreviewBitmap = preview
                                            } else {
                                                croppedAttachment = saved
                                                croppedPreviewBitmap = preview
                                            }
                                            scannedBadgeText = "Rotada · ${preview.width}×${preview.height} px"
                                        }
                                    }
                                },
                                enabled = !isSavingAttachment && !attachmentUri.isNullOrBlank(),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("scan_rotate_button"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Girar 90°", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (scanWasCropped && originalAttachment != null && croppedAttachment != null) {
                                OutlinedButton(
                                    onClick = {
                                        showingOriginalScan = !showingOriginalScan
                                        if (showingOriginalScan) {
                                            scannedPreviewBitmap = originalPreviewBitmap
                                            originalAttachment?.let { orig ->
                                                attachmentUri = orig.uri
                                                attachmentMime = orig.mimeType
                                                attachmentName = orig.displayName
                                            }
                                        } else {
                                            scannedPreviewBitmap = croppedPreviewBitmap
                                            croppedAttachment?.let { crop ->
                                                attachmentUri = crop.uri
                                                attachmentMime = crop.mimeType
                                                attachmentName = crop.displayName
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("scan_toggle_original_button"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = if (showingOriginalScan) "Ver recorte" else "Ver original",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (!currentAttachmentName.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = currentAttachmentName,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            attachmentUri = null
                            attachmentName = null
                            attachmentMime = null
                            attachmentError = null
                        }) {
                            Text(strings.removeAttachment)
                        }
                    }
                }
            }

            // Live card preview showing full color adoption + transparent adaptive entity logo!
            val previewNumber = if (usesPrefix) {
                val safeP = if (idPrefix in activePrefixes) idPrefix else "V"
                formatPrefixedId(safeP, idDigits.ifBlank { if (category == DocumentCategory.RIF) "123456789" else "20123456" })
            } else {
                rawNumber.ifBlank { if (isInvoice) "FAC-001" else "DOC-001" }
            }
            DocumentCredentialCard(
                document = DigitalDocument(
                    id = "preview",
                    title = fixedDocumentTitle(category, issuer, licenseGrade, selectedInttType) ?: title.ifBlank { category.label(strings) },
                    category = category.name,
                    documentNumber = previewNumber,
                    holderName = holderName.ifBlank { if (isInvoice) "Consumidor Final" else defaultHolderName },
                    issuer = issuer.ifBlank { category.defaultIssuer },
                    issueDate = issueDate,
                    expiryDate = if (usesUpdateDate) "" else expiryDate,
                    lastUpdatedDate = if (usesUpdateDate) lastUpdatedDate else "",
                    locked = false,
                    accentKey = accent.name
                ),
                onClick = {},
                compact = true,
                showShimmer = false
            )

            // Card Accent picker
            Text(
                text = strings.cardColorLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DocumentAccent.entries.forEach { option ->
                    val (c1, c2) = option.gradientColors()
                    val selected = accent == option
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { accent = option }
                            .testTag("accent_swatch_${option.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier.size(if (selected) 36.dp else 28.dp),
                            shape = CircleShape,
                            color = c2,
                            border = if (selected) BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface) else BorderStroke(1.dp, c1.copy(alpha = 0.4f))
                        ) {}
                    }
                }
            }

            // Individual Lock Switch
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.lockIndividuallyLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = locked, onCheckedChange = { locked = it })
                }
            }

            if (showError) {
                Text(
                    text = strings.requiredFieldError,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    val finalNumber = if (usesPrefix) {
                        val safeP = if (idPrefix in activePrefixes) idPrefix else "V"
                        formatPrefixedId(safeP, idDigits)
                    } else {
                        rawNumber.trim()
                    }
                    val finalTitle = fixedDocumentTitle(category, issuer, licenseGrade, selectedInttType) ?: title.trim()
                    val finalHolder = holderName.trim().ifBlank { if (isInvoice) "Consumidor Final" else "" }
                    if (finalTitle.isBlank() || finalNumber.isBlank() || finalHolder.isBlank() || issuer.isBlank()) {
                        showError = true
                    } else {
                        val finalExpiry = if (usesUpdateDate) "" else expiryDate.trim()
                        val finalUpdated = if (usesUpdateDate) lastUpdatedDate.trim() else ""
                        val dateForQr = if (usesUpdateDate) finalUpdated else finalExpiry
                        val qr = verificationUrl.trim().ifBlank {
                            "IDVE|${category.name}|$finalNumber|$finalHolder|${issuer.trim()}|$dateForQr"
                        }
                        onSave(
                            DigitalDocument(
                                id = initial?.id.orEmpty(),
                                title = finalTitle,
                                category = category.name,
                                documentNumber = finalNumber,
                                holderName = finalHolder,
                                issuer = issuer.trim(),
                                issueDate = issueDate.trim(),
                                expiryDate = finalExpiry,
                                lastUpdatedDate = finalUpdated,
                                verificationUrl = verificationUrl.trim(),
                                qrPayload = qr,
                                notes = notes.trim(),
                                attachmentUri = attachmentUri,
                                attachmentName = attachmentName,
                                attachmentMimeType = attachmentMime,
                                locked = locked,
                                accentKey = accent.name
                            )
                        )
                    }
                },
                enabled = !isSavingAttachment,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_document_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(strings.save, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    } catch (_: Exception) {
        null
    }
}

