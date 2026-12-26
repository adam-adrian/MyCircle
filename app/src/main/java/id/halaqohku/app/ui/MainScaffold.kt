package id.halaqohku.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.halaqohku.app.data.CsvExporter
import id.halaqohku.app.ui.components.HalaqohCalendarDialog
import id.halaqohku.app.ui.components.HalaqohMonthTopBar
import id.halaqohku.app.ui.components.WeekStrip
import id.halaqohku.app.ui.screens.AbsenScreen
import id.halaqohku.app.ui.screens.SantriFormDialog
import id.halaqohku.app.ui.screens.SantriScreen
import id.halaqohku.app.ui.screens.SetoranEditorScreen
import id.halaqohku.app.ui.screens.SetoranScreen
import id.halaqohku.app.ui.screens.SettingsScreen
import id.halaqohku.app.ui.viewmodel.ExportEvent
import id.halaqohku.app.ui.viewmodel.ExportViewModel
import id.halaqohku.app.ui.viewmodel.HalaqohUiEvent
import id.halaqohku.app.ui.viewmodel.HalaqohViewModel
import id.halaqohku.app.ui.viewmodel.SantriViewModel
import id.halaqohku.app.ui.viewmodel.SetoranEditorState
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

enum class InputTab(val label: String) {
    SETORAN("Setoran"),
    ABSEN("Absen")
}

