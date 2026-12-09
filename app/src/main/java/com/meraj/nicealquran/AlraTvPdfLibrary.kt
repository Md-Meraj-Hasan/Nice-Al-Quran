package com.meraj.nicealquran

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Xml
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.util.zip.ZipFile

private data class AlraTvCategory(val key: String, val title: String)
private data class AlraTvDocument(
    val assetPath: String,
    val title: String,
    val isPdf: Boolean,
    val renderedPdfAssetPath: String? = null
)
private data class AlraTvDocxParagraph(val text: String, val alignment: TextAlign, val isRtl: Boolean)

@Composable
internal fun AlraTvPdfLibrary(
    isDark: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val categories = remember {
        listOf(
            AlraTvCategory("all", "All Documents"),
            AlraTvCategory("dua-e-saifi", "Dua-e-Saifi"),
            AlraTvCategory("qaseeda", "Qaseeda"),
            AlraTvCategory("deen-e-ilahi", "Deen-e-Ilahi"),
            AlraTvCategory("other", "Other Islamic Books")
        )
    }
    var selectedCategory by remember { mutableStateOf<AlraTvCategory?>(null) }
    var selectedDocument by remember { mutableStateOf<AlraTvDocument?>(null) }
    var allDocuments by remember { mutableStateOf<List<AlraTvDocument>>(emptyList()) }
    var scanError by remember { mutableStateOf<String?>(null) }
    var scanning by remember { mutableStateOf(true) }
    var showTextTools by remember { mutableStateOf(false) }
    var documentTextSize by remember { mutableFloatStateOf(20f) }
    var pdfZoom by remember { mutableFloatStateOf(1f) }
    var pdfOffsetX by remember { mutableFloatStateOf(0f) }
    var pdfOffsetY by remember { mutableFloatStateOf(0f) }

    BackHandler(enabled = true) {
        when {
            selectedDocument != null -> selectedDocument = null
            selectedCategory != null -> selectedCategory = null
            else -> onBack()
        }
    }

    LaunchedEffect(Unit) {
        scanning = true
        val result = withContext(Dispatchers.IO) {
            runCatching { findAlraTvDocuments(context.assets, "ALRATV") }
        }
        result.onSuccess { allDocuments = it }
            .onFailure { scanError = it.message ?: "ALRATV folder scan nahi ho saka." }
        scanning = false
    }

    if (selectedDocument != null) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("‹", modifier = Modifier.clickable { selectedDocument = null }.padding(10.dp),
                    color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text(selectedDocument!!.title, modifier = Modifier.weight(1f),
                    fontWeight = FontWeight.SemiBold, maxLines = 1)
                IconButton(onClick = { onDarkModeChange(!isDark) }) {
                    Text(if (isDark) "☀" else "☾", color = MaterialTheme.colorScheme.primary)
                }
                Box {
                    IconButton(onClick = { showTextTools = !showTextTools }) {
                        Text("Aa", color = MaterialTheme.colorScheme.primary)
                    }
                    DropdownMenu(
                        expanded = showTextTools,
                        onDismissRequest = { showTextTools = false }
                    ) {
                        Row(
                            Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            if (selectedDocument!!.isPdf || selectedDocument!!.renderedPdfAssetPath != null) {
                                TextButton(onClick = {
                                    pdfZoom = (pdfZoom - 0.1f).coerceAtLeast(0.7f)
                                    showTextTools = false
                                }) { Text("A−") }
                                Text("${(pdfZoom * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                                TextButton(onClick = {
                                    pdfZoom = (pdfZoom + 0.1f).coerceAtMost(4f)
                                    showTextTools = false
                                }) { Text("A+") }
                            } else {
                                TextButton(onClick = {
                                    documentTextSize = (documentTextSize - 1f).coerceAtLeast(14f)
                                    showTextTools = false
                                }) { Text("A−") }
                                Text("${documentTextSize.toInt()} sp", style = MaterialTheme.typography.labelSmall)
                                TextButton(onClick = {
                                    documentTextSize = (documentTextSize + 1f).coerceAtMost(36f)
                                    showTextTools = false
                                }) { Text("A+") }
                            }
                        }
                    }
                }
            }
            androidx.compose.foundation.layout.Box(Modifier.weight(1f).fillMaxWidth()) {
                if (selectedDocument!!.isPdf || selectedDocument!!.renderedPdfAssetPath != null) {
                    AlraTvPdfDocument(
                        assetPath = selectedDocument!!.renderedPdfAssetPath ?: selectedDocument!!.assetPath,
                        zoom = pdfZoom,
                        offsetX = pdfOffsetX,
                        offsetY = pdfOffsetY,
                        onTransform = { newZoom, newOffsetX, newOffsetY ->
                            pdfZoom = newZoom
                            pdfOffsetX = newOffsetX
                            pdfOffsetY = newOffsetY
                        }
                    )
                } else {
                    AlraTvDocxDocument(assetPath = selectedDocument!!.assetPath, textSize = documentTextSize)
                }
            }
        }
    } else {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (selectedCategory != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("‹  AlraTV", modifier = Modifier.clickable { selectedCategory = null }.padding(8.dp),
                        color = MaterialTheme.colorScheme.primary)
                    Text(selectedCategory!!.title, fontWeight = FontWeight.Bold)
                }
                val documents = remember(selectedCategory, allDocuments) {
                    allDocuments.filter { document ->
                        val key = (document.assetPath + " " + document.title).lowercase()
                        when (selectedCategory!!.key) {
                            "all" -> true
                            "dua-e-saifi" -> key.contains("dua") || key.contains("saifi")
                            "qaseeda" -> key.contains("qaseeda") || key.contains("qasida") || key.contains("rukhsar")
                            "deen-e-ilahi" -> key.contains("deen") || key.contains("ilahi")
                            else -> !(key.contains("dua") || key.contains("saifi") ||
                                key.contains("qaseeda") || key.contains("qasida") ||
                                key.contains("deen") || key.contains("ilahi"))
                        }
                    }
                }
                when {
                    scanning -> Text("PDF aur DOCX files scan ho rahi hain…")
                    scanError != null -> Text(scanError!!, color = MaterialTheme.colorScheme.error)
                    documents.isEmpty() -> Text("Is category mein abhi PDF ya DOCX file nahi mili.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else -> {
                        Text("${documents.size} documents", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary)
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(documents, key = { it.assetPath }) { document ->
                                Card(Modifier.fillMaxWidth().clickable {
                                    selectedDocument = document
                                    pdfZoom = 1f
                                    pdfOffsetX = 0f
                                    pdfOffsetY = 0f
                                }) {
                                    Row(Modifier.fillMaxWidth().padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(document.title, modifier = Modifier.weight(1f),
                                            fontWeight = FontWeight.SemiBold)
                                        Text(if (document.isPdf) "PDF" else "DOCX",
                                            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Text("ALRATV • BOOK LIBRARY", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary)
                Text("AlraTV", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Islamic books • Offline PDF and Word reading",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (scanning) Text("PDF aur DOCX files scan ho rahi hain…")
                else if (scanError != null) Text(scanError!!, color = MaterialTheme.colorScheme.error)
                else Text("${allDocuments.count { it.isPdf }} PDF • ${allDocuments.count { !it.isPdf }} DOCX",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                categories.forEach { category ->
                    Card(Modifier.fillMaxWidth().clickable { selectedCategory = category }) {
                        Column(Modifier.fillMaxWidth().padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(category.title, fontWeight = FontWeight.Bold)
                            Text("Open document collection  ›", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

/** Recursively scans the complete assets/ALRATV tree; nested folders are not skipped. */
private fun findAlraTvDocuments(
    assets: android.content.res.AssetManager,
    directory: String
): List<AlraTvDocument> {
    val found = mutableListOf<AlraTvDocument>()
    fun visit(path: String) {
        val entries = assets.list(path).orEmpty()
        for (entry in entries) {
            val child = "$path/$entry"
            val lower = entry.lowercase()
            when {
                lower.endsWith(".pdf") || lower.endsWith(".docx") -> {
                    found += AlraTvDocument(
                        assetPath = child,
                        title = entry,
                        isPdf = lower.endsWith(".pdf"),
                        renderedPdfAssetPath = if (lower.endsWith(".docx")) {
                            "ALRATV_RENDERED/${child.removePrefix("$directory/").substringBeforeLast('.')}.pdf"
                        } else null
                    )
                }
                else -> visit(child)
            }
        }
    }
    visit(directory)
    return found.distinctBy { it.assetPath }.sortedBy { it.title.lowercase() }
}

@Composable
private fun AlraTvDocxDocument(assetPath: String, textSize: Float) {
    val context = LocalContext.current
    var paragraphs by remember(assetPath) { mutableStateOf<List<AlraTvDocxParagraph>>(emptyList()) }
    var error by remember(assetPath) { mutableStateOf<String?>(null) }
    var loading by remember(assetPath) { mutableStateOf(true) }

    LaunchedEffect(assetPath) {
        loading = true
        error = null
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val target = File(context.cacheDir, "alratv_" + assetPath.hashCode() + ".docx")
                context.assets.open(assetPath).use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                readDocxParagraphs(target)
            }
        }
        result.onSuccess { paragraphs = it }
            .onFailure { error = it.message ?: "DOCX document open nahi ho saka." }
        loading = false
    }

    when {
        loading -> Text("Word document open ho raha hai…",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        error != null -> Text(error!!)
        paragraphs.isEmpty() -> Text("Is DOCX file mein readable text nahi mila.")
        else -> LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(paragraphs) { paragraph ->
                Text(
                    text = paragraph.text,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp),
                    textAlign = paragraph.alignment,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = textSize.sp,
                        textDirection = if (paragraph.isRtl) TextDirection.ContentOrRtl else TextDirection.ContentOrLtr
                    )
                )
            }
        }
    }
}

private fun readDocxParagraphs(file: File): List<AlraTvDocxParagraph> {
    ZipFile(file).use { zip ->
        val entry = zip.getEntry("word/document.xml") ?: error("DOCX ke andar document.xml nahi mili.")
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
            setInput(zip.getInputStream(entry), "UTF-8")
        }
        val paragraphs = mutableListOf<AlraTvDocxParagraph>()
        val current = StringBuilder()
        var insideText = false
        var alignment = TextAlign.Start
        var isRtl = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "p" -> {
                        current.setLength(0)
                        alignment = TextAlign.Start
                        isRtl = false
                    }
                    "jc" -> {
                        val value = parser.getAttributeValue(
                            "http://schemas.openxmlformats.org/wordprocessingml/2006/main", "val"
                        ) ?: (0 until parser.attributeCount).firstNotNullOfOrNull { index ->
                            if (parser.getAttributeName(index) == "val") parser.getAttributeValue(index) else null
                        }
                        alignment = when (value?.lowercase()) {
                            "center" -> TextAlign.Center
                            "right" -> TextAlign.Right
                            "left" -> TextAlign.Left
                            "both", "distribute" -> TextAlign.Justify
                            "end" -> TextAlign.End
                            "start" -> TextAlign.Start
                            else -> alignment
                        }
                    }
                    "bidi" -> isRtl = true
                    "t" -> insideText = true
                    "tab" -> current.append('\t')
                    "br", "cr" -> current.append('\n')
                }
                XmlPullParser.TEXT -> if (insideText) current.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "t" -> insideText = false
                    "p" -> {
                        val line = current.toString().trim()
                        if (line.isNotEmpty()) paragraphs += AlraTvDocxParagraph(line, alignment, isRtl)
                        current.setLength(0)
                    }
                }
            }
            event = parser.next()
        }
        return paragraphs
    }
}

private class AlraTvPdfSession(private val renderer: PdfRenderer) {
    private var closed = false

    @Synchronized
    fun pageCount(): Int {
        check(!closed) { "PDF viewer band ho chuka hai. PDF dobara open karein." }
        return renderer.pageCount
    }

    @Synchronized
    fun renderPage(index: Int, zoom: Float): Bitmap {
        check(!closed) { "PDF viewer band ho chuka hai. PDF dobara open karein." }
        val page = renderer.openPage(index)
        try {
            val sourceWidth = page.width.coerceAtLeast(1)
            val sourceHeight = page.height.coerceAtLeast(1)
            val requestedZoom = zoom.coerceIn(0.7f, 2.5f)
            val dimensionScale = minOf(1400f / sourceWidth, 2200f / sourceHeight, 1f) * requestedZoom
            val pixelScale = kotlin.math.sqrt(3_000_000f / (sourceWidth.toFloat() * sourceHeight))
            val scale = minOf(dimensionScale, pixelScale).coerceAtLeast(0.05f)
            val width = (sourceWidth * scale).toInt().coerceAtLeast(1)
            val height = (sourceHeight * scale).toInt().coerceAtLeast(1)
            return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
                page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            }
        } finally {
            page.close()
        }
    }

    @Synchronized
    fun close() {
        if (!closed) {
            closed = true
            renderer.close()
        }
    }
}

@Composable
private fun AlraTvPdfDocument(
    assetPath: String,
    zoom: Float,
    offsetX: Float,
    offsetY: Float,
    onTransform: (Float, Float, Float) -> Unit
) {
    val context = LocalContext.current
    var session by remember(assetPath) { mutableStateOf<AlraTvPdfSession?>(null) }
    var pageCount by remember(assetPath) { mutableStateOf(0) }
    var error by remember(assetPath) { mutableStateOf<String?>(null) }

    LaunchedEffect(assetPath) {
        session = null
        pageCount = 0
        error = null
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val target = File(context.cacheDir, "alratv_" + assetPath.hashCode() + ".pdf")
                context.assets.open(assetPath).use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                val descriptor = ParcelFileDescriptor.open(target, ParcelFileDescriptor.MODE_READ_ONLY)
                try {
                    AlraTvPdfSession(PdfRenderer(descriptor))
                } catch (failure: Throwable) {
                    descriptor.close()
                    throw failure
                }
            }
        }
        result.onSuccess { opened ->
            session = opened
            try {
                pageCount = withContext(Dispatchers.IO) { opened.pageCount() }
                if (pageCount <= 0) error = "Is PDF mein koi page nahi mila."
            } catch (failure: Exception) {
                opened.close()
                session = null
                error = failure.message ?: "PDF pages read nahi ho sake."
            }
        }.onFailure { failure ->
            error = failure.message ?: "PDF open nahi ho saka."
        }
    }

    // Capture the exact session for this effect. Reading the mutable state
    // inside onDispose can otherwise close the newly opened session when the
    // previous effect is disposed during recomposition.
    val activeSession = session
    DisposableEffect(activeSession) {
        onDispose { activeSession?.close() }
    }

    when {
        error != null -> Text(error!!, color = MaterialTheme.colorScheme.error)
        session == null -> Text("PDF open ho raha hai…",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        else -> {
            Text("$pageCount", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary)
            val currentZoom by androidx.compose.runtime.rememberUpdatedState(zoom)
            val currentOffsetX by androidx.compose.runtime.rememberUpdatedState(offsetX)
            val currentOffsetY by androidx.compose.runtime.rememberUpdatedState(offsetY)
            Box(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, zoomChange, _ ->
                        val oldZoom = currentZoom
                        val newZoom = (oldZoom * zoomChange).coerceIn(0.7f, 4f)
                        val ratio = newZoom / oldZoom
                        val centerX = size.width / 2f
                        val centerY = size.height / 2f
                        val relativeX = centroid.x - centerX
                        val relativeY = centroid.y - centerY
                        val newOffsetX = relativeX + pan.x + (currentOffsetX - relativeX) * ratio
                        val newOffsetY = relativeY + pan.y + (currentOffsetY - relativeY) * ratio
                        onTransform(newZoom, newOffsetX, newOffsetY)
                    }
                }
            ) {
                LazyColumn(
                    Modifier.fillMaxSize().graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                        translationX = offsetX
                        translationY = offsetY
                    },
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(pageCount, key = { it }) { index ->
                        AlraTvPdfPage(session = session!!, pageIndex = index)
                    }
                }
            }
        }
    }
}

@Composable
private fun AlraTvPdfPage(session: AlraTvPdfSession, pageIndex: Int) {
    var pageError by remember(session, pageIndex) { mutableStateOf<String?>(null) }
    val bitmap by produceState<Bitmap?>(initialValue = null, session, pageIndex) {
        value = withContext(Dispatchers.IO) {
            runCatching { session.renderPage(pageIndex, 1f) }
                .onFailure { failure ->
                    pageError = failure.message ?: "Is PDF page ko render nahi kiya ja saka."
                }
                .getOrNull()
        }
    }

    val pageBitmap = bitmap
    when {
        pageBitmap != null -> {
            DisposableEffect(pageBitmap) {
                onDispose { pageBitmap.recycle() }
            }
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).horizontalScroll(rememberScrollState()),
                contentAlignment = androidx.compose.ui.Alignment.TopCenter
            ) {
                Image(bitmap = pageBitmap.asImageBitmap(),
                    contentDescription = "PDF page ${pageIndex + 1}",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.width(maxWidth))
            }
        }
        pageError != null -> Text("Page ${pageIndex + 1}: " + pageError!!,
            color = MaterialTheme.colorScheme.error)
        else -> Text("Page ${pageIndex + 1} load ho raha hai…",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
