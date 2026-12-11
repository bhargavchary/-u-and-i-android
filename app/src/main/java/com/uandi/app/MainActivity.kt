package com.uandi.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private data class PaletteTheme(val name: String, val background: Color, val paper: Color, val ink: Color, val accent: Color)
private val palettes = listOf(
    PaletteTheme("Rose", Color(0xFFF7F0F1), Color(0xFFF0DDE1), Color(0xFF382C30), Color(0xFF9C5367)),
    PaletteTheme("Sand", Color(0xFFF6F2EA), Color(0xFFECE3D3), Color(0xFF39342C), Color(0xFF96794D)),
    PaletteTheme("Sage", Color(0xFFF0F3EF), Color(0xFFE0E9DF), Color(0xFF29372D), Color(0xFF587B60)),
    PaletteTheme("Lilac", Color(0xFFF2F0F7), Color(0xFFE7E1F0), Color(0xFF342F40), Color(0xFF76649A)),
    PaletteTheme("Sky", Color(0xFFEEF3F6), Color(0xFFDDE9EF), Color(0xFF2B3840), Color(0xFF537F94)),
    PaletteTheme("Ink", Color(0xFF202329), Color(0xFF30343C), Color(0xFFF0F1F3), Color(0xFFB6A4D5))
)
private val brushColors = listOf(
    Color(0xFF242424), Color(0xFFB83F50), Color(0xFFDB813F), Color(0xFFBEA12F),
    Color(0xFF4F8A64), Color(0xFF397DAB), Color(0xFF7656A5), Color(0xFFB85E91),
    Color(0xFFFFFFFF)
)
private data class Paper(val id: String, val title: String, val body: String, val palette: Int, val updated: Long = System.currentTimeMillis(), val drawing: String = "[]")
private data class InkStroke(val points: List<Offset>, val color: Color, val width: Float = 5f)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { UAndIApp(this) }
    }
}

private fun loadPapers(context: Context): List<Paper> {
    val raw = context.getSharedPreferences("uandi", Context.MODE_PRIVATE).getString("papers", null) ?: return emptyList()
    return try {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Paper(o.getString("id"), o.optString("title"), o.optString("body"), o.optInt("palette", o.optInt("theme", 0)), o.optLong("updated"), o.optString("drawing", "[]"))
        }
    } catch (_: Exception) { emptyList() }
}

private fun savePapers(context: Context, papers: List<Paper>) {
    val arr = JSONArray()
    papers.forEach { p -> arr.put(JSONObject().put("id", p.id).put("title", p.title).put("body", p.body).put("palette", p.palette).put("updated", p.updated).put("drawing", p.drawing)) }
    context.getSharedPreferences("uandi", Context.MODE_PRIVATE).edit().putString("papers", arr.toString()).apply()
}

