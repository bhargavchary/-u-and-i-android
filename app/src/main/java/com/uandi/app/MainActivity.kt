package com.uandi.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private data class PaperTheme(val name: String, val paper: Color, val ink: Color, val accent: Color, val subtitle: String)
private val paperThemes = listOf(
    PaperTheme("Pink Paradise", Color(0xFFFFE5EC), Color(0xFF563B45), Color(0xFFB96D85), "soft pinks & little hearts"),
    PaperTheme("Vanilla Cream", Color(0xFFFFF1D9), Color(0xFF5B4938), Color(0xFFB88C54), "warm, cosy and calm"),
    PaperTheme("Little Garden", Color(0xFFE8F1DF), Color(0xFF405342), Color(0xFF6F9876), "a tiny green escape"),
    PaperTheme("Dreamy Lavender", Color(0xFFEEE8FF), Color(0xFF4C4264), Color(0xFF8A78B7), "lavender daydreams"),
    PaperTheme("Teddy Love", Color(0xFFF1E4D8), Color(0xFF5C473B), Color(0xFFAC8068), "warm hugs, always"),
    PaperTheme("Cloud Nine", Color(0xFFE4F1F8), Color(0xFF3E5360), Color(0xFF6C9DB5), "somewhere above the clouds")
)
private data class Paper(val id: String, val title: String, val body: String, val theme: Int, val updated: Long = System.currentTimeMillis())
private data class InkStroke(val points: List<Offset>, val color: Color, val width: Float = 5f)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { UAndIApp(this) }
    }
}

private fun loadPapers(context: Context): List<Paper> {
    val raw = context.getSharedPreferences("uandi", Context.MODE_PRIVATE).getString("papers", null)
    if (raw == null) return listOf(
        Paper("welcome", "A little reminder", "You make ordinary days feel special. ♡", 0),
        Paper("weekend", "Our kind of weekend", "Coffee, a long drive, and absolutely no rush.", 1),
        Paper("tiny", "Tiny things", "Add the little moments you don't want to forget.", 2)
    )
    return try {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Paper(o.getString("id"), o.getString("title"), o.getString("body"), o.optInt("theme", 0), o.optLong("updated"))
        }
    } catch (_: Exception) { emptyList() }
}

private fun savePapers(context: Context, papers: List<Paper>) {
    val arr = JSONArray()
    papers.forEach { p ->
        arr.put(JSONObject().put("id", p.id).put("title", p.title).put("body", p.body).put("theme", p.theme).put("updated", p.updated))
    }
    context.getSharedPreferences("uandi", Context.MODE_PRIVATE).edit().putString("papers", arr.toString()).apply()
}

@Composable
private fun UAndIApp(context: Context) {
    var papers by remember { mutableStateOf(loadPapers(context)) }
    var editing by remember { mutableStateOf<Paper?>(null) }
    var showThemes by remember { mutableStateOf(false) }
    var selectedTheme by remember { mutableIntStateOf(0) }
    val theme = paperThemes[selectedTheme.coerceIn(paperThemes.indices)]
    MaterialTheme(colorScheme = lightColorScheme(
        primary = Color(0xFF9B6575), onPrimary = Color.White,
        background = Color(0xFFFFFAF8), surface = Color(0xFFFFFAF8),
        onSurface = Color(0xFF49383D), secondary = Color(0xFFB98291)
    )) {
        if (editing != null) {
            PaperEditor(
                initial = editing!!,
                onClose = { editing = null },
                onSave = { paper ->
                    papers = listOf(paper) + papers.filterNot { it.id == paper.id }
                    savePapers(context, papers)
                    editing = null
                },
                onThemes = { showThemes = true }
            )
        } else {
            HomeScreen(
                papers = papers,
                onNew = { editing = Paper(UUID.randomUUID().toString(), "", "", selectedTheme) },
                onOpen = { editing = it },
                onThemes = { showThemes = true },
                onDelete = { p -> papers = papers.filterNot { it.id == p.id }; savePapers(context, papers) }
            )
        }
        if (showThemes) {
            ThemePicker(selected = selectedTheme, onSelect = { selectedTheme = it; if (editing != null) editing = editing!!.copy(theme = it); showThemes = false }, onDismiss = { showThemes = false })
        }
    }
}

