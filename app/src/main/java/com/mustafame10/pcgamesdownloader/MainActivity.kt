package com.mustafame10.pcgamesdownloader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder

data class SteamGame(val id: Int, val name: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                PCGamesHome()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PCGamesHome() {
    var query by remember { mutableStateOf("") }
    var games by remember { mutableStateOf<List<SteamGame>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Search the Steam catalog to discover PC games.") }
    var selectedGame by remember { mutableStateOf<SteamGame?>(null) }
    val scope = rememberCoroutineScope()

    suspend fun searchGames() {
        if (query.isBlank()) return
        loading = true
        message = "Searching Steam catalog..."
        try {
            games = withContext(Dispatchers.IO) {
                val encoded = URLEncoder.encode(query, "UTF-8")
                val raw = URL("https://store.steampowered.com/api/storesearch/?term=$encoded&l=english&cc=US")
                    .openConnection().apply { connectTimeout = 12000; readTimeout = 12000 }
                    .getInputStream().bufferedReader().use { it.readText() }
                val items = JSONObject(raw).optJSONArray("items")
                buildList {
                    if (items != null) for (i in 0 until items.length()) {
                        val item = items.getJSONObject(i)
                        add(SteamGame(item.optInt("id"), item.optString("name")))
                    }
                }
            }
            message = if (games.isEmpty()) "No results found." else "Select a game to see its installation status."
        } catch (_: Exception) {
            message = "Search failed. Check your internet connection and retry."
        } finally {
            loading = false
        }
    }

    Scaffold(topBar = {
        TopAppBar(title = {
            Column {
                Text("PC Games", fontWeight = FontWeight.Bold)
                Text("Discover · Install · Transfer", style = MaterialTheme.typography.labelSmall)
            }
        })
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Discover games", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Search Steam games") },
                    trailingIcon = {
                        IconButton(onClick = { scope.launch { searchGames() } }) {
                            Icon(Icons.Default.Search, contentDescription = "Search")
                        }
                    }
                )
                Button(
                    onClick = { scope.launch { searchGames() } },
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (loading) "Searching..." else "Search games") }
                Text(message, style = MaterialTheme.typography.bodySmall)
            }
            items(games) { game ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(game.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Steam App ID: ${game.id}", style = MaterialTheme.typography.bodySmall)
                        Button(
                            onClick = { selectedGame = game },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Install")
                        }
                    }
                }
            }
        }
    }

    selectedGame?.let { game ->
        AlertDialog(
            onDismissRequest = { selectedGame = null },
            title = { Text("Steam installation isn't available yet") },
            text = {
                Text(
                    "The app can find ${game.name}, but it cannot install Steam game files yet. " +
                    "SteamDB provides game information, not the game files. Steam downloads also require " +
                    "Steam's supported client/authentication and the correct license. No Steam password " +
                    "should be entered into this app."
                )
            },
            confirmButton = {
                TextButton(onClick = { selectedGame = null }) { Text("OK") }
            }
        )
    }
}
