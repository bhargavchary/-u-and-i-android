package com.uandi.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class Paper(val title: String, val body: String, val tint: Color)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { UAndIApp() }
    }
}

@Composable
private fun UAndIApp() {
    val palette = listOf(Color(0xFFFFE2E9), Color(0xFFFFF0D8), Color(0xFFE5F1DF), Color(0xFFEAE5FF))
    var papers by remember { mutableStateOf(listOf(
        Paper("A little reminder", "You make ordinary days feel special. ♡", palette[0]),
        Paper("Weekend plan", "Coffee, a long drive, and absolutely no rush.", palette[1]),
        Paper("Tiny things", "Add the little moments you don't want to forget.", palette[2])
    )) }
    var showNew by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    MaterialTheme(colorScheme = lightColorScheme(
        primary = Color(0xFF9B6575), background = Color(0xFFFFFAF8), surface = Color(0xFFFFFAF8)
    )) {
        Scaffold(
            containerColor = Color(0xFFFFFAF8),
            floatingActionButton = {
                FloatingActionButton(onClick = { showNew = true }, containerColor = Color(0xFF9B6575), contentColor = Color.White) {
                    Icon(Icons.Default.Add, contentDescription = "New paper")
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 22.dp)) {
                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("U & I", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Color(0xFF513B42))
                        Text("your little shared corner", color = Color(0xFF927C82), fontSize = 14.sp)
                    }
                    Icon(Icons.Default.Favorite, contentDescription = null, tint = Color(0xFFD88FA4), modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.height(26.dp))
                Text("OUR PAPERS", fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold, color = Color(0xFF9B858B))
                Spacer(Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(bottom = 90.dp)) {
                    items(papers) { paper ->
                        Column(Modifier.fillMaxWidth().background(paper.tint, RoundedCornerShape(22.dp)).padding(20.dp)) {
                            Text(paper.title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF49383D))
                            Spacer(Modifier.height(8.dp))
                            Text(paper.body, fontSize = 15.sp, lineHeight = 22.sp, color = Color(0xFF604F54))
                            Spacer(Modifier.height(12.dp))
                            Text("shared with love  ♡", fontSize = 11.sp, color = Color(0xFF927C82))
                        }
                    }
                }
            }
        }
        if (showNew) {
            AlertDialog(
                onDismissRequest = { showNew = false },
                title = { Text("A new little paper") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true)
                        OutlinedTextField(body, { body = it }, label = { Text("Write something…") })
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (title.isNotBlank() || body.isNotBlank()) {
                            papers = listOf(Paper(title.ifBlank { "Untitled paper" }, body, palette[papers.size % palette.size])) + papers
                        }
                        title = ""; body = ""; showNew = false
                    }) { Text("Save paper") }
                },
                dismissButton = { TextButton(onClick = { showNew = false }) { Text("Cancel") } }
            )
        }
    }
}
