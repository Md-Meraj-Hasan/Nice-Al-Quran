package com.meraj.nicealquran

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) { QuranHome() }
            }
        }
    }
}

private enum class ReadingMode(val label: String) {
    SURAH("Surah-wise"), AYAH("Ayah-wise"), PARA("Para-wise")
}
private enum class ArabicScript(val label: String) {
    UTHMANI("Uthmani"), INDO_PAK("IndoPak")
}
private enum class TranslationLanguage(val label: String) {
    HINDI("Hindi"), URDU("Urdu"), ENGLISH("English")
}

@Composable
private fun QuranHome() {
    var mode by remember { mutableStateOf(ReadingMode.SURAH) }
    var script by remember { mutableStateOf(ArabicScript.UTHMANI) }
    var translationVisible by remember { mutableStateOf(true) }
    var language by remember { mutableStateOf(TranslationLanguage.HINDI) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Nice Al-Qur'an", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Read • Listen • Understand", style = MaterialTheme.typography.bodyMedium)

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Start reading", style = MaterialTheme.typography.titleLarge)
                Text("Choose how you want to navigate the Qur'an.")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReadingMode.entries.forEach { item ->
                        if (mode == item) Button(onClick = { mode = item }) { Text(item.label) }
                        else OutlinedButton(onClick = { mode = item }) { Text(item.label) }
                    }
                }
                Text(when (mode) {
                    ReadingMode.SURAH -> "Choose from all 114 Surahs."
                    ReadingMode.AYAH -> "Choose a Surah and an exact Ayah number."
                    ReadingMode.PARA -> "Choose from all 30 Paras (Juz)."
                })
                OutlinedButton(onClick = { }) {
                    Text(when (mode) {
                        ReadingMode.SURAH -> "Select Surah"
                        ReadingMode.AYAH -> "Select Surah and Ayah"
                        ReadingMode.PARA -> "Select Para"
                    })
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Reading preferences", style = MaterialTheme.typography.titleLarge)
                Text("Arabic script")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ArabicScript.entries.forEach { item ->
                        if (script == item) Button(onClick = { script = item }) { Text(item.label) }
                        else OutlinedButton(onClick = { script = item }) { Text(item.label) }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Show translation", fontWeight = FontWeight.SemiBold)
                        Text("Hide it to read Arabic only.", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = translationVisible, onCheckedChange = { translationVisible = it })
                }
                if (translationVisible) {
                    Text("Translation language")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TranslationLanguage.entries.forEach { item ->
                            if (language == item) Button(onClick = { language = item }) { Text(item.label) }
                            else OutlinedButton(onClick = { language = item }) { Text(item.label) }
                        }
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Offline by design", style = MaterialTheme.typography.titleLarge)
                Text("Arabic Qur'an text and translations will be bundled in the app. No sync or content download will be needed for reading.")
                Text("Recitation audio is optional: download a Qari's voice when you want it, then play the saved audio locally.")
            }
        }
        Spacer(Modifier.padding(bottom = 8.dp))
        Text("Content verification is required before a public release.", style = MaterialTheme.typography.labelSmall)
    }
}
