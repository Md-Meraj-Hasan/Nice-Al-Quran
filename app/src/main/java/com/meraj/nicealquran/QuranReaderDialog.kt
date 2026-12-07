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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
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
import kotlinx.coroutines.launch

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
    var showAllDescriptions by remember { mutableStateOf(false) }
    var allDescriptions by remember { mutableStateOf<List<QuranDescription>>(emptyList()) }
    var allDescriptionsLoading by remember { mutableStateOf(false) }
    var allDescriptionsError by remember { mutableStateOf<String?>(null) }
    var allDescriptionsAyah by remember { mutableStateOf<QuranAyah?>(null) }
    var selectedBookmarkAyah by remember { mutableStateOf<QuranAyah?>(null) }
    var showAllTranslations by remember { mutableStateOf(false) }
    var allTranslations by remember { mutableStateOf<List<QuranTranslation>>(emptyList()) }
    var allTranslationsLoading by remember { mutableStateOf(false) }
    var allTranslationsError by remember { mutableStateOf<String?>(null) }
    var allTranslationsAyah by remember { mutableStateOf<QuranAyah?>(null) }
    var showAllTranslationAyahPicker by remember { mutableStateOf(false) }
    var allTranslationAyahInput by remember { mutableStateOf(selectedAyah?.toString() ?: "") }
    var allTranslationAyahPickerError by remember { mutableStateOf<String?>(null) }
    val readerScope = rememberCoroutineScope()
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
    // Build inline marker content only for the Ayah currently composed by LazyColumn.
    // A Para can contain thousands of Ayat; prebuilding a 6,236-entry map caused avoidable
    // allocations and recomposition work during scrolling.
    val ayahMarkerColor = MaterialTheme.colorScheme.onSurface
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


    LaunchedEffect(showAllDescriptions, allDescriptionsAyah?.surah, allDescriptionsAyah?.ayah) {
        val target = allDescriptionsAyah
        if (showAllDescriptions && target != null) {
            allDescriptionsLoading = true
            allDescriptionsError = null
            try {
                allDescriptions = withContext(Dispatchers.IO) {
                    QuranContentRepository(context).loadAllDescriptions(target.surah, target.ayah)
                }
                if (allDescriptions.isEmpty()) {
                    allDescriptionsError = "Is Ayah ke liye kisi bundled translator ka description/footnote available nahi hai."
                }
            } catch (error: Exception) {
                allDescriptions = emptyList()
                allDescriptionsError = "All descriptions load nahi ho sake. Offline database check karein."
            } finally {
                allDescriptionsLoading = false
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
                    Column(
                        Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            lineHeight = 22.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (surahNumber != null) {
                            IconButton(
                                onClick = {
                                    if (selectedAyah != null) {
                                        QuranAudioDownloads.playAyah(context, surahNumber, selectedAyah)
                                    } else {
                                        QuranAudioDownloads.playSurah(context, surahNumber)
                                    }
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Text("▶", fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        IconButton(
                            onClick = {
                                allTranslationAyahInput = selectedAyah?.toString()
                                    ?: ayat.getOrNull(listState.firstVisibleItemIndex)?.ayah?.toString()
                                    ?: "1"
                                allTranslationAyahPickerError = null
                                showAllTranslationAyahPicker = true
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
                    else -> if (showTranslation) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            items(
                                items = ayat,
                                key = { "${it.surah}:${it.ayah}" },
                                contentType = { "translated-ayah" }
                            ) { item ->
                                val inlineAyahContent = remember(item.surah, item.ayah, ayahMarkerColor, arabicSize) {
                                    mapOf(
                                        "ayah_${item.surah}_${item.ayah}" to InlineTextContent(
                                            placeholder = Placeholder(
                                                width = 0.86.em,
                                                height = 0.86.em,
                                                placeholderVerticalAlign = PlaceholderVerticalAlign.Center
                                            )
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .border(0.8.dp, ayahMarkerColor, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    item.ayah.toString(),
                                                    fontSize = (arabicSize * 0.34f).sp,
                                                    color = ayahMarkerColor,
                                                    lineHeight = (arabicSize * 0.38f).sp,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp)
                                        .combinedClickable(
                                            onClick = {},
                                            onLongClick = { selectedBookmarkAyah = item }
                                        ),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = buildAnnotatedString {
                                            append("\u200F")
                                            append(item.arabic.trimEnd())
                                            append("\u200F")
                                            appendInlineContent("ayah_${item.surah}_${item.ayah}", item.ayah.toString())
                                            append("\u200F")
                                        },
                                        inlineContent = inlineAyahContent,
                                        modifier = Modifier.fillMaxWidth(),
                                        fontSize = arabicSize.sp,
                                        lineHeight = (arabicSize * 1.85f).sp,
                                        textAlign = TextAlign.Right,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl)
                                    )
                                    Text(
                                        item.translation,
                                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                        fontSize = translationSize.sp,
                                        lineHeight = (translationSize * 1.45f).sp,
                                        textAlign = if (language.startsWith("ur")) TextAlign.Right else TextAlign.Left,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            textDirection = if (language.startsWith("ur")) TextDirection.Rtl else TextDirection.ContentOrLtr
                                        )
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Start,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = { QuranAudioDownloads.playAyah(context, item.surah, item.ayah) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Text("▶", fontSize = 15.sp, color = MaterialTheme.colorScheme.primary)
                                        }
                                        IconButton(
                                            onClick = { QuranAudioDownloads.enqueueAyah(context, item.surah, item.ayah) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Text("↓", fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                                        }
                                        IconButton(
                                            onClick = {
                                                allTranslationAyahInput = item.ayah.toString()
                                                allTranslationAyahPickerError = null
                                                showAllTranslationAyahPicker = true
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Text("文", fontSize = 19.sp, color = MaterialTheme.colorScheme.primary)
                                        }
                                        if (descriptionVisible) {
                                            IconButton(
                                                onClick = {
                                                    allDescriptionsAyah = item
                                                    allDescriptions = emptyList()
                                                    allDescriptionsError = null
                                                    allDescriptionsLoading = true
                                                    showAllDescriptions = true
                                                },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Text("ⓘ", fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }
                                androidx.compose.material3.HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    thickness = 0.6.dp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
                                )
                            }
                        }
                    } else {
                        // Arabic-only continuous reading: all Ayat are one flowing paragraph.
                        // The Text wraps naturally at the screen edge; no per-Ayah line breaks.
                        val inlineAyahContent = remember(ayat, ayahMarkerColor, arabicSize) {
                            ayat.associate { item ->
                                "ayah_${item.surah}_${item.ayah}" to InlineTextContent(
                                    placeholder = Placeholder(
                                        width = 0.86.em,
                                        height = 0.86.em,
                                        placeholderVerticalAlign = PlaceholderVerticalAlign.Center
                                    )
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .border(0.8.dp, ayahMarkerColor, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            item.ayah.toString(),
                                            fontSize = (arabicSize * 0.34f).sp,
                                            color = ayahMarkerColor,
                                            lineHeight = (arabicSize * 0.38f).sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        val continuousArabic = remember(ayat) {
                            buildAnnotatedString {
                                ayat.forEach { item ->
                                    append("\u200F")
                                    append(item.arabic.trimEnd())
                                    append("\u200F")
                                    appendInlineContent("ayah_${item.surah}_${item.ayah}", item.ayah.toString())
                                    append(" ")
                                }
                            }
                        }
                        androidx.compose.foundation.lazy.LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp)
                        ) {
                            item(key = "continuous-arabic-paragraph", contentType = "arabic-paragraph") {
                                Text(
                                    text = continuousArabic,
                                    inlineContent = inlineAyahContent,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    fontSize = arabicSize.sp,
                                    lineHeight = (arabicSize * 1.85f).sp,
                                    textAlign = TextAlign.Right,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedBookmarkAyah?.let { item ->
        val key = "${item.surah}:${item.ayah}"
        val alreadySaved = key in favouriteKeys
        AlertDialog(
            onDismissRequest = { selectedBookmarkAyah = null },
            title = { Text(if (alreadySaved) "Favourite Ayah" else "Ayah options") },
            text = {
                Text("Surah ${item.surah} • Ayah ${item.ayah}")
            },
            confirmButton = {
                TextButton(onClick = {
                    val saved = QuranBookmarkStore.toggle(context, item.surah, item.ayah)
                    if (saved && key !in favouriteKeys) favouriteKeys.add(key)
                    if (!saved) favouriteKeys.remove(key)
                    selectedBookmarkAyah = null
                }) {
                    Text(if (alreadySaved) "Remove from Favourites" else "Add to Favourites")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedBookmarkAyah = null }) { Text("Cancel") }
            }
        )
    }


    if (showAllDescriptions) {
        val target = allDescriptionsAyah
        AlertDialog(
            onDismissRequest = { showAllDescriptions = false },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("All descriptions", fontWeight = FontWeight.Bold)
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
                    allDescriptionsLoading -> Text("Loading all offline descriptions…")
                    allDescriptionsError != null -> Text(allDescriptionsError!!)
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
                            "${allDescriptions.size} available descriptions",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        allDescriptions.forEachIndexed { index, description ->
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(
                                    "${index + 1}. ${description.title}",
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    description.description,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 27.sp),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (description.source.isNotBlank()) {
                                    Text(
                                        description.source,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (index != allDescriptions.lastIndex) {
                                androidx.compose.material3.HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAllDescriptions = false }) { Text("Close") }
            }
        )
    }

    if (showAllTranslationAyahPicker) {
        AlertDialog(
            onDismissRequest = { showAllTranslationAyahPicker = false },
            title = { Text("Select Ayah number") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Current Surah: $title",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = allTranslationAyahInput,
                        onValueChange = {
                            allTranslationAyahInput = it.filter(Char::isDigit).take(4)
                            allTranslationAyahPickerError = null
                        },
                        label = { Text("Ayah number") },
                        singleLine = true
                    )
                    if (allTranslationAyahPickerError != null) {
                        Text(
                            allTranslationAyahPickerError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val number = allTranslationAyahInput.toIntOrNull()
                    if (number == null || number < 1) {
                        allTranslationAyahPickerError = "Sahi Ayah number enter kijiye."
                    } else if (surahNumber == null) {
                        allTranslationAyahPickerError = "Ayah number select karne ke liye Surah-wise reader kholiye."
                    } else {
                        readerScope.launch {
                            allTranslationAyahPickerError = null
                            val target = withContext(Dispatchers.IO) {
                                QuranContentRepository(context)
                                    .loadSurah(surahNumber, language, number)
                                    .firstOrNull()
                            }
                            if (target == null) {
                                allTranslationAyahPickerError = "Is Surah mein Ayah $number available nahi hai."
                            } else {
                                allTranslationsAyah = target
                                allTranslations = emptyList()
                                allTranslationsError = null
                                allTranslationsLoading = true
                                showAllTranslationAyahPicker = false
                                showAllTranslations = true
                            }
                        }
                    }
                }) { Text("Show translations") }
            },
            dismissButton = {
                TextButton(onClick = { showAllTranslationAyahPicker = false }) { Text("Cancel") }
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
