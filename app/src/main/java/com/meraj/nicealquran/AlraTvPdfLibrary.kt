package com.meraj.nicealquran

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Xml
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.util.zip.ZipFile

private data class AlraTvCategory(val folder: String, val title: String)
private data class AlraTvDocument(val assetPath: String, val title: String, val isPdf: Boolean)

@Composable
internal fun AlraTvPdfLibrary() {
    val context = LocalContext.current
    val categories = remember {
        listOf(
            AlraTvCategory("dua-e-saifi", "Dua-e-Saifi"),
            AlraTvCategory("qaseeda", "Qaseeda"),
            AlraTvCategory("deen-e-ilahi", "Deen-e-Ilahi"),
            AlraTvCategory("other", "Other Islamic Books")
        )
    }
    var selectedCategory by remember { mutableStateOf<AlraTvCategory?>(null) }
    var selectedDocument by remember { mutableStateOf<AlraTvDocument?>(null) }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (selectedDocument != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("‹  All documents", modifier = Modifier.clickable { selectedDocument = null }.padding(8.dp), color = MaterialTheme.colorScheme.primary)
                Text(selectedDocument!!.title, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            if (selectedDocument!!.isPdf) AlraTvPdfDocument(assetPath = selectedDocument!!.assetPath)
            else AlraTvDocxDocument(assetPath = selectedDocument!!.assetPath)
        } else if (selectedCategory != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("‹  AlraTV", modifier = Modifier.clickable { selectedCategory = null }.padding(8.dp), color = MaterialTheme.colorScheme.primary)
                Text(selectedCategory!!.title, fontWeight = FontWeight.Bold)
            }
            val documents = remember(selectedCategory) {
                context.assets.list("ALRATV").orEmpty()
                    .filter { it.endsWith(".pdf", true) || it.endsWith(".docx", true) }
                    .filter { fileName ->
                        val name = fileName.lowercase()
                        when (selectedCategory!!.folder) {
                            "dua-e-saifi" -> name.contains("dua") || name.contains("saifi")
                            "qaseeda" -> name.contains("qaseeda") || name.contains("qasida")
                            "deen-e-ilahi" -> name.contains("deen") || name.contains("ilahi")
                            else -> !(name.contains("dua") || name.contains("saifi") || name.contains("qaseeda") || name.contains("qasida") || name.contains("deen") || name.contains("ilahi"))
                        }
                    }
                    .sortedBy { it.lowercase() }
                    .map { name -> AlraTvDocument("ALRATV/" + name, File(name).nameWithoutExtension, name.endsWith(".pdf", true)) }
            }
            if (documents.isEmpty()) {
                Text("Is category mein abhi PDF ya DOCX file nahi hai.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Upload location: app/src/main/assets/ALRATV/", style = MaterialTheme.typography.bodySmall)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(documents) { document ->
                        Card(Modifier.fillMaxWidth().clickable { selectedDocument = document }) {
                            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(document.title, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                                Text(if (document.isPdf) "PDF" else "DOCX", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
            Text("ALRATV • BOOK LIBRARY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text("AlraTV", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Islamic books • Offline PDF and Word reading", color = MaterialTheme.colorScheme.onSurfaceVariant)
            categories.forEach { category ->
                Card(Modifier.fillMaxWidth().clickable { selectedCategory = category }) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(category.title, fontWeight = FontWeight.Bold)
                        Text("Open document collection  ›", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun AlraTvDocxDocument(assetPath: String) {
    val context = LocalContext.current
    var paragraphs by remember(assetPath) { mutableStateOf<List<String>>(emptyList()) }
    var error by remember(assetPath) { mutableStateOf<String?>(null) }
    var loading by remember(assetPath) { mutableStateOf(true) }

    LaunchedEffect(assetPath) {
        loading = true
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val target = File(context.cacheDir, "alratv_" + assetPath.hashCode() + ".docx")
                context.assets.open(assetPath).use { input -> target.outputStream().use { output -> input.copyTo(output) } }
                readDocxParagraphs(target)
            }
        }
        result.onSuccess { paragraphs = it }.onFailure { error = it.message ?: "DOCX document open nahi ho saka." }
        loading = false
    }

    when {
        loading -> Text("Word document open ho raha hai…", color = MaterialTheme.colorScheme.onSurfaceVariant)
        error != null -> Text(error!!)
        paragraphs.isEmpty() -> Text("Is DOCX file mein readable text nahi mila.")
        else -> LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(paragraphs) { paragraph ->
                Text(
                    text = paragraph,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.ContentOrRtl)
                )
            }
        }
    }
}

private fun readDocxParagraphs(file: File): List<String> {
    ZipFile(file).use { zip ->
        val entry = zip.getEntry("word/document.xml") ?: error("DOCX ke andar document.xml nahi mili.")
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
            setInput(zip.getInputStream(entry), "UTF-8")
        }
        val paragraphs = mutableListOf<String>()
        val current = StringBuilder()
        var insideText = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "p" -> current.setLength(0)
                    "t" -> insideText = true
                    "tab" -> current.append('\t')
                    "br", "cr" -> current.append('\n')
                }
                XmlPullParser.TEXT -> if (insideText) current.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "t" -> insideText = false
                    "p" -> {
                        val line = current.toString().trim()
                        if (line.isNotEmpty()) paragraphs += line
                        current.setLength(0)
                    }
                }
            }
            event = parser.next()
        }
        return paragraphs
    }
}

