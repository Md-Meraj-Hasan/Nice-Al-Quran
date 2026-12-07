package com.meraj.nicealquran

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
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
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private data class AlraTvCategory(val folder: String, val title: String)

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
    var selectedPdf by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (selectedPdf != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("‹  All PDFs", modifier = Modifier.clickable { selectedPdf = null }.padding(8.dp), color = MaterialTheme.colorScheme.primary)
                Text(File(selectedPdf!!).name, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            AlraTvPdfDocument(assetPath = selectedPdf!!)
        } else if (selectedCategory != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("‹  AlraTV", modifier = Modifier.clickable { selectedCategory = null }.padding(8.dp), color = MaterialTheme.colorScheme.primary)
                Text(selectedCategory!!.title, fontWeight = FontWeight.Bold)
            }
            val paths = remember(selectedCategory) {
                context.assets.list("ALRATV")
                    .orEmpty()
                    .filter { it.endsWith(".pdf", ignoreCase = true) }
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
                    .map { "ALRATV/$it" }
            }
            if (paths.isEmpty()) {
                Text("Is folder mein abhi PDF nahi hai. GitHub par is category ke folder mein PDF upload karein.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Upload PDFs to: app/src/main/assets/ALRATV/", style = MaterialTheme.typography.bodySmall)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(paths) { path ->
                        Card(Modifier.fillMaxWidth().clickable { selectedPdf = path }) {
                            Text("▤  ${File(path).nameWithoutExtension}", Modifier.padding(16.dp), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        } else {
            Text("ALRATV • PDF LIBRARY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text("AlraTV", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Islamic books and collections • Offline PDF reading", color = MaterialTheme.colorScheme.onSurfaceVariant)
            categories.forEach { category ->
                Card(Modifier.fillMaxWidth().clickable { selectedCategory = category }) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(category.title, fontWeight = FontWeight.Bold)
                        Text("Open PDF collection  ›", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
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
                val target = File(context.cacheDir, "alratv_${assetPath.hashCode()}.pdf")
                context.assets.open(assetPath).use { input -> target.outputStream().use { output -> input.copyTo(output) } }
                val descriptor = ParcelFileDescriptor.open(target, ParcelFileDescriptor.MODE_READ_ONLY)
                PdfRenderer(descriptor)
            }
        }
        result.onSuccess { renderer = it }.onFailure { error = it.message ?: "PDF open nahi ho saka." }
    }
    DisposableEffect(renderer) {
        onDispose { renderer?.close() }
    }

    when {
        error != null -> Text(error!!)
        renderer == null -> Text("PDF open ho raha hai…", color = MaterialTheme.colorScheme.onSurfaceVariant)
        else -> {
            Text("${renderer!!.pageCount} pages", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(renderer!!.pageCount) { index ->
                    AlraTvPdfPage(renderer = renderer!!, pageIndex = index)
                }
            }
        }
    }
}

@Composable
private fun AlraTvPdfPage(renderer: PdfRenderer, pageIndex: Int) {
    val bitmap by produceState<Bitmap?>(initialValue = null, renderer, pageIndex) {
        value = withContext(Dispatchers.IO) {
            synchronized(renderer) {
                val page = renderer.openPage(pageIndex)
                try {
                    val width = 1200
                    val height = (width.toFloat() * page.height / page.width).toInt().coerceAtLeast(1)
                    Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
                        page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    }
                } finally {
                    page.close()
                }
            }
        }
    }
    bitmap?.let { Image(bitmap = it.asImageBitmap(), contentDescription = "PDF page ${pageIndex + 1}", modifier = Modifier.fillMaxWidth()) }
}
