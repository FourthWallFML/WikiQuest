package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.CustomQuestionJsonParser
import com.example.model.CustomQuestion
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.GoldTrophy
import com.example.viewmodel.DataState

private enum class CurationFlagFilter(val label: String) {
    ALL("Alle"),
    CURATED("Curated"),
    UNCURATED("Niet curated"),
    VERIFIED("Verified"),
    UNVERIFIED("Niet verified")
}

@Composable
fun DatabaseCurationScreen(
    questionsState: DataState<List<CustomQuestion>>,
    onToggleCurated: (String, Boolean) -> Unit,
    onToggleVerified: (String, Boolean) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var flagFilter by rememberSaveable { mutableStateOf(CurationFlagFilter.ALL) }
    var selectedTheme by rememberSaveable { mutableStateOf<String?>(null) }
    var expandedQuestionId by rememberSaveable { mutableStateOf<String?>(null) }

    val allQuestions = (questionsState as? DataState.Success)?.data.orEmpty()
    val curatedCount = allQuestions.count { it.curated }
    val verifiedCount = allQuestions.count { it.verified }

    val themes = remember(allQuestions) {
        allQuestions.map { it.theme }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val filteredQuestions = remember(allQuestions, searchQuery, flagFilter, selectedTheme) {
        val cleanQuery = searchQuery.trim().lowercase()
        allQuestions.filter { q ->
            val themeOk = selectedTheme == null || q.theme.equals(selectedTheme, ignoreCase = true)
            val flagOk = when (flagFilter) {
                CurationFlagFilter.ALL -> true
                CurationFlagFilter.CURATED -> q.curated
                CurationFlagFilter.UNCURATED -> !q.curated
                CurationFlagFilter.VERIFIED -> q.verified
                CurationFlagFilter.UNVERIFIED -> !q.verified
            }
            val searchOk = cleanQuery.isEmpty() ||
                q.question.lowercase().contains(cleanQuery) ||
                q.correctAnswer.lowercase().contains(cleanQuery) ||
                q.theme.lowercase().contains(cleanQuery) ||
                q.subTheme.lowercase().contains(cleanQuery) ||
                q.difficultyDisplayLabel.lowercase().contains(cleanQuery)
            themeOk && flagOk && searchOk
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "curation_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Database beheer",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${allQuestions.size} vragen • $curatedCount curated • $verifiedCount verified",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (allQuestions.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                val exported = CustomQuestionJsonParser.exportToJson(
                                    filteredQuestions.ifEmpty { allQuestions }
                                )
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("WikiQuest Database JSON", exported))
                                Toast.makeText(context, "JSON gekopieerd naar klembord", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.testTag("curation_export_json_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Kopieer JSON met curated en verified vlagjes",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item(key = "curation_legend") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = GoldTrophy,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Curated = goede vraag",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = CorrectGreen,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Verified = juist",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (allQuestions.isNotEmpty()) {
                item(key = "curation_search_and_filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Zoek op vraag, antwoord of thema…", maxLines = 1) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Wis zoekterm",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("curation_search_input")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CurationFlagFilter.entries.forEach { filter ->
                                CompactFilterPill(
                                    label = filter.label,
                                    selected = flagFilter == filter,
                                    onClick = { flagFilter = filter },
                                    tag = "curation_filter_${filter.name.lowercase()}"
                                )
                            }
                        }

                        if (themes.size > 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CompactFilterPill(
                                    label = "Alle thema's",
                                    selected = selectedTheme == null,
                                    onClick = { selectedTheme = null },
                                    tag = "curation_theme_all"
                                )
                                themes.forEach { theme ->
                                    CompactFilterPill(
                                        label = theme,
                                        selected = selectedTheme == theme,
                                        onClick = { selectedTheme = theme },
                                        tag = "curation_theme_${theme.lowercase().replace(' ', '_')}"
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when (questionsState) {
                DataState.Loading -> {
                    item(key = "curation_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is DataState.Error -> {
                    item(key = "curation_error") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = questionsState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                is DataState.Success -> {
                    if (allQuestions.isEmpty()) {
                        item(key = "curation_empty") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FactCheck,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "Nog geen vragen in de database",
                                        style = MaterialTheme.typography.titleMedium,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Importeer JSON in de Vragenbank of bewaar een feit tijdens een quiz om hier snel te curaten en verifiëren.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else if (filteredQuestions.isEmpty()) {
                        item(key = "curation_filtered_empty") {
                            Text(
                                text = "Geen vragen gevonden voor dit filter.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp)
                            )
                        }
                    } else {
                        items(filteredQuestions, key = { it.id }) { item ->
                            val isExpanded = expandedQuestionId == item.id
                            CompactCurationRow(
                                item = item,
                                isExpanded = isExpanded,
                                onToggleExpand = {
                                    expandedQuestionId = if (isExpanded) null else item.id
                                },
                                onToggleCurated = { onToggleCurated(item.id, !item.curated) },
                                onToggleVerified = { onToggleVerified(item.id, !item.verified) },
                                onDelete = { onDeleteQuestion(item.id) }
                            )
                        }
                    }
                }
            }

            item(key = "curation_bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun CompactFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun CompactCurationRow(
    item: CustomQuestion,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleCurated: () -> Unit,
    onToggleVerified: () -> Unit,
    onDelete: () -> Unit
) {
    val themeTag = buildString {
        append(item.theme.ifBlank { "Algemeen" })
        if (item.subTheme.isNotBlank()) {
            append(" • ")
            append(item.subTheme)
        }
        if (item.difficultyDisplayLabel.isNotBlank()) {
            append(" • ")
            append(item.difficultyDisplayLabel)
        }
    }

    val borderColor = when {
        item.curated && item.verified -> CorrectGreen.copy(alpha = 0.5f)
        item.curated -> GoldTrophy.copy(alpha = 0.55f)
        item.verified -> CorrectGreen.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("compact_row_${item.id}")
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onToggleExpand)
                        .padding(vertical = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = themeTag.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (item.imageUrl.isNotBlank()) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = "Bevat afbeelding",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Text(
                        text = item.question,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = if (isExpanded) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "→ ${item.correctAnswer}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CorrectGreen,
                        maxLines = if (isExpanded) Int.MAX_VALUE else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactFlagToggleButton(
                        active = item.curated,
                        shortLabel = "Cur.",
                        contentDescription = if (item.curated) "Curated uitschakelen" else "Markeer als curated (goede vraag)",
                        activeIcon = Icons.Rounded.Star,
                        inactiveIcon = Icons.Rounded.StarBorder,
                        activeTint = GoldTrophy,
                        onClick = onToggleCurated,
                        tag = "compact_curated_${item.id}"
                    )

                    CompactFlagToggleButton(
                        active = item.verified,
                        shortLabel = "Ver.",
                        contentDescription = if (item.verified) "Verified uitschakelen" else "Markeer als verified (juist)",
                        activeIcon = Icons.Rounded.Verified,
                        inactiveIcon = Icons.Rounded.FactCheck,
                        activeTint = CorrectGreen,
                        onClick = onToggleVerified,
                        tag = "compact_verified_${item.id}"
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (item.imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = item.imageUrl,
                            contentDescription = "Afbeelding bij vraag",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        )
                    }
                    if (item.alternativeAnswers.isNotEmpty()) {
                        Text(
                            text = "Alternatieven: ${item.alternativeAnswers.joinToString(" • ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val metaSummary = buildString {
                            if (item.difficultyDisplayLabel.isNotBlank()) {
                                append("Niveau: ${item.difficultyDisplayLabel} • ")
                            }
                            append("Curated: ${if (item.curated) "Ja" else "Nee"} • Verified: ${if (item.verified) "Ja" else "Nee"}")
                        }
                        Text(
                            text = metaSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("compact_delete_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Verwijder vraag",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactFlagToggleButton(
    active: Boolean,
    shortLabel: String,
    contentDescription: String,
    activeIcon: ImageVector,
    inactiveIcon: ImageVector,
    activeTint: Color,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (active) activeTint.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (active) 1.5.dp else 1.dp,
            color = if (active) activeTint else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (active) activeIcon else inactiveIcon,
                contentDescription = contentDescription,
                tint = if (active) activeTint else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = shortLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (active) activeTint else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
