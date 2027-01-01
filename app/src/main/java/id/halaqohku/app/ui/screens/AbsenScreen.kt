package id.halaqohku.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.halaqohku.app.data.db.AttendanceStatus
import id.halaqohku.app.ui.components.AttendanceCompactButtons
import id.halaqohku.app.ui.components.SemanticTagPill
import id.halaqohku.app.ui.components.SessionConnectedButtonGroup
import id.halaqohku.app.ui.components.halaqohSegmentedShapes
import id.halaqohku.app.ui.theme.LocalSemanticPalette
import id.halaqohku.app.ui.viewmodel.HalaqohUiState
import id.halaqohku.app.util.DateUtils

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun AbsenScreen(
    uiState: HalaqohUiState,
    onSelectSession: (Int) -> Unit,
    onToggleAttendance: (santriId: Long, status: AttendanceStatus) -> Unit,
    onMarkAllPresent: () -> Unit,
    onMarkSessionHoliday: (session: Int, isHoliday: Boolean) -> Unit,
    onSetFullDayHoliday: (isHoliday: Boolean) -> Unit,
    onClearSessionAttendance: () -> Unit,
    onAddSantri: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val semantics = LocalSemanticPalette.current
    val counts = uiState.sessionCounts
    val session1Holiday = uiState.isSessionHoliday(1)
    val session2Holiday = uiState.isSessionHoliday(2)
    val currentSessionHoliday = uiState.isSessionHoliday(uiState.selectedSession)
    val activeSessionName = uiState.settings.nameForSession(uiState.selectedSession)
    val isToday = uiState.selectedDateIso == DateUtils.todayIso()
    val hasSessionAttendance = uiState.attendanceForSession.any { (id, _) ->
        uiState.santriList.any { it.id == id }
    }

    var sessionMenuExpanded by remember { mutableStateOf(false) }
    val itemFadeIn = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val itemPlacement = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
    val itemFadeOut = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    Column(modifier = modifier.fillMaxSize()) {
        // Pinned session switcher so user can toggle Sesi 1/2 even mid-list
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 8.dp)
        ) {
            SessionConnectedButtonGroup(
                session1Name = uiState.settings.session1Name,
                session2Name = uiState.settings.session2Name,
                session1Holiday = session1Holiday,
                session2Holiday = session2Holiday,
                selectedSession = uiState.selectedSession,
                onSelectSession = onSelectSession,
                modifier = Modifier.fillMaxWidth()
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
        ) {
            if (uiState.santriList.isEmpty() && !uiState.isLoading) {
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
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Belum ada santri",
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tambahkan anggota halaqoh untuk mulai mencatat absensi.",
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
            } else if (currentSessionHoliday) {
                item(key = "holiday_empty_card") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (uiState.isFullHoliday) {
                                    if (isToday) "Hari ini libur" else "Tanggal ini libur"
                                } else {
                                    "$activeSessionName diliburkan"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (uiState.isFullHoliday) {
                                    "Semua sesi pada tanggal ini tidak dihitung sebagai ketidakhadiran."
                                } else {
                                    "Sesi ini diliburkan. Sesi lain tetap berjalan normal."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FilledTonalButton(
                                onClick = {
                                    if (uiState.isFullHoliday) {
                                        onSetFullDayHoliday(false)
                                    } else {
                                        onMarkSessionHoliday(uiState.selectedSession, false)
                                    }
                                },
                                shapes = ButtonDefaults.shapes(),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            ) {
                                Text(
                                    text = if (uiState.isFullHoliday) {
                                        if (isToday) "Aktifkan kembali hari ini" else "Aktifkan kembali tanggal ini"
                                    } else {
                                        "Aktifkan kembali $activeSessionName"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (!uiState.isFullHoliday) {
                                TextButton(onClick = { onSetFullDayHoliday(true) }) {
                                    Text("Liburkan seharian", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                TextButton(onClick = { onMarkSessionHoliday(uiState.selectedSession, false) }) {
                                    Text("Aktifkan hanya $activeSessionName")
                                }
                            }
                        }
                    }
                }
            } else {
                if (uiState.santriList.isNotEmpty()) {
                    // Clean 2-row status strip so H/S/I/A pills never wrap awkwardly at 360dp
                    item(key = "absen_status_strip") {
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
                                val hintPrefix = if (counts.unmarked > 0) "${counts.unmarked} belum diisi" else "Semua tercatat"
                                Text(
                                    text = hintPrefix,
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = onMarkAllPresent,
                                        enabled = counts.unmarked > 0,
                                        shapes = ButtonDefaults.shapes(),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.heightIn(min = 40.dp)
                                    ) {
                                        Text(
                                            text = "Hadir Semua",
                                            maxLines = 1,
                                            softWrap = false,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }

                                    Box {
                                        IconButton(
                                            onClick = { sessionMenuExpanded = true },
                                            shapes = IconButtonDefaults.shapes()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MoreVert,
                                                contentDescription = "Opsi $activeSessionName",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        DropdownMenu(
                                            expanded = sessionMenuExpanded,
                                            onDismissRequest = { sessionMenuExpanded = false },
                                            shape = MaterialTheme.shapes.large,
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Liburkan $activeSessionName") },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Timelapse,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                },
                                                onClick = {
                                                    sessionMenuExpanded = false
                                                    onMarkSessionHoliday(uiState.selectedSession, true)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Liburkan semua sesi") },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.EventBusy,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                },
                                                onClick = {
                                                    sessionMenuExpanded = false
                                                    onSetFullDayHoliday(true)
                                                }
                                            )
                                            HorizontalDivider(
                                                modifier = Modifier.padding(vertical = 4.dp),
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                            )
                                            DropdownMenuItem(
                                                enabled = hasSessionAttendance,
                                                text = {
                                                    Text(
                                                        text = "Kosongkan absen",
                                                        color = if (hasSessionAttendance) {
                                                            MaterialTheme.colorScheme.error
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                                        }
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteSweep,
                                                        contentDescription = null,
                                                        tint = if (hasSessionAttendance) {
                                                            MaterialTheme.colorScheme.error
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                                        },
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                },
                                                onClick = {
                                                    sessionMenuExpanded = false
                                                    onClearSessionAttendance()
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val hSoft = semantics.soft(AttendanceStatus.H)
                                val sSoft = semantics.soft(AttendanceStatus.S)
                                val iSoft = semantics.soft(AttendanceStatus.I)
                                val aSoft = semantics.soft(AttendanceStatus.A)
                                SemanticTagPill("H ${counts.hadir}", hSoft.container, hSoft.content, bold = true)
                                SemanticTagPill("S ${counts.sakit}", sSoft.container, sSoft.content)
                                SemanticTagPill("I ${counts.izin}", iSoft.container, iSoft.content)
                                SemanticTagPill("A ${counts.alpha}", aSoft.container, aSoft.content)
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                        }
                    }

                    itemsIndexed(
                        items = uiState.santriList,
                        key = { _, santri -> santri.id }
                    ) { index, santri ->
                        val status = uiState.attendanceForSession[santri.id]
                        val shapes = halaqohSegmentedShapes(
                            index = index,
                            count = uiState.santriList.size
                        )
                        Surface(
                            shape = shapes.shape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem(
                                    fadeInSpec = itemFadeIn,
                                    placementSpec = itemPlacement,
                                    fadeOutSpec = itemFadeOut
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = santri.name,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = status?.label ?: "Belum dicatat",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                AttendanceCompactButtons(
                                    santriName = santri.name,
                                    selectedStatus = status,
                                    onToggleStatus = { onToggleAttendance(santri.id, it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
