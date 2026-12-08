package com.meraj.nicealquran

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private data class RukhsarCouplet(
    val kalaamTitle: String,
    val coupletNumber: Int,
    val roman: String,
    val urdu: String
)

private class RukhsarEReaderRepository(context: Context) {
    private val file = File(context.filesDir, "rukhsar_e_riaz.sqlite").also { target ->
        if (!target.exists() || target.length() == 0L) {
            val temp = File(context.filesDir, "rukhsar_e_riaz.sqlite.new")
            if (temp.exists()) temp.delete()
            context.assets.open("rukhsar_e_riaz/rukhsar_e_riaz.db").use { input ->
                temp.outputStream().use { output -> input.copyTo(output) }
            }
            val check = SQLiteDatabase.openDatabase(temp.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            val valid = try {
                listOf("books", "kalaam", "ashaar").all { table ->
                    check.rawQuery("SELECT 1 FROM sqlite_master WHERE type='table' AND name=?", arrayOf(table)).use {
                        it.moveToFirst()
                    }
                } && check.rawQuery("PRAGMA integrity_check", null).use {
                    it.moveToFirst() && it.getString(0) == "ok"
                }
            } finally { check.close() }
            if (!valid) {
                temp.delete()
                throw IllegalStateException("Rukhsar-e-Riaz database validation failed")
            }
            if (!temp.renameTo(target)) {
                temp.delete()
                throw IllegalStateException("Unable to install Rukhsar-e-Riaz database")
            }
        }
    }

    fun load(search: String): List<RukhsarCouplet> {
        val db = SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        try {
            val pattern = "%${search.trim()}%"
            val sql = """
                SELECT k.title_roman, a.couplet_number,
                       COALESCE(a.roman_urdu, ''), COALESCE(a.urdu_script, '')
                FROM ashaar a
                INNER JOIN kalaam k ON k.kalaam_id = a.kalaam_id
                INNER JOIN books b ON b.book_id = k.book_id
                WHERE b.book_id = 1
                  AND (? = '' OR k.title_roman LIKE ? OR k.title_urdu LIKE ?
                       OR a.roman_urdu LIKE ? OR a.urdu_script LIKE ?)
                ORDER BY k.kalaam_id, a.couplet_number
            """.trimIndent()
            db.rawQuery(sql, arrayOf(search, pattern, pattern, pattern, pattern)).use { cursor ->
                val result = ArrayList<RukhsarCouplet>(cursor.count)
                while (cursor.moveToNext()) result += RukhsarCouplet(
                    cursor.getString(0) ?: "",
                    cursor.getInt(1),
                    cursor.getString(2) ?: "",
                    cursor.getString(3) ?: ""
                )
                return result
            }
        } finally { db.close() }
    }
}

@Composable
internal fun RukhsarEReaderDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var couplets by remember { mutableStateOf<List<RukhsarCouplet>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }
    var displayMode by remember { mutableStateOf("Both") }
    var fontSize by remember { mutableIntStateOf(22) }

    LaunchedEffect(search) {
        loading = true
        error = null
        try {
            couplets = withContext(Dispatchers.IO) { RukhsarEReaderRepository(context).load(search) }
            if (couplets.isEmpty()) error = if (search.isBlank())
                "Database mein abhi koi Kalaam/Ashaar record nahi mila."
            else "Is search ke liye koi result nahi mila."
        } catch (e: Exception) {
            couplets = emptyList()
            error = "Rukhsar-e-Riaz database load nahi hua: ${e.message ?: "unknown error"}"
        } finally { loading = false }
    }

    BackHandler { onDismiss() }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Rukhsar-e-Riaz", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Urdu • Roman Urdu reading", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = onDismiss) { Text("Close") }
                }
                Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("READING TOOLS", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = search, onValueChange = { search = it },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            label = { Text("Search Kalaam / Ashaar") }
                        )
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Urdu", "Roman", "Both").forEach { option ->
                                if (displayMode == option) Button(onClick = { displayMode = option },
                                    modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) {
                                    Text(option)
                                } else OutlinedButton(onClick = { displayMode = option },
                                    modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) {
                                    Text(option)
                                }
                            }
                            TextButton(onClick = { fontSize = (fontSize - 1).coerceAtLeast(16) }) { Text("A−") }
                            TextButton(onClick = { fontSize = (fontSize + 1).coerceAtMost(34) }) { Text("A+") }
                        }
                    }
                }
                when {
                    loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    error != null -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(error!!, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                    }
                    else -> LazyColumn(
                        Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(couplets) { item ->
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(item.kalaamTitle, style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    Text("شعر ${item.coupletNumber}", style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                                    if (displayMode != "Roman" && item.urdu.isNotBlank()) {
                                        Text(item.urdu, Modifier.fillMaxWidth(), fontSize = fontSize.sp,
                                            lineHeight = (fontSize * 1.75).sp, textAlign = TextAlign.End)
                                    }
                                    if (displayMode != "Urdu" && item.roman.isNotBlank()) {
                                        Text(item.roman, Modifier.fillMaxWidth(), fontSize = fontSize.sp,
                                            lineHeight = (fontSize * 1.5).sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
