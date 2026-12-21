package com.omid.lexiflow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import com.omid.lexiflow.data.*
import kotlinx.coroutines.launch

private val Ink = Color(0xFF17233C)
private val Violet = Color(0xFF6D5CE8)
private val Canvas = Color(0xFFF5F6FB)
private val Muted = Color(0xFF78839A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = AppDatabase.get(this)
        setContent { LexiFlowApp(db.cards()) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LexiFlowApp(dao: FlashcardDao) {
    val cards by dao.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }
    var activeCard by remember { mutableStateOf<Flashcard?>(null) }
    var revealed by remember { mutableStateOf(false) }
    var reviewQueue by remember { mutableStateOf<List<Flashcard>>(emptyList()) }
    var reviewIndex by remember { mutableIntStateOf(0) }

    MaterialTheme(colorScheme = lightColorScheme(primary = Violet, background = Canvas, surface = Color.White)) {
        Scaffold(
            containerColor = Canvas,
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("LexiFlow", color = Ink, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp) },
                    navigationIcon = { Icon(Icons.Default.AutoAwesome, null, tint = Violet, modifier = Modifier.padding(start = 18.dp)) },
                    actions = { Text("MULTILINGUAL", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 16.dp)) }
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    listOf("Today", "Decks", "Progress").forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = tab == index, onClick = { tab = index },
                            icon = { Icon(listOf(Icons.Default.School, Icons.Default.Folder, Icons.Default.Insights)[index], null) },
                            label = { Text(label) }
                        )
                    }
                }
            },
            floatingActionButton = {
                if (tab != 2 && activeCard == null) FloatingActionButton(
                    onClick = { showAdd = true }, containerColor = Violet, contentColor = Color.White
                ) { Icon(Icons.Default.Add, "Add card") }
            }
        ) { padding ->
            when {
                activeCard != null -> ReviewScreen(
                    card = activeCard!!, revealed = revealed,
                    onReveal = { revealed = true },
                    onGrade = { rating ->
                        scope.launch {
                            val updated = Scheduler.grade(activeCard!!, rating)
                            dao.update(updated)
                            val next = reviewQueue.getOrNull(reviewIndex + 1)
                            activeCard = next
                            reviewIndex++
                            revealed = false
                        }
                    },
                    onClose = { activeCard = null; revealed = false },
                    modifier = Modifier.padding(padding)
                )
                tab == 0 -> TodayScreen(
                    cards = cards,
                    onStart = {
                        scope.launch {
                            val due = dao.dueCards(System.currentTimeMillis(), 100)
                            reviewQueue = due
                            reviewIndex = 0
                            activeCard = due.firstOrNull()
                            revealed = false
                        }
                    },
                    onAdd = { showAdd = true },
                    modifier = Modifier.padding(padding)
                )
                tab == 1 -> DecksScreen(cards, onAdd = { showAdd = true }, modifier = Modifier.padding(padding))
                else -> ProgressScreen(cards, modifier = Modifier.padding(padding))
            }
        }
        if (showAdd) AddCardDialog(onDismiss = { showAdd = false }, onSave = { card ->
            scope.launch { dao.insert(card) }
            showAdd = false
        })
    }
}

