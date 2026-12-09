package com.meraj.nicealquran

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var isDark by remember { mutableStateOf(getSharedPreferences("quran_preferences", MODE_PRIVATE).getBoolean("night_mode", false)) }
            val setDarkMode: (Boolean) -> Unit = { enabled ->
                isDark = enabled
                getSharedPreferences("quran_preferences", MODE_PRIVATE).edit().putBoolean("night_mode", enabled).apply()
            }
            val green = androidx.compose.ui.graphics.Color(0xFF064B35)
            val gold = androidx.compose.ui.graphics.Color(0xFFD6AD55)
            MaterialTheme(
                colorScheme = if (isDark) darkColorScheme(
                    primary = gold, onPrimary = androidx.compose.ui.graphics.Color(0xFF10271D),
                    secondary = androidx.compose.ui.graphics.Color(0xFFB7D7C5),
                    background = androidx.compose.ui.graphics.Color(0xFF071B14),
                    surface = androidx.compose.ui.graphics.Color(0xFF10291F),
                    onSurface = androidx.compose.ui.graphics.Color(0xFFF4EBD8)
                ) else lightColorScheme(
                    primary = green, onPrimary = androidx.compose.ui.graphics.Color.White,
                    secondary = gold, background = androidx.compose.ui.graphics.Color(0xFFF7F0DF),
                    surface = androidx.compose.ui.graphics.Color(0xFFFFFAEF),
                    onSurface = androidx.compose.ui.graphics.Color(0xFF1E2A22)
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize()) { QuranHome(isDark, setDarkMode) }
            }
        }
    }
}

private enum class ReadingMode(val label: String) {
    SURAH("Surah-wise"), AYAH("Ayah-wise"), PARA("Para-wise")
}
private enum class TranslationLanguage(val label: String, val databaseKey: String) {
    URDU("Urdu — Muhammad Junagarhi", "ur"),
    URDU_JALANDHRI("Urdu — Fateh Muhammad Jalandhry", "ur_jalandhry"),
    URDU_KANZ_UL_IMAN("Urdu — Kanz-ul-Iman (Imam Ahmad Raza Khan)", "ur_ahmedraza"),
    URDU_MAUDUDI("Urdu — Tafheem-ul-Quran (Abul Ala Maududi)", "ur_maududi"),
    URDU_AHMED_ALI("Urdu — Ahmed Ali", "ur_ahmedali"),
    URDU_TAHIR_UL_QADRI("Urdu — Tahir ul Qadri", "ur_qadri"),
    URDU_JAWADI("Urdu — Syed Zeeshan Haider Jawadi", "ur_jawadi"),
    URDU_KARAMSHAH("Urdu — Peer Muhammad Karam Shah Al-Azhari (Zia-ul-Quran)", "ur_karamsh"),
    URDU_NAJAFI("Urdu — Muhammad Hussain Najafi", "ur_najafi"),
    HINDI_ALRATV("Hindi — AlraTV (Quran-e-Maknoon)", "hi_alratv"),
    ENGLISH_ROWWAD("English — Rowwad Translation Center", "en"),
    ENGLISH_SAHIH("English — Saheeh International", "en_sahih"),
    ENGLISH_HILALI("English — Hilali & Khan", "en_hilali")
}
private data class Surah(val number: Int, val arabic: String, val name: String, val meaning: String)
private data class Para(val number: Int, val start: String)

