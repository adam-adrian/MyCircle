package id.halaqohku.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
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
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.halaqohku.app.data.db.SantriEntity
import id.halaqohku.app.ui.components.PredictiveBackContainer
import id.halaqohku.app.ui.components.SemanticTagPill
import id.halaqohku.app.ui.theme.LocalSemanticPalette
import id.halaqohku.app.ui.theme.tonalTextFieldColors
import id.halaqohku.app.ui.viewmodel.DailyExtraPanel
import id.halaqohku.app.ui.viewmodel.SetoranEditorState
import id.halaqohku.app.util.DateUtils
import id.halaqohku.app.util.QuranPages
import kotlinx.coroutines.delay

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class,
    ExperimentalLayoutApi::class
)
@Composable
fun SetoranEditorScreen(
    editorState: SetoranEditorState,
    santriList: List<SantriEntity>,
    santriDailyBadges: Map<Long, String>,
    onClose: () -> Unit,
    onSave: () -> Unit,
    onSaveAndNext: () -> Unit,
    onDelete: () -> Unit,
    onSantriChange: (Long) -> Unit,
    onZiyadahStartInput: (String) -> Unit,
    onZiyadahEndInput: (String) -> Unit,
    onStepZiyadahStart: (Int) -> Unit,
    onStepZiyadahEnd: (Int) -> Unit,
    onApplyZiyadahQuickDelta: (Int) -> Unit,
    onClearZiyadahInput: () -> Unit,
    onCommitZiyadahSession: () -> Unit,
    onToggleEditZiyadahSession: (Int) -> Unit,
    onDeleteEditingZiyadahSession: () -> Unit,
    onToggleExtraPanel: (DailyExtraPanel) -> Unit,
    onStepMurojaahPages: (Int) -> Unit,
    onStepMurojaahReps: (Int) -> Unit,
    onToggleMurojaahPreset: (Int) -> Unit,
    onClearMurojaah: () -> Unit,
    onToggleWirid: (Int) -> Unit,
    onClearWirid: () -> Unit,
    onNoteInput: (String) -> Unit,
    onAppendNoteTag: (String) -> Unit,
    onClearNote: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val panelBringIntoView = remember { BringIntoViewRequester() }
    var santriMenuExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var showDiscardConfirm by rememberSaveable { mutableStateOf(false) }

    val attemptClose = {
        if (!editorState.isSaving) {
            if (editorState.isDirty) showDiscardConfirm = true else onClose()
        }
    }

    // Scroll to top automatically when validation error appears so user always sees the banner
    LaunchedEffect(editorState.validationError) {
        if (editorState.validationError != null) {
            scrollState.animateScrollTo(0)
        }
    }

    // Bring newly expanded extra panel into view AFTER expand animation starts
    LaunchedEffect(editorState.openPanel) {
        if (editorState.openPanel != null) {
            delay(140)
            panelBringIntoView.bringIntoView()
        }
    }

    val isHeaderElevated by remember { derivedStateOf { scrollState.value > 0 } }
    val headerBg by animateColorAsState(
        targetValue = if (isHeaderElevated) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.background
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "editorHeaderBg"
    )

    val selectedSantriName = santriList.firstOrNull { it.id == editorState.santriId }?.name
        ?: editorState.santriNameFallback.ifBlank { "Santri" }

    val zParsed = QuranPages.parseZiyadahRange(editorState.zStartText, editorState.zEndText)
    val zStartInt = editorState.zStartText.toIntOrNull()
    val zEndInt = editorState.zEndText.toIntOrNull()
    val canDecZStart = zStartInt == null || zStartInt > QuranPages.MIN_PAGE
    val canIncZStart = zStartInt == null || zStartInt < QuranPages.MAX_PAGE
    val canDecZEnd = zEndInt == null || zEndInt > (zStartInt ?: QuranPages.MIN_PAGE).coerceIn(QuranPages.MIN_PAGE, QuranPages.MAX_PAGE)
    val canIncZEnd = zEndInt == null || zEndInt < QuranPages.MAX_PAGE

    val isEditingChip = editorState.editingSessionIndex != null
    val activeDelta = if (!editorState.isZiyadahDraft && zParsed is QuranPages.ZiyadahParseResult.Valid) {
        zParsed.range.end - zParsed.range.start
    } else -1

    val totalCommittedZPages = editorState.ziyadahSessions.sumOf { it.zCount }
    val hasMurojaah = editorState.mPages > 0 && editorState.mReps > 0
    val hasWirid = editorState.wiridJuz.isNotEmpty()
    val hasNote = editorState.note.trim().isNotEmpty()

    val eyebrowText = when {
        editorState.hadExisting && editorState.ziyadahSessions.isNotEmpty() ->
            "CATATAN HARIAN · ${editorState.ziyadahSessions.size}× ZIYADAH"
        editorState.hadExisting -> "CATATAN HARIAN"
        else -> "CATATAN HARIAN · BARU"
    }

    PredictiveBackContainer(
        enabled = true,
        onBack = attemptClose,
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            // Sticky two-line editorial header painting cleanly behind status bar
            Surface(
                color = headerBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp)
                        .padding(top = 4.dp, bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = attemptClose,
                            enabled = !editorState.isSaving,
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Batal dan tutup editor",
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        if (editorState.hadExisting) {
                            TextButton(
                                onClick = { showDeleteConfirm = true },
                                enabled = !editorState.isSaving,
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                )
                            ) {
                                Text("Hapus", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = eyebrowText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = DateUtils.formatDisplayDate(editorState.dateIso),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // M3E SplitButtonLayout: Simpan | Lanjut ›
                        SplitButtonLayout(
                            leadingButton = {
                                SplitButtonDefaults.LeadingButton(
                                    onClick = onSave,
                                    enabled = !editorState.isSaving,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Simpan",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1
                                    )
                                }
                            },
                            trailingButton = {
                                SplitButtonDefaults.TrailingButton(
                                    checked = false,
                                    onCheckedChange = { onSaveAndNext() },
                                    enabled = !editorState.isSaving,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier.clearAndSetSemantics {
                                        role = Role.Button
                                        contentDescription = "Simpan dan lanjut ke santri berikutnya"
                                    }
                                ) {
                                    Text(
                                        text = "Lanjut",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 32.dp)
            ) {
                // Layer 1: Master Santri selector directly on canvas
                Text(
                    text = "Santri",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
                )
                ExposedDropdownMenuBox(
                    expanded = santriMenuExpanded,
                    onExpandedChange = { if (santriList.isNotEmpty()) santriMenuExpanded = it },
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
                        colors = tonalTextFieldColors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .clearAndSetSemantics {
                                role = Role.DropdownList
                                contentDescription = "Santri $selectedSantriName, ketuk untuk mengganti"
                            }
                    )
                    ExposedDropdownMenu(
                        expanded = santriMenuExpanded,
                        onDismissRequest = { santriMenuExpanded = false }
                    ) {
                        santriList.forEach { santri ->
                            val badge = santriDailyBadges[santri.id]
                            val label = if (badge != null) "${santri.name} ($badge)" else santri.name
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = label,
                                        fontWeight = if (santri.id == editorState.santriId) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    santriMenuExpanded = false
                                    onSantriChange(santri.id)
                                }
                            )
                        }
                    }
                }

                // Inline validation banner
                AnimatedVisibility(
                    visible = editorState.validationError != null,
                    enter = expandVertically() + fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                    exit = shrinkVertically(MaterialTheme.motionScheme.fastEffectsSpec()) +
                        fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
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

                // PRIMARY CARD: ZIYADAH (ALWAYS OPEN, MULTI-SESSION, DRAFT-FIRST)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec()),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Ziyadah",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            SemanticTagPill(
                                text = if (editorState.ziyadahSessions.isNotEmpty()) {
                                    "${editorState.ziyadahSessions.size} sesi · $totalCommittedZPages hal"
                                } else {
                                    "Multi-sesi"
                                },
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                bold = true
                            )
                        }

                        // Committed Ziyadah sessions strip (tap chip to edit/delete safely)
                        if (editorState.ziyadahSessions.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                editorState.ziyadahSessions.forEachIndexed { idx, session ->
                                    val isEditingThis = editorState.editingSessionIndex == idx
                                    val chipLabel = if (session.timeLabel.isNotBlank()) {
                                        "${session.zNotation}  ${session.timeLabel}"
                                    } else {
                                        session.zNotation
                                    }
                                    FilterChip(
                                        selected = isEditingThis,
                                        onClick = { onToggleEditZiyadahSession(idx) },
                                        label = {
                                            Text(
                                                text = chipLabel,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFeatureSettings = "tnum"
                                                )
                                            )
                                        },
                                        shape = CircleShape,
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                            labelColor = MaterialTheme.colorScheme.onSurface,
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    )
                                }
                            }
                        }

                        // Hal. Mulai & Hal. Sampai steppers
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NumericStepperWell(
                                label = "Hal. Mulai",
                                value = editorState.zStartText,
                                isDraft = editorState.isZiyadahDraft,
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
                                isDraft = editorState.isZiyadahDraft,
                                onValueChange = onZiyadahEndInput,
                                canDecrement = canDecZEnd,
                                canIncrement = canIncZEnd,
                                onDecrement = { onStepZiyadahEnd(-1) },
                                onIncrement = { onStepZiyadahEnd(1) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Quick range presets + Kosongkan
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FlowRow(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(0 to "1 hal", 1 to "+1 (2 hal)", 2 to "+2 (3 hal)").forEach { (delta, label) ->
                                    val isSelected = activeDelta == delta
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { onApplyZiyadahQuickDelta(delta) },
                                        label = {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                    fontFeatureSettings = "tnum"
                                                )
                                            )
                                        },
                                        shape = CircleShape,
                                        border = null,
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    )
                                }
                            }

                            TextButton(
                                onClick = onClearZiyadahInput,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Kosongkan",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }

                        // Status hint + Commit / Delete editing session actions
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val hintText = when {
                                isEditingChip && zParsed is QuranPages.ZiyadahParseResult.Valid ->
                                    "Mengedit sesi · ${zParsed.range.formatConversion()} (${zParsed.range.count} hal)"
                                editorState.isZiyadahDraft && zParsed is QuranPages.ZiyadahParseResult.Valid ->
                                    "Draft saran: ${zParsed.range.formatConversion()} · ${editorState.draftHint}"
                                zParsed is QuranPages.ZiyadahParseResult.Valid ->
                                    "${zParsed.range.formatConversion()} · ${zParsed.range.count} hal"
                                zParsed is QuranPages.ZiyadahParseResult.Error -> zParsed.message
                                else -> "Kosong (hanya Murojaah / Wirid)"
                            }
                            val hintColor = when {
                                zParsed is QuranPages.ZiyadahParseResult.Error -> MaterialTheme.colorScheme.error
                                !editorState.isZiyadahDraft && zParsed is QuranPages.ZiyadahParseResult.Valid ->
                                    MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }

                            Text(
                                text = hintText,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (!editorState.isZiyadahDraft) FontWeight.SemiBold else FontWeight.Normal,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = hintColor
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isEditingChip) {
                                    TextButton(
                                        onClick = onDeleteEditingZiyadahSession,
                                        colors = ButtonDefaults.textButtonColors(
                                            contentColor = MaterialTheme.colorScheme.error
                                        )
                                    ) {
                                        Text("Hapus sesi", fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                }

                                FilledTonalButton(
                                    onClick = onCommitZiyadahSession,
                                    shapes = ButtonDefaults.shapes(),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = if (isEditingChip) "Perbarui Sesi" else "+ Tambah Sesi",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // SECONDARY: TAMBAHAN HARIAN · 1× / HARI (PROGRESSIVE CHIPS)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TAMBAHAN HARIAN · 1× / HARI",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Tidak terduplikasi",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ProgressiveExtraChip(
                        label = if (hasMurojaah) "✓ Murojaah · ${editorState.mPages}×${editorState.mReps}" else "+ Murojaah",
                        filled = hasMurojaah,
                        isOpen = editorState.openPanel == DailyExtraPanel.MUROJAAH,
                        onClick = { onToggleExtraPanel(DailyExtraPanel.MUROJAAH) }
                    )
                    ProgressiveExtraChip(
                        label = if (hasWirid) "✓ Wirid · ${QuranPages.formatWiridSummary(editorState.wiridJuz)}" else "+ Wirid",
                        filled = hasWirid,
                        isOpen = editorState.openPanel == DailyExtraPanel.WIRID,
                        onClick = { onToggleExtraPanel(DailyExtraPanel.WIRID) }
                    )
                    ProgressiveExtraChip(
                        label = if (hasNote) "✓ Catatan" else "+ Catatan",
                        filled = hasNote,
                        isOpen = editorState.openPanel == DailyExtraPanel.NOTE,
                        onClick = { onToggleExtraPanel(DailyExtraPanel.NOTE) }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Active progressive panel (critically-damped collapse to avoid spring overshoot)
                val expandSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
                val collapseSpec = MaterialTheme.motionScheme.fastEffectsSpec<IntSize>()
                val fadeSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
                val fastFadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

                AnimatedVisibility(
                    visible = editorState.openPanel != null,
                    modifier = Modifier.bringIntoViewRequester(panelBringIntoView),
                    enter = expandVertically(expandSpec) + fadeIn(fadeSpec),
                    exit = shrinkVertically(collapseSpec) + fadeOut(fastFadeSpec)
                ) {
                    when (editorState.openPanel) {
                        DailyExtraPanel.MUROJAAH -> {
                            MurojaahPanelCard(
                                mPages = editorState.mPages,
                                mReps = editorState.mReps,
                                hasMurojaah = hasMurojaah,
                                onStepPages = onStepMurojaahPages,
                                onStepReps = onStepMurojaahReps,
                                onTogglePreset = onToggleMurojaahPreset,
                                onClear = onClearMurojaah
                            )
                        }
                        DailyExtraPanel.WIRID -> {
                            WiridPanelCard(
                                selectedJuz = editorState.wiridJuz,
                                onToggleJuz = onToggleWirid,
                                onClear = onClearWirid
                            )
                        }
                        DailyExtraPanel.NOTE -> {
                            NotePanelCard(
                                note = editorState.note,
                                hasNote = hasNote,
                                onNoteInput = onNoteInput,
                                onAppendTag = onAppendNoteTag,
                                onClear = onClearNote
                            )
                        }
                        null -> Unit
                    }
                }
            }
        }
    }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text("Hapus catatan harian?") },
            text = {
                Text("Semua catatan setoran milik $selectedSantriName pada ${DateUtils.formatShortDate(editorState.dateIso)} akan dihapus permanen.")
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
                Text("Perubahan pada catatan harian ini belum disimpan.")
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

@Composable
private fun ProgressiveExtraChip(
    label: String,
    filled: Boolean,
    isOpen: Boolean,
    onClick: () -> Unit
) {
    val containerColor = when {
        filled && isOpen -> MaterialTheme.colorScheme.primary
        filled -> MaterialTheme.colorScheme.primaryContainer
        isOpen -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.background
    }
    val labelColor = when {
        filled && isOpen -> MaterialTheme.colorScheme.onPrimary
        filled -> MaterialTheme.colorScheme.onPrimaryContainer
        isOpen -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    FilterChip(
        selected = isOpen || filled,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (filled || isOpen) FontWeight.Bold else FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                )
            )
        },
        shape = if (filled) CircleShape else MaterialTheme.shapes.medium,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = containerColor,
            labelColor = labelColor,
            selectedContainerColor = containerColor,
            selectedLabelColor = labelColor
        ),
        border = if (filled) {
            null
        } else {
            FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = isOpen,
                borderColor = MaterialTheme.colorScheme.outlineVariant,
                selectedBorderColor = MaterialTheme.colorScheme.primary,
                borderWidth = 1.5.dp,
                selectedBorderWidth = 1.5.dp
            )
        }
    )
}

