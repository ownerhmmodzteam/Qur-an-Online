package com.hmmodz.quran

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

private val Ink = Color(0xFFF4F5F7)
private val Muted = Color(0xFF9BA4B5)
private val Background = Color(0xFF090D14)
private val SurfaceOne = Color(0xFF121A27)
private val Accent = Color(0xFF86C8B5)
private val AccentDark = Color(0xFF244E4A)

class MainActivity : ComponentActivity() {
    private lateinit var store: LocalStore
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = LocalStore(applicationContext)
        setContent { QuranNativeApp(store) }
    }
}

private enum class Destination(val label: String) {
    HOME("Beranda"), EXPLORE("Jelajah"), HISTORY("Riwayat"), FAVORITES("Favorit"), PROFILE("Profil")
}

@Composable
private fun QuranNativeApp(store: LocalStore) {
    val scope = rememberCoroutineScope()
    val profile by store.profile.collectAsStateWithLifecycle(initialValue = LocalProfile())
    val favorites by store.favorites.collectAsStateWithLifecycle(initialValue = emptyList())
    val history by store.history.collectAsStateWithLifecycle(initialValue = emptyList())
    var destination by remember { mutableStateOf(Destination.HOME) }
    var selectedReciter by remember { mutableStateOf<Reciter?>(null) }
    var query by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedReciter != null || showSettings || destination != Destination.HOME) {
        when {
            selectedReciter != null -> selectedReciter = null
            showSettings -> showSettings = false
            else -> destination = Destination.HOME
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Background, surface = SurfaceOne, primary = Accent,
            onPrimary = Color(0xFF09201C), onBackground = Ink, onSurface = Ink,
            secondary = Color(0xFFB7C8E8), surfaceVariant = Color(0xFF1B2635)
        )
    ) {
        Surface(Modifier.fillMaxSize(), color = Background) {
            Column(Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = Triple(destination, selectedReciter, showSettings),
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "screen"
                ) { (screen, reciter, settings) ->
                    when {
                        settings -> SettingsScreen(profile, onBack = { showSettings = false }, onClear = {
                            scope.launch { store.clearLibrary() }
                        })
                        reciter != null -> ReciterScreen(
                            reciter = reciter,
                            isFavorite = favorites.any { it.reciterId == reciter.id },
                            onBack = { selectedReciter = null },
                            onFavorite = { scope.launch { store.toggleFavorite(reciter) } },
                            onPlay = { surah -> scope.launch { store.addHistory(reciter, surah) } }
                        )
                        else -> when (screen) {
                            Destination.HOME -> HomeScreen(profile, history, onExplore = { destination = Destination.EXPLORE },
                                onReciter = { selectedReciter = it }, onContinue = {
                                    val r = Reciters.firstOrNull { item -> item.id == it.reciterId }
                                    if (r != null) selectedReciter = r
                                })
                            Destination.EXPLORE -> ExploreScreen(query, { query = it }, onReciter = { selectedReciter = it })
                            Destination.HISTORY -> LibraryScreen("Riwayat terakhir", history.map {
                                LibraryRow(it.reciterName, "Surah ${it.surahNumber} • ${it.surahName}", it.reciterId)
                            }, emptyText = "Belum ada aktivitas mendengarkan.")
                            Destination.FAVORITES -> LibraryScreen("Qari favorit", favorites.map {
                                LibraryRow(it.name, it.origin, it.id)
                            }, emptyText = "Qari yang kamu simpan akan muncul di sini.", onItem = { id ->
                                selectedReciter = Reciters.firstOrNull { it.id == id }
                            })
                            Destination.PROFILE -> ProfileScreen(profile, history.size, favorites.size,
                                onSettings = { showSettings = true })
                        }
                    }
                }
                if (selectedReciter == null && !showSettings) {
                    NavigationBar(containerColor = SurfaceOne, tonalElevation = 0.dp) {
                        Destination.values().forEach { item ->
                            NavigationBarItem(
                                selected = destination == item,
                                onClick = { destination = item },
                                icon = {
                                    Icon(
                                        when (item) {
                                            Destination.HOME -> Icons.Filled.Home
                                            Destination.EXPLORE -> Icons.Filled.Explore
                                            Destination.HISTORY -> Icons.Filled.History
                                            Destination.FAVORITES -> Icons.Filled.Favorite
                                            Destination.PROFILE -> Icons.Filled.Person
                                        }, contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Accent, selectedTextColor = Accent,
                                    indicatorColor = AccentDark, unselectedIconColor = Muted,
                                    unselectedTextColor = Muted
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    if (!profile.onboardingComplete) {
        OnboardingScreen(
            initialName = profile.username,
            onFinish = { name ->
                scope.launch { store.saveProfile(name.trim(), true) }
            }
        )
    }
}

@Composable
private fun OnboardingScreen(initialName: String, onFinish: (String) -> Unit) {
    var page by remember { mutableIntStateOf(0) }
    var username by remember { mutableStateOf(initialName) }
    var error by remember { mutableStateOf("") }
    val titles = listOf("Ruang tenang untuk tilawah", "Temukan lantunan yang kamu suka", "Mulai dengan username")
    val descriptions = listOf(
        "Dengarkan Al-Qur’an dengan tampilan yang bersih, nyaman, dan fokus.",
        "Jelajahi qari, simpan pilihan, dan temukan kembali riwayat mendengarkanmu.",
        "Tidak perlu akun Google, email, atau kata sandi. Data disimpan di perangkat ini."
    )
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF183C3B), Background, Background))).padding(26.dp)) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(88.dp).clip(RoundedCornerShape(28.dp)).background(AccentDark), contentAlignment = Alignment.Center) {
                Text("۞", color = Accent, style = MaterialTheme.typography.displayMedium)
            }
            Spacer(Modifier.height(36.dp))
            Text(titles[page], style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(12.dp))
            Text(descriptions[page], color = Muted, style = MaterialTheme.typography.bodyLarge)
            if (page == 2) {
                Spacer(Modifier.height(24.dp))
                OutlinedTextField(
                    value = username, onValueChange = { username = it.lowercase().filter { c -> c.isLetterOrDigit() || c == '_' }.take(20); error = "" },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Username") }, singleLine = true,
                    supportingText = { Text(error.ifBlank { "3–20 karakter • huruf, angka, garis bawah" }) }
                )
            }
            Spacer(Modifier.height(28.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                repeat(3) { index ->
                    Box(Modifier.width(if (index == page) 24.dp else 7.dp).height(7.dp).clip(CircleShape).background(if (index == page) Accent else Color.DarkGray))
                }
            }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    if (page < 2) page++ else if (username.trim().length >= 3) onFinish(username.trim())
                    else error = "Username minimal 3 karakter."
                },
                modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent)
            ) { Text(if (page == 2) "Mulai menggunakan aplikasi" else "Lanjutkan") }
            if (page > 0) TextButton(onClick = { page-- }) { Text("Kembali", color = Muted) }
        }
    }
}