private val surahs = listOf(
    Surah(1,"الفاتحة","Al-Fatihah","The Opening"), Surah(2,"البقرة","Al-Baqarah","The Cow"),
    Surah(3,"آل عمران","Aal-e-Imran","Family of Imran"), Surah(4,"النساء","An-Nisa","The Women"),
    Surah(5,"المائدة","Al-Ma'idah","The Table"), Surah(6,"الأنعام","Al-An'am","The Cattle"),
    Surah(7,"الأعراف","Al-A'raf","The Heights"), Surah(8,"الأنفال","Al-Anfal","The Spoils of War"),
    Surah(9,"التوبة","At-Tawbah","The Repentance"), Surah(10,"يونس","Yunus","Jonah"),
    Surah(11,"هود","Hud","Hud"), Surah(12,"يوسف","Yusuf","Joseph"),
    Surah(13,"الرعد","Ar-Ra'd","The Thunder"), Surah(14,"إبراهيم","Ibrahim","Abraham"),
    Surah(15,"الحجر","Al-Hijr","The Rocky Tract"), Surah(16,"النحل","An-Nahl","The Bee"),
    Surah(17,"الإسراء","Al-Isra","The Night Journey"), Surah(18,"الكهف","Al-Kahf","The Cave"),
    Surah(19,"مريم","Maryam","Mary"), Surah(20,"طه","Ta-Ha","Ta-Ha"),
    Surah(21,"الأنبياء","Al-Anbiya","The Prophets"), Surah(22,"الحج","Al-Hajj","The Pilgrimage"),
    Surah(23,"المؤمنون","Al-Mu'minun","The Believers"), Surah(24,"النور","An-Nur","The Light"),
    Surah(25,"الفرقان","Al-Furqan","The Criterion"), Surah(26,"الشعراء","Ash-Shu'ara","The Poets"),
    Surah(27,"النمل","An-Naml","The Ant"), Surah(28,"القصص","Al-Qasas","The Stories"),
    Surah(29,"العنكبوت","Al-Ankabut","The Spider"), Surah(30,"الروم","Ar-Rum","The Romans"),
    Surah(31,"لقمان","Luqman","Luqman"), Surah(32,"السجدة","As-Sajdah","The Prostration"),
    Surah(33,"الأحزاب","Al-Ahzab","The Confederates"), Surah(34,"سبأ","Saba","Sheba"),
    Surah(35,"فاطر","Fatir","The Originator"), Surah(36,"يس","Ya-Sin","Ya-Sin"),
    Surah(37,"الصافات","As-Saffat","Those Who Set the Ranks"), Surah(38,"ص","Sad","Sad"),
    Surah(39,"الزمر","Az-Zumar","The Groups"), Surah(40,"غافر","Ghafir","The Forgiver"),
    Surah(41,"فصلت","Fussilat","Explained in Detail"), Surah(42,"الشورى","Ash-Shura","The Consultation"),
    Surah(43,"الزخرف","Az-Zukhruf","The Gold"), Surah(44,"الدخان","Ad-Dukhan","The Smoke"),
    Surah(45,"الجاثية","Al-Jathiyah","The Kneeling"), Surah(46,"الأحقاف","Al-Ahqaf","The Dunes"),
    Surah(47,"محمد","Muhammad","Muhammad"), Surah(48,"الفتح","Al-Fath","The Victory"),
    Surah(49,"الحجرات","Al-Hujurat","The Rooms"), Surah(50,"ق","Qaf","Qaf"),
    Surah(51,"الذاريات","Adh-Dhariyat","The Winnowing Winds"), Surah(52,"الطور","At-Tur","The Mount"),
    Surah(53,"النجم","An-Najm","The Star"), Surah(54,"القمر","Al-Qamar","The Moon"),
    Surah(55,"الرحمن","Ar-Rahman","The Most Merciful"), Surah(56,"الواقعة","Al-Waqi'ah","The Inevitable"),
    Surah(57,"الحديد","Al-Hadid","The Iron"), Surah(58,"المجادلة","Al-Mujadilah","The Pleading Woman"),
    Surah(59,"الحشر","Al-Hashr","The Exile"), Surah(60,"الممتحنة","Al-Mumtahanah","The Examined One"),
    Surah(61,"الصف","As-Saff","The Ranks"), Surah(62,"الجمعة","Al-Jumu'ah","Friday"),
    Surah(63,"المنافقون","Al-Munafiqun","The Hypocrites"), Surah(64,"التغابن","At-Taghabun","The Mutual Loss"),
    Surah(65,"الطلاق","At-Talaq","The Divorce"), Surah(66,"التحريم","At-Tahrim","The Prohibition"),
    Surah(67,"الملك","Al-Mulk","The Sovereignty"), Surah(68,"القلم","Al-Qalam","The Pen"),
    Surah(69,"الحاقة","Al-Haqqah","The Reality"), Surah(70,"المعارج","Al-Ma'arij","The Ascending Stairways"),
    Surah(71,"نوح","Nuh","Noah"), Surah(72,"الجن","Al-Jinn","The Jinn"),
    Surah(73,"المزمل","Al-Muzzammil","The Enshrouded One"), Surah(74,"المدثر","Al-Muddaththir","The Cloaked One"),
    Surah(75,"القيامة","Al-Qiyamah","The Resurrection"), Surah(76,"الإنسان","Al-Insan","The Human"),
    Surah(77,"المرسلات","Al-Mursalat","Those Sent Forth"), Surah(78,"النبأ","An-Naba","The Tidings"),
    Surah(79,"النازعات","An-Nazi'at","Those Who Pull Out"), Surah(80,"عبس","Abasa","He Frowned"),
    Surah(81,"التكوير","At-Takwir","The Folding Up"), Surah(82,"الانفطار","Al-Infitar","The Cleaving"),
    Surah(83,"المطففين","Al-Mutaffifin","The Defrauders"), Surah(84,"الانشقاق","Al-Inshiqaq","The Splitting Open"),
    Surah(85,"البروج","Al-Buruj","The Constellations"), Surah(86,"الطارق","At-Tariq","The Nightcomer"),
    Surah(87,"الأعلى","Al-A'la","The Most High"), Surah(88,"الغاشية","Al-Ghashiyah","The Overwhelming"),
    Surah(89,"الفجر","Al-Fajr","The Dawn"), Surah(90,"البلد","Al-Balad","The City"),
    Surah(91,"الشمس","Ash-Shams","The Sun"), Surah(92,"الليل","Al-Layl","The Night"),
    Surah(93,"الضحى","Ad-Duha","The Morning Brightness"), Surah(94,"الشرح","Ash-Sharh","The Relief"),
    Surah(95,"التين","At-Tin","The Fig"), Surah(96,"العلق","Al-Alaq","The Clinging Clot"),
    Surah(97,"القدر","Al-Qadr","The Power"), Surah(98,"البينة","Al-Bayyinah","The Clear Proof"),
    Surah(99,"الزلزلة","Az-Zalzalah","The Earthquake"), Surah(100,"العاديات","Al-Adiyat","The Chargers"),
    Surah(101,"القارعة","Al-Qari'ah","The Calamity"), Surah(102,"التكاثر","At-Takathur","The Rivalry"),
    Surah(103,"العصر","Al-Asr","The Time"), Surah(104,"الهمزة","Al-Humazah","The Slanderer"),
    Surah(105,"الفيل","Al-Fil","The Elephant"), Surah(106,"قريش","Quraysh","Quraysh"),
    Surah(107,"الماعون","Al-Ma'un","The Small Kindnesses"), Surah(108,"الكوثر","Al-Kawthar","The Abundance"),
    Surah(109,"الكافرون","Al-Kafirun","The Disbelievers"), Surah(110,"النصر","An-Nasr","The Help"),
    Surah(111,"المسد","Al-Masad","The Palm Fibre"), Surah(112,"الإخلاص","Al-Ikhlas","The Sincerity"),
    Surah(113,"الفلق","Al-Falaq","The Daybreak"), Surah(114,"الناس","An-Nas","Mankind")
)

