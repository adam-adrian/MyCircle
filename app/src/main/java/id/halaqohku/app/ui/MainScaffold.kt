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
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.halaqohku.app.data.CsvExporter
import id.halaqohku.app.ui.components.HalaqohDateTopAppBar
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
import id.halaqohku.app.util.DateUtils
import kotlinx.coroutines.launch

enum class InputTab(val label: String, val icon: ImageVector) {
    SETORAN("Setoran", Icons.AutoMirrored.Rounded.MenuBook),
    ABSEN("Absen", Icons.Rounded.CheckCircle)
}

private enum class SubScreen { NONE, SETTINGS, MANAGE_SANTRI }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MainScaffold(
    factory: AppViewModelFactory,
    halaqohVm: HalaqohViewModel = viewModel(factory = factory)
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val santriVm: SantriViewModel = viewModel(factory = factory)
    val exportVm: ExportViewModel = viewModel(factory = factory)

    val halaqohState by halaqohVm.uiState.collectAsStateWithLifecycle()
    val editorState by halaqohVm.editorState.collectAsStateWithLifecycle()
    val santriState by santriVm.uiState.collectAsStateWithLifecycle()
    val exportState by exportVm.uiState.collectAsStateWithLifecycle()

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { InputTab.entries.size })
    val setoranListState = rememberLazyListState()
    val absenListState = rememberLazyListState()
    val topBarScrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    var subScreen by rememberSaveable { mutableStateOf(SubScreen.NONE) }
    var showAddSantriDialog by rememberSaveable { mutableStateOf(false) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    // Keep export period anchored to active date
    LaunchedEffect(halaqohState.selectedDateIso) {
        exportVm.syncActiveDate(halaqohState.selectedDateIso)
    }

    // Reset pinned TopAppBar scrolled tint when switching between tabs based on active list scroll state
    LaunchedEffect(pagerState.currentPage) {
        val activeListState = if (pagerState.currentPage == InputTab.SETORAN.ordinal) {
            setoranListState
        } else {
            absenListState
        }
        topBarScrollBehavior.state.contentOffset = if (activeListState.canScrollBackward) {
            -1000f
        } else {
            0f
        }
    }

    // Back navigation priority: Editor first, then Manage Santri, then Settings
    val isEditorOpen = editorState != null
    BackHandler(enabled = isEditorOpen || subScreen != SubScreen.NONE) {
        when {
            isEditorOpen -> halaqohVm.closeEditor()
            subScreen == SubScreen.MANAGE_SANTRI -> subScreen = SubScreen.SETTINGS
            subScreen == SubScreen.SETTINGS -> subScreen = SubScreen.NONE
        }
    }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        exportVm.completeSaveCsv(context, uri)
    }

    LaunchedEffect(Unit) {
        halaqohVm.events.collect { event ->
            when (event) {
                is HalaqohUiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.text)
                is HalaqohUiEvent.CopyText -> {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    if (clipboard != null) {
                        clipboard.setPrimaryClip(ClipData.newPlainText("Ziyadah HalaqohKu", event.text))
                        snackbarHostState.showSnackbar(event.toastMessage)
                    } else {
                        snackbarHostState.showSnackbar("Clipboard tidak tersedia")
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        santriVm.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(Unit) {
        exportVm.events.collect { event ->
            when (event) {
                is ExportEvent.ShowMessage -> snackbarHostState.showSnackbar(event.text)
                is ExportEvent.ShareReady -> {
                    runCatching {
                        val shareIntent = CsvExporter.createShareIntent(context, event.tempFile)
                        context.startActivity(Intent.createChooser(shareIntent, "Bagikan ${event.fileName}"))
                    }.onFailure {
                        snackbarHostState.showSnackbar("Gagal membagikan CSV: ${it.localizedMessage}")
                    }
                }
                is ExportEvent.LaunchSaveDocument -> {
                    saveCsvLauncher.launch(event.suggestedFileName)
                }
            }
        }
    }

    val isMainShellVisible = !isEditorOpen && subScreen == SubScreen.NONE
    val showSetoranFab = isMainShellVisible && pagerState.currentPage == InputTab.SETORAN.ordinal

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (isMainShellVisible) Modifier.nestedScroll(topBarScrollBehavior.nestedScrollConnection)
                else Modifier
            ),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            if (isMainShellVisible) {
                HalaqohDateTopAppBar(
                    dateIso = halaqohState.selectedDateIso,
                    onPrevDay = { halaqohVm.shiftDate(-1) },
                    onNextDay = { halaqohVm.shiftDate(1) },
                    onOpenDatePicker = { showDatePicker = true },
                    onOpenSettings = { subScreen = SubScreen.SETTINGS },
                    scrollBehavior = topBarScrollBehavior
                )
            }
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = showSetoranFab,
                enter = scaleIn(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = scaleOut(spring(stiffness = Spring.StiffnessMedium)) + fadeOut()
            ) {
                ExtendedFloatingActionButton(
                    onClick = { halaqohVm.openNewEditor() },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Input") },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        },
        bottomBar = {
            if (isMainShellVisible) {
                ShortNavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    InputTab.entries.forEachIndexed { index, tab ->
                        val selected = pagerState.currentPage == index
                        ShortNavigationBarItem(
                            selected = selected,
                            onClick = {
                                scope.launch { pagerState.animateScrollToPage(index) }
                            },
                            icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = ShortNavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                selectedIndicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            val routeKey = when {
                isEditorOpen -> "editor"
                subScreen == SubScreen.MANAGE_SANTRI -> "manage_santri"
                subScreen == SubScreen.SETTINGS -> "settings"
                else -> "main"
            }

            AnimatedContent(
                targetState = routeKey,
                transitionSpec = {
                    when {
                        targetState == "editor" -> {
                            (fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                                slideInVertically(spring(stiffness = Spring.StiffnessMediumLow)) { it / 12 }) togetherWith
                                fadeOut(spring(stiffness = Spring.StiffnessMedium))
                        }
                        initialState == "editor" -> {
                            fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith
                                (fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
                                    slideOutVertically(spring(stiffness = Spring.StiffnessMedium)) { it / 12 })
                        }
                        initialState == "main" -> {
                            (fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                                slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { it / 10 }) togetherWith
                                (fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
                                    slideOutHorizontally(spring(stiffness = Spring.StiffnessMedium)) { -it / 10 })
                        }
                        targetState == "main" -> {
                            (fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                                slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { -it / 10 }) togetherWith
                                (fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
                                    slideOutHorizontally(spring(stiffness = Spring.StiffnessMedium)) { it / 10 })
                        }
                        targetState == "manage_santri" -> {
                            (fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                                slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { it / 10 }) togetherWith
                                (fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
                                    slideOutHorizontally(spring(stiffness = Spring.StiffnessMedium)) { -it / 10 })
                        }
                        else -> {
                            (fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                                slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { -it / 10 }) togetherWith
                                (fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
                                    slideOutHorizontally(spring(stiffness = Spring.StiffnessMedium)) { it / 10 })
                        }
                    }
                },
                label = "routeTransition"
            ) { route ->
                when (route) {
                    "editor" -> {
                        val ed = editorState
                        if (ed != null) {
                            SetoranEditorScreen(
                                editorState = ed,
                                santriList = halaqohState.santriList,
                                onClose = halaqohVm::closeEditor,
                                onSave = halaqohVm::saveEditorEntry,
                                onDelete = halaqohVm::deleteEditorEntry,
                                onSantriChange = halaqohVm::onEditorSantriChange,
                                onToggleSection = halaqohVm::toggleEditorSection,
                                onZiyadahStartInput = halaqohVm::onZiyadahStartInput,
                                onZiyadahEndInput = halaqohVm::onZiyadahEndInput,
                                onStepZiyadahStart = halaqohVm::stepZiyadahStart,
                                onStepZiyadahEnd = halaqohVm::stepZiyadahEnd,
                                onClearZiyadah = halaqohVm::clearEditorZiyadah,
                                onStepMurojaahPages = halaqohVm::stepMurojaahPages,
                                onStepMurojaahReps = halaqohVm::stepMurojaahReps,
                                onToggleMurojaahPreset = halaqohVm::toggleMurojaahPreset,
                                onClearMurojaah = halaqohVm::clearEditorMurojaah,
                                onToggleWirid = halaqohVm::toggleEditorWirid,
                                onClearWirid = halaqohVm::clearEditorWirid,
                                onNoteInput = halaqohVm::onEditorNoteInput,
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
                            onAddSantri = santriVm::addSantri,
                            onUpdateSantri = santriVm::updateSantri,
                            onArchiveSantri = santriVm::archiveSantri,
                            onDeleteSantriPermanently = santriVm::deleteSantriPermanently
                        )
                    }

                    else -> {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            when (InputTab.entries[page]) {
                                InputTab.SETORAN -> SetoranScreen(
                                    uiState = halaqohState,
                                    onEditEntry = halaqohVm::openEditEditor,
                                    listState = setoranListState
                                )

                                InputTab.ABSEN -> AbsenScreen(
                                    uiState = halaqohState,
                                    onSelectSession = halaqohVm::selectSession,
                                    onToggleAttendance = halaqohVm::toggleAttendance,
                                    listState = absenListState
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.isoToUtcMillis(halaqohState.selectedDateIso)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            shape = RoundedCornerShape(28.dp),
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            halaqohVm.selectDateIso(DateUtils.utcMillisToIso(millis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Pilih")
                }
            },
            dismissButton = {
                Row {
                    if (halaqohState.selectedDateIso != DateUtils.todayIso()) {
                        TextButton(
                            onClick = {
                                halaqohVm.selectToday()
                                showDatePicker = false
                            }
                        ) {
                            Text("Hari ini")
                        }
                    }
                    TextButton(onClick = { showDatePicker = false }) {
                        Text("Batal")
                    }
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showAddSantriDialog && subScreen != SubScreen.MANAGE_SANTRI) {
        SantriFormDialog(
            title = "Tambah Santri",
            initialName = "",
            initialNote = "",
            confirmLabel = "Tambah",
            onDismiss = { showAddSantriDialog = false },
            onConfirm = { name, note ->
                santriVm.addSantri(name, note)
                showAddSantriDialog = false
            }
        )
    }
}
