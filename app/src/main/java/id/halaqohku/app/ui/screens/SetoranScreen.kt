package id.halaqohku.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.halaqohku.app.data.db.SetoranEntryEntity
import id.halaqohku.app.ui.components.InitialsBadge
import id.halaqohku.app.ui.viewmodel.HalaqohUiState
import id.halaqohku.app.util.QuranPages

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SetoranScreen(
    uiState: HalaqohUiState,
    onEditEntry: (SetoranEntryEntity) -> Unit,
    onNewInput: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val itemColors = ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    )

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
    ) {
        item(key = "header") {
            Column(modifier = Modifier.padding(bottom = 12.dp)) {
                Text(
                    text = "Setoran",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${uiState.setoranRows.size} entri pada tanggal ini · ketuk baris untuk edit",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (uiState.setoranRows.isEmpty() && !uiState.isLoading) {
            item(key = "empty") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Belum ada setoran",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Catat ziyadah, murojaah, atau wirid santri pada tanggal ini.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        FilledTonalButton(
                            onClick = onNewInput,
                            shapes = ButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Input Setoran")
                        }
                    }
                }
            }
        } else {
            itemsIndexed(
                items = uiState.setoranRows,
                key = { _, row -> row.entry.id }
            ) { index, row ->
                val entry = row.entry
                val summary = buildSetoranSummary(entry)

                SegmentedListItem(
                    selected = false,
                    onClick = { onEditEntry(entry) },
                    shapes = ListItemDefaults.segmentedShapes(
                        index = index,
                        count = uiState.setoranRows.size
                    ),
                    colors = itemColors,
                    modifier = Modifier.semantics {
                        onClick(label = "Edit setoran ${row.santriName}") {
                            onEditEntry(entry)
                            true
                        }
                    },
                    leadingContent = {
                        InitialsBadge(name = row.santriName, highlighted = true)
                    },
                    supportingContent = {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (entry.note.isNotBlank()) {
                                Text(
                                    text = entry.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    content = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = row.santriName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = entry.timeLabel,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                )
            }
        }
    }
}

private fun buildSetoranSummary(entry: SetoranEntryEntity): String {
    val parts = mutableListOf<String>()
    if (entry.zStart != null && entry.zEnd != null) {
        val j1 = entry.zJuzStart ?: QuranPages.juzForPage(entry.zStart)
        val j2 = entry.zJuzEnd ?: QuranPages.juzForPage(entry.zEnd)
        val rangeStr = if (entry.zStart == entry.zEnd) {
            "Hal ${entry.zStart}"
        } else {
            "Hal ${entry.zStart}–${entry.zEnd} (${entry.zCount}h)"
        }
        val juzStr = if (j1 == j2) "J.$j1" else "J.$j1-$j2"
        parts.add("Z: $rangeStr · $juzStr")
    }
    entry.murojaahFormatted?.let { parts.add("M: $it") }
    if (entry.wiridJuz.isNotBlank()) {
        val wiridList = QuranPages.parseWiridJuz(entry.wiridJuz)
        if (wiridList.isNotEmpty()) {
            parts.add("W: ${QuranPages.formatWiridSummary(wiridList)}")
        }
    }
    return if (parts.isEmpty()) "Catatan" else parts.joinToString("  ·  ")
}
