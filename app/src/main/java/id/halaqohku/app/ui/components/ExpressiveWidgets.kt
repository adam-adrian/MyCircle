package id.halaqohku.app.ui.components

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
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
import id.halaqohku.app.data.AttendanceCompletionMode
import id.halaqohku.app.data.ThemeMode
import id.halaqohku.app.data.db.AttendanceStatus
import id.halaqohku.app.ui.theme.LocalSemanticPalette
import id.halaqohku.app.ui.viewmodel.AttendanceDayStatus
import id.halaqohku.app.ui.viewmodel.CalendarWindowData
import id.halaqohku.app.ui.viewmodel.ExportRange
import id.halaqohku.app.ui.viewmodel.SessionButtonBadge
import id.halaqohku.app.util.DateUtils
import java.time.YearMonth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

private val SegmentedOuterCorner = 20.dp
private val SegmentedInnerCorner = 4.dp
private val SegmentedPressedCorner = 14.dp

/**
 * M3 Expressive segmented list item shapes that explicitly round all 4 corners when count == 1
 * (works around Material3 1.5.0-alpha15 segmentedShapes returning small corners for single items).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun halaqohSegmentedShapes(index: Int, count: Int): ListItemShapes {
    val resting = when {
        count <= 1 -> RoundedCornerShape(SegmentedOuterCorner)
        index == 0 -> RoundedCornerShape(
            topStart = SegmentedOuterCorner,
            topEnd = SegmentedOuterCorner,
            bottomStart = SegmentedInnerCorner,
            bottomEnd = SegmentedInnerCorner
        )
        index == count - 1 -> RoundedCornerShape(
            topStart = SegmentedInnerCorner,
            topEnd = SegmentedInnerCorner,
            bottomStart = SegmentedOuterCorner,
            bottomEnd = SegmentedOuterCorner
        )
        else -> RoundedCornerShape(SegmentedInnerCorner)
    }
    return ListItemDefaults.shapes(
        shape = resting,
        selectedShape = resting,
        pressedShape = RoundedCornerShape(SegmentedPressedCorner)
    )
}

/**
 * Wraps a sub-screen overlay with real gesture-driven Android Predictive Back animation
 * (live scale, horizontal shift based on swipe edge, rounded corners, and reveal scrim).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PredictiveBackContainer(
    enabled: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    val scope = rememberCoroutineScope()
    // Critically damped effects spec so progress never overshoots below 0f (which crashes RoundedCornerShape)
    val resetSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    PredictiveBackHandler(enabled = enabled) { backEvents: Flow<BackEventCompat> ->
        try {
            backEvents.collect { event ->
                swipeEdge = event.swipeEdge
                progress.snapTo(event.progress.coerceIn(0f, 1f))
            }
            // Commit back navigation; reset progress smoothly in case back opened a confirmation dialog
            onBack()
            scope.launch { progress.animateTo(0f, resetSpec) }
        } catch (_: CancellationException) {
            progress.animateTo(0f, resetSpec)
        }
    }

    val p = progress.value.coerceIn(0f, 1f)
    val cornerRadius = (28f * p).coerceAtLeast(0f).dp
    val scale = 1f - (0.09f * p)
    val direction = if (swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f

    Box(modifier = modifier.fillMaxSize()) {
        if (p > 0.001f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f * (1f - p)))
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = direction * (28.dp.toPx() * p)
                    shadowElevation = if (p > 0.001f) 16.dp.toPx() else 0f
                    shape = RoundedCornerShape(cornerRadius)
                    clip = p > 0.001f
                }
        ) {
            content()
        }
    }
}

/**
 * Compact month trigger top bar:
 * - Left: "Desember 2026 ▾" opening the native M3 DatePickerDialog
 * - Right: conditional "Hari ini" jump pill + Settings button
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HalaqohMonthTopBar(
    visibleMonth: YearMonth,
    visibleWeekStartIso: String,
    selectedDateIso: String,
    todayIso: String = DateUtils.todayIso(),
    onOpenDatePicker: () -> Unit,
    onJumpToday: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todayWeekStart = DateUtils.weekStartIso(todayIso)
    val isTodayVisible = selectedDateIso == todayIso && visibleWeekStartIso == todayWeekStart
    val monthLabel = DateUtils.formatMonthLabel(visibleMonth)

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
                    .clickable(role = Role.Button, onClick = onOpenDatePicker)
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
                visible = !isTodayVisible,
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
                        .heightIn(min = 40.dp)
                ) {
                    Text(
                        text = "Hari ini",
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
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

private const val WEEK_PAGER_CENTER = 500
private const val WEEK_PAGER_COUNT = 1001

/**
 * Scroll-snap horizontal 7-day Monday-Sunday week strip powered by HorizontalPager.
 * Swiping left/right snaps cleanly week-by-week and updates the visible month & status indicators.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WeekStrip(
    selectedDateIso: String,
    jumpCurrentWeekTick: Int,
    calendarWindow: CalendarWindowData,
    onSelectDate: (String) -> Unit,
    onVisibleWeekChanged: (weekMondayIso: String) -> Unit,
    modifier: Modifier = Modifier,
    todayIso: String = DateUtils.todayIso()
) {
    val baseMondayIso = remember(todayIso) { DateUtils.weekStartIso(todayIso) }

    fun pageForDate(iso: String): Int {
        val delta = DateUtils.weeksBetween(baseMondayIso, iso).toInt()
        return (WEEK_PAGER_CENTER + delta).coerceIn(0, WEEK_PAGER_COUNT - 1)
    }

    val isSelectedOutOfRange = kotlin.math.abs(DateUtils.weeksBetween(baseMondayIso, selectedDateIso)) > WEEK_PAGER_CENTER

    val pagerState = rememberPagerState(
        initialPage = pageForDate(selectedDateIso),
        pageCount = { WEEK_PAGER_COUNT }
    )

    // Keep pager aligned whenever selectedDateIso changes via DatePicker or "Hari ini"
    LaunchedEffect(selectedDateIso, jumpCurrentWeekTick) {
        val targetPage = pageForDate(selectedDateIso)
        if (pagerState.currentPage != targetPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    // Update visible week, month label & status query window once week swipe settles
    LaunchedEffect(pagerState.settledPage) {
        if (isSelectedOutOfRange && (pagerState.settledPage == 0 || pagerState.settledPage == WEEK_PAGER_COUNT - 1)) {
            return@LaunchedEffect
        }
        val weekOffset = (pagerState.settledPage - WEEK_PAGER_CENTER).toLong()
        val weekMonday = DateUtils.shiftWeeks(baseMondayIso, weekOffset)
        onVisibleWeekChanged(weekMonday)
    }

    val effectsDp = MaterialTheme.motionScheme.fastEffectsSpec<androidx.compose.ui.unit.Dp>()
    val effectsColor = MaterialTheme.motionScheme.fastEffectsSpec<Color>()

    HorizontalPager(
        state = pagerState,
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(bottom = 8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        pageSpacing = 16.dp
    ) { page ->
        val weekOffset = (page - WEEK_PAGER_CENTER).toLong()
        val weekMonday = DateUtils.shiftWeeks(baseMondayIso, weekOffset)
        val weekDates = DateUtils.weekDaysIso(weekMonday)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            weekDates.forEach { dayIso ->
                val isSelected = dayIso == selectedDateIso
                val isToday = dayIso == todayIso
                val isFuture = dayIso > todayIso
                val summary = calendarWindow.daySummary(dayIso)
                val isHoliday = summary.isFullHoliday
                val isAbsenComplete = summary.attendanceStatus == AttendanceDayStatus.COMPLETE
                val isAbsenPartial = summary.attendanceStatus == AttendanceDayStatus.PARTIAL

                val cornerRadius by animateDpAsState(
                    targetValue = if (isSelected) 14.dp else 20.dp,
                    animationSpec = effectsDp,
                    label = "dayCorner"
                )
                val safeCorner = cornerRadius.coerceAtLeast(0.dp)
                val cellShape = RoundedCornerShape(safeCorner)

                val completeFillBg = lerp(
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.primary,
                    0.12f
                )
                val partialFillBg = lerp(
                    MaterialTheme.colorScheme.surfaceContainerLow,
                    MaterialTheme.colorScheme.primaryContainer,
                    0.42f
                )

                val bg by animateColorAsState(
                    targetValue = when {
                        isSelected -> MaterialTheme.colorScheme.primary
                        isAbsenComplete -> completeFillBg
                        isAbsenPartial -> partialFillBg
                        isHoliday -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.40f)
                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    animationSpec = effectsColor,
                    label = "dayBg"
                )
                val dayNumColor by animateColorAsState(
                    targetValue = when {
                        isSelected -> MaterialTheme.colorScheme.onPrimary
                        isHoliday -> MaterialTheme.colorScheme.error.copy(alpha = if (isToday) 0.94f else 0.86f)
                        isAbsenComplete -> MaterialTheme.colorScheme.onPrimaryContainer
                        isFuture -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f)
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    animationSpec = effectsColor,
                    label = "dayNumColor"
                )
                val dayNameColor by animateColorAsState(
                    targetValue = when {
                        isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.84f)
                        isHoliday -> MaterialTheme.colorScheme.error.copy(alpha = if (isToday) 0.90f else 0.72f)
                        isToday -> MaterialTheme.colorScheme.primary
                        isAbsenComplete -> MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f)
                        isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.60f)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = effectsColor,
                    label = "dayNameColor"
                )
                val showSetoranBar = summary.hasSetoran || (!isHoliday && !isFuture)
                val setoranBarColor by animateColorAsState(
                    targetValue = when {
                        summary.hasSetoran && isSelected -> MaterialTheme.colorScheme.tertiaryContainer
                        summary.hasSetoran -> MaterialTheme.colorScheme.tertiary
                        isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.24f)
                        isAbsenComplete -> MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.22f)
                        else -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.22f)
                    },
                    animationSpec = effectsColor,
                    label = "setoranBarColor"
                )

                val dayName = DateUtils.shortDayName(dayIso)
                val dayNum = DateUtils.dayOfMonth(dayIso)
                val statusLabel = buildList {
                    if (isHoliday) add("libur")
                    when (summary.attendanceStatus) {
                        AttendanceDayStatus.COMPLETE -> add("absen lengkap")
                        AttendanceDayStatus.PARTIAL -> add("absen sebagian")
                        AttendanceDayStatus.NONE -> if (!isFuture) add("belum absen")
                        AttendanceDayStatus.HOLIDAY -> Unit
                    }
                    if (summary.hasSetoran) {
                        add("ada setoran")
                    } else if (!isHoliday && !isFuture) {
                        add("belum setoran")
                    }
                }.joinToString(", ").ifEmpty { "kosong" }

                val useDashedBorder = !isSelected && isAbsenPartial && !isHoliday
                val dashedBorderWidth = if (isToday) 2.dp else 1.5.dp
                val dashedBorderColor = if (isToday) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.68f)
                }

                val borderModifier = when {
                    isSelected -> Modifier
                    useDashedBorder -> Modifier.drawWithContent {
                        drawContent()
                        val strokePx = dashedBorderWidth.toPx()
                        val inset = strokePx / 2f
                        val cornerPx = (safeCorner.toPx() - inset).coerceAtLeast(0f)
                        drawRoundRect(
                            color = dashedBorderColor,
                            topLeft = Offset(inset, inset),
                            size = Size(
                                (size.width - strokePx).coerceAtLeast(0f),
                                (size.height - strokePx).coerceAtLeast(0f)
                            ),
                            cornerRadius = CornerRadius(cornerPx, cornerPx),
                            style = Stroke(
                                width = strokePx,
                                pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(5.dp.toPx(), 4.dp.toPx()),
                                    0f
                                )
                            )
                        )
                    }
                    isToday -> Modifier.border(
                        width = 2.dp,
                        color = if (isHoliday) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.84f)
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        shape = cellShape
                    )
                    isHoliday -> Modifier.border(
                        width = 1.25.dp,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.38f),
                        shape = cellShape
                    )
                    else -> Modifier
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .clip(cellShape)
                        .background(bg)
                        .then(borderModifier)
                        .clickable(role = Role.Tab, onClick = { onSelectDate(dayIso) })
                        .clearAndSetSemantics {
                            role = Role.Tab
                            selected = isSelected
                            contentDescription = "$dayName $dayNum, $statusLabel"
                        }
                        .padding(vertical = 6.dp)
                ) {
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = when {
                                isToday -> FontWeight.Bold
                                isSelected -> FontWeight.SemiBold
                                else -> FontWeight.Normal
                            }
                        ),
                        color = dayNameColor,
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = dayNum.toString(),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            lineHeight = 17.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = dayNumColor,
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Box(
                        modifier = Modifier.height(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (showSetoranBar) {
                            Box(
                                modifier = Modifier
                                    .width(14.dp)
                                    .height(3.dp)
                                    .background(setoranBarColor, CircleShape)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Native Material 3 DatePickerDialog without extra stacked chrome that compresses the calendar grid.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalaqohDatePickerDialog(
    selectedDateIso: String,
    initialDisplayedMonth: YearMonth,
    onSelectDate: (String) -> Unit,
    onJumpToday: () -> Unit,
    onDismiss: () -> Unit,
    todayIso: String = DateUtils.todayIso()
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = DateUtils.isoToUtcMillis(selectedDateIso),
        initialDisplayedMonthMillis = DateUtils.isoToUtcMillis(initialDisplayedMonth.atDay(1).toString())
    )
    val pickedIso = datePickerState.selectedDateMillis
        ?.let { DateUtils.utcMillisToIso(it) }
        ?: selectedDateIso
    val displayedMonth = DateUtils.yearMonthOf(DateUtils.utcMillisToIso(datePickerState.displayedMonthMillis))
    val todayMonth = DateUtils.yearMonthOf(todayIso)
    val showTodayButton = selectedDateIso != todayIso || displayedMonth != todayMonth

    DatePickerDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        confirmButton = {
            TextButton(
                onClick = {
                    onSelectDate(pickedIso)
                    onDismiss()
                }
            ) {
                Text("Pilih", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row {
                if (showTodayButton) {
                    TextButton(
                        onClick = {
                            onJumpToday()
                            onDismiss()
                        }
                    ) {
                        Text("Hari ini")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Batal")
                }
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SessionConnectedButtonGroup(
    session1Name: String,
    session2Name: String,
    session1Badge: SessionButtonBadge = SessionButtonBadge.None,
    session2Badge: SessionButtonBadge = SessionButtonBadge.None,
    selectedSession: Int,
    onSelectSession: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = listOf(
        Triple(1, session1Name, session1Badge),
        Triple(2, session2Name, session2Badge)
    )
    Row(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        options.forEachIndexed { index, (session, name, badge) ->
            val checked = selectedSession == session
            val isHoliday = badge is SessionButtonBadge.Holiday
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    when (badge) {
                        SessionButtonBadge.None -> Unit
                        SessionButtonBadge.Holiday -> {
                            Text(
                                text = " · libur",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        SessionButtonBadge.Complete -> {
                            Spacer(modifier = Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Sudah diisi",
                                tint = if (checked) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        is SessionButtonBadge.Partial -> {
                            Text(
                                text = " · ${badge.marked}/${badge.total}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (checked) {
                                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.86f)
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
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
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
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

            val safeStart = startCorner.coerceAtLeast(0.dp)
            val safeEnd = endCorner.coerceAtLeast(0.dp)
            val shape = RoundedCornerShape(
                topStart = safeStart,
                bottomStart = safeStart,
                topEnd = safeEnd,
                bottomEnd = safeEnd
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .widthIn(min = 44.dp)
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .background(bg)
                    .toggleable(
                        value = isSelected,
                        role = Role.RadioButton,
                        onValueChange = { onToggleStatus(status) }
                    )
                    .clearAndSetSemantics {
                        role = Role.RadioButton
                        selected = isSelected
                        stateDescription = if (isSelected) "Dipilih, ketuk ulang untuk kosongkan" else "Tidak dipilih"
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
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> SegmentedConnectedButtonGroup(
    options: List<T>,
    selectedOption: T?,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val compact = options.size >= 4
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
                contentPadding = PaddingValues(
                    horizontal = if (compact) 4.dp else 8.dp,
                    vertical = 6.dp
                )
            ) {
                Text(
                    text = labelOf(option),
                    style = (if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge).copy(
                        fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium
                    ),
                    maxLines = 1,
                    softWrap = false,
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
fun AttendanceCompletionModeConnectedButtonGroup(
    selectedMode: AttendanceCompletionMode,
    onSelectMode: (AttendanceCompletionMode) -> Unit,
    modifier: Modifier = Modifier
) {
    SegmentedConnectedButtonGroup(
        options = AttendanceCompletionMode.entries,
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
