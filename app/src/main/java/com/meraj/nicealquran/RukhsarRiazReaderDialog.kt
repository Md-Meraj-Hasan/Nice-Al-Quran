package com.meraj.nicealquran

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RukhsarRiazReaderDialog(
    isUrdu: Boolean,
    isDark: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("rukhsar_riaz_reader", android.content.Context.MODE_PRIVATE) }
    var repository by remember { mutableStateOf<RukhsarRiazRepository?>(null) }
    var kalaam by remember { mutableStateOf<List<RukhsarKalaam>>(emptyList()) }
    var couplets by remember { mutableStateOf<List<RukhsarCouplet>>(emptyList()) }
    var selected by remember { mutableStateOf<RukhsarKalaam?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var searchVisible by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var textSettings by remember { mutableStateOf(false) }
    var showBookmarks by remember { mutableStateOf(false) }
    var textSize by remember { mutableFloatStateOf(prefs.getFloat("text_size", if (isUrdu) 25f else 19f).coerceIn(14f, 44f)) }
    var bookmarkIds by remember { mutableStateOf(prefs.getStringSet("bookmarks", emptySet())?.toSet() ?: emptySet()) }
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) {
        loading = true
        try {
            val repo = withContext(Dispatchers.IO) { RukhsarRiazRepository(context) }
            repository = repo
            kalaam = withContext(Dispatchers.IO) { repo.loadKalaam() }
            if (kalaam.size != 39) error = "Database mein 39 kalaam expected the; ${kalaam.size} mile."
        } catch (e: Exception) {
            error = e.message ?: "Rukhsar-e-Riaz database load nahi ho saka."
        } finally { loading = false }
    }
    LaunchedEffect(selected?.id, repository) {
        val item = selected ?: return@LaunchedEffect
        val repo = repository ?: return@LaunchedEffect
        try {
            couplets = emptyList()
            couplets = withContext(Dispatchers.IO) { repo.loadAshaar(item.id) }
            if (couplets.isEmpty()) error = "Is kalaam ka text database mein nahi mila." else error = null
        } catch (e: Exception) {
            couplets = emptyList()
            error = e.message ?: "Kalaam load nahi ho saka."
        }
    }

    BackHandler(enabled = true) {
        when {
            showBookmarks -> showBookmarks = false
            selected != null -> { selected = null; couplets = emptyList(); error = null }
            else -> onDismiss()
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            if (showBookmarks) showBookmarks = false
                            else if (selected != null) { selected = null; couplets = emptyList(); error = null }
                            else onDismiss()
                        }) { Text("‹ Back") }
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(selected?.let { if (isUrdu) it.urduTitle.ifBlank { "عنوان دستیاب نہیں" } else it.romanTitle }
                            ?: "Rukhsar-e-Riaz", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center)
                        Text(if (isUrdu) "Urdu Lipi • Offline" else "Hinglish • Offline",
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(1.dp))
                }
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("TOOLS", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { searchVisible = !searchVisible; search = "" }) {
                            Text("⌕  Search")
                        }
                        TextButton(onClick = {
                            if (selected != null) {
                                val key = selected!!.id.toString()
                                bookmarkIds = if (key in bookmarkIds) bookmarkIds - key else bookmarkIds + key
                                prefs.edit().putStringSet("bookmarks", bookmarkIds).apply()
                            } else showBookmarks = !showBookmarks
                        }) {
                            Text(if ((selected?.id?.toString() ?: "") in bookmarkIds) "♥  Saved" else "♡  Saved")
                        }
                        TextButton(onClick = { onDarkModeChange(!isDark) }) {
                            Text(if (isDark) "☀  Day" else "☾  Night")
                        }
                        TextButton(onClick = { textSettings = !textSettings }) { Text("Aa  Size") }
                    }
                }
                if (searchVisible) {
                    BasicTextField(
                        value = search, onValueChange = { search = it },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        singleLine = true,
                        decorationBox = { inner ->
                            Box(Modifier.fillMaxWidth().padding(10.dp)) {
                                if (search.isBlank()) Text("Search kalaam…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                inner()
                            }
                        }
                    )
                }
                if (textSettings) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Text size • ${textSize.toInt()} sp", style = MaterialTheme.typography.labelMedium)
                        Row {
                            TextButton(onClick = { textSize = (textSize - 1f).coerceAtLeast(14f); prefs.edit().putFloat("text_size", textSize).apply() }) { Text("A−") }
                            TextButton(onClick = { textSize = (textSize + 1f).coerceAtMost(44f); prefs.edit().putFloat("text_size", textSize).apply() }) { Text("A+") }
                        }
                    }
                    Slider(value = textSize, onValueChange = {
                        textSize = it
                        prefs.edit().putFloat("text_size", it).apply()
                    }, valueRange = 14f..44f, modifier = Modifier.padding(horizontal = 16.dp))
                }
                Spacer(Modifier.height(4.dp))
                when {
                    loading -> Text("Loading offline Rukhsar-e-Riaz…", Modifier.padding(20.dp))
                    error != null && selected == null -> Text(error!!, Modifier.padding(20.dp))
                    selected == null -> {
                        val visible = kalaam.filter {
                            val q = search.trim()
                            q.isEmpty() || it.romanTitle.contains(q, true) || it.urduTitle.contains(q)
                        }.filter { !showBookmarks || it.id.toString() in bookmarkIds }
                        if (showBookmarks && visible.isEmpty()) Text("Abhi koi bookmarked kalaam nahi hai.", Modifier.padding(20.dp))
                        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), state = listState,
                            verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            items(visible, key = { it.id }) { item ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth().combinedClickable(
                                        onClick = { selected = item; couplets = emptyList(); error = null },
                                        onLongClick = {
                                            val key = item.id.toString()
                                            bookmarkIds = if (key in bookmarkIds) bookmarkIds - key else bookmarkIds + key
                                            prefs.edit().putStringSet("bookmarks", bookmarkIds).apply()
                                        }
                                    ),
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = MaterialTheme.shapes.medium,
                                    tonalElevation = 1.dp
                                ) {
                                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(if (isUrdu) item.urduTitle.ifBlank { "عنوان دستیاب نہیں" } else item.romanTitle,
                                            fontSize = if (isUrdu) textSize.sp else (textSize - 2).sp,
                                            textAlign = if (isUrdu) TextAlign.End else TextAlign.Start,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                textDirection = if (isUrdu) TextDirection.Rtl else TextDirection.ContentOrLtr
                                            ))
                                        Text(item.formType, style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        if (error != null) Text(error!!, Modifier.padding(20.dp))
                        else LazyColumn(Modifier.fillMaxSize().padding(horizontal = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(couplets, key = { "${selected!!.id}-${it.number}-${it.romanText.hashCode()}" }) { verse ->
                                Column(Modifier.fillMaxWidth().padding(vertical = 7.dp).combinedClickable(
                                    onClick = {},
                                    onLongClick = {
                                        val key = selected!!.id.toString()
                                        bookmarkIds = bookmarkIds + key
                                        prefs.edit().putStringSet("bookmarks", bookmarkIds).apply()
                                    }
                                ), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(verse.number.toString(), style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary)
                                    Text(if (isUrdu) verse.urduText.ifBlank { "اردو متن دستیاب نہیں" } else verse.romanText,
                                        modifier = Modifier.fillMaxWidth(),
                                        fontSize = textSize.sp,
                                        lineHeight = (textSize * 1.75f).sp,
                                        textAlign = if (isUrdu) TextAlign.End else TextAlign.Start,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            textDirection = if (isUrdu) TextDirection.Rtl else TextDirection.ContentOrLtr
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
