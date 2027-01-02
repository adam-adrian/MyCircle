package id.halaqohku.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import id.halaqohku.app.BuildConfig
import id.halaqohku.app.data.AppSettings
import id.halaqohku.app.data.AttendanceCompletionMode
import id.halaqohku.app.data.ThemeMode
import id.halaqohku.app.ui.components.AttendanceCompletionModeConnectedButtonGroup
import id.halaqohku.app.ui.components.ExportRangeConnectedButtonGroup
import id.halaqohku.app.ui.components.ThemeModeConnectedButtonGroup
import id.halaqohku.app.ui.components.halaqohSegmentedShapes
import id.halaqohku.app.ui.theme.dialogTextFieldColors
import id.halaqohku.app.ui.viewmodel.ExportKind
import id.halaqohku.app.ui.viewmodel.ExportRange
import id.halaqohku.app.ui.viewmodel.ExportUiState
import id.halaqohku.app.util.DateUtils

private data class SettingsItemSpec(
    val icon: ImageVector,
    val title: String,
    val subtitle: String? = null,
    val isDestructive: Boolean = false,
    val showChevron: Boolean = false,
    val trailingIcon: ImageVector? = null,
    val onClick: (() -> Unit)? = null
)

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class
)
@Composable
fun SettingsScreen(
    santriCount: Int,
    activeDateIso: String,
    appSettings: AppSettings,
    exportState: ExportUiState,
    onBack: () -> Unit,
    onOpenManageSantri: () -> Unit,
    onOpenAddSantri: () -> Unit,
    onRenameSession: (session: Int, name: String) -> Unit,
    onSelectExportRange: (ExportRange) -> Unit,
    onSaveCsv: (ExportKind) -> Unit,
    onShareCsv: (ExportKind) -> Unit,
    onCopyWaLog: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectAttendanceCompletionMode: (AttendanceCompletionMode) -> Unit,
    onClearAllRecords: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val isScrolled by remember { derivedStateOf { listState.canScrollBackward } }
    val topBarBg by animateColorAsState(
        targetValue = if (isScrolled) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.background,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "settingsTopBarBg"
    )

    var showClearDialog by rememberSaveable { mutableStateOf(false) }
    var renamingSession by rememberSaveable { mutableStateOf<Int?>(null) }

    val activePeriodDesc = when (exportState.range) {
        ExportRange.HARI -> "Tanggal: ${DateUtils.formatShortDateWithYearIfNeeded(activeDateIso)}"
        ExportRange.BULAN -> "Bulan: ${DateUtils.formatMonthLabel(activeDateIso)}"
        ExportRange.SEMUA -> "Seluruh riwayat"
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = topBarBg,
                scrolledContainerColor = topBarBg
            ),
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    shapes = IconButtonDefaults.shapes()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                }
            },
            title = {
                Text(
                    text = "Pengaturan",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Section 1: Anggota Halaqoh
            item(key = "section_santri") {
                SegmentedSettingsSection(
                    title = "Anggota Halaqoh",
                    items = listOf(
                        SettingsItemSpec(
                            icon = Icons.Rounded.Groups,
                            title = "Kelola Anggota",
                            subtitle = "$santriCount santri aktif · edit, arsipkan, atau hapus",
                            showChevron = true,
                            onClick = onOpenManageSantri
                        ),
                        SettingsItemSpec(
                            icon = Icons.Rounded.PersonAdd,
                            title = "Tambah Santri Baru",
                            subtitle = "Tambahkan anggota halaqoh baru",
                            onClick = onOpenAddSantri
                        )
                    )
                )
            }

            // Section 2: Nama Sesi Absen
            item(key = "section_sessions") {
                SegmentedSettingsSection(
                    title = "Nama Sesi Absen",
                    items = listOf(
                        SettingsItemSpec(
                            icon = Icons.Rounded.Schedule,
                            title = "Sesi 1",
                            subtitle = appSettings.session1Name,
                            trailingIcon = Icons.Rounded.Edit,
                            onClick = { renamingSession = 1 }
                        ),
                        SettingsItemSpec(
                            icon = Icons.Rounded.Schedule,
                            title = "Sesi 2",
                            subtitle = appSettings.session2Name,
                            trailingIcon = Icons.Rounded.Edit,
                            onClick = { renamingSession = 2 }
                        )
                    )
                )
            }

            // Section 3: Ekspor CSV (period-scoped actions only)
            item(key = "section_export") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Ekspor CSV",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 8.dp)
                    )

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Periode Ekspor",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            ExportRangeConnectedButtonGroup(
                                selectedRange = exportState.range,
                                onSelectRange = onSelectExportRange,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = activePeriodDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (exportState.isLoading) {
                                    Text(
                                        text = "· Memuat data...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Text(
                                        text = "· ${exportState.absensiCount} absensi",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "· ${exportState.setoranCount} setoran",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        val absensiEnabled = !exportState.isLoading && exportState.absensiCount > 0
                        val setoranEnabled = !exportState.isLoading && exportState.setoranCount > 0
                        CsvSegmentedRow(
                            index = 0,
                            count = 2,
                            icon = Icons.Rounded.TableChart,
                            title = "CSV Absensi",
                            subtitle = when {
                                exportState.isLoading -> "Memuat data..."
                                exportState.absensiCount > 0 -> exportState.fileName(ExportKind.ABSENSI, activeDateIso)
                                else -> "Tidak ada data pada periode ini"
                            },
                            enabled = absensiEnabled,
                            onSave = { onSaveCsv(ExportKind.ABSENSI) },
                            onShare = { onShareCsv(ExportKind.ABSENSI) }
                        )
                        CsvSegmentedRow(
                            index = 1,
                            count = 2,
                            icon = Icons.Rounded.Description,
                            title = "CSV Setoran",
                            subtitle = when {
                                exportState.isLoading -> "Memuat data..."
                                exportState.setoranCount > 0 -> exportState.fileName(ExportKind.SETORAN, activeDateIso)
                                else -> "Tidak ada data pada periode ini"
                            },
                            enabled = setoranEnabled,
                            onSave = { onSaveCsv(ExportKind.SETORAN) },
                            onShare = { onShareCsv(ExportKind.SETORAN) }
                        )
                    }
                }
            }

            // Separate section: daily WA summary (scoped strictly to active date, not export period)
            item(key = "section_wa") {
                SegmentedSettingsSection(
                    title = "Rekap Harian",
                    items = listOf(
                        SettingsItemSpec(
                            icon = Icons.Rounded.ContentCopy,
                            title = "Salin Rekap WA Ziyadah",
                            subtitle = "Contoh: 12+1 Ahmad · ${DateUtils.formatShortDateWithYearIfNeeded(activeDateIso)}",
                            onClick = onCopyWaLog
                        )
                    )
                )
            }

            // Section 4: Tampilan
            item(key = "section_appearance") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Tampilan",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Mode Warna",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            ThemeModeConnectedButtonGroup(
                                selectedMode = appSettings.themeMode,
                                onSelectMode = onSelectThemeMode,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Indikator Absen Lengkap",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            AttendanceCompletionModeConnectedButtonGroup(
                                selectedMode = appSettings.attendanceCompletionMode,
                                onSelectMode = onSelectAttendanceCompletionMode,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = when (appSettings.attendanceCompletionMode) {
                                    AttendanceCompletionMode.PER_SESI -> "Hijau penuh = semua sesi aktif terisi · putus-putus = sebagian · titik = setoran"
                                    AttendanceCompletionMode.SEMUA_SANTRI -> "Hijau penuh = semua santri diabsen · putus-putus = sebagian · titik = setoran"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Section 5: Data & Tentang
            item(key = "section_data") {
                SegmentedSettingsSection(
                    title = "Data",
                    items = listOf(
                        SettingsItemSpec(
                            icon = Icons.Rounded.DeleteSweep,
                            title = "Bersihkan Riwayat Catatan",
                            subtitle = "Hapus absensi, setoran & penanda libur kustom (nama santri aman)",
                            isDestructive = true,
                            onClick = { showClearDialog = true }
                        )
                    )
                )
            }

            item(key = "section_about") {
                SegmentedSettingsSection(
                    title = "Tentang",
                    items = listOf(
                        SettingsItemSpec(
                            icon = Icons.Rounded.Info,
                            title = "HalaqohKu",
                            subtitle = "Versi ${BuildConfig.VERSION_NAME}",
                            onClick = null
                        )
                    )
                )
            }
        }
    }

    renamingSession?.let { session ->
        RenameSessionDialog(
            sessionNumber = session,
            initialName = appSettings.nameForSession(session),
            onDismiss = { renamingSession = null },
            onConfirm = { name ->
                onRenameSession(session, name)
                renamingSession = null
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text("Bersihkan semua riwayat?") },
            text = {
                Text("Daftar nama santri akan tetap disimpan, tetapi semua catatan kehadiran, setoran, dan penanda libur kustom akan dihapus. Pastikan sudah ekspor CSV terlebih dahulu bila perlu.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllRecords()
                        showClearDialog = false
                    },
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Bersihkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CsvSegmentedRow(
    index: Int,
    count: Int,
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean = true,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    val shapes = halaqohSegmentedShapes(index = index, count = count)
    val actionTint = if (enabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shapes.shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            leadingContent = {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                    }
                )
            },
            headlineContent = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            },
            supportingContent = {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingContent = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onSave,
                        enabled = enabled,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Simpan $title",
                            tint = actionTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onShare,
                        enabled = enabled,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Bagikan $title",
                            tint = actionTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RenameSessionDialog(
    sessionNumber: Int,
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by rememberSaveable(sessionNumber, initialName) { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        title = { Text("Ubah Nama Sesi $sessionNumber", style = MaterialTheme.typography.titleLarge) },
        text = {
            TextField(
                value = name,
                onValueChange = { name = it.take(24) },
                placeholder = { Text(if (sessionNumber == 1) "Contoh: Halqoh Subuh" else "Contoh: Halqoh Dhuha") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (name.trim().isNotEmpty()) onConfirm(name)
                    }
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
                colors = dialogTextFieldColors()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name) },
                enabled = name.trim().isNotEmpty(),
                shapes = ButtonDefaults.shapes()
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun SegmentedSettingsSection(
    title: String,
    items: List<SettingsItemSpec>
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 8.dp)
        )
        SegmentedSettingsGroup(items = items)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SegmentedSettingsGroup(items: List<SettingsItemSpec>) {
    val colors = ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    )
    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
        items.forEachIndexed { index, spec ->
            val iconTint: Color = if (spec.isDestructive) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.primary
            }
            val titleColor: Color = if (spec.isDestructive) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurface
            }
            val shapes = halaqohSegmentedShapes(index = index, count = items.size)

            val clickAction = spec.onClick
            if (clickAction != null) {
                SegmentedListItem(
                    onClick = clickAction,
                    shapes = shapes,
                    colors = colors,
                    leadingContent = {
                        Icon(
                            imageVector = spec.icon,
                            contentDescription = null,
                            tint = iconTint
                        )
                    },
                    supportingContent = spec.subtitle?.let { sub ->
                        { Text(sub, style = MaterialTheme.typography.bodySmall) }
                    },
                    trailingContent = when {
                        spec.trailingIcon != null -> {
                            {
                                Icon(
                                    imageVector = spec.trailingIcon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        spec.showChevron -> {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        else -> null
                    },
                    content = {
                        Text(
                            text = spec.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = titleColor
                        )
                    }
                )
            } else {
                Surface(
                    shape = shapes.shape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        leadingContent = {
                            Icon(
                                imageVector = spec.icon,
                                contentDescription = null,
                                tint = iconTint
                            )
                        },
                        supportingContent = spec.subtitle?.let { sub ->
                            { Text(sub, style = MaterialTheme.typography.bodySmall) }
                        },
                        headlineContent = {
                            Text(
                                text = spec.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = titleColor
                            )
                        }
                    )
                }
            }
        }
    }
}