@Composable
private fun UAndIApp(context: Context) {
    val prefs = remember { context.getSharedPreferences("uandi", Context.MODE_PRIVATE) }
    var papers by remember { mutableStateOf(loadPapers(context)) }
    var editing by remember { mutableStateOf<Paper?>(null) }
    var viewing by remember { mutableStateOf<Paper?>(null) }
    var showThemes by remember { mutableStateOf(false) }
    var selectedPalette by remember { mutableIntStateOf(prefs.getInt("palette", 0).coerceIn(palettes.indices)) }
    val haptics = LocalHapticFeedback.current
    val palette = palettes[selectedPalette]
    MaterialTheme(colorScheme = lightColorScheme(
        primary = palette.accent, onPrimary = Color.White,
        background = palette.background, surface = palette.background,
        onSurface = palette.ink, secondary = palette.accent
    )) {
        AnimatedContent(targetState = editing?.id ?: viewing?.id ?: "home", transitionSpec = { androidx.compose.animation.fadeIn(spring()) togetherWith androidx.compose.animation.fadeOut(spring()) }, label = "screen") { screen ->
            if (editing != null) {
                PaperEditor(
                    initial = editing!!,
                    onClose = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); editing = null },
                    onSave = { paper ->
                        val updated = listOf(paper) + papers.filterNot { it.id == paper.id }
                        papers = updated
                        savePapers(context, updated)
                        UAndIWidgetProvider.refreshAll(context)
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewing = paper
                        editing = null
                    },
                    onThemes = { showThemes = true }
                )
            } else if (viewing != null) {
                PaperViewer(
                    paper = viewing!!,
                    paletteIndex = selectedPalette,
                    onBack = { viewing = null },
                    onEdit = { editing = viewing; viewing = null }
                )
            } else {
                HomeScreen(
                    papers = papers,
                    paletteIndex = selectedPalette,
                    onNew = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); editing = Paper(UUID.randomUUID().toString(), "", "", selectedPalette) },
                    onOpen = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); viewing = it },
                    onThemes = { showThemes = true },
                    onDelete = { p -> val updated = papers.filterNot { it.id == p.id }; papers = updated; savePapers(context, updated); UAndIWidgetProvider.refreshAll(context); haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
                )
            }
        }
        if (showThemes) {
            PalettePicker(selected = selectedPalette, onSelect = { index ->
                selectedPalette = index
                prefs.edit().putInt("palette", index).apply()
                if (editing != null) editing = editing!!.copy(palette = index)
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                showThemes = false
            }, onDismiss = { showThemes = false })
        }
    }
}

