package com.example.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class NotizEintrag(
    val id: Long,
    val titel: String,
    val inhalt: String,
    val datum: String
)

private fun ladeNotizen(context: Context): List<NotizEintrag> {
    val prefs = context.getSharedPreferences("notizen_blog_prefs", Context.MODE_PRIVATE)
    val jsonString = prefs.getString("notizen_liste", null) ?: return listOf(
        NotizEintrag(
            id = 1L,
            titel = "Erste Notiz",
            inhalt = "Hier kannst du deine Gedanken und Blog-Texte schreiben.",
            datum = SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY).format(Date())
        )
    )
    val liste = mutableListOf<NotizEintrag>()
    val array = JSONArray(jsonString)
    for (i in 0 until array.length()) {
        val obj = array.getJSONObject(i)
        liste.add(
            NotizEintrag(
                id = obj.getLong("id"),
                titel = obj.getString("titel"),
                inhalt = obj.getString("inhalt"),
                datum = obj.getString("datum")
            )
        )
    }
    return liste
}

private fun speichereNotizen(context: Context, liste: List<NotizEintrag>) {
    val array = JSONArray()
    liste.forEach { notiz ->
        val obj = JSONObject().apply {
            put("id", notiz.id)
            put("titel", notiz.titel)
            put("inhalt", notiz.inhalt)
            put("datum", notiz.datum)
        }
        array.put(obj)
    }
    context.getSharedPreferences("notizen_blog_prefs", Context.MODE_PRIVATE)
        .edit()
        .putString("notizen_liste", array.toString())
        .apply()
}

@Composable
fun NotizenScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var notizen by remember { mutableStateOf(ladeNotizen(context)) }
    var aktiveId by remember { mutableStateOf(notizen.firstOrNull()?.id) }

    val aktiveNotiz = notizen.find { it.id == aktiveId }
    val amberFarbe = Color(0xFFFBBF24)

    fun updateUndSpeichern(neueListe: List<NotizEintrag>) {
        notizen = neueListe
        speichereNotizen(context, neueListe)
    }

    fun neueNotizAnlegen() {
        val heute = SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY).format(Date())
        val neu = NotizEintrag(
            id = System.currentTimeMillis(),
            titel = "Neuer Eintrag",
            inhalt = "",
            datum = heute
        )
        updateUndSpeichern(listOf(neu) + notizen)
        aktiveId = neu.id
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121316))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF1E2025))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Zurück",
                        tint = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(amberFarbe),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Notizen",
                        tint = Color.Black
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Notizen & Blog", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("${notizen.size} gespeicherte Texte", color = Color.Gray, fontSize = 12.sp)
                }
            }

            Button(
                onClick = { neueNotizAnlegen() },
                colors = ButtonDefaults.buttonColors(containerColor = amberFarbe, contentColor = Color.Black),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Neu", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(notizen) { eintrag ->
                val ausgewaehlt = eintrag.id == aktiveId
                Surface(
                    shape = CircleShape,
                    color = if (ausgewaehlt) amberFarbe.copy(alpha = 0.2f) else Color(0xFF1C1E24),
                    border = BorderStroke(1.dp, if (ausgewaehlt) amberFarbe else Color(0xFF2D3039)),
                    modifier = Modifier.clickable { aktiveId = eintrag.id }
                ) {
                    Text(
                        text = eintrag.titel.ifBlank { "Ohne Titel" },
                        color = if (ausgewaehlt) amberFarbe else Color.LightGray,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (aktiveNotiz != null) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF1A1C22),
                border = BorderStroke(1.dp, amberFarbe.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = aktiveNotiz.titel,
                            onValueChange = { neuerTitel ->
                                updateUndSpeichern(notizen.map {
                                    if (it.id == aktiveNotiz.id) it.copy(titel = neuerTitel) else it
                                })
                            },
                            placeholder = { Text("Überschrift...", color = Color.Gray) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = amberFarbe,
                                unfocusedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier.weight(1f)
                        )

                        IconButton(onClick = {
                            val titel = aktiveNotiz.titel.trim()
                            val inhalt = aktiveNotiz.inhalt.trim()
                            val shareText = when {
                                titel.isNotEmpty() && inhalt.isNotEmpty() -> "$titel\n\n$inhalt"
                                titel.isNotEmpty() -> titel
                                else -> inhalt
                            }
                            if (shareText.isNotEmpty()) {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, titel.ifBlank { "Notiz" })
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
                            Icon(Icons.Rounded.Share, contentDescription = "Teilen", tint = amberFarbe)
                        }

                        IconButton(onClick = {
                            val gefiltert = notizen.filterNot { it.id == aktiveNotiz.id }
                            updateUndSpeichern(gefiltert)
                            aktiveId = gefiltert.firstOrNull()?.id
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "Löschen", tint = Color(0xFFEF4444))
                        }
                    }

                    HorizontalDivider(color = Color(0xFF2A2D36), modifier = Modifier.padding(vertical = 8.dp))

                    OutlinedTextField(
                        value = aktiveNotiz.inhalt,
                        onValueChange = { neuerInhalt ->
                            updateUndSpeichern(notizen.map {
                                if (it.id == aktiveNotiz.id) it.copy(inhalt = neuerInhalt) else it
                            })
                        },
                        placeholder = { Text("Schreibe hier deinen Text...", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color(0xFFE5E7EB),
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                          ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )

                    Text(
                        text = "Automatisch gespeichert • ${aktiveNotiz.datum}",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                TextButton(onClick = { neueNotizAnlegen() }) {
                    Text("+ Ersten Text anlegen", color = amberFarbe)
                }
            }
        }
    }
}
