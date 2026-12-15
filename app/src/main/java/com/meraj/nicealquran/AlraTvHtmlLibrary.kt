package com.meraj.nicealquran

import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class AlraTvCategory(val key: String, val title: String)
private data class AlraTvHtmlDocument(val assetPath: String, val title: String)

@Composable
internal fun AlraTvHtmlLibrary(
    isDark: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val categories = remember {
        listOf(
            AlraTvCategory("all", "All HTML"),
            AlraTvCategory("dua-e-saifi", "Dua-e-Saifi"),
            AlraTvCategory("qaseeda", "Qaseeda"),
            AlraTvCategory("deen-e-ilahi", "Deen-e-Ilahi"),
            AlraTvCategory("other", "Other Islamic Books")
        )
    }
    var selectedCategory by remember { mutableStateOf<AlraTvCategory?>(null) }
    var selectedDocument by remember { mutableStateOf<AlraTvHtmlDocument?>(null) }
    var allDocuments by remember { mutableStateOf<List<AlraTvHtmlDocument>>(emptyList()) }
    var scanError by remember { mutableStateOf<String?>(null) }
    var scanning by remember { mutableStateOf(true) }
    var showTextTools by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var searchText by remember { mutableStateOf("") }
    var htmlWebView by remember { mutableStateOf<WebView?>(null) }
    var documentTextSize by remember { mutableFloatStateOf(20f) }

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
            runCatching { findAlraTvHtmlDocuments(context.assets, "ALRATV") }
        }
        result.onSuccess { allDocuments = it }
            .onFailure { scanError = it.message ?: "ALRATV folder scan nahi ho saka." }
        scanning = false
    }

    if (selectedDocument != null) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text("‹", modifier = Modifier.clickable {
                    selectedDocument = null
                    htmlWebView = null
                }.padding(10.dp), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text(selectedDocument!!.title, modifier = Modifier.weight(1f),
                    fontWeight = FontWeight.SemiBold, maxLines = 1)
                IconButton(onClick = { showSearch = !showSearch; searchText = "" }) {
                    Text("⌕", color = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { onDarkModeChange(!isDark) }) {
                    Text(if (isDark) "☀" else "☾", color = MaterialTheme.colorScheme.primary)
                }
                Box {
                    IconButton(onClick = { showTextTools = !showTextTools }) {
                        Text("Aa", color = MaterialTheme.colorScheme.primary)
                    }
                    DropdownMenu(expanded = showTextTools, onDismissRequest = { showTextTools = false }) {
                        Row(
                            Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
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
            if (showSearch) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    OutlinedTextField(value = searchText, onValueChange = { searchText = it },
                        modifier = Modifier.weight(1f), singleLine = true,
                        placeholder = { Text("Document mein search karein") })
                    TextButton(onClick = { if (searchText.isNotBlank()) htmlWebView?.findAllAsync(searchText) }) { Text("Find") }
                    TextButton(onClick = { htmlWebView?.findNext(false) }) { Text("↓") }
                    TextButton(onClick = { htmlWebView?.findNext(true) }) { Text("↑") }
                    TextButton(onClick = { htmlWebView?.clearMatches(); searchText = "" }) { Text("×") }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                AlraTvHtmlDocumentView(
                    assetPath = selectedDocument!!.assetPath,
                    textSize = documentTextSize,
                    isDark = isDark,
                    onWebViewReady = { htmlWebView = it }
                )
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
                    scanning -> Text("HTML files scan ho rahi hain…")
                    scanError != null -> Text(scanError!!, color = MaterialTheme.colorScheme.error)
                    documents.isEmpty() -> Text("Is category mein abhi HTML file nahi mili.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else -> {
                        Text("${documents.size} HTML files", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary)
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(documents, key = { it.assetPath }) { document ->
                                Card(Modifier.fillMaxWidth().clickable {
                                    selectedDocument = document
                                    showSearch = false
                                    showTextTools = false
                                    searchText = ""
                                }) {
                                    Row(Modifier.fillMaxWidth().padding(16.dp)) {
                                        Text(document.title, modifier = Modifier.weight(1f),
                                            fontWeight = FontWeight.SemiBold)
                                        Text("HTML", color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Text("ALRATV • HTML LIBRARY", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary)
                Text("AlraTV", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Islamic books • Offline HTML reading",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (scanning) Text("HTML files scan ho rahi hain…")
                else if (scanError != null) Text(scanError!!, color = MaterialTheme.colorScheme.error)
                else Text("${allDocuments.size} HTML files",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                categories.forEach { category ->
                    Card(Modifier.fillMaxWidth().clickable { selectedCategory = category }) {
                        Column(Modifier.fillMaxWidth().padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(category.title, fontWeight = FontWeight.Bold)
                            Text("Open HTML collection  ›", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

private fun findAlraTvHtmlDocuments(
    assets: android.content.res.AssetManager,
    directory: String
): List<AlraTvHtmlDocument> {
    val found = mutableListOf<AlraTvHtmlDocument>()
    fun visit(path: String) {
        for (entry in assets.list(path).orEmpty()) {
            val child = "$path/$entry"
            when {
                entry.endsWith(".html", ignoreCase = true) || entry.endsWith(".htm", ignoreCase = true) ->
                    found += AlraTvHtmlDocument(assetPath = child, title = entry)
                else -> visit(child)
            }
        }
    }
    visit(directory)
    return found.distinctBy { it.assetPath }.sortedBy { it.title.lowercase() }
}

@Composable
private fun AlraTvHtmlDocumentView(
    assetPath: String,
    textSize: Float,
    isDark: Boolean,
    onWebViewReady: (WebView) -> Unit
) {
    if (assetPath.isBlank()) {
        Text("HTML document ka asset APK mein nahi mila. Naya build install karein.",
            color = MaterialTheme.colorScheme.error)
        return
    }
    AndroidView(
        modifier = Modifier.fillMaxSize().clipToBounds(),
        factory = { viewContext ->
            WebView(viewContext).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = true
                settings.allowContentAccess = false
                settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = false
                settings.builtInZoomControls = true
                settings.displayZoomControls = false
                settings.setSupportZoom(true)
                settings.textZoom = (textSize / 20f * 100f).toInt().coerceIn(70, 180)
                isHorizontalScrollBarEnabled = false
                isVerticalScrollBarEnabled = true
                overScrollMode = android.view.View.OVER_SCROLL_NEVER
                setBackgroundColor(if (isDark) android.graphics.Color.rgb(18, 18, 18) else android.graphics.Color.WHITE)
                onWebViewReady(this)
                loadUrl("file:///android_asset/$assetPath")
            }
        },
        update = { webView ->
            webView.settings.textZoom = (textSize / 20f * 100f).toInt().coerceIn(70, 180)
            webView.setBackgroundColor(if (isDark) android.graphics.Color.rgb(18, 18, 18) else android.graphics.Color.WHITE)
            val bg = if (isDark) "#121212" else "transparent"
            val fg = if (isDark) "#F2F2F2" else "inherit"
            webView.evaluateJavascript(
                "(function(){var id='nice-alratv-theme';var old=document.getElementById(id);if(old)old.remove();var s=document.createElement('style');s.id=id;s.textContent='html,body{background-color:${bg} !important;color:${fg} !important;} body *{color:inherit;}';document.head.appendChild(s);})();",
                null
            )
        }
    )
}
