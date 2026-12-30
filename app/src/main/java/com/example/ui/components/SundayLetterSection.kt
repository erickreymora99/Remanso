package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.SundayLetter
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CreamText
import com.example.ui.theme.DimMistText
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MidnightSurfaceHigh
import com.example.ui.theme.MistText
import com.example.ui.theme.SagePrimary

/**
 * Editorial "Nota del domingo" letter card inside the Cuaderno chapter of the discreet panel.
 * Pure local synthesis with optional live Gemini poetic polish.
 */
@Composable
fun SundayLetterSection(
    letter: SundayLetter,
    polishedOverride: String?,
    isPolishing: Boolean,
    weeklyQuestion: String = "",
    onPolish: () -> Unit,
    onReflectInChat: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp))
            .background(
                androidx.compose.ui.graphics.Brush.horizontalGradient(
                    colors = listOf(MidnightSurfaceHigh.copy(alpha = 0.26f), androidx.compose.ui.graphics.Color.Transparent)
                )
            )
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = letter.dateLabel.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
            color = AmberAccent.copy(alpha = 0.88f)
        )
        Text(
            text = letter.title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = LoraFontFamily,
                fontStyle = FontStyle.Italic,
                lineHeight = 26.sp
            ),
            color = CreamText
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(1.6.dp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(AmberAccent.copy(alpha = 0.52f))
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = letter.opening,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.Medium
                    ),
                    color = CreamText.copy(alpha = 0.92f)
                )
                Text(
                    text = polishedOverride?.takeIf { it.isNotBlank() } ?: letter.bodyParagraph,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = LoraFontFamily,
                        lineHeight = 20.sp
                    ),
                    color = CreamText.copy(alpha = 0.88f)
                )
                letter.reliefsLine?.let { reliefs ->
                    Text(
                        text = reliefs,
                        style = MaterialTheme.typography.labelSmall,
                        color = SagePrimary.copy(alpha = 0.92f)
                    )
                }
                Text(
                    text = letter.softIntention,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontStyle = FontStyle.Italic,
                        lineHeight = 18.sp
                    ),
                    color = MistText.copy(alpha = 0.85f)
                )
                if (weeklyQuestion.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onReflectInChat("Sobre la pregunta viva de esta semana («$weeklyQuestion»): estuve pensándola un poco.")
                            }
                            .padding(vertical = 4.dp)
                            .testTag("sunday_weekly_question_btn"),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "Pregunta viva de esta semana: «$weeklyQuestion»",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = LoraFontFamily,
                                fontStyle = FontStyle.Italic,
                                lineHeight = 17.sp
                            ),
                            color = AmberAccent.copy(alpha = 0.90f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MidnightSurfaceHigh.copy(alpha = 0.22f))
                    .clickable(enabled = !isPolishing) { onPolish() }
                    .testTag("sunday_letter_polish_btn"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isPolishing) "Escribiendo…" else if (polishedOverride != null) "Reescribir" else "Afinar prosa",
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberAccent.copy(alpha = 0.92f),
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SagePrimary.copy(alpha = 0.20f))
                    .clickable {
                        val content = polishedOverride?.takeIf { it.isNotBlank() } ?: letter.bodyParagraph
                        onReflectInChat("Leí mi Nota del domingo («${letter.title}»): $content ¿Qué ves con calma para esta semana?")
                    }
                    .testTag("sunday_letter_chat_btn"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Conversarla",
                    style = MaterialTheme.typography.labelMedium,
                    color = CreamText,
                    maxLines = 1
                )
            }
        }
        if (letter.sampleDays == 0) {
            Text(
                text = "Se irá actualizando sola con los días que decidas anotar.",
                style = MaterialTheme.typography.labelSmall,
                color = DimMistText
            )
        }
    }
}
