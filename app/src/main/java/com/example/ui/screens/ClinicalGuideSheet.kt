package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.ClinicalCategory
import com.example.domain.ClinicalScenario
import com.example.domain.ClinicalScenarioCatalog
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CreamText
import com.example.ui.theme.DimMistText
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MidnightCanvas
import com.example.ui.theme.MidnightDeep
import com.example.ui.theme.MidnightSurfaceHigh
import com.example.ui.theme.MistText
import com.example.ui.theme.SagePrimary
import com.example.ui.theme.WarmCare

/**
 * Editorial reference sheet explaining psychological & psychiatric patterns in plain, rigorous
 * Spanish with evidence-based self-management strategies (CBT, ACT, DBT/TIPP, BA, CBT-I).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClinicalGuideSheet(
    onExploreInChat: (ClinicalScenario) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategory by remember { mutableStateOf<ClinicalCategory?>(null) }
    var expandedId by remember { mutableStateOf<String?>(ClinicalScenarioCatalog.all.first().id) }
    val scenarios = remember(selectedCategory) { ClinicalScenarioCatalog.byCategory(selectedCategory) }
    val scrollState = rememberScrollState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MidnightCanvas.copy(alpha = 0.90f),
        contentColor = CreamText,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MidnightCanvas.copy(alpha = 0.92f),
                            MidnightDeep.copy(alpha = 0.98f)
                        )
                    )
                )
                .navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(MistText.copy(alpha = 0.24f))
                )
            }

            // Editorial masthead
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 12.dp, top = 6.dp, bottom = 8.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Mapa de estados y manejo",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = LoraFontFamily,
                            fontSize = 23.sp
                        ),
                        color = CreamText
                    )
                    Text(
                        text = "Marco psicológico y psiquiátrico en lenguaje claro · orientativo, no diagnóstico",
                        style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp),
                        color = DimMistText
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("clinical_guide_close_btn")) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cerrar guía",
                        tint = MistText.copy(alpha = 0.85f),
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            // Flat tonal category filter row with bottom amber ink rule (zero wireframe pills)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                val filterItems: List<Pair<ClinicalCategory?, String>> =
                    listOf(null to "Todos") + ClinicalCategory.entries.map { it to it.label }
                filterItems.forEach { (cat, label) ->
                    val isSelected = selectedCategory == cat
                    Column(
                        modifier = Modifier
                            .height(48.dp)
                            .semantics { selected = isSelected }
                            .clickable(role = Role.Tab) {
                                selectedCategory = cat
                                val firstInCat = ClinicalScenarioCatalog.byCategory(cat).firstOrNull()?.id
                                expandedId = if (expandedId != null && ClinicalScenarioCatalog.byCategory(cat).any { it.id == expandedId }) {
                                    expandedId
                                } else {
                                    firstInCat
                                }
                            }
                            .testTag("clinical_cat_${cat?.key ?: "all"}"),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = if (isSelected) LoraFontFamily else MaterialTheme.typography.labelLarge.fontFamily,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (isSelected) CreamText else DimMistText,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(if (isSelected) 22.dp else 0.dp)
                                .height(2.dp)
                                .clip(CircleShape)
                                .background(AmberAccent.copy(alpha = 0.85f))
                        )
                    }
                }
            }
            EditorialRule(alpha = 0.14f)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                scenarios.forEachIndexed { idx, scenario ->
                    val isExpanded = expandedId == scenario.id
                    ClinicalScenarioRow(
                        scenario = scenario,
                        expanded = isExpanded,
                        onToggle = { expandedId = if (isExpanded) null else scenario.id },
                        onExploreInChat = { onExploreInChat(scenario) }
                    )
                    if (idx < scenarios.lastIndex) {
                        EditorialRule(alpha = 0.10f)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Nota: este mapa resume mecanismos y técnicas con respaldo clínico (TCC, ACT, DBT, Activación Conductual, CBT-I). No constituye un diagnóstico médico ni sustituye una evaluación con psicología o psiquiatría.",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = LoraFontFamily,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 16.sp
                    ),
                    color = DimMistText.copy(alpha = 0.86f),
                    modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun ClinicalScenarioRow(
    scenario: ClinicalScenario,
    expanded: Boolean,
    onToggle: () -> Unit,
    onExploreInChat: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggle)
                .padding(vertical = 10.dp)
                .testTag("clinical_scenario_${scenario.id}"),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = scenario.frameworks.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.6.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = AmberAccent.copy(alpha = 0.86f)
                )
                Text(
                    text = scenario.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.Medium
                    ),
                    color = CreamText
                )
                Text(
                    text = scenario.shortSummary,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                    color = MistText.copy(alpha = 0.82f)
                )
            }
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Contraer ${scenario.title}" else "Ver detalles de ${scenario.title}",
                    tint = MistText.copy(alpha = 0.72f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Mechanism block with quiet sage left rail
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MidnightSurfaceHigh.copy(alpha = 0.28f),
                                    MidnightSurfaceHigh.copy(alpha = 0.04f)
                                )
                            )
                        )
                        .padding(vertical = 10.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(SagePrimary.copy(alpha = 0.76f))
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Qué está ocurriendo",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = SagePrimary
                        )
                        Text(
                            text = scenario.mechanism,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = CreamText.copy(alpha = 0.90f)
                        )
                    }
                }

                // Evidence-based steps
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(
                        text = "Cómo suele manejarse",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AmberAccent.copy(alpha = 0.92f)
                    )
                    scenario.evidenceSteps.forEachIndexed { idx, step ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "${idx + 1}.",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = LoraFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = AmberAccent.copy(alpha = 0.78f),
                                modifier = Modifier.padding(top = 1.dp)
                            )
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                color = CreamText.copy(alpha = 0.88f),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // What maintains the loop
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Qué suele mantener el ciclo",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = MistText
                    )
                    Text(
                        text = scenario.whatMaintainsIt,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = MistText.copy(alpha = 0.84f)
                    )
                }

                // When to consult a clinician
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(WarmCare.copy(alpha = 0.72f))
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Cuándo conviene evaluación profesional",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = WarmCare
                        )
                        Text(
                            text = scenario.whenToConsult,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = MistText.copy(alpha = 0.88f)
                        )
                    }
                }

                // Editorial borderless link to bring scenario directly into chat
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(role = Role.Button, onClick = onExploreInChat)
                        .padding(horizontal = 4.dp)
                        .testTag("clinical_explore_${scenario.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Trabajar este escenario en el chat",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = LoraFontFamily,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.Medium
                        ),
                        color = AmberAccent
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = AmberAccent,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
