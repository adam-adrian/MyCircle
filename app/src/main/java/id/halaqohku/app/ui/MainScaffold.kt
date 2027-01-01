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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.halaqohku.app.data.CalendarIndicatorMode
import id.halaqohku.app.data.CsvExporter
import id.halaqohku.app.ui.components.HalaqohDatePickerDialog
import id.halaqohku.app.ui.components.HalaqohMonthTopBar
import id.halaqohku.app.ui.components.PredictiveBackContainer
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
import id.halaqohku.app.util.DateUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

enum class MainDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HARIAN("Harian", Icons.AutoMirrored.Rounded.FactCheck, Icons.AutoMirrored.Outlined.FactCheck),
    STATISTIK("Statistik", Icons.Rounded.Assessment, Icons.Outlined.Assessment),
    SANTRI("Santri", Icons.Rounded.Group, Icons.Outlined.Group)
}

enum class InputTab(val label: String) {
    SETORAN("Setoran"),
    ABSEN("Absen")
}

private enum class SubScreen { NONE, SETTINGS, MANAGE_SANTRI }

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class
)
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

    var todayIso by remember { mutableStateOf(DateUtils.todayIso()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val latestToday = DateUtils.todayIso()
                if (latestToday != todayIso) todayIso = latestToday
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Keep last non-null editor snapshot so exit transition animates smoothly instead of flashing blank
    var cachedEditorState by remember { mutableStateOf<SetoranEditorState?>(null) }
    if (editorState != null) {
        cachedEditorState = editorState
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { InputTab.entries.size })
    val setoranListState = rememberLazyListState()
    val absenListState = rememberLazyListState()

    var currentDest by rememberSaveable { mutableStateOf(MainDestination.HARIAN) }
    var subScreen by rememberSaveable { mutableStateOf(SubScreen.NONE) }
    var manageSantriFromSettings by rememberSaveable { mutableStateOf(false) }
    var showAddSantriDialog by rememberSaveable { mutableStateOf(false) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(halaqohState.selectedDateIso) {
        exportVm.syncActiveDate(halaqohState.selectedDateIso)
    }

    val isEditorOpen = editorState != null

    // On secondary top-level tabs, Back returns to Harian; on Harian root, native predictive back-to-home handles it
    BackHandler(enabled = !isEditorOpen && subScreen == SubScreen.NONE && currentDest != MainDestination.HARIAN) {
        currentDest = MainDestination.HARIAN
    }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        exportVm.completeSaveCsv(context, uri)
    }

    var snackbarJob by remember { mutableStateOf<Job?>(null) }
    var snackbarToken by remember { mutableIntStateOf(0) }
    var activeUndoToken by remember { mutableIntStateOf(-1) }
    fun showSnackbarNonBlocking(
        message: String,
        actionLabel: String? = null,
        duration: SnackbarDuration = SnackbarDuration.Short,
        forceOverride: Boolean = false,
        onAction: (() -> Unit)? = null
    ) {
        val isUndoMessage = actionLabel != null
        val isErrorMessage = forceOverride || message.startsWith("Gagal ") || message.contains("tidak tersedia", ignoreCase = true)
        if (activeUndoToken != -1 && !isUndoMessage && !isErrorMessage) return
        val myToken = ++snackbarToken
        snackbarJob?.cancel()
        if (isUndoMessage) {
            activeUndoToken = myToken
        } else if (isErrorMessage) {
            activeUndoToken = -1
        }
        snackbarJob = scope.launch {
            try {
                val result = snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = actionLabel,
                    duration = duration
                )
                if (result == SnackbarResult.ActionPerformed) {
                    onAction?.invoke()
                }
            } finally {
                if (activeUndoToken == myToken) activeUndoToken = -1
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
                                showSnackbarNonBlocking("Clipboard tidak tersedia", forceOverride = true)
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
                                showSnackbarNonBlocking("Gagal membagikan CSV: ${it.localizedMessage}", forceOverride = true)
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

    val isAbsenTab = pagerState.currentPage == InputTab.ABSEN.ordinal
    val showSetoranFab = currentDest == MainDestination.HARIAN && !isAbsenTab && halaqohState.santriList.isNotEmpty()
    val isImeVisible = WindowInsets.isImeVisible

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Layer 0: Base 3-tab shell stays mounted so predictive back peeks cleanly behind overlays
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                when (currentDest) {
                    MainDestination.HARIAN -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background)
                        ) {
                            HalaqohMonthTopBar(
                                visibleMonth = halaqohState.calendarWindow.month,
                                visibleWeekStartIso = halaqohState.visibleWeekStartIso,
                                selectedDateIso = halaqohState.selectedDateIso,
                                todayIso = todayIso,
                                onOpenDatePicker = {
                                    showDatePicker = true
                                },
                                onJumpToday = halaqohVm::selectToday,
                                onOpenSettings = { subScreen = SubScreen.SETTINGS }
                            )
                            val indicatorMode = halaqohState.settings.calendarIndicatorMode
                            WeekStrip(
                                selectedDateIso = halaqohState.selectedDateIso,
                                todayIso = todayIso,
                                jumpCurrentWeekTick = halaqohState.jumpCurrentWeekTick,
                                calendarWindow = halaqohState.calendarWindow,
                                indicatorMode = indicatorMode,
                                onSelectDate = halaqohVm::selectDateIso,
                                onVisibleWeekChanged = halaqohVm::onVisibleWeekChanged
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
                                    val showTabDot = indicatorMode == CalendarIndicatorMode.RINGKAS && !halaqohState.isFullHoliday
                                    val tabHasData = when (tab) {
                                        InputTab.SETORAN -> halaqohState.selectedDateHasSetoran
                                        InputTab.ABSEN -> halaqohState.selectedDateHasAttendance
                                    }
                                    Tab(
                                        selected = selected,
                                        onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                                        selectedContentColor = MaterialTheme.colorScheme.primary,
                                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = tab.label,
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                )
                                                if (showTabDot) {
                                                    if (tabHasData) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .background(
                                                                    color = if (selected) {
                                                                        MaterialTheme.colorScheme.primary
                                                                    } else {
                                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
                                                                    },
                                                                    shape = CircleShape
                                                                )
                                                        )
                                                    } else {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .border(
                                                                    width = 1.dp,
                                                                    color = if (selected) {
                                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                                                    } else {
                                                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                                                    },
                                                                    shape = CircleShape
                                                                )
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    MainDestination.STATISTIK -> {
                        TemplateTopAppBar(
                            title = "Statistik",
                            onOpenSettings = { subScreen = SubScreen.SETTINGS }
                        )
                    }

                    MainDestination.SANTRI -> {
                        TemplateTopAppBar(
                            title = "Santri",
                            onOpenSettings = { subScreen = SubScreen.SETTINGS }
                        )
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
            },
            bottomBar = {
                ShortNavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    MainDestination.entries.forEach { dest ->
                        val selected = currentDest == dest
                        ShortNavigationBarItem(
                            selected = selected,
                            onClick = { currentDest = dest },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = dest.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = ShortNavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                selectedIndicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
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
                AnimatedContent(
                    targetState = currentDest,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    transitionSpec = {
                        (fadeIn(effectsSpec) + scaleIn(fastSpatialFloat, initialScale = 0.97f)) togetherWith
                            fadeOut(fastEffectsSpec)
                    },
                    label = "destTransition"
                ) { dest ->
                    when (dest) {
                        MainDestination.HARIAN -> {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize()
                            ) { page ->
                                when (InputTab.entries[page]) {
                                    InputTab.SETORAN -> SetoranScreen(
                                        uiState = halaqohState,
                                        onOpenSantriDaily = { santriId -> halaqohVm.openDailyEditor(santriId) },
                                        onUnsetFullHoliday = { halaqohVm.setFullDayHoliday(isHoliday = false) },
                                        onAddSantri = { showAddSantriDialog = true },
                                        listState = setoranListState
                                    )

                                    InputTab.ABSEN -> AbsenScreen(
                                        uiState = halaqohState,
                                        onSelectSession = halaqohVm::selectSession,
                                        onToggleAttendance = halaqohVm::toggleAttendance,
                                        onMarkAllPresent = halaqohVm::markAllUnmarkedPresent,
                                        onMarkSessionHoliday = halaqohVm::setSessionHoliday,
                                        onSetFullDayHoliday = { isHoliday -> halaqohVm.setFullDayHoliday(isHoliday = isHoliday) },
                                        onClearSessionAttendance = halaqohVm::clearCurrentSessionAttendance,
                                        onAddSantri = { showAddSantriDialog = true },
                                        listState = absenListState
                                    )
                                }
                            }
                        }

                        MainDestination.STATISTIK -> {
                            TemplatePlaceholderPage(
                                icon = Icons.Outlined.Assessment,
                                title = "Statistik Halaqoh",
                                description = "Ringkasan progres ziyadah, murojaah, dan kehadiran akan hadir di sini."
                            )
                        }

                        MainDestination.SANTRI -> {
                            TemplatePlaceholderPage(
                                icon = Icons.Outlined.Group,
                                title = "Daftar Santri",
                                description = "Daftar santri, filter perhatian, dan profil detail akan hadir di sini.",
                                actionLabel = "Kelola Anggota",
                                onAction = {
                                    manageSantriFromSettings = false
                                    subScreen = SubScreen.MANAGE_SANTRI
                                }
                            )
                        }
                    }
                }
            }
        }

        // Layer 1: Settings overlay with live Predictive Back
        AnimatedVisibility(
            visible = subScreen == SubScreen.SETTINGS || (subScreen == SubScreen.MANAGE_SANTRI && manageSantriFromSettings),
            enter = fadeIn(effectsSpec) + slideInHorizontally(spatialSpec) { it / 6 },
            exit = fadeOut(fastEffectsSpec) + slideOutHorizontally(spatialSpec) { it / 6 }
        ) {
            PredictiveBackContainer(
                enabled = subScreen == SubScreen.SETTINGS && !isEditorOpen,
                onBack = { subScreen = SubScreen.NONE }
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SettingsScreen(
                        santriCount = santriState.totalCount,
                        activeDateIso = halaqohState.selectedDateIso,
                        appSettings = halaqohState.settings,
                        exportState = exportState,
                        onBack = { subScreen = SubScreen.NONE },
                        onOpenManageSantri = {
                            manageSantriFromSettings = true
                            subScreen = SubScreen.MANAGE_SANTRI
                        },
                        onOpenAddSantri = { showAddSantriDialog = true },
                        onRenameSession = halaqohVm::renameSession,
                        onSelectExportRange = exportVm::selectRange,
                        onSaveCsv = exportVm::requestSaveCsv,
                        onShareCsv = { kind -> exportVm.requestShareCsv(context, kind) },
                        onCopyWaLog = halaqohVm::copyDailyZiyadahWaFormat,
                        onSelectThemeMode = halaqohVm::setThemeMode,
                        onSelectCalendarIndicatorMode = halaqohVm::setCalendarIndicatorMode,
                        onClearAllRecords = exportVm::clearAllRecords
                    )
                }
            }
        }

        // Layer 2: Manage Santri overlay with live Predictive Back
        AnimatedVisibility(
            visible = subScreen == SubScreen.MANAGE_SANTRI,
            enter = fadeIn(effectsSpec) + slideInHorizontally(spatialSpec) { it / 6 },
            exit = fadeOut(fastEffectsSpec) + slideOutHorizontally(spatialSpec) { it / 6 }
        ) {
            PredictiveBackContainer(
                enabled = subScreen == SubScreen.MANAGE_SANTRI && !isEditorOpen,
                onBack = {
                    subScreen = if (manageSantriFromSettings) SubScreen.SETTINGS else SubScreen.NONE
                }
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SantriScreen(
                        uiState = santriState,
                        showAddDialog = showAddSantriDialog,
                        onBack = {
                            subScreen = if (manageSantriFromSettings) SubScreen.SETTINGS else SubScreen.NONE
                        },
                        onOpenAddDialog = { showAddSantriDialog = true },
                        onDismissAddDialog = { showAddSantriDialog = false },
                        onQueryChange = santriVm::updateQuery,
                        onToggleShowArchived = santriVm::setShowArchived,
                        onAddSantri = { name, marhalah -> santriVm.addSantri(name, "", marhalah) },
                        onUpdateSantri = { santri, name, marhalah -> santriVm.updateSantri(santri, name, santri.groupNote, marhalah) },
                        onArchiveSantri = santriVm::archiveSantri,
                        onUnarchiveSantri = santriVm::unarchiveSantri,
                        onDeleteSantriPermanently = santriVm::deleteSantriPermanently
                    )
                }
            }
        }

        // Layer 3: Full-screen Daily Editor overlay with live Predictive Back
        AnimatedVisibility(
            visible = isEditorOpen,
            enter = fadeIn(effectsSpec) + slideInVertically(spatialSpec) { it / 10 },
            exit = fadeOut(fastEffectsSpec) + slideOutVertically(spatialSpec) { it / 10 }
        ) {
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
                    onZiyadahNoteInput = halaqohVm::onZiyadahNoteInput,
                    onStepZiyadahStart = halaqohVm::stepZiyadahStart,
                    onStepZiyadahEnd = halaqohVm::stepZiyadahEnd,
                    onApplyZiyadahQuickDelta = halaqohVm::applyZiyadahQuickDelta,
                    onClearZiyadahInput = halaqohVm::clearZiyadahInput,
                    onCommitZiyadahSession = halaqohVm::commitZiyadahSession,
                    onToggleEditZiyadahSession = halaqohVm::toggleEditZiyadahSession,
                    onDeleteEditingZiyadahSession = halaqohVm::deleteEditingZiyadahSession,
                    onMurojaahPagesInput = halaqohVm::onMurojaahPagesInput,
                    onSelectMurojaahPagesPreset = halaqohVm::selectMurojaahPagesPreset,
                    onStepMurojaahPages = halaqohVm::stepMurojaahPages,
                    onStepMurojaahReps = halaqohVm::stepMurojaahReps,
                    onToggleMurojaahPreset = halaqohVm::toggleMurojaahPreset,
                    onClearMurojaah = halaqohVm::clearEditorMurojaah,
                    onToggleWirid = halaqohVm::toggleEditorWirid,
                    onClearWirid = halaqohVm::clearEditorWirid
                )
            }
        }

        val snackbarBottomPadding = when {
            isEditorOpen -> 80.dp
            subScreen != SubScreen.NONE -> 12.dp
            showSetoranFab -> 148.dp
            else -> 88.dp
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .then(
                    if (isEditorOpen || subScreen == SubScreen.MANAGE_SANTRI) {
                        Modifier.imePadding()
                    } else Modifier
                )
                .then(
                    if (!isImeVisible || !(isEditorOpen || subScreen == SubScreen.MANAGE_SANTRI)) {
                        Modifier.navigationBarsPadding()
                    } else Modifier
                )
                .padding(bottom = snackbarBottomPadding)
        )
    }

    if (showDatePicker) {
        HalaqohDatePickerDialog(
            selectedDateIso = halaqohState.selectedDateIso,
            todayIso = todayIso,
            initialDisplayedMonth = halaqohState.calendarWindow.month,
            onSelectDate = halaqohVm::selectDateIso,
            onJumpToday = halaqohVm::selectToday,
            onDismiss = { showDatePicker = false }
        )
    }

    if (showAddSantriDialog && subScreen != SubScreen.MANAGE_SANTRI) {
        SantriFormDialog(
            title = "Tambah Santri",
            initialName = "",
            confirmLabel = "Tambah",
            onDismiss = { showAddSantriDialog = false },
            onConfirm = { name, marhalah ->
                santriVm.addSantri(name, "", marhalah)
                showAddSantriDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TemplateTopAppBar(
    title: String,
    onOpenSettings: () -> Unit
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.background
        ),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        actions = {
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TemplatePlaceholderPage(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (actionLabel != null && onAction != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FilledTonalButton(
                        onClick = onAction,
                        shapes = ButtonDefaults.shapes()
                    ) {
                        Text(actionLabel, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