private enum class SubScreen { NONE, SETTINGS, MANAGE_SANTRI }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MainScaffold(
    factory: AppViewModelFactory,
    halaqohVm: HalaqohViewModel = viewModel(factory = factory)
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val santriVm: SantriViewModel = viewModel(factory = factory)
    val exportVm: ExportViewModel = viewModel(factory = factory)

    val halaqohState by halaqohVm.uiState.collectAsStateWithLifecycle()
    val editorState by halaqohVm.editorState.collectAsStateWithLifecycle()
    val santriState by santriVm.uiState.collectAsStateWithLifecycle()
    val exportState by exportVm.uiState.collectAsStateWithLifecycle()

    // Keep last non-null editor snapshot so exit transition animates smoothly instead of flashing blank
    var cachedEditorState by remember { mutableStateOf<SetoranEditorState?>(null) }
    if (editorState != null) {
        cachedEditorState = editorState
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { InputTab.entries.size })
    val setoranListState = rememberLazyListState()
    val absenListState = rememberLazyListState()

    var subScreen by rememberSaveable { mutableStateOf(SubScreen.NONE) }
    var showAddSantriDialog by rememberSaveable { mutableStateOf(false) }
    var showCalendarDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(halaqohState.selectedDateIso) {
        exportVm.syncActiveDate(halaqohState.selectedDateIso)
    }

    val isEditorOpen = editorState != null
    BackHandler(enabled = subScreen != SubScreen.NONE && !isEditorOpen) {
        when (subScreen) {
            SubScreen.MANAGE_SANTRI -> subScreen = SubScreen.SETTINGS
            SubScreen.SETTINGS -> subScreen = SubScreen.NONE
            SubScreen.NONE -> Unit
        }
    }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        exportVm.completeSaveCsv(context, uri)
    }

    var snackbarJob by remember { mutableStateOf<Job?>(null) }
    fun showSnackbarNonBlocking(
        message: String,
        actionLabel: String? = null,
        duration: SnackbarDuration = SnackbarDuration.Short,
        onAction: (() -> Unit)? = null
    ) {
        snackbarJob?.cancel()
        snackbarJob = scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = actionLabel,
                duration = duration
            )
            if (result == SnackbarResult.ActionPerformed) {
                onAction?.invoke()
            }
        }
    }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            launch {
                halaqohVm.events.collect { event ->
                    when (event) {
                        is HalaqohUiEvent.ShowMessage -> showSnackbarNonBlocking(event.text)
                        is HalaqohUiEvent.ShowUndoClearAttendance -> {
                            showSnackbarNonBlocking(
                                message = event.text,
                                actionLabel = "Urungkan",
                                duration = SnackbarDuration.Long,
                                onAction = { halaqohVm.undoClearAttendance(event.previous) }
                            )
                        }
                        is HalaqohUiEvent.CopyText -> {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            if (clipboard != null) {
                                clipboard.setPrimaryClip(ClipData.newPlainText("Ziyadah HalaqohKu", event.text))
                                showSnackbarNonBlocking(event.toastMessage)
                            } else {
                                showSnackbarNonBlocking("Clipboard tidak tersedia")
                            }
                        }
                    }
                }
            }
            launch {
                santriVm.messages.collect { message ->
                    showSnackbarNonBlocking(message)
                }
            }
            launch {
                exportVm.events.collect { event ->
                    when (event) {
                        is ExportEvent.ShowMessage -> showSnackbarNonBlocking(event.text)
                        is ExportEvent.ShareReady -> {
                            runCatching {
                                val shareIntent = CsvExporter.createShareIntent(context, event.tempFile)
                                context.startActivity(Intent.createChooser(shareIntent, "Bagikan ${event.fileName}"))
                            }.onFailure {
                                showSnackbarNonBlocking("Gagal membagikan CSV: ${it.localizedMessage}")
                            }
                        }
                        is ExportEvent.LaunchSaveDocument -> {
                            saveCsvLauncher.launch(event.suggestedFileName)
                        }
                    }
                }
            }
        }
    }

    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val fastEffectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val fastSpatialFloat = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    val routeKey = when {
        isEditorOpen -> "editor"
        subScreen == SubScreen.MANAGE_SANTRI -> "manage_santri"
        subScreen == SubScreen.SETTINGS -> "settings"
        else -> "main"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AnimatedContent(
            targetState = routeKey,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                when {
                    targetState == "editor" -> {
                        (fadeIn(effectsSpec) + slideInVertically(spatialSpec) { it / 12 }) togetherWith
                            fadeOut(fastEffectsSpec)
                    }
                    initialState == "editor" -> {
                        fadeIn(effectsSpec) togetherWith
                            (fadeOut(fastEffectsSpec) + slideOutVertically(spatialSpec) { it / 12 })
                    }
                    initialState == "main" -> {
                        (fadeIn(effectsSpec) + slideInHorizontally(spatialSpec) { it / 10 }) togetherWith
                            (fadeOut(fastEffectsSpec) + slideOutHorizontally(spatialSpec) { -it / 10 })
                    }
                    targetState == "main" -> {
                        (fadeIn(effectsSpec) + slideInHorizontally(spatialSpec) { -it / 10 }) togetherWith
                            (fadeOut(fastEffectsSpec) + slideOutHorizontally(spatialSpec) { it / 10 })
                    }
                    targetState == "manage_santri" -> {
                        (fadeIn(effectsSpec) + slideInHorizontally(spatialSpec) { it / 10 }) togetherWith
                            (fadeOut(fastEffectsSpec) + slideOutHorizontally(spatialSpec) { -it / 10 })
                    }
                    else -> {
                        (fadeIn(effectsSpec) + slideInHorizontally(spatialSpec) { -it / 10 }) togetherWith
                            (fadeOut(fastEffectsSpec) + slideOutHorizontally(spatialSpec) { it / 10 })
                    }
                }
            },
            label = "routeTransition"
        ) { route ->
            when (route) {
                "editor" -> {
                    val ed = editorState ?: cachedEditorState
                    if (ed != null) {
                        SetoranEditorScreen(
                            editorState = ed,
                            santriList = halaqohState.santriList,
                            santriDailyBadges = halaqohState.santriDailyBadges,
                            onClose = halaqohVm::closeEditor,
                            onSave = { halaqohVm.saveEditor(advanceToNext = false) },
                            onSaveAndNext = { halaqohVm.saveEditor(advanceToNext = true) },
                            onDelete = halaqohVm::deleteEditorRecord,
                            onSantriChange = halaqohVm::onEditorSantriChange,
                            onZiyadahStartInput = halaqohVm::onZiyadahStartInput,
                            onZiyadahEndInput = halaqohVm::onZiyadahEndInput,
                            onStepZiyadahStart = halaqohVm::stepZiyadahStart,
                            onStepZiyadahEnd = halaqohVm::stepZiyadahEnd,
                            onApplyZiyadahQuickDelta = halaqohVm::applyZiyadahQuickDelta,
                            onClearZiyadahInput = halaqohVm::clearZiyadahInput,
                            onCommitZiyadahSession = halaqohVm::commitZiyadahSession,
                            onToggleEditZiyadahSession = halaqohVm::toggleEditZiyadahSession,
                            onDeleteEditingZiyadahSession = halaqohVm::deleteEditingZiyadahSession,
                            onToggleExtraPanel = halaqohVm::toggleExtraPanel,
                            onStepMurojaahPages = halaqohVm::stepMurojaahPages,
                            onStepMurojaahReps = halaqohVm::stepMurojaahReps,
                            onToggleMurojaahPreset = halaqohVm::toggleMurojaahPreset,
                            onClearMurojaah = halaqohVm::clearEditorMurojaah,
                            onToggleWirid = halaqohVm::toggleEditorWirid,
                            onClearWirid = halaqohVm::clearEditorWirid,
                            onNoteInput = halaqohVm::onEditorNoteInput,
                            onAppendNoteTag = halaqohVm::appendNoteQuickTag,
                            onClearNote = halaqohVm::clearEditorNote
                        )
                    }
                }

                "settings" -> {
                    SettingsScreen(
                        santriCount = santriState.totalCount,
                        activeDateIso = halaqohState.selectedDateIso,
                        appSettings = halaqohState.settings,
                        exportState = exportState,
                        onBack = { subScreen = SubScreen.NONE },
                        onOpenManageSantri = { subScreen = SubScreen.MANAGE_SANTRI },
                        onOpenAddSantri = { showAddSantriDialog = true },
                        onRenameSession = halaqohVm::renameSession,
                        onSelectExportRange = exportVm::selectRange,
                        onSaveCsv = exportVm::requestSaveCsv,
                        onShareCsv = { kind -> exportVm.requestShareCsv(context, kind) },
                        onCopyWaLog = halaqohVm::copyDailyZiyadahWaFormat,
                        onSelectThemeMode = halaqohVm::setThemeMode,
                        onClearAllRecords = exportVm::clearAllRecords
                    )
                }

                "manage_santri" -> {
                    SantriScreen(
                        uiState = santriState,
                        showAddDialog = showAddSantriDialog,
                        onBack = { subScreen = SubScreen.SETTINGS },
                        onOpenAddDialog = { showAddSantriDialog = true },
                        onDismissAddDialog = { showAddSantriDialog = false },
                        onQueryChange = santriVm::updateQuery,
                        onAddSantri = { name -> santriVm.addSantri(name, "") },
                        onUpdateSantri = { santri, name -> santriVm.updateSantri(santri, name, santri.groupNote) },
                        onArchiveSantri = santriVm::archiveSantri,
                        onDeleteSantriPermanently = santriVm::deleteSantriPermanently
                    )
                }

                else -> {
                    val isAbsenTab = pagerState.currentPage == InputTab.ABSEN.ordinal
                    val showSetoranFab = !isAbsenTab

                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = MaterialTheme.colorScheme.background,
                        topBar = {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.background)
                            ) {
                                HalaqohMonthTopBar(
                                    dateIso = halaqohState.selectedDateIso,
                                    onOpenCalendar = {
                                        halaqohVm.syncCalendarMonthToSelectedDate()
                                        showCalendarDialog = true
                                    },
                                    onJumpToday = halaqohVm::selectToday,
                                    onOpenSettings = { subScreen = SubScreen.SETTINGS }
                                )
                                WeekStrip(
                                    selectedDateIso = halaqohState.selectedDateIso,
                                    calendarWindow = halaqohState.calendarWindow,
                                    forAbsen = isAbsenTab,
                                    onSelectDate = halaqohVm::selectDateIso
                                )
                                PrimaryTabRow(
                                    selectedTabIndex = pagerState.currentPage,
                                    containerColor = MaterialTheme.colorScheme.background,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                    divider = {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    }
                                ) {
                                    InputTab.entries.forEachIndexed { index, tab ->
                                        val selected = pagerState.currentPage == index
                                        Tab(
                                            selected = selected,
                                            onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                                            selectedContentColor = MaterialTheme.colorScheme.primary,
                                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            text = {
                                                Text(
                                                    text = tab.label,
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        },
                        floatingActionButton = {
                            AnimatedVisibility(
                                visible = showSetoranFab,
                                enter = scaleIn(fastSpatialFloat) + fadeIn(effectsSpec),
                                exit = scaleOut(fastEffectsSpec) + fadeOut(fastEffectsSpec)
                            ) {
                                ExtendedFloatingActionButton(
                                    onClick = { halaqohVm.openDailyEditor() },
                                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                    text = { Text("Input", fontWeight = FontWeight.Bold) },
                                    shape = MaterialTheme.shapes.large,
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .consumeWindowInsets(innerPadding),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 720.dp)
                            ) { page ->
                                when (InputTab.entries[page]) {
                                    InputTab.SETORAN -> SetoranScreen(
                                        uiState = halaqohState,
                                        onOpenSantriDaily = { santriId -> halaqohVm.openDailyEditor(santriId) },
                                        onUnsetFullHoliday = { halaqohVm.setFullDayHoliday(isHoliday = false) },
                                        onOpenSettings = { subScreen = SubScreen.SETTINGS },
                                        listState = setoranListState
                                    )

                                    InputTab.ABSEN -> AbsenScreen(
                                        uiState = halaqohState,
                                        onSelectSession = halaqohVm::selectSession,
                                        onToggleAttendance = halaqohVm::toggleAttendance,
                                        onMarkAllPresent = halaqohVm::markAllUnmarkedPresent,
                                        onMarkSessionHoliday = halaqohVm::setSessionHoliday,
                                        onClearSessionAttendance = halaqohVm::clearCurrentSessionAttendance,
                                        onOpenSettings = { subScreen = SubScreen.SETTINGS },
                                        listState = absenListState
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (routeKey == "main" && pagerState.currentPage == InputTab.SETORAN.ordinal) 76.dp else 12.dp)
        )
    }

    if (showCalendarDialog) {
        HalaqohCalendarDialog(
            selectedDateIso = halaqohState.selectedDateIso,
            calendarWindow = halaqohState.calendarWindow,
            forAbsen = pagerState.currentPage == InputTab.ABSEN.ordinal,
            onSelectDate = halaqohVm::selectDateIso,
            onShiftMonth = halaqohVm::shiftCalendarMonth,
            onJumpToday = halaqohVm::selectToday,
            onToggleFullHoliday = { iso, nextHoliday -> halaqohVm.setFullDayHoliday(iso, nextHoliday) },
            onDismiss = { showCalendarDialog = false }
        )
    }

    if (showAddSantriDialog && subScreen != SubScreen.MANAGE_SANTRI) {
        SantriFormDialog(
            title = "Tambah Santri",
            initialName = "",
            confirmLabel = "Tambah",
            onDismiss = { showAddSantriDialog = false },
            onConfirm = { name ->
                santriVm.addSantri(name, "")
                showAddSantriDialog = false
            }
        )
    }
}