@Composable
private fun MurojaahPanelCard(
    mPages: Int,
    mReps: Int,
    hasMurojaah: Boolean,
    onStepPages: (Int) -> Unit,
    onStepReps: (Int) -> Unit,
    onTogglePreset: (Int) -> Unit,
    onClear: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CounterStepperWell(
                    label = "Jml Hal",
                    displayValue = mPages.toString(),
                    canDecrement = mPages > 0,
                    canIncrement = mPages < QuranPages.MAX_PAGE,
                    onDecrement = { onStepPages(-1) },
                    onIncrement = { onStepPages(1) },
                    modifier = Modifier.weight(1f)
                )
                CounterStepperWell(
                    label = "Pengulangan",
                    displayValue = "${mReps}x",
                    canDecrement = mReps > 0,
                    canIncrement = mReps < 50,
                    onDecrement = { onStepReps(-1) },
                    onIncrement = { onStepReps(1) },
                    modifier = Modifier.weight(1f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 2, 3, 5, 7, 10).chunked(3).forEach { rowReps ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowReps.forEach { rep ->
                            val isSelected = hasMurojaah && mReps == rep
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(if (isSelected) CircleShape else MaterialTheme.shapes.medium)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceContainer
                                    )
                                    .toggleable(
                                        value = isSelected,
                                        role = Role.Checkbox,
                                        onValueChange = { onTogglePreset(rep) }
                                    )
                                    .clearAndSetSemantics {
                                        role = Role.Checkbox
                                        stateDescription = if (isSelected) "Dipilih" else "Tidak dipilih"
                                        contentDescription = "Ulang $rep kali"
                                    }
                            ) {
                                Text(
                                    text = "${rep}x",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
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

            PanelFooterRow(
                text = if (hasMurojaah) "Total ${mPages * mReps} halaman dibaca hari ini" else "Belum diisi",
                hasValue = hasMurojaah,
                onClear = onClear
            )
        }
    }
}

@Composable
private fun WiridPanelCard(
    selectedJuz: List<Int>,
    onToggleJuz: (Int) -> Unit,
    onClear: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..30).toList().chunked(5).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { juz ->
                            val isSelected = juz in selectedJuz
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(if (isSelected) CircleShape else MaterialTheme.shapes.small)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                    .toggleable(
                                        value = isSelected,
                                        role = Role.Checkbox,
                                        onValueChange = { onToggleJuz(juz) }
                                    )
                                    .clearAndSetSemantics {
                                        role = Role.Checkbox
                                        stateDescription = if (isSelected) "Dipilih" else "Tidak dipilih"
                                        contentDescription = "Juz $juz"
                                    }
                            ) {
                                Text(
                                    text = juz.toString(),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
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

            PanelFooterRow(
                text = if (selectedJuz.isNotEmpty()) {
                    "${selectedJuz.size} juz dipilih untuk hari ini"
                } else {
                    "Ketuk nomor juz wirid hari ini"
                },
                hasValue = selectedJuz.isNotEmpty(),
                onClear = onClear
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NotePanelCard(
    note: String,
    hasNote: Boolean,
    onNoteInput: (String) -> Unit,
    onAppendTag: (String) -> Unit,
    onClear: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Lancar", "Perbaiki mad", "Perlu ulang", "Mutqin").forEach { tag ->
                    Surface(
                        onClick = { onAppendTag(tag) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Text(
                            text = "+ $tag",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            TextField(
                value = note,
                onValueChange = onNoteInput,
                placeholder = { Text("Catatan harian santri (opsional)...") },
                singleLine = false,
                minLines = 2,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = MaterialTheme.shapes.medium,
                colors = tonalTextFieldColors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                modifier = Modifier.fillMaxWidth()
            )

            PanelFooterRow(
                text = "1 catatan per santri per hari",
                hasValue = hasNote,
                onClear = onClear
            )
        }
    }
}

@Composable
private fun PanelFooterRow(
    text: String,
    hasValue: Boolean,
    onClear: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.weight(1f)
        )
        TextButton(
            onClick = onClear,
            enabled = hasValue
        ) {
            Text("Bersihkan", fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NumericStepperWell(
    label: String,
    value: String,
    isDraft: Boolean,
    onValueChange: (String) -> Unit,
    canDecrement: Boolean,
    canIncrement: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantics = LocalSemanticPalette.current
    val focusManager = LocalFocusManager.current

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = semantics.stepperButtonContent
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(IconButtonDefaults.smallContainerSize())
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
                        .heightIn(min = 44.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = "—",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.clearAndSetSemantics {}
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            color = if (isDraft) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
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
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = semantics.stepperButtonContent
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(IconButtonDefaults.smallContainerSize())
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
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = semantics.stepperButtonContent
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(IconButtonDefaults.smallContainerSize())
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                )

                FilledTonalIconButton(
                    onClick = onIncrement,
                    enabled = canIncrement,
                    shapes = IconButtonDefaults.shapes(),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = semantics.stepperButtonContent
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(IconButtonDefaults.smallContainerSize())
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