@Composable
fun TodayScreen(cards: List<Flashcard>, onStart: () -> Unit, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val due = cards.count { it.dueAt <= System.currentTimeMillis() }
    val learned = cards.count { it.repetitions > 0 }
    Column(modifier.fillMaxSize().padding(horizontal = 20.dp).padding(top = 18.dp)) {
        Text("YOUR DAILY PRACTICE", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(8.dp))
        Text("Small sessions.\nLasting vocabulary.", color = Ink, fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("DUE TODAY", due.toString(), Modifier.weight(1f))
            StatTile("IN YOUR LIBRARY", cards.size.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(18.dp))
        Card(shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = Ink), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, null, tint = Color(0xFFC9C2FF))
                    Spacer(Modifier.width(8.dp))
                    Text("DAILY REVIEW", color = Color(0xFFC9C2FF), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
                Spacer(Modifier.height(16.dp))
                Text("$due cards are ready", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("Review at your pace. Your schedule adapts as you learn.", color = Color(0xFFB8C0D2), fontSize = 13.sp)
                Spacer(Modifier.height(20.dp))
                Button(onClick = onStart, enabled = due > 0, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8C7DFF)), modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(15.dp)) {
                    Text(if (due > 0) "Start review" else "You're all caught up", fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("YOUR MOMENTUM", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
        Spacer(Modifier.height(10.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CheckCircle, null, tint = Violet, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("$learned words in progress", color = Ink, fontWeight = FontWeight.Bold)
                    Text("Keep reviews short and consistent.", color = Muted, fontSize = 12.sp)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("A good time to add a few new words.", color = Muted, fontSize = 13.sp, modifier = Modifier.clickable { onAdd() })
    }
}

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(label, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.height(6.dp))
            Text(value, color = Ink, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
fun DecksScreen(cards: List<Flashcard>, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val decks = cards.groupBy { it.deck }
    Column(modifier.fillMaxSize().padding(20.dp)) {
        Text("Your decks", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
        Text("${cards.size} cards across ${decks.size} decks", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(16.dp))
        if (decks.isEmpty()) EmptyState("Your vocabulary library starts here", "Add your first word or phrase.", onAdd)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(decks.entries.toList()) { entry ->
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).background(Color(0xFFEDEBFF), CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Bookmarks, null, tint = Violet)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(entry.key, color = Ink, fontWeight = FontWeight.Bold)
                            Text("${entry.value.size} cards", color = Muted, fontSize = 12.sp)
                        }
                        Text("›", color = Violet, fontSize = 25.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun ProgressScreen(cards: List<Flashcard>, modifier: Modifier = Modifier) {
    val mastered = cards.count { it.box >= 4 }
    val learning = cards.count { it.box in 2..3 }
    val new = cards.count { it.repetitions == 0 }
    Column(modifier.fillMaxSize().padding(20.dp)) {
        Text("Your progress", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
        Text("A clear view of your growing vocabulary.", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(20.dp))
        listOf("New" to new, "Learning" to learning, "Nearly mastered" to mastered).forEach { (name, count) ->
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(name, color = Ink, fontWeight = FontWeight.SemiBold)
                        Text(count.toString(), color = Violet, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(progress = { if (cards.isEmpty()) 0f else count.toFloat() / cards.size }, modifier = Modifier.fillMaxWidth(), color = Violet, trackColor = Color(0xFFE9EAF1))
                }
            }
        }
    }
}

@Composable
fun ReviewScreen(card: Flashcard, revealed: Boolean, onReveal: () -> Unit, onGrade: (Rating) -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(20.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("REVIEW  •  BOX ${card.box}/5", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("Close", color = Violet, modifier = Modifier.clickable { onClose() })
        }
        Spacer(Modifier.height(22.dp))
        LinearProgressIndicator(progress = { 0.35f }, modifier = Modifier.fillMaxWidth(), color = Violet, trackColor = Color(0xFFE5E6EE))
        Spacer(Modifier.height(24.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(28.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text(card.deck.uppercase(), color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(28.dp))
                Text(card.term, color = Ink, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
                if (revealed) {
                    Spacer(Modifier.height(24.dp))
                    HorizontalDivider(color = Color(0xFFE9EAF1))
                    Spacer(Modifier.height(20.dp))
                    Text(card.meaning, color = Violet, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    if (card.definition.isNotBlank()) Text(card.definition, color = Ink, fontSize = 15.sp)
                    if (card.example.isNotBlank()) {
                        Spacer(Modifier.height(16.dp))
                        Text("EXAMPLE", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(card.example, color = Ink, fontSize = 14.sp)
                    }
                } else {
                    Spacer(Modifier.height(14.dp))
                    Text("${card.languageFrom} → ${card.languageTo}", color = Muted, fontSize = 12.sp)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        if (!revealed) {
            Button(onClick = onReveal, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp)) { Text("Reveal answer") }
        } else {
            Text("How well did you remember?", color = Muted, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                GradeButton("Again", "10 min", Color(0xFFC64F68), Modifier.weight(1f)) { onGrade(Rating.AGAIN) }
                GradeButton("Hard", "1 day+", Color(0xFFD58A37), Modifier.weight(1f)) { onGrade(Rating.HARD) }
                GradeButton("Good", "Next step", Color(0xFF398A72), Modifier.weight(1f)) { onGrade(Rating.GOOD) }
                GradeButton("Easy", "Longer", Violet, Modifier.weight(1f)) { onGrade(Rating.EASY) }
            }
        }
    }
}

@Composable
fun GradeButton(title: String, sub: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = modifier.height(62.dp), contentPadding = PaddingValues(2.dp), colors = ButtonDefaults.buttonColors(containerColor = color), shape = RoundedCornerShape(13.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(sub, fontSize = 8.sp)
        }
    }
}

@Composable
fun AddCardDialog(onDismiss: () -> Unit, onSave: (Flashcard) -> Unit) {
    var term by remember { mutableStateOf("") }
    var meaning by remember { mutableStateOf("") }
    var definition by remember { mutableStateOf("") }
    var example by remember { mutableStateOf("") }
    var deck by remember { mutableStateOf("General") }
    var from by remember { mutableStateOf("English") }
    var to by remember { mutableStateOf("Persian") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New vocabulary card", color = Ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(term, { term = it }, label = { Text("Word or phrase *") }, singleLine = true)
                OutlinedTextField(meaning, { meaning = it }, label = { Text("Translation / meaning") }, singleLine = true)
                OutlinedTextField(definition, { definition = it }, label = { Text("Definition") })
                OutlinedTextField(example, { example = it }, label = { Text("Example sentence") })
                OutlinedTextField(deck, { deck = it }, label = { Text("Deck") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(from, { from = it }, label = { Text("From") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(to, { to = it }, label = { Text("To") }, modifier = Modifier.weight(1f), singleLine = true)
                }
            }
        },
        confirmButton = { TextButton(onClick = { if (term.isNotBlank()) onSave(Flashcard(term = term.trim(), meaning = meaning.trim(), definition = definition.trim(), example = example.trim(), deck = deck.ifBlank { "General" }, languageFrom = from, languageTo = to)) }, enabled = term.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun EmptyState(title: String, subtitle: String, onAdd: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = Ink, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        Text("Add a card +", color = Violet, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onAdd() })
    }
}
