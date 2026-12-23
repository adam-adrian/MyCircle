package id.halaqohku.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import id.halaqohku.app.data.db.SantriEntity
import id.halaqohku.app.ui.components.InitialsBadge
import id.halaqohku.app.ui.viewmodel.SantriUiState
import id.halaqohku.app.util.QuranPages

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
    var editingSantri by remember { mutableStateOf<SantriEntity?>(null) }
    var deletingSantri by remember { mutableStateOf<SantriEntity?>(null) }

    val listItemColors = ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Clean borderless sub-screen top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Anggota Halaqoh",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${uiState.totalCount} santri aktif",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onOpenAddDialog) {
                Icon(
                    Icons.Rounded.PersonAdd,
                    contentDescription = "Tambah santri",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
        ) {
            item(key = "search") {
                TextField(
                    value = uiState.query,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    placeholder = { Text("Cari nama santri atau target juz...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Bersihkan pencarian")
                            }
                        }
                    },
                    shape = RoundedCornerShape(24.dp),
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    )
                )
            }

            if (uiState.items.isEmpty() && !uiState.isLoading) {
                item(key = "empty") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (uiState.query.isBlank()) "Belum ada santri" else "Tidak ditemukan",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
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
                        supportingContent = { Text(meta) },
                        trailingContent = {
                            Row {
                                IconButton(
                                    onClick = { editingSantri = item.santri },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "Edit ${item.santri.name}",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { deletingSantri = item.santri },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Arsipkan atau hapus ${item.santri.name}",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(19.dp)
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

    deletingSantri?.let { santri ->
        AlertDialog(
            onDismissRequest = { deletingSantri = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Nonaktifkan ${santri.name}?") },
            text = {
                Text("Disarankan Arsipkan agar riwayat absensi dan setoran tetap aman di ekspor CSV. Hapus permanen akan memusnahkan seluruh riwayatnya.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onArchiveSantri(santri)
                        deletingSantri = null
                    },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text("Arsipkan")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            onDeleteSantriPermanently(santri)
                            deletingSantri = null
                        }
                    ) {
                        Text("Hapus Permanen", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = { deletingSantri = null }) {
                        Text("Batal")
                    }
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
        shape = RoundedCornerShape(28.dp),
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Santri") },
                    placeholder = { Text("Contoh: Ahmad Fauzan") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    )
                )
                TextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Target / Keterangan (opsional)") },
                    placeholder = { Text("Contoh: Juz 30") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    )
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
