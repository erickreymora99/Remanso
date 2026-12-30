package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CreamText
import com.example.ui.theme.DimMistText
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MidnightSurfaceHigh
import com.example.ui.theme.MistText
import com.example.ui.theme.SagePrimary

/**
 * Quiet notebook-ink text field colors (soft bottom-feeling border instead of heavy form boxes).
 */
@Composable
fun remansoFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = SagePrimary.copy(alpha = 0.58f),
    unfocusedBorderColor = MistText.copy(alpha = 0.16f),
    focusedLabelColor = SagePrimary,
    unfocusedLabelColor = DimMistText,
    focusedTextColor = CreamText,
    unfocusedTextColor = CreamText,
    cursorColor = SagePrimary,
    focusedContainerColor = MidnightSurfaceHigh.copy(alpha = 0.24f),
    unfocusedContainerColor = MidnightSurfaceHigh.copy(alpha = 0.12f)
)

/**
 * Editorial hairline divider with generous vertical calm.
 */
@Composable
fun EditorialRule(
    modifier: Modifier = Modifier,
    alpha: Float = 0.13f,
    tint: Color = MistText
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(0.6.dp)
            .background(tint.copy(alpha = alpha))
    )
}

/**
 * Artisanal section heading in Lora serif + optional quiet caption (zero accordion chrome).
 */
@Composable
fun EditorialChapterHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = LoraFontFamily),
            color = CreamText
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = DimMistText
            )
        }
    }
}

/**
 * Clean single-line editorial row link replacing chunky OutlinedButton boxes.
 * Preserves 48dp minimum touch target for effortless night-time tapping.
 */
@Composable
fun EditorialActionRow(
    label: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    icon: ImageVector? = null,
    accent: Color = CreamText,
    showBottomRule: Boolean = true,
    onClick: () -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clickable(onClick = onClick)
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent.copy(alpha = 0.85f),
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(11.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = accent,
                    maxLines = 1
                )
            }
            if (!detail.isNullOrBlank()) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = DimMistText,
                    maxLines = 1
                )
            }
        }
        if (showBottomRule) {
            EditorialRule(alpha = 0.11f)
        }
    }
}