private val ayahCounts = listOf(
    7,286,200,176,120,165,206,75,129,109,123,111,43,52,99,128,111,110,98,135,
    112,78,118,64,77,227,93,88,69,60,34,30,73,54,45,83,182,88,75,85,
    54,53,89,59,37,35,38,29,18,45,60,49,62,55,78,96,29,22,24,13,
    14,11,11,18,12,12,30,52,52,44,28,28,20,56,40,31,50,40,46,42,
    29,19,36,25,22,17,19,26,30,20,15,21,11,8,8,19,5,8,8,11,
    11,8,3,9,5,4,7,3,6,3,5,4,5,6
)

private val paras = listOf(
    Para(1,"Al-Fatihah 1:1"), Para(2,"Al-Baqarah 2:142"), Para(3,"Al-Baqarah 2:253"),
    Para(4,"Aal-e-Imran 3:93"), Para(5,"An-Nisa 4:24"), Para(6,"An-Nisa 4:148"),
    Para(7,"Al-Ma'idah 5:82"), Para(8,"Al-An'am 6:111"), Para(9,"Al-A'raf 7:88"),
    Para(10,"Al-Anfal 8:41"), Para(11,"At-Tawbah 9:93"), Para(12,"Hud 11:6"),
    Para(13,"Yusuf 12:53"), Para(14,"Al-Hijr 15:1"), Para(15,"Al-Isra 17:1"),
    Para(16,"Al-Kahf 18:75"), Para(17,"Al-Anbiya 21:1"), Para(18,"Al-Mu'minun 23:1"),
    Para(19,"Al-Furqan 25:21"), Para(20,"An-Naml 27:56"), Para(21,"Al-Ankabut 29:46"),
    Para(22,"Al-Ahzab 33:31"), Para(23,"Ya-Sin 36:28"), Para(24,"Az-Zumar 39:32"),
    Para(25,"Fussilat 41:47"), Para(26,"Al-Ahqaf 46:1"), Para(27,"Adh-Dhariyat 51:31"),
    Para(28,"Al-Mujadilah 58:1"), Para(29,"Al-Mulk 67:1"), Para(30,"An-Naba 78:1")
)

