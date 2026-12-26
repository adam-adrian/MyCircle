package id.halaqohku.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.halaqohku.app.data.ThemeMode
import id.halaqohku.app.data.db.AttendanceStatus
import id.halaqohku.app.ui.theme.LocalSemanticPalette
import id.halaqohku.app.ui.viewmodel.CalendarWindowData
import id.halaqohku.app.ui.viewmodel.DayStatusGlyph
import id.halaqohku.app.ui.viewmodel.ExportRange
import id.halaqohku.app.util.DateUtils
import java.time.DayOfWeek
import java.time.YearMonth

/**
 * Compact v3.3 month trigger top bar:
 * - Left: "Desember 2026 ▾" opening the calendar & holiday sheet
 * - Right: conditional "Hari ini" jump pill + Settings button
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HalaqohMonthTopBar(
    dateIso: String,
    onOpenCalendar: () -> Unit,
    onJumpToday: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isToday = dateIso == DateUtils.todayIso()
    val monthLabel = DateUtils.formatMonthLabel(dateIso)

    TopAppBar(
        modifier = modifier,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onOpenCalendar)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 8.dp)
                    .clearAndSetSemantics {
                        role = Role.Button
                        contentDescription = "Pilih tanggal, bulan $monthLabel"
                    }
            ) {
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        actions = {
            AnimatedVisibility(
                visible = !isToday,
                enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
            ) {
                FilledTonalButton(
                    onClick = onJumpToday,
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .heightIn(min = 36.dp)
                ) {
                    Text(
                        text = "Hari ini",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }
            IconButton(
                onClick = onOpenSettings,
                shapes = IconButtonDefaults.shapes()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Pengaturan",
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    )
}

/**
 * 7-day Monday-Sunday week strip with M3E corner shape morphing and status glyphs (● / ○ / ½ / –).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WeekStrip(
    selectedDateIso: String,
    calendarWindow: CalendarWindowData,
    forAbsen: Boolean,
    onSelectDate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayIso = DateUtils.todayIso()
    val weekDates = DateUtils.weekDaysIso(selectedDateIso)
    val spatialDp = MaterialTheme.motionScheme.fastSpatialSpec<androidx.compose.ui.unit.Dp>()
    val effectsColor = MaterialTheme.motionScheme.fastEffectsSpec<Color>()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 12.dp)
            .padding(bottom = 8.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        weekDates.forEach { dayIso ->
            val isSelected = dayIso == selectedDateIso
            val isToday = dayIso == todayIso
            val status = calendarWindow.statusForDate(dayIso, forAbsen = forAbsen)
            val isHoliday = status == DayStatusGlyph.FULL_HOLIDAY

            val cornerRadius by animateDpAsState(
                targetValue = if (isSelected) 14.dp else 20.dp,
                animationSpec = spatialDp,
                label = "dayCorner"
            )
            val bg by animateColorAsState(
                targetValue = when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    isHoliday -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.62f)
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
                animationSpec = effectsColor,
                label = "dayBg"
            )
            val fg by animateColorAsState(
                targetValue = when {
                    isSelected -> MaterialTheme.colorScheme.onPrimary
                    isHoliday -> MaterialTheme.colorScheme.outline
                    else -> MaterialTheme.colorScheme.onSurface
                },
                animationSpec = effectsColor,
                label = "dayFg"
            )
            val glyphColor = when {
                isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                status == DayStatusGlyph.FILLED -> MaterialTheme.colorScheme.primary
                status == DayStatusGlyph.HALF_HOLIDAY -> MaterialTheme.colorScheme.onTertiaryContainer
                else -> MaterialTheme.colorScheme.outline
            }

            val dayName = DateUtils.shortDayName(dayIso)
            val dayNum = DateUtils.dayOfMonth(dayIso)
            val statusLabel = when (status) {
                DayStatusGlyph.FILLED -> "terisi"
                DayStatusGlyph.HALF_HOLIDAY -> "satu sesi libur"
                DayStatusGlyph.FULL_HOLIDAY -> "libur"
                DayStatusGlyph.EMPTY -> "kosong"
            }

            val cellShape = RoundedCornerShape(cornerRadius)
            val borderModifier = if (isToday && !isSelected) {
                Modifier.border(
                    width = 1.5.dp,
                    color = MaterialTheme.colorScheme.primary,
                    shape = cellShape
                )
            } else {
                Modifier
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp)
                    .clip(cellShape)
                    .background(bg)
                    .then(borderModifier)
                    .clickable(role = Role.Tab, onClick = { onSelectDate(dayIso) })
                    .clearAndSetSemantics {
                        role = Role.Tab
                        selected = isSelected
                        contentDescription = "$dayName $dayNum, $statusLabel"
                    }
                    .padding(vertical = 4.dp)
            ) {
                Text(
                    text = dayName,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = fg.copy(alpha = if (isSelected) 0.85f else 0.78f),
                    maxLines = 1
                )
                Text(
                    text = dayNum.toString(),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = fg,
                    maxLines = 1
                )
                Text(
                    text = status.symbol,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 10.sp
                    ),
                    color = glyphColor,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Month calendar dialog with status indicators (● / ○ / ½ / –) and full-day holiday toggle.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun HalaqohCalendarDialog(
    selectedDateIso: String,
    calendarWindow: CalendarWindowData,
    forAbsen: Boolean,
    onSelectDate: (String) -> Unit,
    onShiftMonth: (Long) -> Unit,
    onJumpToday: () -> Unit,
    onToggleFullHoliday: (dateIso: String, nextHoliday: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val ym: YearMonth = calendarWindow.month
    val todayIso = DateUtils.todayIso()
    val firstDayOfMonth = ym.atDay(1)
    val leadingBlanks = (firstDayOfMonth.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
    val daysInMonth = ym.lengthOfMonth()
    val isSelectedFullHoliday = calendarWindow.isFullHoliday(selectedDateIso)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onShiftMonth(-1) },
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Bulan sebelumnya")
                    }
                    Text(
                        text = DateUtils.formatMonthLabel(ym),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(
                        onClick = { onShiftMonth(1) },
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Bulan berikutnya")
                    }
                }
                TextButton(onClick = {
                    onJumpToday()
                    onDismiss()
                }) {
                    Text("Hari ini", fontWeight = FontWeight.Bold)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Ahd").forEach { dow ->
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dow,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }

                val totalCells = leadingBlanks + daysInMonth
                val rowCount = (totalCells + 6) / 7
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (r in 0 until rowCount) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val dayNum = cellIndex - leadingBlanks + 1
                                if (dayNum in 1..daysInMonth) {
                                    val iso = DateUtils.toIso(ym.atDay(dayNum))
                                    val isSel = iso == selectedDateIso
                                    val isToday = iso == todayIso
                                    val status = calendarWindow.statusForDate(iso, forAbsen = forAbsen)
                                    val isOff = status == DayStatusGlyph.FULL_HOLIDAY
                                    val shape = RoundedCornerShape(12.dp)
                                    val bg = when {
                                        isSel -> MaterialTheme.colorScheme.primary
                                        isOff -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
                                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    }
                                    val fg = when {
                                        isSel -> MaterialTheme.colorScheme.onPrimary
                                        isOff -> MaterialTheme.colorScheme.outline
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .clip(shape)
                                            .background(bg)
                                            .then(
                                                if (isToday && !isSel) {
                                                    Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, shape)
                                                } else Modifier
                                            )
                                            .clickable {
                                                onSelectDate(iso)
                                                onDismiss()
                                            }
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = fg,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = status.symbol,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 8.sp,
                                                lineHeight = 9.sp
                                            ),
                                            color = if (isSel) fg.copy(alpha = 0.9f) else MaterialTheme.colorScheme.primary,
                                            maxLines = 1
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("● terisi", "○ kosong", "½ 1 sesi libur", "– libur").forEach { legend ->
                        Text(
                            text = legend,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = DateUtils.formatDisplayDate(selectedDateIso),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = {
                            onToggleFullHoliday(selectedDateIso, !isSelectedFullHoliday)
                            onDismiss()
                        },
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isSelectedFullHoliday) "Aktifkan hari ini" else "Liburkan seharian (–)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SessionConnectedButtonGroup(
    session1Name: String,
    session2Name: String,
    session1Holiday: Boolean = false,
    session2Holiday: Boolean = false,
    selectedSession: Int,
    onSelectSession: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = listOf(
        Triple(1, if (session1Holiday) "$session1Name · libur" else session1Name, session1Holiday),
        Triple(2, if (session2Holiday) "$session2Name · libur" else session2Name, session2Holiday)
    )
    Row(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        options.forEachIndexed { index, (session, label, isHoliday) ->
            val checked = selectedSession == session
            ToggleButton(
                checked = checked,
                onCheckedChange = { if (it) onSelectSession(session) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .alpha(if (isHoliday && !checked) 0.72f else 1f)
                    .semantics { role = Role.RadioButton },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    else -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                },
                colors = ToggleButtonDefaults.toggleButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                    checkedContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Connected H/S/I/A toggle group with M3E shape morphing (outer 16dp, inner 8dp, active full pill).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AttendanceCompactButtons(
    santriName: String,
    selectedStatus: AttendanceStatus?,
    onToggleStatus: (AttendanceStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantics = LocalSemanticPalette.current
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val spatialDp = MaterialTheme.motionScheme.fastSpatialSpec<androidx.compose.ui.unit.Dp>()
    val entries = AttendanceStatus.entries

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        entries.forEachIndexed { index, status ->
            val isSelected = selectedStatus == status
            val strong = semantics.strong(status)

            val bg by animateColorAsState(
                targetValue = if (isSelected) strong.container else MaterialTheme.colorScheme.surfaceContainerHigh,
                animationSpec = effectsSpec,
                label = "attBg_${status.code}"
            )
            val fg by animateColorAsState(
                targetValue = if (isSelected) strong.content else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = effectsSpec,
                label = "attFg_${status.code}"
            )

            val startCorner by animateDpAsState(
                targetValue = when {
                    isSelected -> 24.dp
                    index == 0 -> 16.dp
                    else -> 8.dp
                },
                animationSpec = spatialDp,
                label = "attStart_${status.code}"
            )
            val endCorner by animateDpAsState(
                targetValue = when {
                    isSelected -> 24.dp
                    index == entries.lastIndex -> 16.dp
                    else -> 8.dp
                },
                animationSpec = spatialDp,
                label = "attEnd_${status.code}"
            )

            val shape = RoundedCornerShape(
                topStart = startCorner,
                bottomStart = startCorner,
                topEnd = endCorner,
                bottomEnd = endCorner
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .widthIn(min = 42.dp)
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .background(bg)
                    .toggleable(
                        value = isSelected,
                        role = Role.Checkbox,
                        onValueChange = { onToggleStatus(status) }
                    )
                    .clearAndSetSemantics {
                        role = Role.Checkbox
                        stateDescription = if (isSelected) "Dipilih" else "Tidak dipilih"
                        contentDescription = "$santriName: ${status.label}"
                    }
                    .padding(horizontal = 8.dp)
            ) {
                Text(
                    text = status.code,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = fg,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> SegmentedConnectedButtonGroup(
    options: List<T>,
    selectedOption: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        options.forEachIndexed { index, option ->
            val checked = selectedOption == option
            val shapes = when {
                options.size <= 1 -> ButtonGroupDefaults.connectedLeadingButtonShapes(
                    shape = CircleShape,
                    pressedShape = MaterialTheme.shapes.medium,
                    checkedShape = CircleShape
                )
                index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                index == options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            ToggleButton(
                checked = checked,
                onCheckedChange = { if (it) onSelect(option) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .semantics { role = Role.RadioButton },
                shapes = shapes,
                colors = ToggleButtonDefaults.toggleButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                    checkedContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(
                    text = labelOf(option),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ExportRangeConnectedButtonGroup(
    selectedRange: ExportRange,
    onSelectRange: (ExportRange) -> Unit,
    modifier: Modifier = Modifier
) {
    SegmentedConnectedButtonGroup(
        options = ExportRange.entries,
        selectedOption = selectedRange,
        labelOf = { it.label },
        onSelect = onSelectRange,
        modifier = modifier
    )
}

@Composable
fun ThemeModeConnectedButtonGroup(
    selectedMode: ThemeMode,
    onSelectMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    SegmentedConnectedButtonGroup(
        options = ThemeMode.entries,
        selectedOption = selectedMode,
        labelOf = { it.label },
        onSelect = onSelectMode,
        modifier = modifier
    )
}

@Composable
fun InitialsBadge(
    name: String,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bg = if (highlighted) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val fg = if (highlighted) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    val shape = if (highlighted) CircleShape else RoundedCornerShape(12.dp)

    val initials = name.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "?" }

    Box(
        modifier = modifier
            .size(38.dp)
            .clip(shape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = fg
        )
    }
}

@Composable
fun SemanticTagPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    bold: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
