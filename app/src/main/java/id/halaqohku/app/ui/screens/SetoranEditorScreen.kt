package id.halaqohku.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.halaqohku.app.data.db.SantriEntity
import id.halaqohku.app.ui.theme.LocalSemanticPalette
import id.halaqohku.app.ui.theme.tonalTextFieldColors
import id.halaqohku.app.ui.viewmodel.EditorSection
import id.halaqohku.app.ui.viewmodel.SetoranEditorState
import id.halaqohku.app.util.DateUtils
import id.halaqohku.app.util.QuranPages

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class
)
@Composable
fun SetoranEditorScreen(
    editorState: SetoranEditorState,
    santriList: List<SantriEntity>,
    onClose: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onSantriChange: (Long) -> Unit,
    onToggleSection: (EditorSection) -> Unit,
    onZiyadahStartInput: (String) -> Unit,
    onZiyadahEndInput: (String) -> Unit,
    onStepZiyadahStart: (Int) -> Unit,
    onStepZiyadahEnd: (Int) -> Unit,
    onClearZiyadah: () -> Unit,
    onStepMurojaahPages: (Int) -> Unit,
    onStepMurojaahReps: (Int) -> Unit,
    onToggleMurojaahPreset: (Int) -> Unit,
    onClearMurojaah: () -> Unit,
    onToggleWirid: (Int) -> Unit,
    onClearWirid: () -> Unit,
    onNoteInput: (String) -> Unit,
    onClearNote: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    var santriMenuExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var showDiscardConfirm by rememberSaveable { mutableStateOf(false) }

    val attemptClose = {
        if (!editorState.isSaving) {
            if (editorState.isDirty) showDiscardConfirm = true else onClose()
        }
    }

    BackHandler(enabled = true) {
        attemptClose()
    }

    val isHeaderElevated = scrollState.value > 0
    val headerBg by animateColorAsState(
        targetValue = if (isHeaderElevated) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.background
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "editorHeaderBg"
    )

    val selectedSantriName = santriList.firstOrNull { it.id == editorState.santriId }?.name.orEmpty()

    // Ziyadah status
    val zParsed = QuranPages.parseZiyadahRange(editorState.zStartText, editorState.zEndText)
    val hasZiyadah = editorState.zStartText.isNotEmpty() || editorState.zEndText.isNotEmpty()
    val zSummaryText = when (zParsed) {
        QuranPages.ZiyadahParseResult.Empty -> "Kosong"
        is QuranPages.ZiyadahParseResult.Error -> "Cek input"
        is QuranPages.ZiyadahParseResult.Valid -> zParsed.range.formatConversion()
    }
    val zSummaryColor = when (zParsed) {
        QuranPages.ZiyadahParseResult.Empty -> MaterialTheme.colorScheme.onSurfaceVariant
        is QuranPages.ZiyadahParseResult.Error -> MaterialTheme.colorScheme.error
        is QuranPages.ZiyadahParseResult.Valid -> MaterialTheme.colorScheme.primary
    }
    val zFooterText = when (zParsed) {
        QuranPages.ZiyadahParseResult.Empty -> "Belum diisi"
        is QuranPages.ZiyadahParseResult.Error -> zParsed.message
        is QuranPages.ZiyadahParseResult.Valid -> {
            if (editorState.isAutoZiyadahPrefill) {
                "${zParsed.range.formatConversion()} · lanjutan otomatis"
            } else {
                zParsed.range.formatConversion()
            }
        }
    }

    val zStartInt = editorState.zStartText.toIntOrNull()
    val zEndInt = editorState.zEndText.toIntOrNull()
    val canDecZStart = zStartInt == null || zStartInt > QuranPages.MIN_PAGE
    val canIncZStart = zStartInt == null || zStartInt < QuranPages.MAX_PAGE
    val canDecZEnd = zEndInt == null || zEndInt > (zStartInt ?: QuranPages.MIN_PAGE).coerceIn(QuranPages.MIN_PAGE, QuranPages.MAX_PAGE)
    val canIncZEnd = zEndInt == null || zEndInt < QuranPages.MAX_PAGE

    // Murojaah status
    val hasMurojaah = editorState.mPages > 0 && editorState.mReps > 0
    val mSummaryText = if (hasMurojaah) "${editorState.mPages}x${editorState.mReps}" else "Kosong"
    val mSummaryColor = if (hasMurojaah) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val mFooterText = if (hasMurojaah) {
        "${editorState.mPages}x${editorState.mReps} · Total ${editorState.mPages * editorState.mReps} hal"
    } else {
        "Belum diisi"
    }

    // Wirid status (capped at 3 juz + N Juz)
    val hasWirid = editorState.wiridJuz.isNotEmpty()
    val wFormatted = QuranPages.formatWiridSummary(editorState.wiridJuz)
    val wSummaryText = if (hasWirid) wFormatted else "Kosong"
    val wSummaryColor = if (hasWirid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val wFooterText = if (hasWirid) wFormatted else "Belum dipilih"

    // Note status
    val trimmedNote = editorState.note.trim()
    val hasNote = trimmedNote.isNotEmpty()
    val nSummaryText = if (hasNote) trimmedNote else "Kosong"
    val nSummaryColor = if (hasNote) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val nFooterText = if (hasNote) "${trimmedNote.length} karakter" else "Opsional"

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            // Sticky top bar + two-line editorial header (keeps Simpan always reachable while scrolling)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = attemptClose,
                        enabled = !editorState.isSaving,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Batal dan tutup editor",
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 4.dp)
                    ) {
                        Text(
                            text = if (editorState.isEditMode) "EDIT" else "BARU",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = DateUtils.formatDisplayDate(editorState.dateIso),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (editorState.isEditMode) {
                            IconButton(
                                onClick = { showDeleteConfirm = true },
                                enabled = !editorState.isSaving,
                                shapes = IconButtonDefaults.shapes(),
                                colors = IconButtonDefaults.iconButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Hapus entri setoran",
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Button(
                            onClick = onSave,
                            enabled = !editorState.isSaving,
                            shapes = ButtonDefaults.shapes(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Simpan",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 32.dp)
            ) {
                // Unboxed master Santri selector directly on canvas
                Text(
                    text = "Santri",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )
                ExposedDropdownMenuBox(
                    expanded = santriMenuExpanded,
                    onExpandedChange = { santriMenuExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextField(
                        value = selectedSantriName,
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = santriMenuExpanded)
                        },
                        shape = MaterialTheme.shapes.medium,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        colors = tonalTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .semantics {
                                contentDescription = "Santri, $selectedSantriName. Ketuk untuk mengganti."
                            }
                    )
                    ExposedDropdownMenu(
                        expanded = santriMenuExpanded,
                        onDismissRequest = { santriMenuExpanded = false }
                    ) {
                        santriList.forEach { santri ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = santri.name,
                                        fontWeight = if (santri.id == editorState.santriId) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    onSantriChange(santri.id)
                                    santriMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                // Inline validation banner (instead of hiding errors only in Snackbar)
                AnimatedVisibility(
                    visible = editorState.validationError != null,
                    enter = expandVertically() + fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                    exit = shrinkVertically() + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
                ) {
                    editorState.validationError?.let { err ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 4 collapsible input cards (collapsed by default)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CollapsibleInputCard(
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        title = "Ziyadah",
                        summaryText = zSummaryText,
                        summaryColor = zSummaryColor,
                        isExpanded = EditorSection.ZIYADAH in editorState.expanded,
                        onToggle = { onToggleSection(EditorSection.ZIYADAH) },
                        footerText = zFooterText,
                        footerColor = if (zParsed is QuranPages.ZiyadahParseResult.Error) {
                            MaterialTheme.colorScheme.error
                        } else if (zParsed is QuranPages.ZiyadahParseResult.Valid) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        hasValue = hasZiyadah,
                        onClear = onClearZiyadah
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NumericStepperWell(
                                label = "Hal. Mulai",
                                value = editorState.zStartText,
                                onValueChange = onZiyadahStartInput,
                                canDecrement = canDecZStart,
                                canIncrement = canIncZStart,
                                onDecrement = { onStepZiyadahStart(-1) },
                                onIncrement = { onStepZiyadahStart(1) },
                                modifier = Modifier.weight(1f)
                            )
                            NumericStepperWell(
                                label = "Hal. Sampai",
                                value = editorState.zEndText,
                                onValueChange = onZiyadahEndInput,
                                canDecrement = canDecZEnd,
                                canIncrement = canIncZEnd,
                                onDecrement = { onStepZiyadahEnd(-1) },
                                onIncrement = { onStepZiyadahEnd(1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    CollapsibleInputCard(
                        icon = Icons.Rounded.History,
                        title = "Murojaah",
                        summaryText = mSummaryText,
                        summaryColor = mSummaryColor,
                        isExpanded = EditorSection.MUROJAAH in editorState.expanded,
                        onToggle = { onToggleSection(EditorSection.MUROJAAH) },
                        footerText = mFooterText,
                        footerColor = mSummaryColor,
                        hasValue = hasMurojaah,
                        onClear = onClearMurojaah
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CounterStepperWell(
                                    label = "Jml Hal",
                                    displayValue = editorState.mPages.toString(),
                                    canDecrement = editorState.mPages > 0,
                                    canIncrement = editorState.mPages < QuranPages.MAX_PAGE,
                                    onDecrement = { onStepMurojaahPages(-1) },
                                    onIncrement = { onStepMurojaahPages(1) },
                                    modifier = Modifier.weight(1f)
                                )
                                CounterStepperWell(
                                    label = "Pengulangan",
                                    displayValue = "${editorState.mReps}x",
                                    canDecrement = editorState.mReps > 0,
                                    canIncrement = editorState.mReps < 50,
                                    onDecrement = { onStepMurojaahReps(-1) },
                                    onIncrement = { onStepMurojaahReps(1) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            // 2 rows x 3 chips so every preset comfortably meets 48dp hit target
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(1, 2, 3, 5, 7, 10).chunked(3).forEach { rowReps ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowReps.forEach { rep ->
                                            val isSelected = hasMurojaah && editorState.mReps == rep
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .clip(MaterialTheme.shapes.small)
                                                    .background(
                                                        if (isSelected) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                                    )
                                                    .toggleable(
                                                        value = isSelected,
                                                        role = Role.Checkbox,
                                                        onValueChange = { onToggleMurojaahPreset(rep) }
                                                    )
                                                    .semantics { contentDescription = "Ulang $rep kali" }
                                            ) {
                                                Text(
                                                    text = "${rep}x",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = if (isSelected) {
                                                        MaterialTheme.colorScheme.onPrimary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    CollapsibleInputCard(
                        icon = Icons.Rounded.AutoStories,
                        title = "Wirid (Juz)",
                        summaryText = wSummaryText,
                        summaryColor = wSummaryColor,
                        isExpanded = EditorSection.WIRID in editorState.expanded,
                        onToggle = { onToggleSection(EditorSection.WIRID) },
                        footerText = wFooterText,
                        footerColor = wSummaryColor,
                        hasValue = hasWirid,
                        onClear = onClearWirid,
                        bringIntoViewOnExpand = true
                    ) {
                        // 5 columns x 6 rows so every juz tile comfortably meets 48x48dp touch target on 360dp phones
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            (1..30).toList().chunked(5).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { juz ->
                                        val isSelected = juz in editorState.wiridJuz
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clip(MaterialTheme.shapes.small)
                                                .background(
                                                    if (isSelected) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                                )
                                                .toggleable(
                                                    value = isSelected,
                                                    role = Role.Checkbox,
                                                    onValueChange = { onToggleWirid(juz) }
                                                )
                                                .semantics { contentDescription = "Juz $juz" }
                                        ) {
                                            Text(
                                                text = juz.toString(),
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    CollapsibleInputCard(
                        icon = Icons.Rounded.EditNote,
                        title = "Catatan",
                        summaryText = nSummaryText,
                        summaryColor = nSummaryColor,
                        isExpanded = EditorSection.NOTE in editorState.expanded,
                        onToggle = { onToggleSection(EditorSection.NOTE) },
                        footerText = nFooterText,
                        footerColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        hasValue = hasNote,
                        onClear = onClearNote,
                        capSummaryUnderHalf = true,
                        bringIntoViewOnExpand = true
                    ) {
                        TextField(
                            value = editorState.note,
                            onValueChange = onNoteInput,
                            placeholder = { Text("Mis. lancar, perbaiki mad") },
                            singleLine = false,
                            minLines = 1,
                            maxLines = 3,
                            shape = MaterialTheme.shapes.medium,
                            colors = tonalTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text("Hapus entri setoran?") },
            text = {
                Text("Entri setoran milik ${selectedSantriName.ifBlank { "santri ini" }} pada ${DateUtils.formatShortDate(editorState.dateIso)} akan dihapus permanen.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Batal")
                }
            }
        )
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text("Buang perubahan?") },
            text = {
                Text("Perubahan pada entri setoran ini belum disimpan.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardConfirm = false
                        onClose()
                    },
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Buang")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text("Tetap Edit")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
private fun CollapsibleInputCard(
    icon: ImageVector,
    title: String,
    summaryText: String,
    summaryColor: Color,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    footerText: String,
    footerColor: Color,
    hasValue: Boolean,
    onClear: () -> Unit,
    capSummaryUnderHalf: Boolean = false,
    bringIntoViewOnExpand: Boolean = false,
    content: @Composable () -> Unit
) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val rotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "chevRotation"
    )
    val expandSizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val fastEffectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    LaunchedEffect(isExpanded) {
        if (isExpanded && bringIntoViewOnExpand) {
            bringIntoViewRequester.bringIntoView()
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                onClick = onToggle,
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .semantics {
                        stateDescription = if (isExpanded) "Terbuka" else "Tertutup"
                    }
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val rightMaxWidth = if (capSummaryUnderHalf) maxWidth * 0.45f else maxWidth * 0.56f
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.widthIn(max = rightMaxWidth),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = summaryText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = summaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(rotation)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(expandSizeSpec) + fadeIn(effectsSpec),
                exit = shrinkVertically(expandSizeSpec) + fadeOut(fastEffectsSpec)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp, top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    content()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 40.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = footerText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (hasValue) FontWeight.SemiBold else FontWeight.Normal,
                                fontFeatureSettings = "tnum"
                            ),
                            color = footerColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 4.dp)
                        )
                        TextButton(
                            onClick = onClear,
                            enabled = hasValue,
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = "Bersihkan",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NumericStepperWell(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    canDecrement: Boolean,
    canIncrement: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantics = LocalSemanticPalette.current
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilledTonalIconButton(
                    onClick = onDecrement,
                    enabled = canDecrement,
                    shapes = IconButtonDefaults.shapes(),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = semantics.stepperButtonContainer,
                        contentColor = semantics.stepperButtonContent
                    ),
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Kurangi $label",
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(semantics.stepperButtonContainer.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = "—",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            fontFeatureSettings = "tnum"
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                            .semantics { contentDescription = "Ketik $label" }
                    )
                }

                FilledTonalIconButton(
                    onClick = onIncrement,
                    enabled = canIncrement,
                    shapes = IconButtonDefaults.shapes(),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = semantics.stepperButtonContainer,
                        contentColor = semantics.stepperButtonContent
                    ),
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Tambah $label",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CounterStepperWell(
    label: String,
    displayValue: String,
    canDecrement: Boolean,
    canIncrement: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantics = LocalSemanticPalette.current
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FilledTonalIconButton(
                    onClick = onDecrement,
                    enabled = canDecrement,
                    shapes = IconButtonDefaults.shapes(),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = semantics.stepperButtonContainer,
                        contentColor = semantics.stepperButtonContent
                    ),
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Kurangi $label",
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = displayValue,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )

                FilledTonalIconButton(
                    onClick = onIncrement,
                    enabled = canIncrement,
                    shapes = IconButtonDefaults.shapes(),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = semantics.stepperButtonContainer,
                        contentColor = semantics.stepperButtonContent
                    ),
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Tambah $label",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
