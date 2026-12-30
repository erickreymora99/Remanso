package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.example.data.BookItem
import com.example.data.LibraryContent
import com.example.data.PublicDomainQuote
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CreamText
import com.example.ui.theme.DimMistText
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MidnightSurfaceHigh
import com.example.ui.theme.MistText
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SagePrimary

@Composable
fun LibrarySectionCard(
    quote: PublicDomainQuote,
    books: List<BookItem>,
    isLoadingBookAi: Boolean,
    onNextQuote: () -> Unit,
    onReflectQuote: (PublicDomainQuote) -> Unit,
    onRequestBookSuggestion: () -> Unit,
    onAddBook: (String, String, String) -> Unit,
    onCycleBookStatus: (BookItem) -> Unit,
    onDeleteBook: (Long) -> Unit
) {
    var showAddBook by remember { mutableStateOf(false) }
    var pendingDeleteBook by remember { mutableStateOf<BookItem?>(null) }
    var expandedIdeaIdx by remember { mutableStateOf<Int?>(0) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial pull-quote with delicate amber left rail and whisper-quiet text actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(AmberAccent.copy(alpha = 0.72f))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "«${quote.text}»",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = LoraFontFamily,
                        fontStyle = FontStyle.Italic
                    ),
                    color = CreamText
                )
                Text(
                    text = "${quote.author} · ${quote.source}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberAccent
                )
                Text(
                    text = quote.reflection,
                    style = MaterialTheme.typography.bodySmall,
                    color = MistText
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .clickable(onClick = onNextQuote)
                            .padding(end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = MistText.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Otra cita", color = CreamText, style = MaterialTheme.typography.labelMedium)
                    }
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { onReflectQuote(quote) }
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.ChatBubbleOutline,
                            contentDescription = null,
                            tint = SagePrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Conversar", color = SagePrimary, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Original plain-Spanish key concept notes separated by delicate hairlines
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                "Ideas clave",
                style = MaterialTheme.typography.labelLarge,
                color = SagePrimary,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            LibraryContent.keyIdeas.forEachIndexed { idx, idea ->
                val open = expandedIdeaIdx == idx
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedIdeaIdx = if (open) null else idx }
                        .padding(vertical = 10.dp)
                ) {
                    Text(
                        idea.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = LoraFontFamily),
                        color = CreamText
                    )
                    Text(
                        idea.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberAccent.copy(alpha = 0.85f)
                    )
                    if (open) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(idea.body, style = MaterialTheme.typography.bodySmall, color = MistText)
                    }
                }
                EditorialRule(alpha = 0.11f)
            }
        }

        // Personal book shelf (quiet editorial list)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Estante personal",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = LoraFontFamily),
                    color = CreamText
                )
                IconButton(onClick = { showAddBook = true }, modifier = Modifier.testTag("add_book_btn")) {
                    Icon(Icons.Rounded.Add, contentDescription = "Añadir libro", tint = AmberAccent)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable(enabled = !isLoadingBookAi, onClick = onRequestBookSuggestion)
                    .padding(horizontal = 2.dp)
                    .testTag("suggest_book_btn"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isLoadingBookAi) {
                    CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = SagePrimary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Buscando una lectura…", style = MaterialTheme.typography.bodyMedium, color = CreamText)
                } else {
                    Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = SagePrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        "Recomendar un libro para mi momento",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SagePrimary
                    )
                }
            }
            EditorialRule(alpha = 0.12f)

            Column(modifier = Modifier.fillMaxWidth()) {
                books.forEach { book ->
                    val (statusLabel, statusBg) = when (book.status) {
                        "leyendo" -> "Leyendo" to AmberContainer
                        "leido" -> "Leído" to SageContainer
                        else -> "Por leer" to MidnightSurfaceHigh
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    book.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = LoraFontFamily),
                                    color = CreamText
                                )
                                val meta = buildString {
                                    append(book.author)
                                    if (book.isPublicDomain) append(" · Dominio público")
                                }
                                Text(meta, style = MaterialTheme.typography.labelSmall, color = DimMistText)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onCycleBookStatus(book) }
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(statusBg.copy(alpha = 0.65f))
                                            .padding(horizontal = 9.dp, vertical = 5.dp)
                                    ) {
                                        Text(statusLabel, style = MaterialTheme.typography.labelSmall, color = CreamText)
                                    }
                                }
                                IconButton(onClick = { pendingDeleteBook = book }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Quitar libro",
                                        tint = MistText.copy(alpha = 0.62f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        if (book.reason.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                book.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MistText.copy(alpha = 0.86f)
                            )
                        }
                    }
                    EditorialRule(alpha = 0.11f)
                }
            }
        }
    }

    if (showAddBook) {
        AddBookDialog(
            onDismiss = { showAddBook = false },
            onSave = { title, author, reason ->
                onAddBook(title, author, reason)
                showAddBook = false
            }
        )
    }

    pendingDeleteBook?.let { bookToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteBook = null },
            containerColor = MidnightSurface,
            titleContentColor = CreamText,
            textContentColor = MistText,
            title = {
                Text(
                    "¿Quitar este libro?",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = LoraFontFamily)
                )
            },
            text = {
                Text("Se quitará «${bookToDelete.title}» de tu estante personal.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteBook(bookToDelete.id)
                        pendingDeleteBook = null
                    }
                ) {
                    Text("Quitar", color = AmberAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteBook = null }) {
                    Text("Cancelar", color = MistText)
                }
            }
        )
    }
}

@Composable
private fun AddBookDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
        titleContentColor = CreamText,
        textContentColor = MistText,
        title = {
            Text(
                "Agregar libro",
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = LoraFontFamily)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, colors = remansoFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Autor") }, colors = remansoFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Por qué me llama (opcional)") }, colors = remansoFieldColors(), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (title.isNotBlank()) onSave(title.trim(), author.trim(), reason.trim())
                },
                enabled = title.isNotBlank()
            ) {
                Text("Guardar", color = SagePrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = MistText) }
        }
    )
}
