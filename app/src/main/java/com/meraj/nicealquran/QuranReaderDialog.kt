package com.meraj.nicealquran

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun QuranReaderDialog(
    title: String,
    surahNumber: Int?,
    paraNumber: Int?,
    selectedAyah: Int?,
    language: String,
    translationVisible: Boolean,
    descriptionVisible: Boolean,
    isDark: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var ayat by remember { mutableStateOf<List<QuranAyah>>(emptyList()) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var showTranslation by remember { mutableStateOf(translationVisible) }
    var selectedDescription by remember { mutableStateOf<QuranAyah?>(null) }
    var showAllTranslations by remember { mutableStateOf(false) }
    var allTranslations by remember { mutableStateOf<List<QuranTranslation>>(emptyList()) }
    var allTranslationsLoading by remember { mutableStateOf(false) }
    var allTranslationsError by remember { mutableStateOf<String?>(null) }
    var allTranslationsAyah by remember { mutableStateOf<QuranAyah?>(null) }
    val readerPrefs = remember(context) {
        context.getSharedPreferences("quran_preferences", android.content.Context.MODE_PRIVATE)
    }
    var arabicSize by remember {
        mutableFloatStateOf(readerPrefs.getFloat("arabic_text_size", 30f).coerceIn(20f, 52f))
    }
    var translationSize by remember {
        mutableFloatStateOf(readerPrefs.getFloat("translation_text_size", 18f).coerceIn(12f, 32f))
    }
    var showTextSettings by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val favouriteKeys = remember { mutableStateListOf<String>().apply { addAll(QuranBookmarkStore.all(context).map { it.key }) } }
    var arabicTextLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val ayahMarkerColor = MaterialTheme.colorScheme.primary
    val ayahInlineContent = remember(ayat, ayahMarkerColor) {
        ayat.associate { item ->
            "ayah_${item.surah}_${item.ayah}" to InlineTextContent(
                placeholder = Placeholder(
                    width = 1.75.em,
                    height = 1.75.em,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.Center
                )
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .border(1.dp, ayahMarkerColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        item.ayah.toString(),
                        fontSize = 10.sp,
                        color = ayahMarkerColor,
                        lineHeight = 11.sp
                    )
                }
            }
        }
    }
    val arabicFlowText = remember(ayat) {
        buildAnnotatedString {
            ayat.forEach { item ->
                pushStringAnnotation(tag = "ayah", annotation = "${item.surah}:${item.ayah}")
                append(item.arabic)
                append(" ")
                appendInlineContent("ayah_${item.surah}_${item.ayah}", item.ayah.toString())
                append(" ")
                pop()
            }
        }
    }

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

    LaunchedEffect(showAllTranslations, allTranslationsAyah?.surah, allTranslationsAyah?.ayah) {
        val target = allTranslationsAyah
        if (showAllTranslations && target != null) {
            allTranslationsLoading = true
            allTranslationsError = null
            try {
                allTranslations = withContext(Dispatchers.IO) {
                    QuranContentRepository(context).loadAllTranslations(target.surah, target.ayah)
                }
                if (allTranslations.isEmpty()) {
                    allTranslationsError = "Is Ayah ke liye koi tarjuma database mein nahi mila."
                }
            } catch (error: Exception) {
                allTranslations = emptyList()
                allTranslationsError = "All translations load nahi ho sake. Offline database check karein."
            } finally {
                allTranslationsLoading = false
            }
        }
    }

    BackHandler(enabled = true) { onDismiss() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(if (selectedAyah == null) "Continuous reading • Uthmani" else "Ayah $selectedAyah", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                val target = if (selectedAyah != null) {
                                    ayat.firstOrNull { it.ayah == selectedAyah }
                                } else {
                                    ayat.getOrNull(listState.firstVisibleItemIndex)
                                }
                                if (target == null) {
                                    allTranslationsError = "Pehle kisi Ayah par jaiye."
                                    allTranslations = emptyList()
                                    allTranslationsAyah = null
                                    showAllTranslations = true
                                } else {
                                    allTranslationsAyah = target
                                    allTranslations = emptyList()
                                    allTranslationsError = null
                                    allTranslationsLoading = true
                                    showAllTranslations = true
                                }
                            }
                        ) {
                            Text("文", fontSize = 22.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { showTranslation = !showTranslation }) {
                            Text(if (showTranslation) "◉" else "○", fontSize = 22.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { onDarkModeChange(!isDark) }) {
                            Text(if (isDark) "☀" else "☾", fontSize = 22.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        TextButton(onClick = { showTextSettings = !showTextSettings }) { Text("Aa") }
                    }
                }

                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (showTextSettings) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Arabic text • ${arabicSize.toInt()} sp", style = MaterialTheme.typography.labelMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = {
                                    arabicSize = (arabicSize - 1f).coerceAtLeast(20f)
                                    readerPrefs.edit().putFloat("arabic_text_size", arabicSize).apply()
                                }) { Text("A−") }
                                TextButton(onClick = {
                                    arabicSize = (arabicSize + 1f).coerceAtMost(52f)
                                    readerPrefs.edit().putFloat("arabic_text_size", arabicSize).apply()
                                }) { Text("A+") }
                            }
                        }
                        Slider(
                            value = arabicSize,
                            onValueChange = {
                                arabicSize = it
                                readerPrefs.edit().putFloat("arabic_text_size", it).apply()
                            },
                            valueRange = 20f..52f
                        )
                        if (showTranslation) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Translation • ${translationSize.toInt()} sp", style = MaterialTheme.typography.labelMedium)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = {
                                        translationSize = (translationSize - 1f).coerceAtLeast(12f)
                                        readerPrefs.edit().putFloat("translation_text_size", translationSize).apply()
                                    }) { Text("A−") }
                                    TextButton(onClick = {
                                        translationSize = (translationSize + 1f).coerceAtMost(32f)
                                        readerPrefs.edit().putFloat("translation_text_size", translationSize).apply()
                                    }) { Text("A+") }
                                }
                            }
                            Slider(
                                value = translationSize,
                                onValueChange = {
                                    translationSize = it
                                    readerPrefs.edit().putFloat("translation_text_size", it).apply()
                                },
                                valueRange = 12f..32f
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                when {
                    loading -> Text("Loading offline ayat…", modifier = Modifier.padding(20.dp))
                    loadError != null -> Text(loadError!!, modifier = Modifier.padding(20.dp))
                    else -> LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (!showTranslation) {
                            item(key = "arabic-flow") {
                                Text(
                                    text = arabicFlowText,
                                    inlineContent = ayahInlineContent,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp).pointerInput(arabicFlowText) {
                                        detectTapGestures(onLongPress = { position ->
                                            val offset = arabicTextLayout?.getOffsetForPosition(position)
                                            if (offset != null) {
                                                val annotation = arabicFlowText.getStringAnnotations("ayah", offset, offset).firstOrNull()
                                                val parts = annotation?.item?.split(":")
                                                val surah = parts?.getOrNull(0)?.toIntOrNull()
                                                val ayah = parts?.getOrNull(1)?.toIntOrNull()
                                                if (surah != null && ayah != null) {
                                                    val saved = QuranBookmarkStore.toggle(context, surah, ayah)
                                                    val key = "$" + "surah:$" + "ayah"
                                                    if (saved && key !in favouriteKeys) favouriteKeys.add(key)
                                                    if (!saved) favouriteKeys.remove(key)
                                                }
                                            }
                                        })
                                    },
                                    onTextLayout = { arabicTextLayout = it },
                                    fontSize = arabicSize.sp,
                                    lineHeight = (arabicSize * 1.85f).sp,
                                    textAlign = TextAlign.End,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        } else {
                            items(ayat, key = { it.surah.toString() + ":" + it.ayah.toString() }) { item ->
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp).combinedClickable(
                                        onClick = {},
                                        onLongClick = {
                                            val saved = QuranBookmarkStore.toggle(context, item.surah, item.ayah)
                                            val key = "$" + "{item.surah}:$" + "{item.ayah}"
                                            if (saved && key !in favouriteKeys) favouriteKeys.add(key)
                                            if (!saved) favouriteKeys.remove(key)
                                        }
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(0.dp)
                                ) {
                                    Text(
                                        text = buildAnnotatedString {
                                            append(item.arabic)
                                            append(" ")
                                            appendInlineContent("ayah_${item.surah}_${item.ayah}", item.ayah.toString())
                                        },
                                        inlineContent = ayahInlineContent,
                                        modifier = Modifier.fillMaxWidth(),
                                        fontSize = arabicSize.sp,
                                        lineHeight = (arabicSize * 1.85f).sp,
                                        textAlign = TextAlign.End,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        item.translation,
                                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                        fontSize = translationSize.sp,
                                        lineHeight = (translationSize * 1.45f).sp,
                                        textAlign = if (language.startsWith("ur")) TextAlign.End else TextAlign.Start,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            textDirection = if (language.startsWith("ur")) TextDirection.Rtl else TextDirection.ContentOrLtr
                                        )
                                    )
                                    if (descriptionVisible && item.footnotes.isNotBlank()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            IconButton(onClick = { selectedDescription = item }, modifier = Modifier.height(36.dp)) {
                                                Text("ⓘ", fontSize = 22.sp, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Arabic text: Uthmanic Hafs • KFGQPC / QuranEnc.com", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    when (language) {
                                        "hi" -> "Hindi translation: Azizul Haq Al-Omari • QuranEnc.com"
                                        "ur" -> "Urdu translation: Muhammad Junagarhi • QuranEnc.com"
                                        "ur_jalandhry" -> "Urdu translation: Fateh Muhammad Jalandhry • Tanzil Project (https://tanzil.net/trans/)"
                                        "ur_ahmedraza" -> "Urdu translation: Imam Ahmad Raza Khan — Kanz-ul-Iman • Tanzil Project (https://tanzil.net/trans/)"
                                        "ur_maududi" -> "Urdu translation: Abul Ala Maududi — Tafheem-ul-Quran • Tanzil Project (https://tanzil.net/trans/)"
                                        "ur_ahmedali" -> "Urdu translation: Ahmed Ali • Tanzil Project (https://tanzil.net/trans/)"
                                        "ur_qadri" -> "Urdu translation: Tahir ul Qadri • Tanzil Project (https://tanzil.net/trans/)"
                                        "ur_jawadi" -> "Urdu translation: Syed Zeeshan Haider Jawadi • Tanzil Project (https://tanzil.net/trans/)"
                                        "ur_karamsh" -> "Urdu translation: Peer Muhammad Karam Shah Al-Azhari • Zia-ul-Quran"
                                        "ur_najafi" -> "Urdu translation: Muhammad Hussain Najafi • Tanzil Project (https://tanzil.net/trans/)"
                                        "en_sahih" -> "English translation: Saheeh International • QuranEnc.com"
                                        "en_hilali" -> "English translation: Taqi-ud-Din al-Hilali & Muhammad Muhsin Khan • QuranEnc.com"
                                        else -> "English translation: Rowwad Translation Center • QuranEnc.com"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedDescription?.let { item ->
        AlertDialog(
            onDismissRequest = { selectedDescription = null },
            title = { Text("Description • Ayah ${item.ayah}") },
            text = {
                Text(
                    item.footnotes,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 29.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            confirmButton = {
                TextButton(onClick = { selectedDescription = null }) { Text("Close") }
            }
        )
    }

    if (showAllTranslations) {
        val target = allTranslationsAyah
        AlertDialog(
            onDismissRequest = { showAllTranslations = false },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("All translations", fontWeight = FontWeight.Bold)
                    if (target != null) {
                        Text(
                            "Surah ${target.surah} • Ayah ${target.ayah}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            text = {
                when {
                    allTranslationsLoading -> Text("Loading all offline translations…")
                    allTranslationsError != null -> Text(allTranslationsError!!)
                    else -> Column(
                        modifier = Modifier.fillMaxWidth().height(430.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        target?.let {
                            Text(
                                it.arabic,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.End,
                                fontSize = 25.sp,
                                lineHeight = 42.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            "${allTranslations.size} available translations",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        allTranslations.forEachIndexed { index, translation ->
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(
                                    "${index + 1}. ${translation.title}",
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    translation.translation,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 27.sp)
                                )
                                if (translation.source.isNotBlank()) {
                                    Text(
                                        translation.source,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (index != allTranslations.lastIndex) {
                                androidx.compose.material3.HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAllTranslations = false }) { Text("Close") }
            }
        )
    }
}
