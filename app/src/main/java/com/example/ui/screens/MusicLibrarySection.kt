package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.ai.GeminiCompanion
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CreamText
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MistText
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SagePrimary

/**
 * Simple, zero-bloat musicotherapy recommender with direct YouTube Music links.
 * No manual saved list or library management — just mood-based or style-based picks.
 */
@Composable
fun PersonalMusicCard(
    aiSuggestions: List<GeminiCompanion.MusicSuggestion>,
    isLoadingSuggestions: Boolean,
    onRequestSuggestions: (String) -> Unit
) {
    val context = LocalContext.current
    var requestedStyle by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = requestedStyle,
            onValueChange = { requestedStyle = it },
            label = { Text("Estilo o instrumento (opcional)") },
            placeholder = { Text("Ej: lluvia, piano suave, jazz, lo-fi, clásica…", style = MaterialTheme.typography.bodySmall) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    if (!isLoadingSuggestions) onRequestSuggestions(requestedStyle)
                }
            ),
            colors = remansoFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("music_style_input")
        )

        Button(
            onClick = { onRequestSuggestions(requestedStyle) },
            enabled = !isLoadingSuggestions,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SageContainer,
                contentColor = CreamText
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("suggest_music_btn")
        ) {
            if (isLoadingSuggestions) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = CreamText
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Buscando con criterio de musicoterapia…")
            } else {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (requestedStyle.isBlank()) "Recomendar según cómo estoy"
                    else "Recomendar «${requestedStyle.trim()}»"
                )
            }
        }

        if (aiSuggestions.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                aiSuggestions.forEach { sug ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { openInYouTubeMusic(context, sug.title, sug.artist) }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .fillMaxHeight()
                                    .background(AmberAccent.copy(alpha = 0.72f))
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    sug.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = LoraFontFamily),
                                    color = CreamText
                                )
                                Text(
                                    "${sug.artist} · ${sug.moodTag}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberAccent
                                )
                                if (sug.reason.isNotBlank()) {
                                    Text(
                                        sug.reason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MistText
                                    )
                                }
                                Row(
                                    modifier = Modifier.padding(top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = "Abrir en YouTube Music",
                                        tint = SagePrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        "Abrir en YouTube Music",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SagePrimary
                                    )
                                }
                            }
                        }
                        EditorialRule(alpha = 0.11f)
                    }
                }
            }
        }
    }
}

private fun openInYouTubeMusic(context: Context, title: String, artist: String) {
    val query = Uri.encode("$title $artist".trim())
    val uriString = "https://music.youtube.com/search?q=$query"
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString))
        context.startActivity(intent)
    } catch (_: Exception) {
    }
}
