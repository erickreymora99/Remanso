package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.ContextualWhisper
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CreamText
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MidnightGlass
import com.example.ui.theme.MistText

/**
 * Quiet, whisper-thin contextual rail resting gently above the composer pill.
 * Shows at most 2 low-pressure invitations matched to the hour and body state.
 */
@Composable
fun ContextualWhisperRail(
    whispers: List<ContextualWhisper>,
    onTrigger: (ContextualWhisper) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = whispers.isNotEmpty(),
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            whispers.take(2).forEach { whisper ->
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MidnightGlass.copy(alpha = 0.24f))
                        .border(0.6.dp, MistText.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
                        .clickable { onTrigger(whisper) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("whisper_${whisper.key}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(AmberAccent.copy(alpha = 0.72f))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = whisper.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = LoraFontFamily,
                            fontStyle = FontStyle.Italic,
                            fontSize = 12.5.sp
                        ),
                        color = CreamText.copy(alpha = 0.86f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
