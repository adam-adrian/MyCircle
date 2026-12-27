package id.halaqohku.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LibraryAddCheck
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.halaqohku.app.data.db.SantriEntity
import id.halaqohku.app.ui.components.PredictiveBackContainer
import id.halaqohku.app.ui.theme.tonalTextFieldColors
import id.halaqohku.app.ui.viewmodel.SetoranEditorState
import id.halaqohku.app.util.DateUtils
import id.halaqohku.app.util.QuranPages

private enum class DailyExtraSheet { MUROJAAH, WIRID }

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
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
    onZiyadahNoteInput: (String) -> Unit,
    onStepZiyadahStart: (Int) -> Unit,
    onStepZiyadahEnd: (Int) -> Unit,
    onApplyZiyadahQuickDelta: (Int) -> Unit,
    onClearZiyadahInput: () -> Unit,
    onCommitZiyadahSession: () -> Unit,
    onToggleEditZiyadahSession: (Int) -> Unit,
    onDeleteEditingZiyadahSession: () -> Unit,
    onStepMurojaahPages: (Int) -> Unit,
    onStepMurojaahReps: (Int) -> Unit,
    onToggleMurojaahPreset: (Int) -> Unit,
    onClearMurojaah: () -> Unit,
    onToggleWirid: (Int) -> Unit,
    onClearWirid: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current
    var santriMenuExpanded by remember { mutableStateOf(false) }
    var activeSheetName by rememberSaveable { mutableStateOf<String?>(null) }
    val activeSheet = DailyExtraSheet.entries.firstOrNull { it.name == activeSheetName }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var showDiscardConfirm by rememberSaveable { mutableStateOf(false) }
    var showSaveSheet by rememberSaveable { mutableStateOf(false) }

    val attemptClose = {
        if (!editorState.isSaving) {
            if (editorState.isDirty) showDiscardConfirm = true else onClose()
        }
    }

    LaunchedEffect(editorState.validationError) {
        if (editorState.validationError != null) {
            scrollState.animateScrollTo(0)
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
    val minZEnd = (zStartInt ?: QuranPages.MIN_PAGE).coerceIn(QuranPages.MIN_PAGE, QuranPages.MAX_PAGE)
    val canDecZEnd = zEndInt == null || zEndInt > minZEnd
    val canIncZEnd = zEndInt == null || zEndInt < QuranPages.MAX_PAGE

    val isEditingChip = editorState.editingSessionIndex != null
    val activeDelta = if (!editorState.isZiyadahDraft && zParsed is QuranPages.ZiyadahParseResult.Valid) {
        zParsed.range.end - zParsed.range.start
    } else -1

    val totalCommittedZPages = editorState.ziyadahSessions.sumOf { it.zCount }
    val hasMurojaah = editorState.mPages > 0 && editorState.mReps > 0
    val hasWirid = editorState.wiridJuz.isNotEmpty()
    val murojaahSummary = if (hasMurojaah) "${editorState.mPages}×${editorState.mReps}" else ""
    val wiridSummary = if (hasWirid) QuranPages.formatWiridSummary(editorState.wiridJuz) else ""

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
                // Sticky editorial header: tonal close + Hapus + SplitButton(Simpan | ⋮), full-width date below
                Surface(
                    color = headerBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp)
                            .padding(top = 8.dp, bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalIconButton(
                                onClick = attemptClose,
                                enabled = !editorState.isSaving,
                                shapes = IconButtonDefaults.shapes(),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Tutup editor",
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (editorState.hadExisting) {
                                    FilledTonalIconButton(
                                        onClick = { showDeleteConfirm = true },
                                        enabled = !editorState.isSaving,
                                        shapes = IconButtonDefaults.shapes(),
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.error
                                        ),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Hapus catatan",
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }

                                SplitButtonLayout(
                                    leadingButton = {
                                        SplitButtonDefaults.LeadingButton(
                                            onClick = {
                                                focusManager.clearFocus()
                                                onSave()
                                            },
                                            enabled = editorState.canSave,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                                        ) {
                                            if (editorState.isSaving) {
                                                CircularWavyProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    color = MaterialTheme.colorScheme.onPrimary
                                                )
                                            } else {
                                                Text(
                                                    text = "Simpan",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    },
                                    trailingButton = {
                                        SplitButtonDefaults.TrailingButton(
                                            checked = showSaveSheet,
                                            onCheckedChange = { checked ->
                                                focusManager.clearFocus()
                                                showSaveSheet = checked
                                            },
                                            enabled = editorState.canSave,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                            modifier = Modifier.semantics {
                                                contentDescription = "Opsi simpan lainnya"
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MoreVert,
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = if (editorState.hadExisting) "EDIT" else "BARU",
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
                    }
                }

                // Scrollable body (extra room with sticky bottom bar removed)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(scrollState)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp)
                        .padding(top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Validation error banner
                    AnimatedVisibility(
                        visible = editorState.validationError != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = editorState.validationError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    // Unboxed master Santri picker
                    ExposedDropdownMenuBox(
                        expanded = santriMenuExpanded,
                        onExpandedChange = {
                            if (santriList.isNotEmpty() && !editorState.isSaving) {
                                santriMenuExpanded = !santriMenuExpanded
                            }
                        }
                    ) {
                        TextField(
                            value = selectedSantriName,
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = santriMenuExpanded)
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            shape = RoundedCornerShape(16.dp),
                            colors = tonalTextFieldColors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = santriMenuExpanded,
                            onDismissRequest = { santriMenuExpanded = false }
                        ) {
                            santriList.forEach { santri ->
                                val badge = santriDailyBadges[santri.id].orEmpty()
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = santri.name,
                                                style = MaterialTheme.typography.bodyLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (badge.isNotBlank()) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = badge,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        santriMenuExpanded = false
                                        onSantriChange(santri.id)
                                    }
                                )
                            }
                        }
                    }

                    // Standalone Ziyadah Card (Per Sesi: range + per-session note)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Ziyadah",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (editorState.ziyadahSessions.isNotEmpty()) {
                                    Text(
                                        text = "${editorState.ziyadahSessions.size} sesi · $totalCommittedZPages hal",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Committed sessions strip (tap chip to load range + its own note)
                            if (editorState.ziyadahSessions.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    editorState.ziyadahSessions.forEachIndexed { idx, session ->
                                        val isSelected = editorState.editingSessionIndex == idx
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { onToggleEditZiyadahSession(idx) },
                                            border = null,
                                            shape = RoundedCornerShape(10.dp),
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                labelColor = MaterialTheme.colorScheme.onSurface,
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            ),
                                            leadingIcon = if (isSelected) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            } else null,
                                            label = {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = session.zNotation,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontFeatureSettings = "tnum"
                                                        )
                                                    )
                                                    if (session.timeLabel.isNotBlank()) {
                                                        Text(
                                                            text = session.timeLabel,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontFeatureSettings = "tnum"
                                                            ),
                                                            color = if (isSelected) {
                                                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurfaceVariant
                                                            }
                                                        )
                                                    }
                                                    if (session.note.isNotBlank()) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .background(
                                                                    color = MaterialTheme.colorScheme.primary,
                                                                    shape = CircleShape
                                                                )
                                                        )
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            // Two flat M3 filled steppers (zero nested boxes)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FlatEditableStepper(
                                    label = "Mulai",
                                    value = editorState.zStartText,
                                    isDraft = editorState.isZiyadahDraft,
                                    canDecrement = canDecZStart,
                                    canIncrement = canIncZStart,
                                    onValueChange = onZiyadahStartInput,
                                    onDecrement = { onStepZiyadahStart(-1) },
                                    onIncrement = { onStepZiyadahStart(1) },
                                    imeAction = ImeAction.Next,
                                    onImeAction = {},
                                    modifier = Modifier.weight(1f)
                                )
                                FlatEditableStepper(
                                    label = "Sampai",
                                    value = editorState.zEndText,
                                    isDraft = editorState.isZiyadahDraft,
                                    canDecrement = canDecZEnd,
                                    canIncrement = canIncZEnd,
                                    onValueChange = onZiyadahEndInput,
                                    onDecrement = { onStepZiyadahEnd(-1) },
                                    onIncrement = { onStepZiyadahEnd(1) },
                                    imeAction = ImeAction.Next,
                                    onImeAction = {},
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Connected M3E ToggleButton group for quick page count
                            val deltaOptions = listOf(0 to "1 hal", 1 to "+1", 2 to "+2")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                            ) {
                                deltaOptions.forEachIndexed { index, (delta, label) ->
                                    val checked = activeDelta == delta
                                    val shapes = when (index) {
                                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                        deltaOptions.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                    }
                                    ToggleButton(
                                        checked = checked,
                                        onCheckedChange = { onApplyZiyadahQuickDelta(delta) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 42.dp),
                                        shapes = shapes,
                                        colors = ToggleButtonDefaults.toggleButtonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            checkedContainerColor = MaterialTheme.colorScheme.primary,
                                            checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            // Per-session note (clean TextField, zero preset chips)
                            TextField(
                                value = editorState.zNoteText,
                                onValueChange = onZiyadahNoteInput,
                                placeholder = {
                                    Text(
                                        text = "Catatan sesi",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                },
                                maxLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                colors = tonalTextFieldColors(),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { focusManager.clearFocus() }
                                ),
                                textStyle = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Quiet footer row: concise juz/page conversion + clear/commit
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val footerText = when (zParsed) {
                                    QuranPages.ZiyadahParseResult.Empty -> ""
                                    is QuranPages.ZiyadahParseResult.Error -> zParsed.message
                                    is QuranPages.ZiyadahParseResult.Valid -> zParsed.range.formatConversion()
                                }
                                val footerColor = when {
                                    zParsed is QuranPages.ZiyadahParseResult.Error -> MaterialTheme.colorScheme.error
                                    !editorState.isZiyadahDraft && zParsed is QuranPages.ZiyadahParseResult.Valid ->
                                        MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Text(
                                    text = footerText,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = footerColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )

                                Spacer(modifier = Modifier.width(8.dp))

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isEditingChip) {
                                        TextButton(
                                            onClick = onDeleteEditingZiyadahSession,
                                            colors = ButtonDefaults.textButtonColors(
                                                contentColor = MaterialTheme.colorScheme.error
                                            ),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "Hapus",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    } else {
                                        TextButton(
                                            onClick = onClearZiyadahInput,
                                            enabled = editorState.zStartText.isNotBlank() ||
                                                editorState.zEndText.isNotBlank() ||
                                                editorState.zNoteText.isNotBlank(),
                                            colors = ButtonDefaults.textButtonColors(
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "Kosongkan",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }

                                    FilledTonalButton(
                                        onClick = {
                                            focusManager.clearFocus()
                                            onCommitZiyadahSession()
                                        },
                                        enabled = zParsed is QuranPages.ZiyadahParseResult.Valid,
                                        shapes = ButtonDefaults.shapes(),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        modifier = Modifier.heightIn(min = 38.dp)
                                    ) {
                                        Text(
                                            text = if (isEditingChip) "Perbarui" else "+ Sesi",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Per-day section (visually distinct M3E grouped list opening ModalBottomSheet)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "HARIAN",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 8.dp)
                        )

                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            GroupedHarianRow(
                                icon = Icons.Rounded.Repeat,
                                title = "Murojaah",
                                summary = murojaahSummary,
                                shape = RoundedCornerShape(
                                    topStart = 22.dp,
                                    topEnd = 22.dp,
                                    bottomStart = 6.dp,
                                    bottomEnd = 6.dp
                                ),
                                onClick = {
                                    focusManager.clearFocus()
                                    activeSheetName = DailyExtraSheet.MUROJAAH.name
                                }
                            )
                            GroupedHarianRow(
                                icon = Icons.Rounded.AutoStories,
                                title = "Wirid",
                                summary = wiridSummary,
                                shape = RoundedCornerShape(
                                    topStart = 6.dp,
                                    topEnd = 6.dp,
                                    bottomStart = 22.dp,
                                    bottomEnd = 22.dp
                                ),
                                onClick = {
                                    focusManager.clearFocus()
                                    activeSheetName = DailyExtraSheet.WIRID.name
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Save options ModalBottomSheet (triggered from SplitButton trailing ⋮)
    if (showSaveSheet) {
        val saveSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSaveSheet = false },
            sheetState = saveSheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
            ) {
                SaveOptionSheetRow(
                    icon = Icons.Rounded.Save,
                    title = "Simpan",
                    subtitle = "Simpan lalu kembali ke daftar",
                    onClick = {
                        showSaveSheet = false
                        onSave()
                    }
                )
                SaveOptionSheetRow(
                    icon = Icons.Rounded.LibraryAddCheck,
                    title = "Simpan & lanjut",
                    subtitle = "Simpan lalu buka santri berikutnya",
                    onClick = {
                        showSaveSheet = false
                        onSaveAndNext()
                    }
                )
            }
        }
    }

    // ModalBottomSheet for Murojaah / Wirid (zero layout shift on main screen)
    if (activeSheet != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeSheetName = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            when (activeSheet) {
                DailyExtraSheet.MUROJAAH -> {
                    MurojaahSheetContent(
                        mPages = editorState.mPages,
                        mReps = editorState.mReps,
                        onStepPages = onStepMurojaahPages,
                        onStepReps = onStepMurojaahReps,
                        onTogglePreset = onToggleMurojaahPreset,
                        onClear = onClearMurojaah,
                        onDone = { activeSheetName = null }
                    )
                }
                DailyExtraSheet.WIRID -> {
                    WiridSheetContent(
                        selectedJuz = editorState.wiridJuz,
                        onToggleJuz = onToggleWirid,
                        onClear = onClearWirid,
                        onDone = { activeSheetName = null }
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Hapus catatan hari ini?") },
            text = { Text("Data setoran $selectedSantriName pada tanggal ini akan dihapus.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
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
            title = { Text("Buang perubahan?") },
            text = { Text("Perubahan yang belum disimpan akan hilang.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardConfirm = false
                        onClose()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Buang")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text("Lanjut edit")
                }
            }
        )
    }
}

@Composable
private fun GroupedHarianRow(
    icon: ImageVector,
    title: String,
    summary: String,
    shape: Shape,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = shape,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (summary.isNotEmpty()) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                if (summary.isNotEmpty()) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FlatEditableStepper(
    label: String,
    value: String,
    isDraft: Boolean,
    canDecrement: Boolean,
    canIncrement: Boolean,
    onValueChange: (String) -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp)
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDecrement,
                    enabled = canDecrement,
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Kurangi $label",
                        modifier = Modifier.size(18.dp)
                    )
                }

                TextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "—",
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                        textAlign = TextAlign.Center,
                        color = if (isDraft) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = imeAction
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { onImeAction() },
                        onDone = { onImeAction() }
                    ),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = label }
                )

                IconButton(
                    onClick = onIncrement,
                    enabled = canIncrement,
                    shapes = IconButtonDefaults.shapes(),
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
private fun FlatCounterStepper(
    label: String,
    displayValue: String,
    canDecrement: Boolean,
    canIncrement: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp)
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDecrement,
                    enabled = canDecrement,
                    shapes = IconButtonDefaults.shapes(),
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
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onIncrement,
                    enabled = canIncrement,
                    shapes = IconButtonDefaults.shapes(),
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
private fun MurojaahSheetContent(
    mPages: Int,
    mReps: Int,
    onStepPages: (Int) -> Unit,
    onStepReps: (Int) -> Unit,
    onTogglePreset: (Int) -> Unit,
    onClear: () -> Unit,
    onDone: () -> Unit
) {
    val hasMurojaah = mPages > 0 && mReps > 0
    val presetRows = listOf(listOf(1, 2, 3), listOf(5, 7, 10))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Murojaah",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    )
                )
                if (hasMurojaah) {
                    Text(
                        text = "${mPages * mReps} hal",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            TextButton(
                onClick = onClear,
                enabled = hasMurojaah,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Text("Bersihkan")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FlatCounterStepper(
                label = "Hal",
                displayValue = mPages.toString(),
                canDecrement = mPages > 0,
                canIncrement = mPages < QuranPages.MAX_PAGE,
                onDecrement = { onStepPages(-1) },
                onIncrement = { onStepPages(1) },
                modifier = Modifier.weight(1f)
            )
            FlatCounterStepper(
                label = "Ulang",
                displayValue = "${mReps}x",
                canDecrement = mReps > 0,
                canIncrement = mReps < 50,
                onDecrement = { onStepReps(-1) },
                onIncrement = { onStepReps(1) },
                modifier = Modifier.weight(1f)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            presetRows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    row.forEachIndexed { idx, reps ->
                        val checked = hasMurojaah && mReps == reps
                        val shapes = when (idx) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            row.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        }
                        ToggleButton(
                            checked = checked,
                            onCheckedChange = { onTogglePreset(reps) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp),
                            shapes = shapes,
                            colors = ToggleButtonDefaults.toggleButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                checkedContainerColor = MaterialTheme.colorScheme.primary,
                                checkedContentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text(
                                text = "${reps}x",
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

        Button(
            onClick = onDone,
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text("Selesai")
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WiridSheetContent(
    selectedJuz: List<Int>,
    onToggleJuz: (Int) -> Unit,
    onClear: () -> Unit,
    onDone: () -> Unit
) {
    val hasWirid = selectedJuz.isNotEmpty()
    val summary = if (hasWirid) QuranPages.formatWiridSummary(selectedJuz) else ""

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Wirid",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    )
                )
                if (hasWirid) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            TextButton(
                onClick = onClear,
                enabled = hasWirid,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Text("Bersihkan")
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            (QuranPages.MIN_JUZ..QuranPages.MAX_JUZ).chunked(5).forEach { rowJuz ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowJuz.forEach { juz ->
                        val checked = juz in selectedJuz
                        ToggleButton(
                            checked = checked,
                            onCheckedChange = { onToggleJuz(juz) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .semantics { contentDescription = "Juz $juz" },
                            shapes = ToggleButtonDefaults.shapes(
                                shape = RoundedCornerShape(10.dp),
                                pressedShape = RoundedCornerShape(14.dp),
                                checkedShape = CircleShape
                            ),
                            colors = ToggleButtonDefaults.toggleButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                checkedContainerColor = MaterialTheme.colorScheme.primary,
                                checkedContentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                text = juz.toString(),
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

        Button(
            onClick = onDone,
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text("Selesai")
        }
    }
}

@Composable
private fun SaveOptionSheetRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
