package id.halaqohku.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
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
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.halaqohku.app.data.db.Marhalah
import id.halaqohku.app.data.db.SantriEntity
import id.halaqohku.app.ui.components.InitialsBadge
import id.halaqohku.app.ui.components.halaqohSegmentedShapes
import id.halaqohku.app.ui.theme.dialogTextFieldColors
import id.halaqohku.app.ui.theme.tonalTextFieldColors
import id.halaqohku.app.ui.viewmodel.SantriUiState
import id.halaqohku.app.util.QuranPages
import kotlinx.coroutines.delay

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class
)
@Composable
fun SantriScreen(
    uiState: SantriUiState,
    showAddDialog: Boolean,
    onBack: () -> Unit,
    onOpenAddDialog: () -> Unit,
    onDismissAddDialog: () -> Unit,
    onQueryChange: (String) -> Unit,
    onToggleShowArchived: (Boolean) -> Unit,
    onAddSantri: (name: String, marhalah: Marhalah) -> Unit,
    onUpdateSantri: (santri: SantriEntity, name: String, marhalah: Marhalah) -> Unit,
    onArchiveSantri: (SantriEntity) -> Unit,
    onUnarchiveSantri: (SantriEntity) -> Unit,
    onDeleteSantriPermanently: (SantriEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val isImeVisible = WindowInsets.isImeVisible
    val isScrolled by remember { derivedStateOf { listState.canScrollBackward } }
    val topBarBg by animateColorAsState(
        targetValue = if (isScrolled) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.background,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "santriTopBarBg"
    )

    var editingSantriId by rememberSaveable { mutableStateOf<Long?>(null) }
    var archivingSantriId by rememberSaveable { mutableStateOf<Long?>(null) }
    var permDeleteSantriId by rememberSaveable { mutableStateOf<Long?>(null) }

    val editingSantri = editingSantriId?.let { id -> uiState.items.firstOrNull { it.santri.id == id }?.santri }
    val archivingSantri = archivingSantriId?.let { id -> uiState.items.firstOrNull { it.santri.id == id }?.santri }
    val permDeleteSantri = permDeleteSantriId?.let { id -> uiState.items.firstOrNull { it.santri.id == id }?.santri }

    val listItemColors = ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    )
    val itemFadeIn = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val itemPlacement = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
    val itemFadeOut = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    val subtitleText = if (uiState.showArchived) {
        "${uiState.archivedCount} santri diarsipkan"
    } else {
        "${uiState.totalCount} santri aktif"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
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
                Column {
                    Text(
                        text = "Anggota Halaqoh",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitleText,
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            actions = {
                IconButton(
                    onClick = onOpenAddDialog,
                    shapes = IconButtonDefaults.shapes()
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
            modifier = Modifier
                .fillMaxSize()
                .then(if (!isImeVisible) Modifier.navigationBarsPadding() else Modifier),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
        ) {
            item(key = "search") {
                TextField(
                    value = uiState.query,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (uiState.archivedCount > 0 || uiState.showArchived) 8.dp else 12.dp),
                    placeholder = { Text("Cari nama santri...") },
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
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    colors = tonalTextFieldColors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                )
            }

            if (uiState.archivedCount > 0 || uiState.showArchived) {
                item(key = "filter_archived") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        val options = listOf(
                            false to "Aktif (${uiState.totalCount})",
                            true to "Arsip (${uiState.archivedCount})"
                        )
                        options.forEachIndexed { idx, (isArchivedTab, label) ->
                            val checked = uiState.showArchived == isArchivedTab
                            ToggleButton(
                                checked = checked,
                                onCheckedChange = { if (it) onToggleShowArchived(isArchivedTab) },
                                modifier = Modifier.weight(1f),
                                shapes = when (idx) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                },
                                colors = ToggleButtonDefaults.toggleButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                                    checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }
                        }
                    }
                }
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
                                text = when {
                                    uiState.query.isNotBlank() -> "Tidak ditemukan"
                                    uiState.showArchived -> "Tidak ada santri diarsipkan"
                                    else -> "Belum ada santri"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = when {
                                    uiState.query.isNotBlank() -> "Coba kata kunci lain."
                                    uiState.showArchived -> "Santri yang diarsipkan akan tampil di sini dan bisa dipulihkan."
                                    else -> "Ketuk ikon tambah di kanan atas untuk menambah anggota."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = uiState.items,
                    key = { _, item -> item.santri.id }
                ) { index, item ->
                    val historyMeta = item.lastZiyadahPage?.let { page ->
                        "Terakhir Hal $page (J.${QuranPages.juzForPage(page)})"
                    } ?: "Belum ada riwayat ziyadah"
                    val meta = "${item.santri.marhalah.label} · $historyMeta"

                    val itemShapes = halaqohSegmentedShapes(
                        index = index,
                        count = uiState.items.size
                    )
                    val itemModifier = Modifier.animateItem(
                        fadeInSpec = itemFadeIn,
                        placementSpec = itemPlacement,
                        fadeOutSpec = itemFadeOut
                    )

                    if (uiState.showArchived) {
                        Surface(
                            shape = itemShapes.shape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = itemModifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                InitialsBadge(name = item.santri.name)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.santri.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    IconButton(
                                        onClick = { onUnarchiveSantri(item.santri) },
                                        shapes = IconButtonDefaults.shapes()
                                    ) {
                                        Icon(
                                            Icons.Rounded.RestoreFromTrash,
                                            contentDescription = "Pulihkan ${item.santri.name}",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { permDeleteSantriId = item.santri.id },
                                        shapes = IconButtonDefaults.shapes()
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Hapus permanen ${item.santri.name}",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        SegmentedListItem(
                            onClick = { editingSantriId = item.santri.id },
                            shapes = itemShapes,
                            colors = listItemColors,
                            modifier = itemModifier,
                            leadingContent = { InitialsBadge(name = item.santri.name) },
                            supportingContent = {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            trailingContent = {
                                IconButton(
                                    onClick = { archivingSantriId = item.santri.id },
                                    shapes = IconButtonDefaults.shapes()
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Arsipkan atau hapus ${item.santri.name}",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            },
                            content = {
                                Text(
                                    text = item.santri.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        SantriFormDialog(
            title = "Tambah Santri",
            initialName = "",
            initialMarhalah = Marhalah.TAMHIDI,
            confirmLabel = "Tambah",
            onDismiss = onDismissAddDialog,
            onConfirm = { name, marhalah ->
                onAddSantri(name, marhalah)
                onDismissAddDialog()
            }
        )
    }

    editingSantri?.let { santri ->
        SantriFormDialog(
            title = "Edit Santri",
            initialName = santri.name,
            initialMarhalah = santri.marhalah,
            confirmLabel = "Simpan",
            onDismiss = { editingSantriId = null },
            onConfirm = { name, marhalah ->
                onUpdateSantri(santri, name, marhalah)
                editingSantriId = null
            }
        )
    }

    archivingSantri?.let { santri ->
        AlertDialog(
            onDismissRequest = { archivingSantriId = null },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text("Arsipkan ${santri.name}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Santri akan disembunyikan dari daftar harian, namun seluruh riwayat absensi & setoran tetap aman dan dapat dipulihkan dari tab Arsip."
                    )
                    TextButton(
                        onClick = {
                            val id = santri.id
                            archivingSantriId = null
                            permDeleteSantriId = id
                        }
                    ) {
                        Text(
                            text = "Hapus permanen beserta riwayat",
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
                        archivingSantriId = null
                    },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text("Arsipkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { archivingSantriId = null }) {
                    Text("Batal")
                }
            }
        )
    }

    permDeleteSantri?.let { santri ->
        AlertDialog(
            onDismissRequest = { permDeleteSantriId = null },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text("Hapus permanen ${santri.name}?") },
            text = {
                Text("Tindakan ini tidak dapat dibatalkan. Semua data absensi dan setoran milik ${santri.name} akan dihapus permanen.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSantriPermanently(santri)
                        permDeleteSantriId = null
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
                TextButton(onClick = { permDeleteSantriId = null }) {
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
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, marhalah: Marhalah) -> Unit,
    initialMarhalah: Marhalah = Marhalah.TAMHIDI
) {
    var name by rememberSaveable(initialName) { mutableStateOf(initialName) }
    var marhalah by rememberSaveable(initialName, initialMarhalah) { mutableStateOf(initialMarhalah) }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        delay(120)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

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
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (name.trim().isNotEmpty()) onConfirm(name, marhalah)
                        }
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    colors = dialogTextFieldColors()
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Marhalah",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        Marhalah.entries.forEachIndexed { idx, option ->
                            val checked = marhalah == option
                            ToggleButton(
                                checked = checked,
                                onCheckedChange = { if (it) marhalah = option },
                                modifier = Modifier.weight(1f),
                                shapes = when (idx) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                },
                                colors = ToggleButtonDefaults.toggleButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                                    checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Text(
                                    text = option.label,
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, marhalah) },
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
