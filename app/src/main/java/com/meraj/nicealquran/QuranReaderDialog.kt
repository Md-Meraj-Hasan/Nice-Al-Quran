package com.meraj.nicealquran

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun QuranReaderDialog(
    title: String,
    surahNumber: Int?,
    paraNumber: Int?,
    selectedAyah: Int?,
    language: String,
    translationVisible: Boolean,
    descriptionVisible: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var ayat by remember { mutableStateOf<List<QuranAyah>>(emptyList()) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(surahNumber, paraNumber, selectedAyah, language) {
        loading = true
        loadError = null
        try {
            val result = withContext(Dispatchers.IO) {
                val repository = QuranContentRepository(context)
                when {
                    surahNumber != null -> repository.loadSurah(surahNumber, language, selectedAyah)
                    paraNumber != null -> repository.loadPara(paraNumber, language)
                    else -> emptyList()
                }
            }
            ayat = result
            if (result.isEmpty()) loadError = "No verified ayat were found for this selection."
        } catch (error: Exception) {
            ayat = emptyList()
            loadError = "Offline Quran data is not available in this build yet. Please install the build after content verification."
        } finally {
            loading = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Arabic script: Uthmani", fontWeight = FontWeight.SemiBold)
                if (loading) {
                    Text("Loading offline ayat…")
                } else if (loadError != null) {
                    Text(loadError!!)
                } else {
                    ayat.forEach { item ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "${item.surah}:${item.ayah}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                item.arabic,
                                modifier = Modifier.fillMaxWidth(),
                                style = MaterialTheme.typography.headlineSmall,
                                textAlign = TextAlign.End
                            )
                            if (translationVisible) {
                                Text(item.translation, style = MaterialTheme.typography.bodyLarge)
                                if (descriptionVisible && item.footnotes.isNotBlank()) {
                                    Text(item.footnotes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                Text(
                    "Arabic text: Uthmanic Hafs • King Fahd Glorious Quran Printing Complex (KFGQPC) / QuranEnc.com",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    when (language) {
                        "hi" -> "Hindi translation: Azizul Haq Al-Omari • Version 1.1.5 • QuranEnc.com"
                        "ur" -> "Urdu translation: Muhammad Junagarhi • Version 1.1.3 • QuranEnc.com"
                        else -> "English translation: Rowwad Translation Center • Version 1.0.21 • QuranEnc.com"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Vertical scrolling only • Offline reading",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close reader") }
        }
    )
}