@Composable
private fun HomeScreen(
    profile: LocalProfile, history: List<HistoryEntity>, onExplore: () -> Unit,
    onReciter: (Reciter) -> Unit, onContinue: (HistoryEntity) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Assalamu’alaikum,", color = Muted, style = MaterialTheme.typography.bodyMedium)
                    Text(profile.username.ifBlank { "Pendengar" }, color = Ink, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
                Box(Modifier.size(46.dp).clip(CircleShape).background(AccentDark), contentAlignment = Alignment.Center) {
                    Text(profile.username.take(1).uppercase().ifBlank { "۞" }, color = Accent, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Color(0xFF234E4A), Color(0xFF142B35)))).padding(22.dp)) {
                Text("WAKTU UNTUK JEDA", color = Accent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Text("Tenangkan hati
bersama Al-Qur’an", color = Ink, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("Pilih lantunan, tarik napas, dan nikmati setiap ayat.", color = Color(0xFFD1E0DC))
                Spacer(Modifier.height(18.dp))
                FilledTonalButton(onClick = onExplore, colors = ButtonDefaults.filledTonalButtonColors(containerColor = Accent, contentColor = Color(0xFF09201C))) {
                    Text("Jelajahi qari"); Icon(Icons.Filled.ArrowForward, null, Modifier.padding(start = 8.dp))
                }
            }
        }
        if (history.isNotEmpty()) {
            item { SectionHeading("Lanjutkan mendengarkan", "Terakhir diputar") }
            item {
                val last = history.first()
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(SurfaceOne).clickable { onContinue(last) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    AlbumMark(last.reciterName)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(last.reciterName, fontWeight = FontWeight.SemiBold, color = Ink)
                        Text("Surah ${last.surahNumber} • ${last.surahName}", color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(Icons.Filled.PlayCircle, null, tint = Accent, modifier = Modifier.size(32.dp))
                }
            }
        }
        item { SectionHeading("Pilihan qari", "Koleksi") }
        items(Reciters.take(4)) { reciter -> ReciterCard(reciter, onClick = { onReciter(reciter) }) }
        item { Text("Semua aktivitas dan preferensi tersimpan secara lokal di perangkat.", color = Muted, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun ExploreScreen(query: String, onQuery: (String) -> Unit, onReciter: (Reciter) -> Unit) {
    val filtered = Reciters.filter { it.name.contains(query, true) || it.origin.contains(query, true) }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Text("Jelajah", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(top = 26.dp, bottom = 16.dp))
        OutlinedTextField(query, onQuery, Modifier.fillMaxWidth(), placeholder = { Text("Cari nama qari…") }, leadingIcon = { Icon(Icons.Filled.Search, null) }, singleLine = true)
        LazyColumn(contentPadding = PaddingValues(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filtered) { ReciterCard(it) { onReciter(it) } }
        }
    }
}

@Composable
private fun ReciterScreen(reciter: Reciter, isFavorite: Boolean, onBack: () -> Unit, onFavorite: () -> Unit, onPlay: (Surah) -> Unit) {
    var search by remember { mutableStateOf("") }
    val surahs = Surahs.filter { it.name.contains(search, true) || it.number.toString().contains(search) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, null, tint = Ink) }
            Text("Detail qari", Modifier.weight(1f), color = Ink, fontWeight = FontWeight.SemiBold)
            IconButton(onClick = onFavorite) { Icon(if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, null, tint = if (isFavorite) Accent else Muted) }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            AlbumMark(reciter.name, 94)
            Spacer(Modifier.height(14.dp))
            Text(reciter.name, color = Ink, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(reciter.origin, color = Muted)
            Spacer(Modifier.height(20.dp))
            OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), placeholder = { Text("Cari surah…") }, leadingIcon = { Icon(Icons.Filled.Search, null) }, singleLine = true)
        }
        Text("Daftar surah", color = Ink, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 22.dp, top = 22.dp, bottom = 8.dp))
        LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            items(surahs) { surah ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { onPlay(surah) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(surah.number.toString().padStart(2, '0'), color = Accent, fontWeight = FontWeight.Bold, modifier = Modifier.width(42.dp))
                    Column(Modifier.weight(1f)) {
                        Text(surah.name, color = Ink, fontWeight = FontWeight.SemiBold)
                        Text("${surah.verses} ayat", color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(Icons.Filled.PlayCircleOutline, null, tint = Accent)
                }
            }
        }
    }
}