@Composable
private fun HomeScreen(
    papers: List<Paper>,
    onNew: () -> Unit,
    onOpen: (Paper) -> Unit,
    onThemes: () -> Unit,
    onDelete: (Paper) -> Unit
) {
    Scaffold(
        containerColor = Color(0xFFFFFAF8),
        floatingActionButton = {
            FloatingActionButton(onClick = onNew, containerColor = Color(0xFF9B6575), contentColor = Color.White, shape = RoundedCornerShape(22.dp)) {
                Icon(Icons.Default.Add, contentDescription = "Create a paper")
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 22.dp)) {
            Spacer(Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("U & I", fontSize = 36.sp, fontWeight = FontWeight.Bold, color = Color(0xFF513B42), letterSpacing = (-1).sp)
                    Text("your little shared corner", color = Color(0xFF927C82), fontSize = 14.sp)
                }
                IconButton(onClick = onThemes) {
                    Icon(Icons.Default.Palette, contentDescription = "Choose a theme", tint = Color(0xFFB96D85), modifier = Modifier.size(27.dp))
                }
                Icon(Icons.Default.Favorite, contentDescription = null, tint = Color(0xFFD88FA4), modifier = Modifier.size(25.dp))
            }
            Spacer(Modifier.height(28.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("YOUR LITTLE PAPERS", fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold, color = Color(0xFF9B858B))
                Spacer(Modifier.weight(1f))
                Text("${papers.size} saved", fontSize = 11.sp, color = Color(0xFFAA969B))
            }
            Spacer(Modifier.height(14.dp))
            if (papers.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("♡", fontSize = 42.sp, color = Color(0xFFD89AAA))
                        Text("A blank page, just for you two", color = Color(0xFF806D73))
                        Text("Tap + to make your first paper", color = Color(0xFFAA969B), fontSize = 12.sp)
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(bottom = 100.dp)) {
                    items(papers, key = { it.id }) { paper ->
                        val t = paperThemes[paper.theme.coerceIn(paperThemes.indices)]
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(t.paper)
                                .clickable { onOpen(paper) }.padding(20.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(paper.title.ifBlank { "Untitled paper" }, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = t.ink, modifier = Modifier.weight(1f))
                                Text("♡", color = t.accent, fontSize = 23.sp)
                            }
                            Spacer(Modifier.height(9.dp))
                            Text(paper.body.ifBlank { "A little space waiting for your words…" }, fontSize = 14.sp, lineHeight = 21.sp, color = t.ink.copy(alpha = 0.86f), maxLines = 4)
                            Spacer(Modifier.height(15.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("made with love  ·  tap to open", fontSize = 10.sp, color = t.ink.copy(alpha = 0.62f), modifier = Modifier.weight(1f))
                                Text("✦", color = t.accent)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaperEditor(initial: Paper, onClose: () -> Unit, onSave: (Paper) -> Unit, onThemes: () -> Unit) {
    var title by remember(initial.id) { mutableStateOf(initial.title) }
    var body by remember(initial.id) { mutableStateOf(initial.body) }
    var themeIndex by remember(initial.id, initial.theme) { mutableIntStateOf(initial.theme.coerceIn(paperThemes.indices)) }
    var drawing by remember { mutableStateOf(false) }
    var strokes by remember { mutableStateOf(listOf<InkStroke>()) }
    var currentPoints by remember { mutableStateOf(listOf<Offset>()) }
    val t = paperThemes[themeIndex]
    BackHandler { if (drawing) drawing = false else onClose() }
    Scaffold(
        containerColor = t.paper,
        topBar = {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = t.ink) }
                Text("YOUR PAPER", fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold, color = t.ink.copy(alpha = .65f), modifier = Modifier.weight(1f))
                IconButton(onClick = onThemes) { Icon(Icons.Default.Palette, contentDescription = "Paper themes", tint = t.accent) }
                TextButton(onClick = { onSave(initial.copy(title = title.trim(), body = body, theme = themeIndex, updated = System.currentTimeMillis())) }) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Save", color = t.accent, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        bottomBar = {
            Surface(color = t.paper, shadowElevation = 8.dp) {
                Row(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ToolButton("Aa", "Text style") { body += if (body.isBlank()) "A little thought…\n" else "\nA little thought…\n" }
                    ToolIcon(Icons.AutoMirrored.Filled.FormatListBulleted, "Bullet list") { body += if (body.isBlank()) "• " else "\n• " }
                    ToolIcon(Icons.Default.Check, "Checklist") { body += if (body.isBlank()) "☐ " else "\n☐ " }
                    ToolIcon(Icons.Default.Brush, "Draw") { drawing = !drawing }
                    ToolIcon(Icons.Default.Palette, "Paper colour") { onThemes() }
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 22.dp)) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("✿", color = t.accent, fontSize = 17.sp)
                Spacer(Modifier.width(8.dp))
                Text("a little note from us", color = t.ink.copy(alpha = .6f), fontSize = 12.sp, fontFamily = FontFamily.Cursive)
            }
            Spacer(Modifier.height(18.dp))
            BasicTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                textStyle = TextStyle(fontSize = 27.sp, fontWeight = FontWeight.SemiBold, color = t.ink, lineHeight = 34.sp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                decorationBox = { inner ->
                    Box {
                        if (title.isEmpty()) Text("Give this page a title…", fontSize = 27.sp, fontWeight = FontWeight.SemiBold, color = t.ink.copy(alpha = .35f))
                        inner()
                    }
                }
            )
            Spacer(Modifier.height(18.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(t.accent.copy(alpha = .25f)))
            Spacer(Modifier.height(18.dp))
            if (!drawing) {
                BasicTextField(
                    value = body,
                    onValueChange = { body = it },
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    textStyle = TextStyle(fontSize = 17.sp, lineHeight = 29.sp, color = t.ink, fontFamily = FontFamily.SansSerif),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    decorationBox = { inner ->
                        Box {
                            if (body.isEmpty()) Text("Write your heart out…\n\nLittle memories, plans, silly thoughts, love notes. This page is yours. ♡", fontSize = 17.sp, lineHeight = 29.sp, color = t.ink.copy(alpha = .38f))
                            inner()
                        }
                    }
                )
            } else {
                Text("DRAW SOMETHING FOR EACH OTHER", fontSize = 10.sp, letterSpacing = 1.4.sp, color = t.ink.copy(alpha = .65f), fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Canvas(
                    Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = .48f))
                        .pointerInput(drawing) {
                            detectDragGestures(
                                onDragStart = { currentPoints = listOf(it) },
                                onDrag = { change, _ -> currentPoints = currentPoints + change.position },
                                onDragEnd = {
                                    if (currentPoints.isNotEmpty()) strokes = strokes + InkStroke(currentPoints, t.accent)
                                    currentPoints = emptyList()
                                }
                            )
                        }
                ) {
                    (strokes + listOfNotNull(if (currentPoints.isNotEmpty()) InkStroke(currentPoints, t.accent) else null)).forEach { stroke ->
                        if (stroke.points.size > 1) {
                            val path = Path().apply {
                                moveTo(stroke.points.first().x, stroke.points.first().y)
                                stroke.points.drop(1).forEach { lineTo(it.x, it.y) }
                            }
                            drawPath(path, stroke.color, style = Stroke(width = stroke.width, cap = StrokeCap.Round))
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { strokes = strokes.dropLast(1) }) { Icon(Icons.Default.Undo, null); Text("Undo") }
                    TextButton(onClick = { strokes = emptyList() }) { Icon(Icons.Default.Close, null); Text("Clear") }
                }
                Text("Drawing is a canvas preview in this milestone; saving ink into the paper is next.", color = t.ink.copy(alpha = .55f), fontSize = 10.sp)
            }
            Spacer(Modifier.height(12.dp))
            Text("♡  just between us", color = t.accent, fontSize = 12.sp, fontFamily = FontFamily.Cursive, modifier = Modifier.align(Alignment.End))
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ToolButton(label: String, description: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onClick() }.padding(horizontal = 9.dp, vertical = 4.dp)) {
        Text(label, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        Text(description, fontSize = 9.sp)
    }
}

@Composable
private fun ToolIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onClick() }.padding(horizontal = 8.dp, vertical = 4.dp)) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(21.dp))
        Text(description, fontSize = 9.sp)
    }
}

@Composable
private fun ThemePicker(selected: Int, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFFFFAF8),
        title = { Text("Choose your little world", fontWeight = FontWeight.SemiBold, color = Color(0xFF513B42)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                paperThemes.forEachIndexed { index, t ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(t.paper)
                            .clickable { onSelect(index) }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(34.dp).clip(CircleShape).background(t.accent))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t.name, fontWeight = FontWeight.SemiBold, color = t.ink)
                            Text(t.subtitle, fontSize = 10.sp, color = t.ink.copy(alpha = .7f))
                        }
                        if (selected == index) Icon(Icons.Default.Check, contentDescription = "Selected", tint = t.accent)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}
