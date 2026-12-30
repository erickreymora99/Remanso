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
    }
}