@Composable
private fun LibraryScreen(title: String, rows: List<LibraryRow>, emptyText: String, onItem: ((String) -> Unit)? = null) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Text(title, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(top = 26.dp, bottom = 18.dp))
        if (rows.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.LibraryMusic, null, tint = Muted, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(12.dp))
                    Text(emptyText, color = Muted)
                }
            }
        } else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(rows) { row ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(SurfaceOne).clickable(enabled = onItem != null) { onItem?.invoke(row.id) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    AlbumMark(row.title)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(row.title, color = Ink, fontWeight = FontWeight.SemiBold)
                        Text(row.subtitle, color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileScreen(profile: LocalProfile, historyCount: Int, favoriteCount: Int, onSettings: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(22.dp)) {
        Text("Profil", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(top = 12.dp, bottom = 24.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(SurfaceOne).padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            AlbumMark(profile.username.ifBlank { "Q" }, 62)
            Column(Modifier.padding(start = 14.dp)) {
                Text("@${profile.username}", color = Ink, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                Text("Profil lokal", color = Muted)
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("Riwayat", historyCount.toString(), Modifier.weight(1f))
            StatCard("Favorit", favoriteCount.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(SurfaceOne).clickable(onClick = onSettings).padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Settings, null, tint = Accent)
            Text("Pengaturan & penyimpanan", Modifier.weight(1f).padding(start = 14.dp), color = Ink)
            Icon(Icons.Filled.ChevronRight, null, tint = Muted)
        }
        Spacer(Modifier.height(16.dp))
        Text("Tidak menggunakan akun cloud. Username, riwayat, dan favorit hanya berada di perangkat ini.", color = Muted, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SettingsScreen(profile: LocalProfile, onBack: () -> Unit, onClear: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, null, tint = Ink) }
            Text("Pengaturan", color = Ink, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(20.dp))
        Text("PENYIMPANAN", color = Accent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Text("Semua data aplikasi disimpan secara lokal. Menghapus data akan menghilangkan riwayat dan favorit di perangkat ini.", color = Muted, modifier = Modifier.padding(vertical = 12.dp))
        OutlinedButton(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.DeleteOutline, null); Text(" Hapus riwayat dan favorit")
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Hapus data lokal?") },
        text = { Text("Riwayat dan daftar favorit akan dihapus dari perangkat ini.") },
        confirmButton = { TextButton(onClick = { onClear(); confirm = false }) { Text("Hapus") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Batal") } }
    )
}

@Composable
private fun ReciterCard(reciter: Reciter, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(SurfaceOne).clickable(onClick = onClick).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        AlbumMark(reciter.name)
        Column(Modifier.weight(1f).padding(horizontal = 13.dp)) {
            Text(reciter.name, color = Ink, fontWeight = FontWeight.SemiBold)
            Text(reciter.origin, color = Muted, style = MaterialTheme.typography.bodySmall)
        }
        Icon(Icons.Filled.ChevronRight, null, tint = Muted)
    }
}

@Composable
private fun AlbumMark(label: String, size: Int = 50) {
    Box(Modifier.size(size.dp).clip(RoundedCornerShape((size / 3).dp)).background(Brush.linearGradient(listOf(AccentDark, Color(0xFF1C3440)))), contentAlignment = Alignment.Center) {
        Text(label.take(1).uppercase(), color = Accent, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun SectionHeading(title: String, action: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), color = Ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(action, color = Accent, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(20.dp)).background(SurfaceOne).padding(16.dp)) {
        Text(value, color = Ink, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(label, color = Muted)
    }
}

private data class Reciter(val id: String, val name: String, val origin: String)
private data class Surah(val number: Int, val name: String, val verses: Int)
private data class LibraryRow(val title: String, val subtitle: String, val id: String)

private val Reciters = listOf(
    Reciter("abdul-basit", "Abdul Basit Abdus Samad", "Mesir"),
    Reciter("mishary", "Mishary Rashid Alafasy", "Kuwait"),
    Reciter("maher", "Maher Al Muaiqly", "Arab Saudi"),
    Reciter("sudais", "Abdurrahman As-Sudais", "Arab Saudi"),
    Reciter("hussary", "Mahmoud Khalil Al-Hussary", "Mesir"),
    Reciter("minshawi", "Mohamed Siddiq Al-Minshawi", "Mesir")
)
private val Surahs = listOf(
    Surah(1,"Al-Fatihah",7),Surah(2,"Al-Baqarah",286),Surah(3,"Ali 'Imran",200),Surah(4,"An-Nisa",176),
    Surah(5,"Al-Ma'idah",120),Surah(6,"Al-An'am",165),Surah(7,"Al-A'raf",206),Surah(8,"Al-Anfal",75),
    Surah(9,"At-Taubah",129),Surah(10,"Yunus",109),Surah(11,"Hud",123),Surah(12,"Yusuf",111),
    Surah(13,"Ar-Ra'd",43),Surah(14,"Ibrahim",52),Surah(15,"Al-Hijr",99),Surah(16,"An-Nahl",128),
    Surah(17,"Al-Isra",111),Surah(18,"Al-Kahf",110),Surah(19,"Maryam",98),Surah(20,"Ta-Ha",135),
    Surah(21,"Al-Anbiya",112),Surah(22,"Al-Hajj",78),Surah(23,"Al-Mu'minun",118),Surah(24,"An-Nur",64),
    Surah(25,"Al-Furqan",77),Surah(26,"Ash-Shu'ara",227),Surah(27,"An-Naml",93),Surah(28,"Al-Qasas",88),
    Surah(29,"Al-'Ankabut",69),Surah(30,"Ar-Rum",60),Surah(31,"Luqman",34),Surah(32,"As-Sajdah",30),
    Surah(33,"Al-Ahzab",73),Surah(34,"Saba",54),Surah(35,"Fatir",45),Surah(36,"Ya-Sin",83),
    Surah(37,"As-Saffat",182),Surah(38,"Sad",88),Surah(39,"Az-Zumar",75),Surah(40,"Ghafir",85),
    Surah(41,"Fussilat",54),Surah(42,"Ash-Shura",53),Surah(43,"Az-Zukhruf",89),Surah(44,"Ad-Dukhan",59),
    Surah(45,"Al-Jathiyah",37),Surah(46,"Al-Ahqaf",35),Surah(47,"Muhammad",38),Surah(48,"Al-Fath",29),
    Surah(49,"Al-Hujurat",18),Surah(50,"Qaf",45),Surah(51,"Adh-Dhariyat",60),Surah(52,"At-Tur",49),
    Surah(53,"An-Najm",62),Surah(54,"Al-Qamar",55),Surah(55,"Ar-Rahman",78),Surah(56,"Al-Waqi'ah",96),
    Surah(57,"Al-Hadid",29),Surah(58,"Al-Mujadilah",22),Surah(59,"Al-Hashr",24),Surah(60,"Al-Mumtahanah",13),
    Surah(61,"As-Saff",14),Surah(62,"Al-Jumu'ah",11),Surah(63,"Al-Munafiqun",11),Surah(64,"At-Taghabun",18),
    Surah(65,"At-Talaq",12),Surah(66,"At-Tahrim",12),Surah(67,"Al-Mulk",30),Surah(68,"Al-Qalam",52),
    Surah(69,"Al-Haqqah",52),Surah(70,"Al-Ma'arij",44),Surah(71,"Nuh",28),Surah(72,"Al-Jinn",28),
    Surah(73,"Al-Muzzammil",20),Surah(74,"Al-Muddaththir",56),Surah(75,"Al-Qiyamah",40),Surah(76,"Al-Insan",31),
    Surah(77,"Al-Mursalat",50),Surah(78,"An-Naba",40),Surah(79,"An-Nazi'at",46),Surah(80,"'Abasa",42),
    Surah(81,"At-Takwir",29),Surah(82,"Al-Infitar",19),Surah(83,"Al-Mutaffifin",36),Surah(84,"Al-Inshiqaq",25),
    Surah(85,"Al-Buruj",22),Surah(86,"At-Tariq",17),Surah(87,"Al-A'la",19),Surah(88,"Al-Ghashiyah",26),
    Surah(89,"Al-Fajr",30),Surah(90,"Al-Balad",20),Surah(91,"Ash-Shams",15),Surah(92,"Al-Lail",21),
    Surah(93,"Ad-Duha",11),Surah(94,"Ash-Sharh",8),Surah(95,"At-Tin",8),Surah(96,"Al-'Alaq",19),
    Surah(97,"Al-Qadr",5),Surah(98,"Al-Bayyinah",8),Surah(99,"Az-Zalzalah",8),Surah(100,"Al-'Adiyat",11),
    Surah(101,"Al-Qari'ah",11),Surah(102,"At-Takathur",8),Surah(103,"Al-'Asr",3),Surah(104,"Al-Humazah",9),
    Surah(105,"Al-Fil",5),Surah(106,"Quraysh",4),Surah(107,"Al-Ma'un",7),Surah(108,"Al-Kawthar",3),
    Surah(109,"Al-Kafirun",6),Surah(110,"An-Nasr",3),Surah(111,"Al-Masad",5),Surah(112,"Al-Ikhlas",4),
    Surah(113,"Al-Falaq",5),Surah(114,"An-Nas",6)
)
