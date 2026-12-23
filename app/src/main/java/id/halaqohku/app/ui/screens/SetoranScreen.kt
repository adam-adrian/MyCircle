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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val itemColors = ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    )

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
    ) {
        item(key = "header") {
            Column(modifier = Modifier.padding(bottom = 10.dp)) {
                Text(
                    text = "Setoran",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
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
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Belum ada setoran",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Ketuk + Input untuk menambahkan entri baru.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                                    style = MaterialTheme.typography.labelSmall,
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
                                style = MaterialTheme.typography.labelSmall.copy(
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
