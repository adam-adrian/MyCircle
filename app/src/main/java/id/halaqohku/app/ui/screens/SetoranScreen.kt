package id.halaqohku.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.halaqohku.app.data.db.AttendanceStatus
import id.halaqohku.app.ui.components.InitialsBadge
import id.halaqohku.app.ui.components.SemanticTagPill
import id.halaqohku.app.ui.components.halaqohSegmentedShapes
import id.halaqohku.app.ui.theme.LocalSemanticPalette
import id.halaqohku.app.ui.viewmodel.HalaqohUiState
import id.halaqohku.app.util.DateUtils
import id.halaqohku.app.util.QuranPages

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun SetoranScreen(
    uiState: HalaqohUiState,
    onOpenSantriDaily: (santriId: Long) -> Unit,
    onUnsetFullHoliday: () -> Unit,
    onAddSantri: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val semantics = LocalSemanticPalette.current
    val itemColors = ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    )
    val itemFadeIn = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val itemPlacement = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
    val itemFadeOut = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    val totalActive = uiState.santriList.size
    val recordedActive = uiState.recordedActiveSantriCount
    val pct = if (totalActive > 0) ((recordedActive * 100f) / totalActive).toInt().coerceIn(0, 100) else 0
    val animatedProgress by animateFloatAsState(
        targetValue = if (totalActive > 0) (recordedActive.toFloat() / totalActive).coerceIn(0f, 1f) else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "setoranProgress"
    )

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
    ) {
        // Editorial Status Strip on canvas (hidden when no santri exist)
        if (totalActive > 0) {
            item(key = "status_strip") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(
                                    SpanStyle(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 24.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                ) {
                                    append("$recordedActive")
                                }
                                withStyle(
                                    SpanStyle(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                ) {
                                    append(" / $totalActive santri tercatat")
                                }
                            },
                            maxLines = 1,
                            softWrap = false,
                            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum")
                        )
                        SemanticTagPill(
                            text = "$pct%",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            bold = true
                        )
                    }

                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        drawStopIndicator = {},
                        gapSize = 0.dp
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "${uiState.totalZiyadahSessions} sesi Ziyadah (${uiState.totalZiyadahPages} hal)",
                            maxLines = 1,
                            softWrap = false,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "·",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Murojaah ${uiState.totalMurojaahPages} hal",
                            maxLines = 1,
                            softWrap = false,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                }
            }
        }

        // Full-day holiday banner (concise, non-redundant)
        if (uiState.isFullHoliday) {
            item(key = "holiday_banner") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isToday = uiState.selectedDateIso == DateUtils.todayIso()
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isToday) "Hari ini libur" else "Tanggal ini libur",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tidak dihitung sebagai ketidakhadiran",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = onUnsetFullHoliday) {
                            Text("Aktifkan", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Empty state when no santri exist
        if (uiState.santriList.isEmpty() && uiState.doneSantri.isEmpty() && !uiState.isLoading) {
            item(key = "empty_santri") {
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
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Belum ada santri",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tambahkan anggota halaqoh untuk mulai mencatat setoran.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        FilledTonalButton(
                            onClick = onAddSantri,
                            shapes = ButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Tambah Santri")
                        }
                    }
                }
            }
        } else {
            // Section 1: Belum Setor (ordered by urgency)
            if (uiState.todoSantri.isNotEmpty()) {
                item(key = "header_todo") {
                    SectionLabelRow(
                        title = "BELUM SETOR",
                        countText = uiState.todoSantri.size.toString(),
                        modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)
                    )
                }

                itemsIndexed(
                    items = uiState.todoSantri,
                    key = { _, todo -> "todo_${todo.santri.id}" }
                ) { index, todo ->
                    val isNeverSubmitted = todo.daysSinceLastSetoran == null
                    val subText = when (val days = todo.daysSinceLastSetoran) {
                        null -> "Belum pernah setor"
                        1L -> "1 hari sebelumnya"
                        else -> "$days hari sebelumnya"
                    }

                    SegmentedListItem(
                        onClick = { onOpenSantriDaily(todo.santri.id) },
                        shapes = halaqohSegmentedShapes(
                            index = index,
                            count = uiState.todoSantri.size
                        ),
                        colors = itemColors,
                        modifier = Modifier.animateItem(
                            fadeInSpec = itemFadeIn,
                            placementSpec = itemPlacement,
                            fadeOutSpec = itemFadeOut
                        ),
                        leadingContent = {
                            InitialsBadge(name = todo.santri.name, highlighted = false)
                        },
                        supportingContent = {
                            Text(
                                text = subText,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = when {
                                        todo.isUrgent -> FontWeight.SemiBold
                                        isNeverSubmitted -> FontWeight.Medium
                                        else -> FontWeight.Normal
                                    },
                                    fontFeatureSettings = "tnum"
                                ),
                                color = when {
                                    todo.isUrgent -> MaterialTheme.colorScheme.error
                                    isNeverSubmitted -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        trailingContent = {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Input setoran ${todo.santri.name}",
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        content = {
                            Text(
                                text = todo.santri.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }

            // Section 2: Sudah Tercatat (1 card per santri)
            if (uiState.doneSantri.isNotEmpty()) {
                item(key = "header_done") {
                    val doneCountLabel = if (uiState.totalZiyadahSessions > 0) {
                        "${uiState.doneSantri.size} santri · ${uiState.totalZiyadahSessions} sesi Ziyadah"
                    } else {
                        "${uiState.doneSantri.size} santri"
                    }
                    SectionLabelRow(
                        title = "SUDAH TERCATAT",
                        countText = doneCountLabel,
                        modifier = Modifier.padding(
                            top = if (uiState.todoSantri.isNotEmpty()) 18.dp else 4.dp,
                            bottom = 6.dp
                        )
                    )
                }

                itemsIndexed(
                    items = uiState.doneSantri,
                    key = { _, row -> "done_${row.santriId}" }
                ) { index, row ->
                    val zSoft = semantics.soft(AttendanceStatus.H)
                    val wSoft = semantics.soft(AttendanceStatus.I)

                    SegmentedListItem(
                        onClick = { onOpenSantriDaily(row.santriId) },
                        shapes = halaqohSegmentedShapes(
                            index = index,
                            count = uiState.doneSantri.size
                        ),
                        colors = itemColors,
                        modifier = Modifier
                            .animateItem(
                                fadeInSpec = itemFadeIn,
                                placementSpec = itemPlacement,
                                fadeOutSpec = itemFadeOut
                            )
                            .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec()),
                        leadingContent = {
                            InitialsBadge(name = row.santriName, highlighted = true)
                        },
                        supportingContent = {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    row.ziyadahSessions.forEach { zs ->
                                        val juzLabel = if (zs.zJuzStart == zs.zJuzEnd) {
                                            "J${zs.zJuzEnd}"
                                        } else {
                                            "J${zs.zJuzStart}-${zs.zJuzEnd}"
                                        }
                                        SemanticTagPill(
                                            text = "${zs.zNotation} · $juzLabel",
                                            containerColor = zSoft.container,
                                            contentColor = zSoft.content,
                                            bold = true
                                        )
                                    }
                                    if (row.hasMurojaah) {
                                        SemanticTagPill(
                                            text = "${row.mPages} hal × ${row.mReps}",
                                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                    if (row.wiridJuz.isNotEmpty()) {
                                        SemanticTagPill(
                                            text = QuranPages.formatWiridSummary(row.wiridJuz),
                                            containerColor = wSoft.container,
                                            contentColor = wSoft.content
                                        )
                                    }
                                }
                                val noteLine = if (row.ziyadahSessions.size > 1) {
                                    row.ziyadahSessions
                                        .filter { it.note.isNotBlank() }
                                        .joinToString(" · ") { "${it.zNotation}: ${it.note}" }
                                } else {
                                    row.note
                                }
                                if (noteLine.isNotBlank()) {
                                    Text(
                                        text = "\"$noteLine\"",
                                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        trailingContent = {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Edit atau tambah setoran ${row.santriName}",
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        content = {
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
                                        text = row.santriName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (row.ziyadahSessions.size > 1) {
                                        SemanticTagPill(
                                            text = "${row.ziyadahSessions.size}× Z",
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            bold = true
                                        )
                                    }
                                    if (row.isArchived) {
                                        SemanticTagPill(
                                            text = "Arsip",
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (row.lastTimeLabel.isNotBlank()) {
                                    Text(
                                        text = row.lastTimeLabel,
                                        maxLines = 1,
                                        softWrap = false,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 8.dp)
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabelRow(
    title: String,
    countText: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = countText,
            maxLines = 1,
            softWrap = false,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
