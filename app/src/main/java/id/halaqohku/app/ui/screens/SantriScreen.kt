package id.halaqohku.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.halaqohku.app.data.db.SantriEntity
import id.halaqohku.app.ui.components.InitialsBadge
import id.halaqohku.app.ui.theme.tonalTextFieldColors
import id.halaqohku.app.ui.viewmodel.SantriUiState
import id.halaqohku.app.util.QuranPages

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SantriScreen(
    uiState: SantriUiState,
    showAddDialog: Boolean,
    onBack: () -> Unit,
    onOpenAddDialog: () -> Unit,
    onDismissAddDialog: () -> Unit,
    onQueryChange: (String) -> Unit,
    onAddSantri: (name: String, groupNote: String) -> Unit,
    onUpdateSantri: (santri: SantriEntity, name: String, groupNote: String) -> Unit,
    onArchiveSantri: (SantriEntity) -> Unit,
    onDeleteSantriPermanently: (SantriEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val isScrolled by remember { derivedStateOf { listState.canScrollBackward } }
    val topBarBg by animateColorAsState(
        targetValue = if (isScrolled) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.background,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "santriTopBarBg"
    )

    var editingSantri by remember { mutableStateOf<SantriEntity?>(null) }
    var archivingSantri by remember { mutableStateOf<SantriEntity?>(null) }
    var permDeleteSantri by remember { mutableStateOf<SantriEntity?>(null) }

    val listItemColors = ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        TopAppBar(
            windowInsets = WindowInsets(0),
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = topBarBg,
                scrolledContainerColor = topBarBg
            ),
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                }
            },
            title = {
                Column {
                    Text(
                        text = "Anggota Halaqoh",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${uiState.totalCount} santri aktif",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            actions = {
                IconButton(
                    onClick = onOpenAddDialog,
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        Icons.Rounded.PersonAdd,
                        contentDescription = "Tambah santri",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        )

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
        ) {
            item(key = "search") {
                TextField(
                    value = uiState.query,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    placeholder = { Text("Cari nama santri atau target juz...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Bersihkan pencarian")
                            }
                        }
                    },
                    shape = CircleShape,
                    singleLine = true,
                    colors = tonalTextFieldColors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                )
            }

            if (uiState.items.isEmpty() && !uiState.isLoading) {
                item(key = "empty") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (uiState.query.isBlank()) "Belum ada santri" else "Tidak ditemukan",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (uiState.query.isBlank()) {
                                    "Ketuk ikon tambah di kanan atas untuk menambah anggota."
                                } else {
                                    "Coba kata kunci lain."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = uiState.items,
                    key = { _, item -> item.santri.id }
                ) { index, item ->
                    val meta = buildString {
                        if (item.santri.groupNote.isNotBlank()) append(item.santri.groupNote)
                        item.lastZiyadahPage?.let { page ->
                            if (isNotEmpty()) append(" · ")
                            append("Hal $page (J.${QuranPages.juzForPage(page)})")
                        }
                    }.ifBlank { "Belum ada riwayat ziyadah" }

                    SegmentedListItem(
                        selected = false,
                        onClick = { editingSantri = item.santri },
                        shapes = ListItemDefaults.segmentedShapes(
                            index = index,
                            count = uiState.items.size
                        ),
                        colors = listItemColors,
                        leadingContent = { InitialsBadge(name = item.santri.name) },
                        supportingContent = { Text(meta, style = MaterialTheme.typography.bodySmall) },
                        trailingContent = {
                            Row {
                                IconButton(
                                    onClick = { editingSantri = item.santri },
                                    shapes = IconButtonDefaults.shapes(),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "Edit ${item.santri.name}",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { archivingSantri = item.santri },
                                    shapes = IconButtonDefaults.shapes(),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Arsipkan atau hapus ${item.santri.name}",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        },
                        content = {
                            Text(
                                text = item.santri.name,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        SantriFormDialog(
            title = "Tambah Santri",
            initialName = "",
            initialNote = "",
            confirmLabel = "Tambah",
            onDismiss = onDismissAddDialog,
            onConfirm = { name, note ->
                onAddSantri(name, note)
                onDismissAddDialog()
            }
        )
    }

    editingSantri?.let { santri ->
        SantriFormDialog(
            title = "Edit Santri",
            initialName = santri.name,
            initialNote = santri.groupNote,
            confirmLabel = "Simpan",
            onDismiss = { editingSantri = null },
            onConfirm = { name, note ->
                onUpdateSantri(santri, name, note)
                editingSantri = null
            }
        )
    }

    // Clean 2-button archive dialog; permanent delete is isolated in a separate confirmation step
    archivingSantri?.let { santri ->
        AlertDialog(
            onDismissRequest = { archivingSantri = null },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text("Arsipkan ${santri.name}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Santri akan disembunyikan dari daftar aktif, sementara seluruh riwayat absensi & setoran tetap aman di ekspor CSV.")
                    TextButton(
                        onClick = {
                            archivingSantri = null
                            permDeleteSantri = santri
                        },
                        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Hapus permanen beserta riwayat…",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onArchiveSantri(santri)
                        archivingSantri = null
                    },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text("Arsipkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { archivingSantri = null }) {
                    Text("Batal")
                }
            }
        )
    }

    permDeleteSantri?.let { santri ->
        AlertDialog(
            onDismissRequest = { permDeleteSantri = null },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text("Hapus permanen ${santri.name}?") },
            text = {
                Text("Tindakan ini tidak dapat dibatalkan. Semua data absensi dan setoran milik ${santri.name} akan musnah selamanya.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSantriPermanently(santri)
                        permDeleteSantri = null
                    },
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Hapus Permanen")
                }
            },
            dismissButton = {
                TextButton(onClick = { permDeleteSantri = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SantriFormDialog(
    title: String,
    initialName: String,
    initialNote: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, note: String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var note by remember { mutableStateOf(initialNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Santri") },
                    placeholder = { Text("Contoh: Ahmad Fauzan") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                    colors = tonalTextFieldColors()
                )
                TextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Target / Keterangan (opsional)") },
                    placeholder = { Text("Contoh: Juz 30") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                    colors = tonalTextFieldColors()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, note) },
                enabled = name.trim().isNotEmpty(),
                shapes = ButtonDefaults.shapes()
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
