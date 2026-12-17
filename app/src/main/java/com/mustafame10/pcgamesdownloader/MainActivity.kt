package com.mustafame10.pcgamesdownloader

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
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
        val sharedLink = if (intent?.action == Intent.ACTION_SEND) intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty() else ""
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                PCGamesHome(sharedLink) { url -> downloadFile(this, url) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PCGamesHome(initialLink: String, onDownload: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var link by remember { mutableStateOf(initialLink) }
    var games by remember { mutableStateOf<List<SteamGame>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Search the Steam catalog, then add an authorized direct file link to download.") }
    var selectedGame by remember { mutableStateOf<SteamGame?>(null) }
    var gameDownloadLink by remember { mutableStateOf("") }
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
            message = if (games.isEmpty()) "No results found." else "Choose a game and add a direct download URL."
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
                Text("Discover · Download · Transfer", style = MaterialTheme.typography.labelSmall)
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
                        Text("A direct game-file source is required; SteamDB does not host game files.", style = MaterialTheme.typography.bodySmall)
                        Button(
                            onClick = {
                                selectedGame = game
                                gameDownloadLink = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Download files")
                        }
                    }
                }
            }
            item {
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Text("Direct file download", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Paste an HTTPS link to a file you are authorized to download.")
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("HTTPS download link") },
                    minLines = 2
                )
                Button(
                    onClick = { onDownload(link.trim()) },
                    enabled = link.trim().startsWith("https://", ignoreCase = true),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Download to phone")
                }
                Text(
                    "Files are saved in Downloads so you can transfer them to your Windows PC.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }

    selectedGame?.let { game ->
        AlertDialog(
            onDismissRequest = { selectedGame = null },
            title = { Text("Download ${game.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter a direct HTTPS link to the Windows game files from a source that permits downloading them. The Steam App ID alone cannot provide the files.")
                    OutlinedTextField(
                        value = gameDownloadLink,
                        onValueChange = { gameDownloadLink = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Direct file URL") },
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDownload(gameDownloadLink.trim())
                        selectedGame = null
                    },
                    enabled = gameDownloadLink.trim().startsWith("https://", ignoreCase = true)
                ) { Text("Start download") }
            },
            dismissButton = {
                TextButton(onClick = { selectedGame = null }) { Text("Cancel") }
            }
        )
    }
}

private fun downloadFile(context: Context, raw: String) {
    val uri = runCatching { Uri.parse(raw) }.getOrNull()
    if (uri == null || uri.scheme != "https" || uri.host.isNullOrBlank()) {
        Toast.makeText(context, "Enter a valid HTTPS file link.", Toast.LENGTH_LONG).show()
        return
    }
    runCatching {
        val filename = uri.lastPathSegment?.takeIf { it.isNotBlank() } ?: "download.bin"
        val request = DownloadManager.Request(uri)
            .setTitle(filename)
            .setDescription("Downloading an authorized file")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, filename)
        (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
        Toast.makeText(context, "Download added.", Toast.LENGTH_SHORT).show()
    }.onFailure {
        Toast.makeText(context, "Couldn't start this download.", Toast.LENGTH_LONG).show()
    }
}