@Composable
private fun HomeScreen(papers: List<Paper>, paletteIndex: Int, onNew: () -> Unit, onOpen: (Paper) -> Unit, onThemes: () -> Unit, onDelete: (Paper) -> Unit) {
    val t = palettes[paletteIndex]
    val bg by animateColorAsState(t.background, spring(), label = "homeBg")
    Scaffold(
        containerColor = bg,
        floatingActionButton = {
            FloatingActionButton(onClick = onNew, containerColor = t.accent, contentColor = Color.White, shape = RoundedCornerShape(18.dp)) {
                Icon(Icons.Default.Add, contentDescription = "New note")
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            Canvas(Modifier.fillMaxSize()) { drawWallpaper(t) }
            Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
            Spacer(Modifier.height(28.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("U & I", fontSize = 32.sp, fontWeight = FontWeight.SemiBold, color = t.ink, letterSpacing = (-1).sp)
                    Text("Shared space", color = t.ink.copy(alpha = .58f), fontSize = 13.sp)
                }
                IconButton(onClick = onThemes) { Icon(Icons.Default.Palette, contentDescription = "Appearance", tint = t.accent) }
            }
            Spacer(Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("PAPERS", fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold, color = t.ink.copy(alpha = .55f))
                Spacer(Modifier.weight(1f))
                Text("${papers.size}", fontSize = 12.sp, color = t.ink.copy(alpha = .5f))
            }
            Spacer(Modifier.height(14.dp))
            if (papers.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("No papers yet", color = t.ink, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                        Text("Create a paper to get started.", color = t.ink.copy(alpha = .55f), fontSize = 13.sp)
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 100.dp)) {
                    items(papers, key = { it.id }) { paper ->
                        val pt = palettes[paper.palette.coerceIn(palettes.indices)]
                        Box(Modifier.fillMaxWidth().padding(horizontal = 4.dp).clickable { onOpen(paper) }) {
                            Box(Modifier.fillMaxWidth().padding(top = 5.dp, start = 3.dp).heightIn(min = 118.dp)
                                .clip(RoundedCornerShape(5.dp)).background(pt.ink.copy(alpha = .10f)))
                            Column(Modifier.fillMaxWidth().padding(end = 3.dp).clip(RoundedCornerShape(5.dp))
                                .background(pt.paper).border(1.dp, pt.ink.copy(alpha = .08f), RoundedCornerShape(5.dp))
                                .padding(start = 17.dp, end = 13.dp, top = 14.dp, bottom = 16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("PAPER  /  ${paper.updated.let { java.text.SimpleDateFormat("dd MMM", java.util.Locale.getDefault()).format(java.util.Date(it)) }}",
                                        fontSize = 9.sp, letterSpacing = 1.4.sp, color = pt.accent, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { onDelete(paper) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete paper", tint = pt.ink.copy(alpha = .48f), modifier = Modifier.size(17.dp))
                                    }
                                }
                                Spacer(Modifier.height(5.dp))
                                Text(paper.title.ifBlank { "Untitled paper" }, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = pt.ink, maxLines = 1)
                                if (paper.body.isNotBlank()) {
                                    Spacer(Modifier.height(7.dp))
                                    Text(paper.body, fontSize = 13.sp, lineHeight = 19.sp, color = pt.ink.copy(alpha = .76f), maxLines = 3)
                                } else if (paper.drawing != "[]") {
                                    Text("A page with a drawing", fontSize = 12.sp, color = pt.ink.copy(alpha = .55f))
                                }
                                if (paper.drawing != "[]") {
                                    Spacer(Modifier.height(7.dp))
                                    Text("DRAWING INCLUDED", fontSize = 8.sp, letterSpacing = 1.2.sp, color = pt.accent, fontWeight = FontWeight.Bold)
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


@Composable
private fun PaperViewer(paper: Paper, paletteIndex: Int, onBack: () -> Unit, onEdit: () -> Unit) {
    val theme = palettes[paletteIndex.coerceIn(palettes.indices)]
    val paperTheme = palettes[paper.palette.coerceIn(palettes.indices)]
    val strokes = remember(paper.id, paper.drawing) { parseStrokes(paper.drawing) }
    Scaffold(
        containerColor = paperTheme.paper,
        topBar = {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = paperTheme.ink) }
                Text("PAPER", fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold, color = paperTheme.ink.copy(alpha = .55f), modifier = Modifier.weight(1f))
                TextButton(onClick = onEdit) { Text("Edit", color = theme.accent) }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 22.dp).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(18.dp))
            Text(paper.title.ifBlank { "Untitled paper" }, fontSize = 27.sp, fontWeight = FontWeight.SemiBold, color = paperTheme.ink, lineHeight = 34.sp)
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(paperTheme.accent.copy(alpha = .28f)))
            Spacer(Modifier.height(16.dp))
            if (paper.body.isNotBlank()) {
                Text(paper.body, modifier = Modifier.fillMaxWidth(), fontSize = 17.sp, lineHeight = 29.sp, color = paperTheme.ink)
            }
            if (strokes.isNotEmpty()) {
                if (paper.body.isNotBlank()) Spacer(Modifier.height(18.dp))
                Canvas(Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = .82f))
                    .border(1.dp, paperTheme.accent.copy(alpha = .20f), RoundedCornerShape(8.dp))) {
                    strokes.forEach { stroke ->
                        if (stroke.points.size > 1) {
                            val path = Path().apply {
                                moveTo(stroke.points.first().x * size.width, stroke.points.first().y * size.height)
                                stroke.points.drop(1).forEach { lineTo(it.x * size.width, it.y * size.height) }
                            }
                            drawPath(path, stroke.color, style = Stroke(width = stroke.width * size.width, cap = StrokeCap.Round))
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PaperEditor(initial: Paper, onClose: () -> Unit, onSave: (Paper) -> Unit, onThemes: () -> Unit) {
    var title by remember(initial.id) { mutableStateOf(initial.title) }
    var bodyField by remember(initial.id) { mutableStateOf(TextFieldValue(initial.body)) }
    val body = bodyField.text
    var showTextStyles by remember { mutableStateOf(false) }
    var bodyStyle by remember(initial.id) { mutableStateOf("Normal") }
    var paletteIndex by remember(initial.id, initial.palette) { mutableIntStateOf(initial.palette.coerceIn(palettes.indices)) }
    var drawing by remember { mutableStateOf(false) }
    var strokes by remember(initial.id) { mutableStateOf(parseStrokes(initial.drawing)) }
    var currentPoints by remember { mutableStateOf(listOf<Offset>()) }
    var canvasWidth by remember { mutableFloatStateOf(1f) }
    var brushColor by remember { mutableStateOf(brushColors[0]) }
    var brushWidth by remember { mutableFloatStateOf(5f) }
    val t = palettes[paletteIndex]
    val haptics = LocalHapticFeedback.current
    BackHandler { if (drawing) drawing = false else onClose() }
    Scaffold(
        containerColor = t.paper,
        topBar = {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = t.ink) }
                Text("PAPER", fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold, color = t.ink.copy(alpha = .55f), modifier = Modifier.weight(1f))
                IconButton(onClick = onThemes) { Icon(Icons.Default.Palette, contentDescription = "Paper appearance", tint = t.accent) }
                TextButton(onClick = { onSave(initial.copy(title = title.trim(), body = body, palette = paletteIndex, updated = System.currentTimeMillis(), drawing = strokesToJson(strokes))) }) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(4.dp)); Text("Save", color = t.accent)
                }
            }
        },
        bottomBar = {
            Surface(color = t.paper, shadowElevation = 6.dp) {
                Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 9.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    EditorTool("Style", "Aa") { showTextStyles = true }
                    EditorTool("Bullets", "≡") { bodyField = insertAtCursor(bodyField, "• ") }
                    EditorTool("Checklist", "☷") { bodyField = insertAtCursor(bodyField, "☐ ") }
                    EditorTool(if (drawing) "Write" else "Draw", "✎") { drawing = !drawing }
                    EditorTool("Theme", "◐", onThemes)
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 22.dp)) {
            Spacer(Modifier.height(18.dp))
            BasicTextField(
                value = title, onValueChange = { title = it }, modifier = Modifier.fillMaxWidth(),
                textStyle = TextStyle(fontSize = 27.sp, fontWeight = FontWeight.SemiBold, color = t.ink, lineHeight = 34.sp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                decorationBox = { inner -> Box { if (title.isEmpty()) Text("Title", fontSize = 27.sp, fontWeight = FontWeight.SemiBold, color = t.ink.copy(alpha = .30f)); inner() } }
            )
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(t.accent.copy(alpha = .28f)))
            Spacer(Modifier.height(16.dp))
            if (!drawing) {
                BasicTextField(
                    value = bodyField, onValueChange = { next -> bodyField = continueListOnNewline(bodyField, next) }, modifier = Modifier.fillMaxWidth().weight(1f),
                    textStyle = TextStyle(
                        fontSize = when (bodyStyle) { "Small" -> 14.sp; "Large" -> 21.sp; else -> 17.sp },
                        lineHeight = when (bodyStyle) { "Small" -> 23.sp; "Large" -> 34.sp; else -> 29.sp },
                        color = t.ink,
                        fontWeight = if (bodyStyle == "Bold") FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (bodyStyle == "Italic") FontStyle.Italic else FontStyle.Normal,
                        fontFamily = if (bodyStyle == "Serif") FontFamily.Serif else FontFamily.Default
                    ),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    decorationBox = { inner -> Box { if (body.isEmpty()) Text("", fontSize = 17.sp, color = t.ink.copy(alpha = .32f)); inner() } }
                )
            } else {
                Text("BRUSH", fontSize = 10.sp, letterSpacing = 1.6.sp, color = t.ink.copy(alpha = .55f), fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    brushColors.forEach { color ->
                        Box(Modifier.size(27.dp).clip(CircleShape).background(color)
                            .border(if (brushColor == color) 2.dp else 1.dp, if (brushColor == color) t.accent else t.ink.copy(alpha = .2f), CircleShape)
                            .clickable { brushColor = color; haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) })
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Size", fontSize = 11.sp, color = t.ink.copy(alpha = .65f))
                    Slider(value = brushWidth, onValueChange = { brushWidth = it }, valueRange = 2f..16f, modifier = Modifier.weight(1f))
                    Text("${brushWidth.toInt()}", fontSize = 11.sp, color = t.ink)
                }
                Canvas(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = .75f))
                    .onSizeChanged { canvasWidth = it.width.toFloat().coerceAtLeast(1f) }
                    .pointerInput(drawing, brushColor, brushWidth, canvasWidth) {
                        detectDragGestures(
                            onDragStart = { currentPoints = listOf(Offset(it.x / size.width.coerceAtLeast(1), it.y / size.height.coerceAtLeast(1))) },
                            onDrag = { change, _ -> currentPoints = currentPoints + Offset(change.position.x / size.width.coerceAtLeast(1), change.position.y / size.height.coerceAtLeast(1)) },
                            onDragEnd = { if (currentPoints.isNotEmpty()) strokes = strokes + InkStroke(currentPoints, brushColor, brushWidth / canvasWidth); currentPoints = emptyList() }
                        )
                    }) {
                    (strokes + listOfNotNull(if (currentPoints.isNotEmpty()) InkStroke(currentPoints, brushColor, brushWidth / canvasWidth) else null)).forEach { stroke ->
                        if (stroke.points.size > 1) {
                            val path = Path().apply {
                                moveTo(stroke.points.first().x * size.width, stroke.points.first().y * size.height)
                                stroke.points.drop(1).forEach { lineTo(it.x * size.width, it.y * size.height) }
                            }
                            drawPath(path, stroke.color, style = Stroke(width = stroke.width * size.width, cap = StrokeCap.Round))
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { strokes = strokes.dropLast(1); haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }) { Icon(Icons.Default.Undo, null); Text("Undo") }
                    TextButton(onClick = { strokes = emptyList(); haptics.performHapticFeedback(HapticFeedbackType.LongPress) }) { Text("Clear") }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
    if (showTextStyles) {
        AlertDialog(
            onDismissRequest = { showTextStyles = false },
            containerColor = t.paper,
            title = { Text("Text style", color = t.ink, fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Normal", "Small", "Large", "Bold", "Italic", "Serif").forEach { style ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .background(if (bodyStyle == style) t.accent.copy(alpha = .14f) else Color.Transparent)
                                .clickable { bodyStyle = style; showTextStyles = false }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(style, color = t.ink, modifier = Modifier.weight(1f))
                            if (bodyStyle == style) Icon(Icons.Default.Check, contentDescription = "Selected", tint = t.accent)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTextStyles = false }) { Text("Close", color = t.accent) } }
        )
    }
}

@Composable
private fun EditorTool(label: String, glyph: String, onClick: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick()
    }.padding(horizontal = 12.dp, vertical = 5.dp)) {
        Text(glyph, fontSize = 21.sp, fontWeight = FontWeight.Medium)
        Text(label, fontSize = 10.sp)
    }
}

@Composable
private fun PalettePicker(selected: Int, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palettes[selected].background,
        title = { Text("Appearance", fontWeight = FontWeight.SemiBold, color = palettes[selected].ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                palettes.forEachIndexed { index, p ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(p.paper)
                        .clickable { onSelect(index) }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(30.dp).clip(CircleShape).background(p.accent))
                        Spacer(Modifier.width(12.dp))
                        Text(p.name, fontWeight = FontWeight.Medium, color = p.ink, modifier = Modifier.weight(1f))
                        if (selected == index) Icon(Icons.Default.Check, contentDescription = "Selected", tint = p.accent)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}


private fun insertAtCursor(value: TextFieldValue, marker: String): TextFieldValue {
    val start = minOf(value.selection.start, value.selection.end).coerceIn(0, value.text.length)
    val end = maxOf(value.selection.start, value.selection.end).coerceIn(0, value.text.length)
    val updated = value.text.replaceRange(start, end, marker)
    val cursor = start + marker.length
    return TextFieldValue(updated, TextRange(cursor))
}

private fun continueListOnNewline(old: TextFieldValue, next: TextFieldValue): TextFieldValue {
    val oldText = old.text
    val newText = next.text
    if (newText.length != oldText.length + 1 || next.selection.start != next.selection.end) return next
    val cursor = next.selection.start.coerceIn(0, newText.length)
    if (cursor == 0 || newText.getOrNull(cursor - 1) != '\n') return next
    val lineEnd = cursor - 1
    val lineStart = (newText.lastIndexOf('\n', (lineEnd - 1).coerceAtLeast(0))).let { if (it < 0) 0 else it + 1 }
    val previousLine = newText.substring(lineStart, lineEnd)
    val marker = when {
        previousLine.startsWith("• ") -> "• "
        previousLine.startsWith("☐ ") -> "☐ "
        else -> return next
    }
    if (previousLine == marker) {
        val cleaned = newText.removeRange(lineStart, cursor)
        return TextFieldValue(cleaned, TextRange(lineStart))
    }
    val updated = newText.substring(0, cursor) + marker + newText.substring(cursor)
    return TextFieldValue(updated, TextRange(cursor + marker.length))
}


private fun strokesToJson(strokes: List<InkStroke>): String {
    val array = JSONArray()
    strokes.forEach { stroke ->
        val points = JSONArray()
        stroke.points.forEach { point -> points.put(JSONObject().put("x", point.x).put("y", point.y)) }
        array.put(JSONObject().put("points", points).put("color", stroke.color.toArgb()).put("width", stroke.width))
    }
    return array.toString()
}

private fun parseStrokes(raw: String): List<InkStroke> = runCatching {
    val array = JSONArray(raw)
    (0 until array.length()).map { index ->
        val item = array.getJSONObject(index)
        val pointsJson = item.getJSONArray("points")
        val points = (0 until pointsJson.length()).map { pointIndex ->
            val point = pointsJson.getJSONObject(pointIndex)
            Offset(point.getDouble("x").toFloat(), point.getDouble("y").toFloat())
        }
        val argb = item.getInt("color")
        val color = Color(
            android.graphics.Color.red(argb) / 255f,
            android.graphics.Color.green(argb) / 255f,
            android.graphics.Color.blue(argb) / 255f,
            android.graphics.Color.alpha(argb) / 255f
        )
        InkStroke(points, color, item.optDouble("width", 0.014).toFloat())
    }
}.getOrDefault(emptyList())


@Composable
private fun HomeDoodles(t: PaletteTheme) {
    Canvas(Modifier.fillMaxWidth().height(104.dp)) {
        val color = t.accent.copy(alpha = .48f)
        val thin = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        val cx = size.width * .78f
        val cy = size.height * .48f
        drawCircle(color, radius = 27.dp.toPx(), center = Offset(cx, cy), style = thin)
        drawCircle(color.copy(alpha = .35f), radius = 36.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = 1.dp.toPx()))
        val orbit = Path().apply {
            moveTo(cx - 58.dp.toPx(), cy + 26.dp.toPx())
            cubicTo(cx - 22.dp.toPx(), cy - 58.dp.toPx(), cx + 36.dp.toPx(), cy + 64.dp.toPx(), cx + 68.dp.toPx(), cy - 18.dp.toPx())
        }
        drawPath(orbit, color, style = thin)
        val sprig = Path().apply {
            moveTo(size.width * .16f, size.height * .78f)
            cubicTo(size.width * .22f, size.height * .55f, size.width * .27f, size.height * .38f, size.width * .36f, size.height * .18f)
            moveTo(size.width * .25f, size.height * .55f)
            cubicTo(size.width * .12f, size.height * .48f, size.width * .12f, size.height * .35f, size.width * .20f, size.height * .34f)
            moveTo(size.width * .29f, size.height * .42f)
            cubicTo(size.width * .42f, size.height * .42f, size.width * .44f, size.height * .30f, size.width * .36f, size.height * .25f)
        }
        drawPath(sprig, color, style = thin)
        drawCircle(color, radius = 2.2.dp.toPx(), center = Offset(size.width * .53f, size.height * .25f))
        drawCircle(color, radius = 1.5.dp.toPx(), center = Offset(size.width * .58f, size.height * .68f))
        drawLine(color, Offset(size.width * .05f, size.height * .9f), Offset(size.width * .46f, size.height * .9f), strokeWidth = 1.dp.toPx())
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWallpaper(t: PaletteTheme) {
    val unit = 76.dp.toPx()
    val motifColor = t.accent.copy(alpha = if (t.name == "Ink") 0.20f else 0.16f)
    val rows = (size.height / unit).toInt() + 2
    val cols = (size.width / unit).toInt() + 2
    for (row in 0 until rows) for (col in 0 until cols) {
        val x = col * unit + if (row % 2 == 0) 0f else unit * 0.48f
        val y = row * unit
        val variant = (row * 7 + col * 3) % 4
        drawWallpaperMotif(t.name, Offset(x, y), unit * (if (variant == 0) 0.46f else 0.38f), motifColor, variant, t.background)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWallpaperMotif(theme: String, center: Offset, s: Float, color: Color, variant: Int, background: Color) {
    val thin = Stroke(width = (s * 0.045f).coerceAtLeast(1.1f), cap = StrokeCap.Round)
    fun line(path: Path) { drawPath(path, color, style = thin) }
    when (theme) {
        "Rose" -> {
            val berry = Path().apply {
                moveTo(center.x, center.y + s * .48f)
                cubicTo(center.x - s * .12f, center.y + s * .28f, center.x - s * .52f, center.y - s * .05f, center.x - s * .32f, center.y - s * .36f)
                cubicTo(center.x - s * .18f, center.y - s * .56f, center.x + s * .12f, center.y - s * .49f, center.x, center.y - s * .20f)
                cubicTo(center.x + s * .12f, center.y - s * .49f, center.x + s * .46f, center.y - s * .50f, center.x + s * .42f, center.y - s * .16f)
                cubicTo(center.x + s * .39f, center.y + s * .12f, center.x + s * .12f, center.y + s * .36f, center.x, center.y + s * .48f)
            }
            line(berry)
            val leaves = Path().apply {
                moveTo(center.x, center.y - s * .23f)
                cubicTo(center.x - s * .40f, center.y - s * .62f, center.x - s * .52f, center.y - s * .38f, center.x - s * .12f, center.y - s * .23f)
                moveTo(center.x, center.y - s * .23f)
                cubicTo(center.x + s * .30f, center.y - s * .62f, center.x + s * .53f, center.y - s * .44f, center.x + s * .12f, center.y - s * .20f)
            }
            line(leaves)
            for (i in 0..4) drawCircle(color, s * .025f, Offset(center.x + (i - 2) * s * .09f, center.y + (if (i % 2 == 0) 0.02f else .16f) * s))
        }
        "Sand" -> {
            drawCircle(color, s * .19f, Offset(center.x - s * .23f, center.y - s * .23f), style = thin)
            drawCircle(color, s * .19f, Offset(center.x + s * .23f, center.y - s * .23f), style = thin)
            drawCircle(color, s * .34f, Offset(center.x, center.y - s * .12f), style = thin)
            drawOval(color, topLeft = Offset(center.x - s * .34f, center.y + s * .12f), size = androidx.compose.ui.geometry.Size(s * .68f, s * .50f), style = thin)
            drawCircle(color, s * .025f, Offset(center.x - s * .11f, center.y - s * .13f))
            drawCircle(color, s * .025f, Offset(center.x + s * .11f, center.y - s * .13f))
            drawCircle(color, s * .045f, Offset(center.x, center.y + s * .02f), style = thin)
            val bow = Path().apply {
                moveTo(center.x, center.y - s * .50f)
                cubicTo(center.x - s * .26f, center.y - s * .72f, center.x - s * .42f, center.y - s * .48f, center.x, center.y - s * .43f)
                cubicTo(center.x + s * .42f, center.y - s * .48f, center.x + s * .26f, center.y - s * .72f, center.x, center.y - s * .50f)
            }
            line(bow)
        }
        "Sage" -> {
            val tree = Path().apply {
                moveTo(center.x, center.y - s * .55f)
                lineTo(center.x - s * .42f, center.y - s * .02f)
                lineTo(center.x - s * .20f, center.y - s * .02f)
                lineTo(center.x - s * .50f, center.y + s * .34f)
                lineTo(center.x - s * .16f, center.y + s * .34f)
                lineTo(center.x - s * .16f, center.y + s * .55f)
                lineTo(center.x + s * .16f, center.y + s * .55f)
                lineTo(center.x + s * .16f, center.y + s * .34f)
                lineTo(center.x + s * .50f, center.y + s * .34f)
                lineTo(center.x + s * .20f, center.y - s * .02f)
                lineTo(center.x + s * .42f, center.y - s * .02f)
                close()
            }
            line(tree)
            listOf(-.20f, .08f, .31f).forEachIndexed { i, yy -> drawCircle(color, s * .055f, Offset(center.x + (if (i % 2 == 0) -.12f else .13f) * s, center.y + yy * s), style = thin) }
            drawCircle(color, s * .07f, Offset(center.x, center.y - s * .55f), style = thin)
        }
        "Lilac" -> {
            for (i in 0..5) {
                val a = (i * 60f + variant * 13f) * Math.PI.toFloat() / 180f
                drawCircle(color, s * .19f, Offset(center.x + kotlin.math.cos(a) * s * .25f, center.y + kotlin.math.sin(a) * s * .25f), style = thin)
            }
            drawCircle(color, s * .10f, center, style = thin)
            val stem = Path().apply {
                moveTo(center.x, center.y + s * .34f)
                cubicTo(center.x - s * .08f, center.y + s * .55f, center.x + s * .08f, center.y + s * .64f, center.x + s * .02f, center.y + s * .72f)
                moveTo(center.x, center.y + s * .50f)
                cubicTo(center.x - s * .35f, center.y + s * .32f, center.x - s * .42f, center.y + s * .52f, center.x - s * .15f, center.y + s * .57f)
            }
            line(stem)
        }
        "Sky" -> {
            val cloud = Path().apply {
                moveTo(center.x - s * .48f, center.y + s * .16f)
                cubicTo(center.x - s * .60f, center.y - s * .08f, center.x - s * .36f, center.y - s * .22f, center.x - s * .22f, center.y - s * .12f)
                cubicTo(center.x - s * .12f, center.y - s * .52f, center.x + s * .34f, center.y - s * .48f, center.x + s * .34f, center.y - s * .10f)
                cubicTo(center.x + s * .62f, center.y - s * .10f, center.x + s * .60f, center.y + s * .20f, center.x + s * .34f, center.y + s * .20f)
                lineTo(center.x - s * .48f, center.y + s * .20f)
            }
            line(cloud)
            drawLine(color, Offset(center.x - s * .22f, center.y + s * .42f), Offset(center.x - s * .28f, center.y + s * .55f), strokeWidth = thin.width, cap = StrokeCap.Round)
            drawLine(color, Offset(center.x + s * .08f, center.y + s * .42f), Offset(center.x + s * .02f, center.y + s * .55f), strokeWidth = thin.width, cap = StrokeCap.Round)
            drawLine(color, Offset(center.x + s * .38f, center.y + s * .42f), Offset(center.x + s * .32f, center.y + s * .55f), strokeWidth = thin.width, cap = StrokeCap.Round)
        }
        else -> {
            drawCircle(color, s * .40f, center, style = thin)
            drawCircle(background, s * .34f, Offset(center.x + s * .18f, center.y - s * .17f))
            for (i in 0..3) {
                val a = (i * 90f + 45f) * Math.PI.toFloat() / 180f
                val sx = center.x + kotlin.math.cos(a) * s * .70f
                val sy = center.y + kotlin.math.sin(a) * s * .70f
                drawLine(color, Offset(sx - s * .08f, sy), Offset(sx + s * .08f, sy), strokeWidth = thin.width, cap = StrokeCap.Round)
                drawLine(color, Offset(sx, sy - s * .08f), Offset(sx, sy + s * .08f), strokeWidth = thin.width, cap = StrokeCap.Round)
            }
        }
    }
}
