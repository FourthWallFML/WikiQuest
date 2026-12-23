package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CustomQuestionJsonParser
import com.example.model.AnswerInputMode
import com.example.model.CustomQuestion
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.GoldTrophy
import com.example.viewmodel.DataState

private enum class CuratedFilter(val label: String) {
    ALL("Alle"),
    CURATED("Curated"),
    VERIFIED("Verified"),
    UNVERIFIED("Niet verified")
}

@Composable
fun QuestionBankScreen(
    questionsState: DataState<List<CustomQuestion>>,
    selectedAnswerMode: AnswerInputMode,
    isImporting: Boolean,
    onSelectAnswerMode: (AnswerInputMode) -> Unit,
    onImportJson: (String, () -> Unit) -> Unit,
    onToggleCurated: (String, Boolean) -> Unit,
    onToggleVerified: (String, Boolean) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onPlayDatabaseQuiz: (theme: String?, subTheme: String?, curatedOnly: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showImportDialog by rememberSaveable { mutableStateOf(false) }
    var jsonDraftText by rememberSaveable { mutableStateOf("") }
    var selectedTheme by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedSubTheme by rememberSaveable { mutableStateOf<String?>(null) }
    var curatedFilter by rememberSaveable { mutableStateOf(CuratedFilter.ALL) }

    val allQuestions = (questionsState as? DataState.Success)?.data.orEmpty()
    val curatedCount = allQuestions.count { it.curated }
    val verifiedCount = allQuestions.count { it.verified }

    val themes = remember(allQuestions) {
        allQuestions.map { it.theme }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val subThemes = remember(allQuestions, selectedTheme) {
        if (selectedTheme == null) {
            emptyList()
        } else {
            allQuestions
                .filter { it.theme.equals(selectedTheme, ignoreCase = true) && it.subTheme.isNotBlank() }
                .map { it.subTheme }
                .distinct()
                .sorted()
        }
    }

    val filteredQuestions = remember(allQuestions, selectedTheme, selectedSubTheme, curatedFilter) {
        allQuestions.filter { q ->
            val themeOk = selectedTheme == null || q.theme.equals(selectedTheme, ignoreCase = true)
            val subOk = selectedSubTheme == null || q.subTheme.equals(selectedSubTheme, ignoreCase = true)
            val statusOk = when (curatedFilter) {
                CuratedFilter.ALL -> true
                CuratedFilter.CURATED -> q.curated
                CuratedFilter.VERIFIED -> q.verified
                CuratedFilter.UNVERIFIED -> !q.verified
            }
            themeOk && subOk && statusOk
        }
    }

    if (showImportDialog) {
        JsonImportDialog(
            jsonText = jsonDraftText,
            isImporting = isImporting,
            onJsonTextChange = { jsonDraftText = it },
            onDismiss = { if (!isImporting) showImportDialog = false },
            onConfirmImport = {
                onImportJson(jsonDraftText) {
                    jsonDraftText = ""
                    showImportDialog = false
                }
            }
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "bank_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Vragenbank",
                            style = MaterialTheme.typography.headlineLarge,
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
                                val exported = CustomQuestionJsonParser.exportToJson(filteredQuestions.ifEmpty { allQuestions })
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("WikiQuest Vragenbank JSON", exported))
                                Toast.makeText(context, "JSON gekopieerd naar klembord", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.testTag("export_json_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Kopieer vragen als JSON",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item(key = "bank_actions_card") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showImportDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("open_json_import_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FileUpload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Importeer JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            OutlinedButton(
                                onClick = {
                                    onPlayDatabaseQuiz(
                                        selectedTheme,
                                        selectedSubTheme,
                                        curatedFilter == CuratedFilter.CURATED
                                    )
                                },
                                enabled = filteredQuestions.isNotEmpty(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("start_bank_quiz_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Speel (${filteredQuestions.size})",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Compact Play Mode Switcher (Meerkeuze vs Antwoordknop)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AnswerInputMode.entries.forEach { mode ->
                                    val isSelected = mode == selectedAnswerMode
                                    val icon = when (mode) {
                                        AnswerInputMode.MULTIPLE_CHOICE -> Icons.Rounded.GridView
                                        AnswerInputMode.SELF_CHECK -> Icons.Rounded.Visibility
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onSelectAnswerMode(mode) }
                                            .testTag("bank_mode_${mode.name.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = mode.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (allQuestions.isNotEmpty()) {
                item(key = "bank_filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Curated filter chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CuratedFilter.entries.forEach { filter ->
                                BankFilterChip(
                                    label = filter.label,
                                    selected = curatedFilter == filter,
                                    onClick = { curatedFilter = filter },
                                    tag = "bank_status_${filter.name.lowercase()}"
                                )
                            }
                        }

                        // Theme filter chips
                        if (themes.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BankFilterChip(
                                    label = "Alle thema's",
                                    selected = selectedTheme == null,
                                    onClick = {
                                        selectedTheme = null
                                        selectedSubTheme = null
                                    },
                                    tag = "bank_theme_all"
                                )
                                themes.forEach { theme ->
                                    BankFilterChip(
                                        label = theme,
                                        selected = selectedTheme == theme,
                                        onClick = {
                                            selectedTheme = theme
                                            selectedSubTheme = null
                                        },
                                        tag = "bank_theme_${theme.lowercase().replace(' ', '_')}"
                                    )
                                }
                            }
                        }

                        // Sub-theme filter chips when a theme has sub-themes
                        if (subThemes.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BankFilterChip(
                                    label = "Alle sub-thema's",
                                    selected = selectedSubTheme == null,
                                    onClick = { selectedSubTheme = null },
                                    tag = "bank_subtheme_all"
                                )
                                subThemes.forEach { sub ->
                                    BankFilterChip(
                                        label = sub,
                                        selected = selectedSubTheme == sub,
                                        onClick = { selectedSubTheme = sub },
                                        tag = "bank_subtheme_${sub.lowercase().replace(' ', '_')}"
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when (questionsState) {
                DataState.Loading -> {
                    item(key = "bank_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is DataState.Error -> {
                    item(key = "bank_error") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = questionsState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                is DataState.Success -> {
                    if (allQuestions.isEmpty()) {
                        item(key = "bank_empty") {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LibraryBooks,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = stringResource(R.string.empty_bank_title),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = stringResource(R.string.empty_bank_subtitle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Button(
                                        onClick = {
                                            jsonDraftText = CustomQuestionJsonParser.SAMPLE_IMPORT_JSON
                                            showImportDialog = true
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("load_sample_import_button")
                                    ) {
                                        Text("Probeer met voorbeeld-JSON")
                                    }
                                }
                            }
                        }
                    } else if (filteredQuestions.isEmpty()) {
                        item(key = "bank_filter_empty") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Geen vragen gevonden voor dit filter.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp)
                                )
                            }
                        }
                    } else {
                        items(filteredQuestions, key = { it.id }) { item ->
                            CustomQuestionCard(
                                item = item,
                                onToggleCurated = { onToggleCurated(item.id, !item.curated) },
                                onToggleVerified = { onToggleVerified(item.id, !item.verified) },
                                onDelete = { onDeleteQuestion(item.id) }
                            )
                        }
                    }
                }
            }

            item(key = "bank_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun BankFilterChip(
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
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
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
private fun CustomQuestionCard(
    item: CustomQuestion,
    onToggleCurated: () -> Unit,
    onToggleVerified: () -> Unit,
    onDelete: () -> Unit
) {
    val themeLabel = buildString {
        append(item.theme.ifBlank { "Algemeen" })
        if (item.subTheme.isNotBlank()) {
            append(" • ")
            append(item.subTheme)
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                item.verified -> CorrectGreen.copy(alpha = 0.45f)
                item.curated -> GoldTrophy.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = themeLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.difficultyDisplayLabel.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = item.difficultyDisplayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_custom_q_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Verwijder vraag",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                if (item.imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = item.imageUrl,
                        contentDescription = "Afbeelding bij vraag",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.question,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Juist antwoord: ${item.correctAnswer}",
                        style = MaterialTheme.typography.labelLarge,
                        color = CorrectGreen
                    )

                    if (item.alternativeAnswers.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Alternatieven: ${item.alternativeAnswers.joinToString(" • ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (item.curated) GoldTrophy.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (item.curated) GoldTrophy else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onToggleCurated)
                        .testTag("toggle_curated_${item.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (item.curated) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = null,
                            tint = if (item.curated) GoldTrophy else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (item.curated) "Curated" else "Curate",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (item.curated) GoldTrophy else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (item.verified) CorrectGreen.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (item.verified) CorrectGreen else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onToggleVerified)
                        .testTag("toggle_verified_${item.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (item.verified) Icons.Rounded.Verified else Icons.Rounded.FactCheck,
                            contentDescription = null,
                            tint = if (item.verified) CorrectGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (item.verified) "Verified" else "Verifieer",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (item.verified) CorrectGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JsonImportDialog(
    jsonText: String,
    isImporting: Boolean,
    onJsonTextChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirmImport: () -> Unit
) {
    val context = LocalContext.current
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!content.isNullOrBlank()) {
                    onJsonTextChange(content)
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Kon bestand niet lezen: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val previewStatus = remember(jsonText) {
        if (jsonText.isBlank()) {
            null
        } else {
            runCatching { CustomQuestionJsonParser.parseJson(jsonText) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("JSON-vragen importeren") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Velden: vraag, juisteAntwoord, alternatieveAntwoorden, thema, subThema, moeilijkheidsgraad, afbeeldingslink, curated, verified.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { filePicker.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pick_json_file_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Bestand", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { onJsonTextChange(CustomQuestionJsonParser.SAMPLE_IMPORT_JSON) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("insert_sample_json_button")
                    ) {
                        Text("Voorbeeld", maxLines = 1)
                    }
                }

                OutlinedTextField(
                    value = jsonText,
                    onValueChange = onJsonTextChange,
                    placeholder = { Text("[{\"vraag\": \"...\", \"juisteAntwoord\": \"...\"}]") },
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    minLines = 6,
                    maxLines = 10,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("json_import_input")
                )

                previewStatus?.let { result ->
                    if (result.isSuccess) {
                        val parsed = result.getOrThrow()
                        Text(
                            text = "Gereed om ${parsed.validDrafts.size} vragen te importeren" +
                                if (parsed.skippedCount > 0) " (${parsed.skippedCount} ongeldig)" else ".",
                            style = MaterialTheme.typography.labelMedium,
                            color = CorrectGreen
                        )
                    } else {
                        Text(
                            text = result.exceptionOrNull()?.localizedMessage ?: "Ongeldige JSON",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmImport,
                enabled = !isImporting && previewStatus?.isSuccess == true,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_json_import_button")
            ) {
                if (isImporting) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text("Importeer")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isImporting,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Annuleren")
            }
        }
    )
}
