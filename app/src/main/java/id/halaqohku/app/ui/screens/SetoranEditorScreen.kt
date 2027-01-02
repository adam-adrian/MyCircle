package id.halaqohku.app.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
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
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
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
import id.halaqohku.app.ui.components.halaqohSegmentedShapes
import id.halaqohku.app.ui.theme.LocalSemanticPalette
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
    onMurojaahPagesInput: (String) -> Unit,
    onSelectMurojaahPagesPreset: (Int) -> Unit,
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
    val endFocusRequester = remember { FocusRequester() }
    val noteFocusRequester = remember { FocusRequester() }

    var santriMenuExpanded by remember { mutableStateOf(false) }
    var activeSheetName by rememberSaveable { mutableStateOf<String?>(null) }
    val activeSheet = DailyExtraSheet.entries.firstOrNull { it.name == activeSheetName }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var showDiscardConfirm by rememberSaveable { mutableStateOf(false) }
    var pendingSwitchSantriId by rememberSaveable { mutableStateOf<Long?>(null) }

    val attemptClose = {
        if (!editorState.isSaving) {
            if (editorState.isDirty) showDiscardConfirm = true else onClose()
        }
    }

    // Plain BackHandler (no predictive back peel animation since confirm dialog may appear)
    BackHandler(enabled = true) {
        attemptClose()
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

    val editingSession = editorState.editingSessionIndex?.let { editorState.ziyadahSessions.getOrNull(it) }
    val isEditingChip = editingSession != null
    val activeDelta = if (
        !editorState.isZiyadahDraft &&
        editorState.zStartText.isNotBlank() &&
        editorState.zEndText.isNotBlank() &&
        zParsed is QuranPages.ZiyadahParseResult.Valid
    ) {
        zParsed.range.end - zParsed.range.start
    } else -1

    val totalCommittedZPages = editorState.ziyadahSessions.sumOf { it.zCount }
    val hasMurojaah = editorState.mPages > 0 && editorState.mReps > 0
    val hasWirid = editorState.wiridJuz.isNotEmpty()
    val murojaahSummary = if (hasMurojaah) "${editorState.mPages}×${editorState.mReps}" else ""
    val wiridSummary = if (hasWirid) QuranPages.formatWiridSummary(editorState.wiridJuz) else ""
    val hasDraftNote = editorState.isZiyadahDraft &&
        !isEditingChip &&
        editorState.zNoteText.isNotBlank() &&
        editorState.zStartText.isNotBlank()
    val draftNoteHelper = when {
        !hasDraftNote -> ""
        editorState.ziyadahSessions.isNotEmpty() ->
            "Ketuk '+ Ziyadah' untuk mengaitkan catatan ke Hal. ${editorState.zStartText}"
        else ->
            "Disimpan sebagai catatan harian · ketuk '+ Ziyadah' untuk mengaitkan ke Hal. ${editorState.zStartText}"
    }

    val notePlaceholder = when {
        editingSession != null -> "Catatan ${editingSession.zNotation}"
        else -> "Catatan ziyadah (opsional)"
    }

    val isImeVisible = WindowInsets.isImeVisible

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            // Clean editorial header: tonal close + full-width 2-line title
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

            // Scrollable form body (bottom padding handled cleanly by sticky action bar)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp)
                    .padding(top = 4.dp, bottom = 20.dp),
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

                // Unboxed master Santri picker (guarded when isDirty)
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
                                                maxLines = 1,
                                                softWrap = false,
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
                                    if (santri.id != editorState.santriId) {
                                        if (editorState.isDirty) {
                                            pendingSwitchSantriId = santri.id
                                        } else {
                                            onSantriChange(santri.id)
                                        }
                                    }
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
                                    text = "${editorState.ziyadahSessions.size}× · $totalCommittedZPages hal",
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Stable-width committed sessions strip (zero layout shift & zero wrapping)
                        AnimatedVisibility(
                            visible = editorState.ziyadahSessions.isNotEmpty(),
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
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
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        label = {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = session.zNotation,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontFeatureSettings = "tnum"
                                                    )
                                                )
                                                if (session.timeLabel.isNotBlank()) {
                                                    Text(
                                                        text = session.timeLabel,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFeatureSettings = "tnum"
                                                        ),
                                                        color = if (isSelected) {
                                                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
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
                                                                color = if (isSelected) {
                                                                    MaterialTheme.colorScheme.onPrimary
                                                                } else {
                                                                    MaterialTheme.colorScheme.primary
                                                                },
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

                        // Flat steppers with roomy BasicTextField (fits 3 digits cleanly at 360dp)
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
                                onImeAction = { endFocusRequester.requestFocus() },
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
                                onImeAction = { noteFocusRequester.requestFocus() },
                                fieldFocusRequester = endFocusRequester,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Connected M3E ToggleButton group for quick page count
                        val deltaOptions = listOf(0 to "1 hal", 1 to "+1", 2 to "+2")
                        val startForDelta = (zStartInt ?: QuranPages.MIN_PAGE)
                            .coerceIn(QuranPages.MIN_PAGE, QuranPages.MAX_PAGE)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                        ) {
                            deltaOptions.forEachIndexed { index, (delta, label) ->
                                val checked = activeDelta == delta
                                val canApplyDelta = startForDelta + delta <= QuranPages.MAX_PAGE
                                val shapes = when (index) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    deltaOptions.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                }
                                ToggleButton(
                                    checked = checked,
                                    enabled = canApplyDelta,
                                    onCheckedChange = { onApplyZiyadahQuickDelta(delta) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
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

                        // Per-session note (contextual placeholder, zero preset chips)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextField(
                                value = editorState.zNoteText,
                                onValueChange = onZiyadahNoteInput,
                                placeholder = {
                                    Text(
                                        text = notePlaceholder,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(noteFocusRequester)
                            )
                            AnimatedVisibility(
                                visible = draftNoteHelper.isNotEmpty(),
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Text(
                                    text = draftNoteHelper,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            }
                        }

                        // Quiet footer row: draftHint/conversion + clear/commit
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val footerText = when {
                                zParsed is QuranPages.ZiyadahParseResult.Empty -> ""
                                zParsed is QuranPages.ZiyadahParseResult.Error -> zParsed.message
                                editorState.isZiyadahDraft && editorState.draftHint.isNotBlank() && zParsed is QuranPages.ZiyadahParseResult.Valid ->
                                    "${zParsed.range.formatConversion()} · Draf"
                                zParsed is QuranPages.ZiyadahParseResult.Valid -> zParsed.range.formatConversion()
                                else -> ""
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
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isEditingChip) {
                                    TextButton(
                                        onClick = onDeleteEditingZiyadahSession,
                                        colors = ButtonDefaults.textButtonColors(
                                            contentColor = MaterialTheme.colorScheme.error
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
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
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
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
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = if (isEditingChip) "Perbarui" else "+ Ziyadah",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }

                // Per-day section (native M3E SegmentedListItem opening ModalBottomSheet)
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
                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                    ) {
                        GroupedHarianRow(
                            index = 0,
                            count = 2,
                            icon = Icons.Rounded.Repeat,
                            title = "Murojaah",
                            summary = murojaahSummary,
                            onClick = {
                                focusManager.clearFocus()
                                activeSheetName = DailyExtraSheet.MUROJAAH.name
                            }
                        )
                        GroupedHarianRow(
                            index = 1,
                            count = 2,
                            icon = Icons.Rounded.AutoStories,
                            title = "Wirid",
                            summary = wiridSummary,
                            onClick = {
                                focusManager.clearFocus()
                                activeSheetName = DailyExtraSheet.WIRID.name
                            }
                        )
                    }
                }
            }

            // Accessible thumb-zone sticky bottom action bar (plain Hapus + Simpan & lanjut + Simpan)
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (!isImeVisible) Modifier.navigationBarsPadding() else Modifier)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (editorState.hadExisting) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            enabled = !editorState.isSaving,
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.iconButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Hapus catatan",
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = {
                            focusManager.clearFocus()
                            onSaveAndNext()
                        },
                        enabled = editorState.canSave,
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Simpan & lanjut",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            onSave()
                        },
                        enabled = editorState.canSave,
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        if (editorState.isSaving) {
                            CircularWavyProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text(
                                text = "Simpan",
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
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
                        prevDayZiyadahPages = editorState.prevDayZiyadahPages,
                        onPagesInput = onMurojaahPagesInput,
                        onSelectPagesPreset = onSelectMurojaahPagesPreset,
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
            shape = MaterialTheme.shapes.extraLarge,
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
            shape = MaterialTheme.shapes.extraLarge,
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

    pendingSwitchSantriId?.let { targetId ->
        val targetName = santriList.firstOrNull { it.id == targetId }?.name ?: "santri lain"
        AlertDialog(
            onDismissRequest = { pendingSwitchSantriId = null },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text("Ganti santri?") },
            text = { Text("Perubahan untuk $selectedSantriName belum disimpan dan akan hilang jika pindah ke $targetName.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingSwitchSantriId = null
                        onSantriChange(targetId)
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Buang & ganti")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingSwitchSantriId = null }) {
                    Text("Lanjut edit")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GroupedHarianRow(
    index: Int,
    count: Int,
    icon: ImageVector,
    title: String,
    summary: String,
    onClick: () -> Unit
) {
    SegmentedListItem(
        onClick = onClick,
        shapes = halaqohSegmentedShapes(index = index, count = count),
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        leadingContent = {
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
        },
        trailingContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (summary.isNotEmpty()) {
                    Text(
                        text = summary,
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.primary,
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
        },
        content = {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    )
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
    modifier: Modifier = Modifier,
    fieldFocusRequester: FocusRequester? = null
) {
    val semantics = LocalSemanticPalette.current
    val textColor = if (isDraft) {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val btnColors = IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = semantics.stepperButtonContainer,
        contentColor = semantics.stepperButtonContent,
        disabledContainerColor = semantics.stepperButtonContainer.copy(alpha = 0.4f),
        disabledContentColor = semantics.stepperButtonContent.copy(alpha = 0.34f)
    )
    val btnShapes = IconButtonDefaults.shapes(
        shape = RoundedCornerShape(10.dp),
        pressedShape = RoundedCornerShape(12.dp)
    )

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
                    .heightIn(min = 54.dp)
                    .padding(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = onDecrement,
                    enabled = canDecrement,
                    shapes = btnShapes,
                    colors = btnColors,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Kurangi $label",
                        modifier = Modifier.size(18.dp)
                    )
                }

                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                        textAlign = TextAlign.Center,
                        color = textColor
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = imeAction
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { onImeAction() },
                        onDone = { onImeAction() }
                    ),
                    decorationBox = { innerTextField ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            if (value.isEmpty()) {
                                Text(
                                    text = "—",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            innerTextField()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (fieldFocusRequester != null) {
                                Modifier.focusRequester(fieldFocusRequester)
                            } else Modifier
                        )
                        .semantics { contentDescription = label }
                )

                FilledTonalIconButton(
                    onClick = onIncrement,
                    enabled = canIncrement,
                    shapes = btnShapes,
                    colors = btnColors,
                    modifier = Modifier.size(48.dp)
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
    val semantics = LocalSemanticPalette.current
    val btnColors = IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = semantics.stepperButtonContainer,
        contentColor = semantics.stepperButtonContent,
        disabledContainerColor = semantics.stepperButtonContainer.copy(alpha = 0.4f),
        disabledContentColor = semantics.stepperButtonContent.copy(alpha = 0.34f)
    )
    val btnShapes = IconButtonDefaults.shapes(
        shape = RoundedCornerShape(10.dp),
        pressedShape = RoundedCornerShape(12.dp)
    )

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
                    .heightIn(min = 54.dp)
                    .padding(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = onDecrement,
                    enabled = canDecrement,
                    shapes = btnShapes,
                    colors = btnColors,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Kurangi $label",
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = displayValue,
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (displayValue == "—") {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )

                FilledTonalIconButton(
                    onClick = onIncrement,
                    enabled = canIncrement,
                    shapes = btnShapes,
                    colors = btnColors,
                    modifier = Modifier.size(48.dp)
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
    prevDayZiyadahPages: Int?,
    onPagesInput: (String) -> Unit,
    onSelectPagesPreset: (Int) -> Unit,
    onStepPages: (Int) -> Unit,
    onStepReps: (Int) -> Unit,
    onTogglePreset: (Int) -> Unit,
    onClear: () -> Unit,
    onDone: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val hasMurojaah = mPages > 0 && mReps > 0
    val pagePresets = listOf(5, 10, 20)
    val presetRows = listOf(listOf(1, 2, 3), listOf(5, 7, 10))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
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
                    text = "Murojaah",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = if (hasMurojaah) "${mPages * mReps} hal total" else "Belum diisi",
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = if (hasMurojaah) FontWeight.SemiBold else FontWeight.Normal,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (hasMurojaah) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            TextButton(
                onClick = onClear,
                enabled = mPages > 0 || mReps > 0,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Bersihkan")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FlatEditableStepper(
                label = "Hal",
                value = if (mPages > 0) mPages.toString() else "",
                isDraft = false,
                canDecrement = mPages > 0,
                canIncrement = mPages < QuranPages.MAX_PAGE,
                onValueChange = onPagesInput,
                onDecrement = { onStepPages(-1) },
                onIncrement = { onStepPages(1) },
                imeAction = ImeAction.Done,
                onImeAction = { focusManager.clearFocus() },
                modifier = Modifier.weight(1f)
            )
            FlatCounterStepper(
                label = "Ulang",
                displayValue = if (mReps > 0) "${mReps}x" else "—",
                canDecrement = mReps > 0,
                canIncrement = mReps < 50,
                onDecrement = { onStepReps(-1) },
                onIncrement = { onStepReps(1) },
                modifier = Modifier.weight(1f)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Halaman cepat",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
            )
            if (prevDayZiyadahPages != null && prevDayZiyadahPages > 0) {
                val prevChecked = hasMurojaah && mPages == prevDayZiyadahPages
                ToggleButton(
                    checked = prevChecked,
                    onCheckedChange = {
                        focusManager.clearFocus()
                        onSelectPagesPreset(prevDayZiyadahPages)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shapes = ToggleButtonDefaults.shapes(
                        shape = RoundedCornerShape(14.dp),
                        pressedShape = RoundedCornerShape(16.dp),
                        checkedShape = RoundedCornerShape(16.dp)
                    ),
                    colors = ToggleButtonDefaults.toggleButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        checkedContainerColor = MaterialTheme.colorScheme.primary,
                        checkedContentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = "Ziyadah sebelumnya ($prevDayZiyadahPages hal)",
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
            ) {
                pagePresets.forEachIndexed { idx, pages ->
                    val checked = hasMurojaah && mPages == pages
                    val shapes = when (idx) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        pagePresets.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    ToggleButton(
                        checked = checked,
                        onCheckedChange = {
                            focusManager.clearFocus()
                            onSelectPagesPreset(pages)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shapes = shapes,
                        colors = ToggleButtonDefaults.toggleButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            checkedContainerColor = MaterialTheme.colorScheme.primary,
                            checkedContentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            text = "$pages hal",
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

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Pengulangan",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
            )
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
                            onCheckedChange = {
                                focusManager.clearFocus()
                                onTogglePreset(reps)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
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

        Button(
            onClick = {
                focusManager.clearFocus()
                onDone()
            },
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
            .verticalScroll(rememberScrollState())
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
                Text(
                    text = if (hasWirid) summary else "Belum ada juz dipilih",
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = if (hasWirid) FontWeight.SemiBold else FontWeight.Normal,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (hasWirid) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = onClear,
                enabled = hasWirid,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.heightIn(min = 48.dp)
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
                                .height(48.dp)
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