@Composable
private fun QuranHome(isDark: Boolean, onDarkModeChange: (Boolean) -> Unit) {
    var mode by remember { mutableStateOf(ReadingMode.SURAH) }
    var translationVisible by remember { mutableStateOf(true) }
    var descriptionVisible by remember { mutableStateOf(true) }
    var language by remember { mutableStateOf(TranslationLanguage.URDU_KARAMSHAH) }
    var showPicker by remember { mutableStateOf(false) }
    var showAyahPicker by remember { mutableStateOf(false) }
    var selectedAyah by remember { mutableStateOf<Int?>(null) }
    var selectedSurah by remember { mutableStateOf<Surah?>(null) }
    var selectedPara by remember { mutableStateOf<Para?>(null) }
    var showReader by remember { mutableStateOf(false) }
    var showRukhsarReader by remember { mutableStateOf(false) }
    var rukhsarUrdu by remember { mutableStateOf(true) }
    var activeSection by remember { mutableStateOf("Home") }
    val context = LocalContext.current
    var favouriteAyat by remember { mutableStateOf<List<QuranAyah>>(emptyList()) }
    var duaESaifiLines by remember { mutableStateOf<List<DuaESaifiLine>>(emptyList()) }
    var duaESaifiError by remember { mutableStateOf<String?>(null) }
    var qaseedas by remember { mutableStateOf<List<Qaseeda>>(emptyList()) }
    var qaseedaError by remember { mutableStateOf<String?>(null) }
    var selectedQaseeda by remember { mutableStateOf<Qaseeda?>(null) }
    var qaseedaFontSize by remember { mutableStateOf(25f) }
    var showQaseedaTextSettings by remember { mutableStateOf(false) }
    var audioRefresh by remember { mutableIntStateOf(0) }
    var favouriteRefresh by remember { mutableIntStateOf(0) }
    var showSavedTranslation by remember {
        mutableStateOf(context.getSharedPreferences("quran_preferences", android.content.Context.MODE_PRIVATE)
            .getBoolean("saved_translation_visible", true))
    }
    LaunchedEffect(activeSection, language, favouriteRefresh) {
        if (activeSection == "Favourites") {
            favouriteAyat = withContext(Dispatchers.IO) {
                val repository = QuranContentRepository(context)
                QuranBookmarkStore.all(context).mapNotNull { saved ->
                    repository.loadSurah(saved.surah, language.databaseKey, saved.ayah).firstOrNull()
                }
            }
        }
        if (activeSection == "Dua-e-Saifi") {
            duaESaifiError = null
            try {
                duaESaifiLines = withContext(Dispatchers.IO) { DuaESaifiRepository(context).loadLines() }
                if (duaESaifiLines.isEmpty()) duaESaifiError = "Database mein Arabic text nahi mila."
            } catch (error: Exception) {
                duaESaifiError = error.message ?: "Dua-e-Saifi database load nahi ho saka."
            }
        }
        if (activeSection == "Qaseeda") {
            qaseedaError = null
            try {
                qaseedas = withContext(Dispatchers.IO) { QaseedaRepository(context).loadQaseedas() }
                if (qaseedas.size != 10) qaseedaError = "Qaseeda database mein 10 entries expected thi; ${qaseedas.size} mili."
            } catch (error: Exception) {
                qaseedaError = error.message ?: "Qaseeda database load nahi ho saka."
            }
        }
    }

    BackHandler(enabled = !showReader && (activeSection != "Home" || selectedQaseeda != null)) {
        when {
            selectedQaseeda != null -> { selectedQaseeda = null; showQaseedaTextSettings = false }
            activeSection in listOf("AlraTV", "Settings", "Audio", "Tools", "Downloads", "Dua-e-Saifi", "Qaseeda", "Rukhsar-e-Riaz") -> activeSection = "More"
            activeSection == "More" -> activeSection = "Home"
            else -> activeSection = "Home"
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
      Column(
        modifier = Modifier.weight(1f).fillMaxWidth().then(if (activeSection == "Home" || activeSection == "Surah" || activeSection == "Para" || activeSection == "AlraTV") Modifier else Modifier.verticalScroll(rememberScrollState())).padding(horizontal = if (activeSection == "AlraTV") 0.dp else 18.dp, vertical = if (activeSection in listOf("Qaseeda", "AlraTV")) 0.dp else 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        if (activeSection !in listOf("Qaseeda", "AlraTV")) Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("﷽", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.secondary)
                Text("Nice Al-Qur'an", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("THE HOLY QURAN • READ & REFLECT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            }
        }

        when (activeSection) {
            "Home" -> {
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF176B55))
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                "🌹 Gohar Shahi Marhaba 🌹",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                color = Color.White
                            )
                            Text("READ • LISTEN • REFLECT", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFE6A8))
                        }
                    }
                    Text(
                        "Continue your Quran journey",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Card(
                            modifier = Modifier.weight(1f).fillMaxSize().clickable { mode = ReadingMode.SURAH; activeSection = "Surah" },
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF176B55))
                        ) {
                            Column(
                                Modifier.fillMaxSize().padding(16.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("۞", style = MaterialTheme.typography.headlineLarge, color = Color(0xFFFFE6A8))
                                Text("114", style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                Text("Surahs", fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Read by Surah", style = MaterialTheme.typography.labelSmall, color = Color(0xFFE0F2E9))
                            }
                        }
                        Card(
                            modifier = Modifier.weight(1f).fillMaxSize().clickable { mode = ReadingMode.PARA; activeSection = "Para" },
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF315C9B))
                        ) {
                            Column(
                                Modifier.fillMaxSize().padding(16.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("▤", style = MaterialTheme.typography.headlineLarge, color = Color(0xFFFFE6A8))
                                Text("30", style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                Text("Paras", fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Read by Para", style = MaterialTheme.typography.labelSmall, color = Color(0xFFE3ECFF))
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Card(
                            modifier = Modifier.weight(1f).fillMaxSize().clickable { activeSection = "Favourites" },
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF9A4773))
                        ) {
                            Column(
                                Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("♡", style = MaterialTheme.typography.headlineLarge, color = Color.White)
                                Text(
                                    "Favourites",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text("Saved Ayat", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFE5F1))
                            }
                        }
                        Card(
                            modifier = Modifier.weight(1f).fillMaxSize().clickable { activeSection = "More" },
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFB47727))
                        ) {
                            Column(
                                Modifier.fillMaxSize().padding(16.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("☷", style = MaterialTheme.typography.headlineLarge, color = Color.White)
                                Text("More tools", fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Audio • Settings • Dua", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFF1D6))
                            }
                        }
                    }
                    Text(
                        "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            "Surah" -> {
                Text("QURAN • 114 SURAHS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("Surah", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(surahs, key = { it.number }) { surah ->
                        Card(Modifier.fillMaxWidth().clickable {
                            selectedSurah = surah
                            selectedPara = null
                            selectedAyah = null
                            showReader = true
                        }) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("${surah.number}. ${surah.name}", fontWeight = FontWeight.SemiBold)
                                    Text(surah.meaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(surah.arabic, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
            "Para" -> {
                Text("QURAN • 30 PARAS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("Para (Juz)", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(paras, key = { it.number }) { para ->
                        Card(Modifier.fillMaxWidth().clickable {
                            selectedPara = para
                            selectedSurah = null
                            selectedAyah = null
                            showReader = true
                        }) {
                            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Para ${para.number}", fontWeight = FontWeight.SemiBold)
                                    Text("Starts at ${para.start}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
            "Favourites" -> {
                Text("YOUR SAVED AYAT", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("Bookmarks & Favourites", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Show translation", fontWeight = FontWeight.SemiBold)
                                Text("Saved Ayat ka tarjuma", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = showSavedTranslation,
                                onCheckedChange = {
                                    showSavedTranslation = it
                                    context.getSharedPreferences("quran_preferences", android.content.Context.MODE_PRIVATE)
                                        .edit().putBoolean("saved_translation_visible", it).apply()
                                }
                            )
                        }
                        Text("Translation: ${language.label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { activeSection = "Settings" }) { Text("Change translation language in Settings") }
                    }
                }
                if (favouriteAyat.isEmpty()) {
                    Text("No saved Ayat yet. Reader mein har Ayat ke paas heart icon dabakar save karein.")
                } else {
                    favouriteAyat.forEach { item ->
                        Card(Modifier.fillMaxWidth().clickable {
                            selectedSurah = surahs.firstOrNull { it.number == item.surah }
                            selectedPara = null
                            selectedAyah = item.ayah
                            showReader = true
                        }) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Surah ${item.surah} • Ayah ${item.ayah}", fontWeight = FontWeight.SemiBold)
                                    TextButton(onClick = {
                                        QuranBookmarkStore.remove(context, item.surah, item.ayah)
                                        favouriteAyat = favouriteAyat.filterNot { it.surah == item.surah && it.ayah == item.ayah }
                                        favouriteRefresh++
                                    }) { Text("Remove") }
                                }
                                Text(item.arabic, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.End, style = MaterialTheme.typography.titleLarge)
                                if (showSavedTranslation) {
                                    Text(item.translation, modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    }
                }
            }
            "More" -> {
                Text("MENU & TOOLS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("More", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                listOf(
                    Triple("AlraTV", "PDF library • Dua-e-Saifi, Qaseeda, Deen-e-Ilahi and more", "AlraTV"),
                    Triple("Settings", "All reading, translation, display and audio preferences", "Settings"),
                    Triple("Dua-e-Saifi", "Arabic-only Dua-e-Saifi reading", "Dua-e-Saifi"),
                    Triple("Qaseeda", "9 Hinglish and 1 Urdu Qaseeda • offline reading", "Qaseeda"),
                    Triple("Tilawat & Audio", "Recitation and offline audio", "Audio"),
                    Triple("Reading tools", "Search, bookmarks and reading utilities", "Tools"),
                    Triple("Downloads", "Manage downloaded recitations", "Downloads"),
                    Triple("Rukhsar-e-Riaz", "All Kalaam • Urdu Lipi aur Hinglish offline reading", "Rukhsar-e-Riaz")
                ).forEach { item ->
                    Card(Modifier.fillMaxWidth().clickable { activeSection = item.third }) {
                        Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(item.first, fontWeight = FontWeight.Bold)
                                Text(item.second, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("›", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            "Rukhsar-e-Riaz" -> {
                Text("RUKHSAR-E-RIAZ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("Choose reading language", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                listOf("Urdu Lipi" to true, "Hinglish" to false).forEach { option ->
                    Card(Modifier.fillMaxWidth().clickable {
                        rukhsarUrdu = option.second
                        showRukhsarReader = true
                    }) {
                        Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(option.first, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                                Text(if (option.second) "اردو رسم الخط میں مطالعہ" else "Roman Urdu mein reading",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("›", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            "Qaseeda" -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        selectedQaseeda?.title ?: "Qaseeda",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            selectedQaseeda = null
                            showQaseedaTextSettings = false
                        }) { Text("☷") }
                        TextButton(onClick = { onDarkModeChange(!isDark) }) {
                            Text(if (isDark) "☀" else "☾", color = MaterialTheme.colorScheme.primary)
                        }
                        TextButton(onClick = { showQaseedaTextSettings = !showQaseedaTextSettings }) { Text("Aa") }
                    }
                }
                if (selectedQaseeda == null) {
                    Text("9 Hinglish Qaseede • 1 Urdu-lipi Qaseeda", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    when {
                        qaseedaError != null -> Text(qaseedaError!!)
                        qaseedas.isEmpty() -> Text("Qaseede load ho rahe hain…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        else -> qaseedas.forEach { item ->
                            Card(Modifier.fillMaxWidth().clickable { selectedQaseeda = item }) {
                                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(item.title, fontWeight = FontWeight.SemiBold)
                                        Text(if (item.isUrduScript) "اردو • Urdu script" else "Hinglish • Roman Urdu", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("›", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                } else {
                    val current = selectedQaseeda!!
                    if (current.writer.isNotBlank()) Text(current.writer, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (showQaseedaTextSettings) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Text size", style = MaterialTheme.typography.labelMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { qaseedaFontSize = (qaseedaFontSize - 1f).coerceAtLeast(18f) }) { Text("A−") }
                                Text("${qaseedaFontSize.toInt()} sp", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                TextButton(onClick = { qaseedaFontSize = (qaseedaFontSize + 1f).coerceAtMost(36f) }) { Text("A+") }
                            }
                        }
                        androidx.compose.material3.Slider(
                            value = qaseedaFontSize,
                            onValueChange = { qaseedaFontSize = it },
                            valueRange = 18f..36f
                        )
                    }
                    Text(
                        current.lyrics,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 24.dp),
                        textAlign = if (current.isUrduScript) androidx.compose.ui.text.style.TextAlign.End else androidx.compose.ui.text.style.TextAlign.Start,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = qaseedaFontSize.sp, lineHeight = (qaseedaFontSize * 1.65f).sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            "Dua-e-Saifi" -> {
                Text("DUA • ARABIC TILAWAT", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("Dua-e-Saifi", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Arabic text only • No translation", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                when {
                    duaESaifiError != null -> Text(duaESaifiError!!)
                    duaESaifiLines.isEmpty() -> Text("Dua-e-Saifi load ho raha hai…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else -> {
                        Text("${duaESaifiLines.size} Arabic lines", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        duaESaifiLines.forEach { line ->
                            Text(
                                line.arabicText,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
            "AlraTV" -> {
                AlraTvPdfLibrary(isDark = isDark, onDarkModeChange = onDarkModeChange, onBack = { activeSection = "More" })
            }
            "Tools" -> {
                Text("READING TOOLS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("Tools", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Search and bookmark tools", fontWeight = FontWeight.SemiBold)
                        Text("These tools are listed in the menu, but their search and persistent bookmark functions are not implemented yet.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            "Downloads" -> {
                Text("OFFLINE AUDIO", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("Downloads", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = { audioRefresh++ }) { Text("Refresh downloads") }
                val downloaded = remember(activeSection, audioRefresh) { surahs.mapNotNull { surah -> QuranAudioDownloads.completedUri(context, surah.number)?.let { surah to it } } }
                if (downloaded.isEmpty()) {
                    Text("No completed audio downloads yet. Download a Surah from the Audio section.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else downloaded.forEach { pair ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(pair.first.name, fontWeight = FontWeight.SemiBold)
                                Text("Available offline", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = { QuranAudioDownloads.play(context, pair.second) }) { Text("Play") }
                        }
                    }
                }
                OutlinedButton(onClick = { QuranAudioDownloads.stop(context) }) { Text("Stop playback") }
            }
            "Audio" -> {
                Text("TILAWAT • OFFLINE AUDIO", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("Mishary Alafasy", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Download a Surah once, then play it offline. Downloads are optional and start only when you tap Download.")
                Text("Recitation: Mishary Rashid Alafasy • Audio provided by Al Quran Cloud.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { QuranAudioDownloads.stop(context) }) { Text("Stop playback") }
                    OutlinedButton(onClick = { activeSection = "Downloads"; audioRefresh++ }) { Text("My downloads") }
                }
                surahs.forEach { surah ->
                    val localAudio = remember(surah.number, audioRefresh) { QuranAudioDownloads.completedUri(context, surah.number) }
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(surah.number.toString() + ". " + surah.name, fontWeight = FontWeight.SemiBold)
                                Text(surah.arabic, color = MaterialTheme.colorScheme.primary)
                                Text(if (localAudio != null) "Downloaded • available offline" else if (QuranAudioDownloads.isQueued(context, surah.number)) "Download requested • check notification" else "Not downloaded", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (localAudio != null) {
                                Button(onClick = { QuranAudioDownloads.play(context, localAudio) }) { Text("Play") }
                            } else {
                                OutlinedButton(onClick = { QuranAudioDownloads.enqueue(context, surah.number); audioRefresh++ }) { Text("Download") }
                            }
                        }
                    }
                }
            }
            "Settings" -> {
                Text("PERSONALIZE YOUR READING", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("Settings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(if (isDark) "Night mode" else "Day mode", fontWeight = FontWeight.SemiBold)
                                Text("Warm cream / deep green", style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(checked = isDark, onCheckedChange = onDarkModeChange)
                        }
                        Text("Arabic script: Uthmani")
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text("Show translation", fontWeight = FontWeight.SemiBold)
                                Text("Read Arabic only when disabled", style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(checked = translationVisible, onCheckedChange = { translationVisible = it })
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text("Show description icon", fontWeight = FontWeight.SemiBold)
                                Text("Descriptions open separately from each Ayah", style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(checked = descriptionVisible, onCheckedChange = { descriptionVisible = it })
                        }
                        if (translationVisible) {
                            Text("Translation language", fontWeight = FontWeight.SemiBold)
                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                TranslationLanguage.entries.sortedBy { if (it == TranslationLanguage.HINDI_ALRATV) 0 else 1 }.forEach { item ->
                                    if (language == item) {
                                        Button(onClick = { language = item }, modifier = Modifier.fillMaxWidth()) { Text(item.label) }
                                    } else {
                                        OutlinedButton(onClick = { language = item }, modifier = Modifier.fillMaxWidth()) { Text(item.label) }
                                    }
                                }
                            }
                            Text(
                                "Hindi editions: Azizul Haq Al-Omari and AlraTV (Quran-e-Maknoon; selected Surahs/Ayat). Urdu editions include Muhammad Junagarhi and other bundled editions. See source credits for details.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Offline content", fontWeight = FontWeight.Bold)
                        Text("Quran text and included translations are stored inside the app. No login, subscription or content sync is required.")
                    }
                }
            }
        }
      }
      NavigationBar {
        listOf("Home", "Surah", "Para", "Favourites", "More").forEach { section ->
          NavigationBarItem(
            selected = activeSection == section || (section == "More" && activeSection in listOf("AlraTV", "Settings", "Audio", "Tools", "Downloads", "Dua-e-Saifi", "Qaseeda", "Rukhsar-e-Riaz")),
            onClick = { activeSection = section },
            icon = { Text(when(section) { "Home" -> "⌂"; "Surah" -> "۞"; "Para" -> "▤"; "Favourites" -> "♡"; else -> "☰" }) },
            label = { Text(section) }
          )
        }
      }
    }

    if (showRukhsarReader) {
        RukhsarRiazReaderDialog(
            isUrdu = rukhsarUrdu,
            isDark = isDark,
            onDarkModeChange = onDarkModeChange,
            onDismiss = { showRukhsarReader = false }
        )
    }

    if (showReader) {
        val selectedLanguageCode = language.databaseKey
        QuranReaderDialog(
            title = selectedSurah?.name ?: selectedPara?.let { "Para ${it.number}" } ?: "Quran Reader",
            surahNumber = selectedSurah?.number,
            paraNumber = selectedPara?.number,
            selectedAyah = selectedAyah,
            language = selectedLanguageCode,
            translationVisible = translationVisible,
            descriptionVisible = descriptionVisible,
            isDark = isDark,
            onDarkModeChange = onDarkModeChange,
            onDismiss = { showReader = false; favouriteRefresh++ }
        )
    }

    if (showPicker) {
        val isPara = mode == ReadingMode.PARA
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text(if (isPara) "Select Para (Juz)" else "Select Surah") },
            text = {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    if (isPara) {
                        paras.forEach { para ->
                            Column(Modifier.fillMaxWidth().clickable {
                                selectedPara = para
                                selectedSurah = null
                                showPicker = false
                            }.padding(vertical = 10.dp, horizontal = 4.dp)) {
                                Text("Para ${para.number}", fontWeight = FontWeight.SemiBold)
                                Text("Starts at ${para.start}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    } else {
                        surahs.forEach { surah ->
                            Row(
                                Modifier.fillMaxWidth().clickable {
                                    selectedSurah = surah
                                    selectedPara = null
                                    selectedAyah = null
                                    showPicker = false
                                    if (mode == ReadingMode.AYAH) showAyahPicker = true
                                }.padding(vertical = 9.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${surah.number}. ${surah.name}", fontWeight = FontWeight.SemiBold)
                                    Text(surah.meaning, style = MaterialTheme.typography.bodySmall)
                                }
                                Text(surah.arabic, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showPicker = false }) { Text("Close") } }
        )
    }

    if (showAyahPicker && selectedSurah != null) {
        val surah = selectedSurah!!
        val count = ayahCounts[surah.number - 1]
        AlertDialog(
            onDismissRequest = { showAyahPicker = false },
            title = { Text("Select Ayah • ${surah.name}") },
            text = {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    (1..count).forEach { ayahNumber ->
                        Text(
                            "Ayah $ayahNumber",
                            modifier = Modifier.fillMaxWidth().clickable {
                                selectedAyah = ayahNumber
                                showAyahPicker = false
                                showReader = true
                            }.padding(vertical = 12.dp, horizontal = 8.dp),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAyahPicker = false }) { Text("Close") } }
        )
    }
}
