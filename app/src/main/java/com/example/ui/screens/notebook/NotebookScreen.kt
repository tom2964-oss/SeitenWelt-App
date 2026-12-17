package com.example.ui.screens.notebook
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

data class NoteItem(
    val id: String,
    val title: String,
    val content: String,
    val date: String
)

@Composable
fun NotebookScreen() {
    val context = LocalContext.current
    var notes by remember { mutableStateOf(loadNotes(context)) }
    var titleInput by remember { mutableStateOf("") }
    var contentInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Mein Notizbuch",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = titleInput,
            onValueChange = { titleInput = it },
            label = { Text("Titel der Notiz") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = contentInput,
            onValueChange = { contentInput = it },
            label = { Text("Hier Notiz schreiben...") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {
                if (titleInput.isNotBlank() || contentInput.isNotBlank()) {
                    val dateStr = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.GERMANY).format(Date())
                    val newNote = NoteItem(
                        id = UUID.randomUUID().toString(),
                        title = titleInput.ifBlank { "Notiz" },
                        content = contentInput,
                        date = dateStr
                    )
                    val updated = listOf(newNote) + notes
                    notes = updated
                    saveNotes(context, updated)
                    titleInput = ""
                    contentInput = ""
                }
            },
            modifier = Modifier.align(Alignment.End)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Speichern")
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(notes, key = { it.id }) { note ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = note.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = note.date,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                val title = note.title.trim()
                                val content = note.content.trim()
                                val shareText = when {
                                    title.isNotEmpty() && content.isNotEmpty() -> "$title\n\n$content"
                                    title.isNotEmpty() -> title
                                    else -> content
                                }
                                if (shareText.isNotEmpty()) {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "Notiz" })
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    val chooser = Intent.createChooser(sendIntent, "Notiz teilen").apply {
                                        if (context !is Activity) {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    }
                                    try {
                                        context.startActivity(chooser)
                                    } catch (_: ActivityNotFoundException) {
                                        // Ignorieren, falls kein Ziel zum Teilen vorhanden ist
                                    }
                                }
                            }) {
                                Icon(Icons.Rounded.Share, contentDescription = "Teilen")
                            }
                            IconButton(onClick = {
                                val updated = notes.filterNot { it.id == note.id }
                                notes = updated
                                saveNotes(context, updated)
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Löschen")
                            }
                        }
                        if (note.content.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = note.content, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

private fun saveNotes(context: Context, notes: List<NoteItem>) {
    val array = JSONArray()
    notes.forEach { note ->
        val obj = JSONObject()
        obj.put("id", note.id)
        obj.put("title", note.title)
        obj.put("content", note.content)
        obj.put("date", note.date)
        array.put(obj)
    }
    context.getSharedPreferences("seitenwelt_notebook", Context.MODE_PRIVATE)
        .edit()
        .putString("notes_json", array.toString())
        .apply()
}

private fun loadNotes(context: Context): List<NoteItem> {
    val raw = context.getSharedPreferences("seitenwelt_notebook", Context.MODE_PRIVATE)
        .getString("notes_json", null) ?: return emptyList()
    val array = JSONArray(raw)
    val list = mutableListOf<NoteItem>()
    for (i in 0 until array.length()) {
        val obj = array.getJSONObject(i)
        list.add(
            NoteItem(
                id = obj.getString("id"),
                title = obj.getString("title"),
                content = obj.getString("content"),
                date = obj.getString("date")
            )
        )
    }
    return list
}