@Composable
private fun AlraTvPdfDocument(assetPath: String) {
    val context = LocalContext.current
    var renderer by remember(assetPath) { mutableStateOf<PdfRenderer?>(null) }
    var error by remember(assetPath) { mutableStateOf<String?>(null) }

    LaunchedEffect(assetPath) {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val target = File(context.cacheDir, "alratv_" + assetPath.hashCode() + ".pdf")
                context.assets.open(assetPath).use { input -> target.outputStream().use { output -> input.copyTo(output) } }
                val descriptor = ParcelFileDescriptor.open(target, ParcelFileDescriptor.MODE_READ_ONLY)
                PdfRenderer(descriptor)
            }
        }
        result.onSuccess { renderer = it }.onFailure { error = it.message ?: "PDF open nahi ho saka." }
    }
    DisposableEffect(renderer) { onDispose { renderer?.close() } }

    when {
        error != null -> Text(error!!)
        renderer == null -> Text("PDF open ho raha hai…", color = MaterialTheme.colorScheme.onSurfaceVariant)
        else -> {
            Text(renderer!!.pageCount.toString() + " pages", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(renderer!!.pageCount) { index -> AlraTvPdfPage(renderer = renderer!!, pageIndex = index) }
            }
        }
    }
}

@Composable
private fun AlraTvPdfPage(renderer: PdfRenderer, pageIndex: Int) {
    var pageError by remember(renderer, pageIndex) { mutableStateOf<String?>(null) }
    val bitmap by produceState<Bitmap?>(initialValue = null, renderer, pageIndex) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                synchronized(renderer) {
                    val page = renderer.openPage(pageIndex)
                    try {
                        // Bound each page bitmap to avoid exhausting memory on long/high-resolution PDFs.
                        val sourceWidth = page.width.coerceAtLeast(1)
                        val sourceHeight = page.height.coerceAtLeast(1)
                        val maxDimensionScale = minOf(1000f / sourceWidth, 1600f / sourceHeight, 1f)
                        val maxPixelScale = kotlin.math.sqrt(1_200_000f / (sourceWidth.toFloat() * sourceHeight))
                        val scale = minOf(maxDimensionScale, maxPixelScale).coerceAtLeast(0.05f)
                        val width = (sourceWidth * scale).toInt().coerceAtLeast(1)
                        val height = (sourceHeight * scale).toInt().coerceAtLeast(1)
                        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { pageBitmap ->
                            page.render(pageBitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        }
                    } finally {
                        page.close()
                    }
                }
            }.onFailure { throwable ->
                pageError = throwable.message ?: "Is PDF page ko render nahi kiya ja saka."
            }.getOrNull()
        }
    }
    when {
        bitmap != null -> {
            DisposableEffect(bitmap) {
                onDispose { bitmap?.recycle() }
            }
            Image(bitmap = bitmap!!.asImageBitmap(), contentDescription = "PDF page " + (pageIndex + 1), modifier = Modifier.fillMaxWidth())
        }
        pageError != null -> Text("Page " + (pageIndex + 1) + ": " + pageError!!, color = MaterialTheme.colorScheme.error)
        else -> Text("Page " + (pageIndex + 1) + " load ho raha hai…", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
