package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import com.example.R
import com.example.data.model.AnnualLottoBalance
import com.example.data.model.LottoAutoWinMatch
import com.example.data.model.LottoDateUtils
import com.example.data.model.LottoDrawResult
import com.example.data.model.LottoDrawSchedule
import com.example.data.model.LottoEvaluationSummary
import com.example.data.model.LottoEvaluator
import com.example.data.model.LottoGameType
import com.example.data.model.LottoTicketRow
import com.example.data.model.LottoWinCategory
import com.example.data.model.SavedLottoTicket
import com.example.data.repository.LottoTicketScanner
import com.example.ui.components.LottoAnnualCounterCard
import com.example.ui.components.LottoDrawCard
import com.example.ui.components.LottoEvaluationCard
import com.example.ui.components.LottoGameChoiceDialog
import com.example.ui.components.LottoGeneratorTabContent
import com.example.ui.components.LottoManualWinDialog
import com.example.ui.components.LottoMyTicketsHeaderCard
import com.example.ui.components.LottoMyTicketsStatusCard
import com.example.ui.components.LottoNumberPickerDialog
import com.example.ui.components.LottoSavedTicketEvaluateDialog
import com.example.ui.components.LottoTicketEditorDialog
import com.example.ui.components.LottoTicketRowItem
import com.example.ui.components.SavedLottoTicketCard
import com.example.ui.state.UiState
import com.example.ui.theme.CobaltContainerDark
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CobaltPrimaryDark
import com.example.ui.theme.LottoActiveTabRed
import com.example.ui.theme.LottoSuperzahlAccentDark
import com.example.ui.theme.LottoSuperzahlAccentLight
import com.example.ui.theme.LottoSuperzahlContainerDark
import com.example.ui.theme.LottoSuperzahlContainerLight
import com.example.ui.theme.MidnightSurfaceVariant
import com.example.ui.theme.PureSurface
import com.example.ui.theme.SlateSurfaceVariant
import java.io.File

private enum class LottoSubTab {
    CHECKER,
    GENERATOR,
    MY_TICKETS
}

private sealed interface LottoPickerMode {
    data object AddTicketRow : LottoPickerMode
    data class EditTicketRow(val row: LottoTicketRow) : LottoPickerMode
    data object EditWinningNumbers : LottoPickerMode
}

private sealed interface SavedTicketEditorMode {
    data class Create(val gameType: LottoGameType) : SavedTicketEditorMode
    data class Edit(val ticket: SavedLottoTicket) : SavedTicketEditorMode
}

@Composable
fun LottoScreen(
    gameType: LottoGameType,
    ticketRows: List<LottoTicketRow>,
    losnummer: String,
    spiel77Enabled: Boolean = false,
    super6Enabled: Boolean = false,
    drawResult: LottoDrawResult,
    evaluationSummary: LottoEvaluationSummary,
    isScanning: Boolean,
    rawOcrText: String,
    scannedImageUri: Uri?,
    generatedRows: List<LottoTicketRow>,
    generatedLosnummer: String,
    generatorRowCount: Int,
    annualBalance: AnnualLottoBalance = AnnualLottoBalance.computeForYear(LottoDateUtils.currentYear(), emptyList()),
    selectedYear: Int = LottoDateUtils.currentYear(),
    availableYears: List<Int> = listOf(selectedYear - 1, selectedYear, selectedYear + 1),
    hasWinAlert: Boolean = false,
    pendingWinJump: LottoAutoWinMatch? = null,
    onConsumeWinJump: () -> Unit = {},
    onSelectYear: (Int) -> Unit = {},
    onDeleteWinEntry: (String) -> Unit = {},
    onNavigateBack: () -> Unit,
    onSelectGameType: (LottoGameType) -> Unit,
    onScanImageUri: (Context, Uri) -> Unit,
    onEmitMessage: (String) -> Unit,
    onUpdateLosnummer: (String) -> Unit,
    onToggleSpiel77: (Boolean) -> Unit = {},
    onToggleSuper6: (Boolean) -> Unit = {},
    onUpdateAddonDrawNumbers: (String?, String?) -> Unit = { _, _ -> },
    onUpdateDrawDate: (String) -> Unit = {},
    onAddTicketRow: (List<Int>, List<Int>) -> Unit,
    onUpdateTicketRow: (String, List<Int>, List<Int>) -> Unit,
    onDeleteTicketRow: (String) -> Unit,
    onClearTicket: () -> Unit,
    onUpdateWinningResult: (List<Int>, List<Int>?) -> Unit,
    onUpdateSuperzahl: (Int?) -> Unit,
    onToggleWinningEurozahl: (Int) -> Unit,
    onClearDraw: () -> Unit,
    onSetGeneratorRowCount: (Int) -> Unit,
    onRollGenerator: () -> Unit,
    onTransferGeneratedToChecker: (String) -> Unit,
    isFetchingDraw: Boolean = false,
    latestDrawMeta: String? = null,
    onFetchLatestDraw: () -> Unit = {},
    savedTicketsState: UiState<List<SavedLottoTicket>> = UiState.Success(emptyList()),
    isLottoMutating: Boolean = false,
    onSaveNewTicket: (
        title: String,
        gameType: LottoGameType,
        rows: List<LottoTicketRow>,
        losnummer: String,
        superzahl: Int?,
        spiel77Enabled: Boolean,
        super6Enabled: Boolean,
        stakeEuros: Double,
        schedule: LottoDrawSchedule,
        weekLabel: String,
        durationWeeks: Int,
        onDone: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, onDone -> onDone() },
    onUpdateSavedTicket: (
        ticketId: String,
        title: String,
        gameType: LottoGameType,
        rows: List<LottoTicketRow>,
        losnummer: String,
        superzahl: Int?,
        spiel77Enabled: Boolean,
        super6Enabled: Boolean,
        stakeEuros: Double,
        schedule: LottoDrawSchedule,
        weekLabel: String,
        durationWeeks: Int,
        onDone: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, onDone -> onDone() },
    onSaveTicketEvaluation: (
        ticketId: String,
        gameType: LottoGameType,
        draw: LottoDrawResult,
        bestKlasse: Int?,
        onDone: () -> Unit
    ) -> Unit = { _, _, _, _, onDone -> onDone() },
    onSaveManualWin: (
        ticketId: String,
        ticketTitle: String,
        category: LottoWinCategory,
        drawDateIso: String,
        amountEuros: Double,
        gewinnklasse: Int?,
        note: String,
        replaceAutoForDraw: Boolean,
        onDone: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, _, onDone -> onDone() },
    onDeleteSavedTicket: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onNavigateBack)

    val context = LocalContext.current
    val listState = rememberLazyListState()
    var activeTab by rememberSaveable { mutableStateOf(LottoSubTab.CHECKER) }
    var pickerMode by remember { mutableStateOf<LottoPickerMode?>(null) }
    var showGameChoiceDialog by remember { mutableStateOf(false) }
    var savedEditorMode by remember { mutableStateOf<SavedTicketEditorMode?>(null) }
    var evaluatingTicket by remember { mutableStateOf<SavedLottoTicket?>(null) }
    var preloadedEvalDraw by remember { mutableStateOf<LottoDrawResult?>(null) }
    var preloadedEvalMeta by remember { mutableStateOf<String?>(null) }
    var manualWinTicket by remember { mutableStateOf<SavedLottoTicket?>(null) }
    var showRawOcrText by remember { mutableStateOf(false) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val cameraPermissionMsg = stringResource(R.string.lotto_camera_permission_msg)
    val cameraUnavailableMsg = stringResource(R.string.lotto_camera_unavailable_msg)
    val transferredMsg = stringResource(R.string.lotto_generator_transferred_msg)

    LaunchedEffect(pendingWinJump) {
        val jump = pendingWinJump ?: return@LaunchedEffect
        try {
            activeTab = LottoSubTab.MY_TICKETS
            preloadedEvalDraw = jump.drawResult
            preloadedEvalMeta = jump.drawDateLabel
            evaluatingTicket = jump.ticket
            val tickets = (savedTicketsState as? UiState.Success)?.data.orEmpty()
            val idx = tickets.indexOfFirst { it.id == jump.ticket.id }
            if (idx >= 0) {
                try {
                    listState.animateScrollToItem(idx + 4)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    // Ignore out-of-range scroll before LazyColumn recomposes
                }
            }
        } finally {
            onConsumeWinJump()
        }
    }

    LaunchedEffect(scannedImageUri) {
        previewBitmap = if (scannedImageUri != null) {
            try {
                LottoTicketScanner.loadPreviewBitmap(context, scannedImageUri)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Throwable) {
                null
            }
        } else {
            null
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onScanImageUri(context, uri)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { captured ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (captured && uri != null) {
            onScanImageUri(context, uri)
        }
    }

    val launchCameraCapture: () -> Unit = {
        val uri = createTempScanUri(context)
        if (uri != null) {
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            onEmitMessage(cameraUnavailableMsg)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            onEmitMessage(cameraPermissionMsg)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lotto_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.lotto_back_cd)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.lotto_screen_title),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.lotto_screen_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Mode Sub-Tab Switcher: Scanner vs Generator vs Meine Scheine
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LottoTabPill(
                            label = stringResource(R.string.lotto_tab_scanner_short),
                            selected = activeTab == LottoSubTab.CHECKER,
                            onClick = { activeTab = LottoSubTab.CHECKER },
                            testTag = "lotto_tab_scanner",
                            modifier = Modifier.weight(1f)
                        )
                        LottoTabPill(
                            label = stringResource(R.string.lotto_tab_generator),
                            selected = activeTab == LottoSubTab.GENERATOR,
                            onClick = { activeTab = LottoSubTab.GENERATOR },
                            testTag = "lotto_tab_generator",
                            modifier = Modifier.weight(1f)
                        )
                        LottoTabPill(
                            label = stringResource(R.string.lotto_tab_my_tickets),
                            selected = activeTab == LottoSubTab.MY_TICKETS,
                            onClick = { activeTab = LottoSubTab.MY_TICKETS },
                            showPulsingDot = hasWinAlert,
                            testTag = "lotto_tab_my_tickets",
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                }
            }

            // Game Switcher: LOTTO 6aus49 vs Eurojackpot (shown for Scanner & Generator)
            if (activeTab != LottoSubTab.MY_TICKETS) {
                item {
                    LottoGameTypeSwitcher(
                        selectedGameType = gameType,
                        onSelectGameType = { newType ->
                            pickerMode = null
                            onSelectGameType(newType)
                        }
                    )
                }
            }

            when (activeTab) {
                LottoSubTab.MY_TICKETS -> {
                    item {
                        LottoAnnualCounterCard(
                            balance = annualBalance,
                            selectedYear = selectedYear,
                            availableYears = availableYears,
                            onSelectYear = onSelectYear,
                            onDeleteWinEntry = onDeleteWinEntry
                        )
                    }
                    item {
                        LottoMyTicketsHeaderCard(
                            onNewTicketClick = { showGameChoiceDialog = true }
                        )
                    }
                    if (savedTicketsState is UiState.Success && savedTicketsState.data.isNotEmpty()) {
                        items(
                            items = savedTicketsState.data,
                            key = { it.id }
                        ) { ticket ->
                            SavedLottoTicketCard(
                                ticket = ticket,
                                isMutating = isLottoMutating,
                                onEvaluateDraw = {
                                    preloadedEvalDraw = null
                                    preloadedEvalMeta = null
                                    evaluatingTicket = ticket
                                },
                                onManualWin = { manualWinTicket = ticket },
                                onEditTicket = { savedEditorMode = SavedTicketEditorMode.Edit(ticket) },
                                onDeleteTicket = { onDeleteSavedTicket(ticket.id) }
                            )
                        }
                    } else {
                        item {
                            LottoMyTicketsStatusCard(
                                state = savedTicketsState,
                                onNewTicketClick = { showGameChoiceDialog = true }
                            )
                        }
                    }
                }

                LottoSubTab.GENERATOR -> {
                    item {
                        LottoGeneratorTabContent(
                            gameType = gameType,
                            rowCount = generatorRowCount,
                            generatedRows = generatedRows,
                            generatedLosnummer = generatedLosnummer,
                            onSelectRowCount = onSetGeneratorRowCount,
                            onRollNumbers = onRollGenerator,
                            onTransferToChecker = {
                                onTransferGeneratedToChecker(transferredMsg)
                                activeTab = LottoSubTab.CHECKER
                            }
                        )
                    }
                }

                LottoSubTab.CHECKER -> {
                // Card 1: Lottoschein erfassen (OCR Photo / Camera + Manual Input)
                item {
                    LottoTicketCaptureCard(
                        gameType = gameType,
                        ticketRows = ticketRows,
                        losnummer = losnummer,
                        spiel77Enabled = spiel77Enabled,
                        super6Enabled = super6Enabled,
                        isScanning = isScanning,
                        rawOcrText = rawOcrText,
                        showRawOcrText = showRawOcrText,
                        previewBitmap = previewBitmap,
                        onUploadPhoto = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onTakePhoto = {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                launchCameraCapture()
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        onToggleRawOcr = { showRawOcrText = !showRawOcrText },
                        onUpdateLosnummer = onUpdateLosnummer,
                        onToggleSpiel77 = onToggleSpiel77,
                        onToggleSuper6 = onToggleSuper6,
                        onAddRow = { pickerMode = LottoPickerMode.AddTicketRow },
                        onEditRow = { row -> pickerMode = LottoPickerMode.EditTicketRow(row) },
                        onDeleteRow = onDeleteTicketRow,
                        onClearTicket = onClearTicket
                    )
                }

                // Card 2: Offizielle Gewinnzahlen & Zusatzzahlen
                item {
                    LottoDrawCard(
                        gameType = gameType,
                        drawResult = drawResult,
                        isFetchingDraw = isFetchingDraw,
                        fetchedDrawMeta = latestDrawMeta,
                        onFetchLatestDraw = onFetchLatestDraw,
                        onPickWinningNumbers = { pickerMode = LottoPickerMode.EditWinningNumbers },
                        onSelectSuperzahl = onUpdateSuperzahl,
                        onToggleWinningEurozahl = onToggleWinningEurozahl,
                        onClearDraw = onClearDraw,
                        onUpdateAddonNumbers = onUpdateAddonDrawNumbers,
                        onUpdateDrawDate = onUpdateDrawDate
                    )
                }

                // Card 3: Auswertung & Treffer
                item {
                    LottoEvaluationCard(
                        gameType = gameType,
                        ticketRowsCount = ticketRows.size,
                        summary = evaluationSummary
                    )
                }
                }
            }

            item {
                Box(modifier = Modifier.height(72.dp))
            }
        }
    }

    when (val mode = pickerMode) {
        LottoPickerMode.AddTicketRow -> {
            LottoNumberPickerDialog(
                title = stringResource(
                    if (gameType == LottoGameType.EUROJACKPOT) {
                        R.string.lotto_picker_row_title_ej
                    } else {
                        R.string.lotto_picker_row_title_6aus49
                    }
                ),
                gameType = gameType,
                initialNumbers = emptyList(),
                initialEurozahlen = emptyList(),
                onDismiss = { pickerMode = null },
                onConfirm = { mainNumbers, eurozahlen ->
                    onAddTicketRow(mainNumbers, eurozahlen)
                    pickerMode = null
                }
            )
        }

        is LottoPickerMode.EditTicketRow -> {
            LottoNumberPickerDialog(
                title = stringResource(
                    if (gameType == LottoGameType.EUROJACKPOT) {
                        R.string.lotto_picker_row_title_ej
                    } else {
                        R.string.lotto_picker_row_title_6aus49
                    }
                ),
                gameType = gameType,
                initialNumbers = mode.row.numbers,
                initialEurozahlen = mode.row.eurozahlen,
                onDismiss = { pickerMode = null },
                onConfirm = { mainNumbers, eurozahlen ->
                    onUpdateTicketRow(mode.row.id, mainNumbers, eurozahlen)
                    pickerMode = null
                }
            )
        }

        LottoPickerMode.EditWinningNumbers -> {
            LottoNumberPickerDialog(
                title = stringResource(
                    if (gameType == LottoGameType.EUROJACKPOT) {
                        R.string.lotto_picker_draw_title_ej
                    } else {
                        R.string.lotto_picker_draw_title_6aus49
                    }
                ),
                gameType = gameType,
                initialNumbers = drawResult.winningNumbers,
                initialEurozahlen = drawResult.winningEurozahlen,
                onDismiss = { pickerMode = null },
                onConfirm = { mainNumbers, eurozahlen ->
                    onUpdateWinningResult(
                        mainNumbers,
                        if (gameType == LottoGameType.EUROJACKPOT) eurozahlen else null
                    )
                    pickerMode = null
                }
            )
        }

        null -> Unit
    }

    if (showGameChoiceDialog) {
        LottoGameChoiceDialog(
            onDismiss = { showGameChoiceDialog = false },
            onSelectGameType = { chosenGame ->
                showGameChoiceDialog = false
                savedEditorMode = SavedTicketEditorMode.Create(chosenGame)
            }
        )
    }

    when (val mode = savedEditorMode) {
        is SavedTicketEditorMode.Create -> {
            LottoTicketEditorDialog(
                gameType = mode.gameType,
                existingTicket = null,
                isMutating = isLottoMutating,
                onDismiss = { savedEditorMode = null },
                onSave = { title, type, rows, los, sz, s77, s6, stake, schedule, week, duration ->
                    onSaveNewTicket(title, type, rows, los, sz, s77, s6, stake, schedule, week, duration) {
                        savedEditorMode = null
                    }
                }
            )
        }

        is SavedTicketEditorMode.Edit -> {
            LottoTicketEditorDialog(
                gameType = mode.ticket.resolvedGameType(),
                existingTicket = mode.ticket,
                isMutating = isLottoMutating,
                onDismiss = { savedEditorMode = null },
                onSave = { title, type, rows, los, sz, s77, s6, stake, schedule, week, duration ->
                    onUpdateSavedTicket(mode.ticket.id, title, type, rows, los, sz, s77, s6, stake, schedule, week, duration) {
                        savedEditorMode = null
                    }
                }
            )
        }

        null -> Unit
    }

    val ticketToEvaluate = evaluatingTicket
    if (ticketToEvaluate != null) {
        LottoSavedTicketEvaluateDialog(
            ticket = ticketToEvaluate,
            isMutating = isLottoMutating,
            preloadedDrawResult = preloadedEvalDraw,
            preloadedDrawMeta = preloadedEvalMeta,
            onDismiss = {
                evaluatingTicket = null
                preloadedEvalDraw = null
                preloadedEvalMeta = null
            },
            onSaveEvaluation = { ticketId, type, draw, bestKlasse ->
                onSaveTicketEvaluation(ticketId, type, draw, bestKlasse) {
                    evaluatingTicket = null
                    preloadedEvalDraw = null
                    preloadedEvalMeta = null
                }
            }
        )
    }

    val ticketForManualWin = manualWinTicket
    if (ticketForManualWin != null) {
        LottoManualWinDialog(
            ticket = ticketForManualWin,
            selectedYear = selectedYear,
            isMutating = isLottoMutating,
            onDismiss = { manualWinTicket = null },
            onSaveManualWin = { ticketId, title, category, drawDateIso, amount, gk, note, replaceAuto ->
                onSaveManualWin(ticketId, title, category, drawDateIso, amount, gk, note, replaceAuto) {
                    manualWinTicket = null
                }
            }
        )
    }
}

@Composable
private fun LottoGameTypeSwitcher(
    selectedGameType: LottoGameType,
    onSelectGameType: (LottoGameType) -> Unit
) {
    val darkTheme = isSystemInDarkTheme()
    val ejContainer = if (darkTheme) LottoSuperzahlContainerDark else LottoSuperzahlContainerLight
    val ejAccent = if (darkTheme) LottoSuperzahlAccentDark else LottoSuperzahlAccentLight

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val is649 = selectedGameType == LottoGameType.LOTTO_6AUS49
        val active649Border = if (darkTheme) CobaltPrimaryDark else CobaltPrimary
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (is649) CobaltContainerDark else MaterialTheme.colorScheme.surface,
            tonalElevation = if (is649) 2.dp else 1.dp,
            border = BorderStroke(
                width = if (is649) 1.5.dp else 1.dp,
                color = if (is649) {
                    active649Border
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                }
            ),
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .clickable { onSelectGameType(LottoGameType.LOTTO_6AUS49) }
                .testTag("lotto_game_switch_6aus49")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.lotto_game_6aus49_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (is649) PureSurface else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.lotto_game_6aus49_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (is649) {
                        PureSurface.copy(alpha = 0.88f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        val isEj = selectedGameType == LottoGameType.EUROJACKPOT
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isEj) ejContainer else MaterialTheme.colorScheme.surface,
            tonalElevation = if (isEj) 2.dp else 1.dp,
            border = BorderStroke(
                width = if (isEj) 1.5.dp else 1.dp,
                color = if (isEj) {
                    ejAccent
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                }
            ),
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .clickable { onSelectGameType(LottoGameType.EUROJACKPOT) }
                .testTag("lotto_game_switch_eurojackpot")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.lotto_game_eurojackpot_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isEj) ejAccent else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.lotto_game_eurojackpot_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isEj) {
                        ejAccent.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LottoTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    showPulsingDot: Boolean = false
) {
    val darkTheme = isSystemInDarkTheme()
    val containerColor = if (selected) {
        LottoActiveTabRed
    } else if (darkTheme) {
        MidnightSurfaceVariant
    } else {
        SlateSurfaceVariant
    }
    val contentColor = if (selected) {
        PureSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val dotAlpha = if (showPulsingDot) {
        val transition = rememberInfiniteTransition(label = "win_dot_pulse")
        val animated by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 650),
                repeatMode = RepeatMode.Reverse
            ),
            label = "win_dot_alpha"
        )
        animated
    } else {
        0f
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        tonalElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            if (showPulsingDot) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            (if (selected) PureSurface else LottoActiveTabRed).copy(alpha = dotAlpha)
                        )
                        .testTag("${testTag}_win_dot")
                )
            }
        }
    }
}

@Composable
private fun LottoTicketCaptureCard(
    gameType: LottoGameType,
    ticketRows: List<LottoTicketRow>,
    losnummer: String,
    spiel77Enabled: Boolean,
    super6Enabled: Boolean,
    isScanning: Boolean,
    rawOcrText: String,
    showRawOcrText: Boolean,
    previewBitmap: Bitmap?,
    onUploadPhoto: () -> Unit,
    onTakePhoto: () -> Unit,
    onToggleRawOcr: () -> Unit,
    onUpdateLosnummer: (String) -> Unit,
    onToggleSpiel77: (Boolean) -> Unit,
    onToggleSuper6: (Boolean) -> Unit,
    onAddRow: () -> Unit,
    onEditRow: (LottoTicketRow) -> Unit,
    onDeleteRow: (String) -> Unit,
    onClearTicket: () -> Unit
) {
    val ticketSuperzahl = LottoEvaluator.extractSuperzahlFromLosnummer(losnummer)
    val darkTheme = isSystemInDarkTheme()
    val szContainer = if (darkTheme) LottoSuperzahlContainerDark else LottoSuperzahlContainerLight
    val szAccent = if (darkTheme) LottoSuperzahlAccentDark else LottoSuperzahlAccentLight

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.lotto_scan_card_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (ticketRows.isNotEmpty() || (gameType == LottoGameType.LOTTO_6AUS49 && losnummer.isNotBlank())) {
                    TextButton(
                        onClick = onClearTicket,
                        modifier = Modifier.testTag("lotto_clear_ticket_button")
                    ) {
                        Text(stringResource(R.string.lotto_clear_ticket))
                    }
                }
            }

            Text(
                text = stringResource(R.string.lotto_scan_card_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onUploadPhoto,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MidnightSurfaceVariant,
                        contentColor = PureSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("lotto_upload_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.lotto_upload_photo),
                        modifier = Modifier.padding(start = 8.dp),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                Button(
                    onClick = onTakePhoto,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CobaltContainerDark,
                        contentColor = PureSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("lotto_take_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoCamera,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.lotto_take_photo),
                        modifier = Modifier.padding(start = 8.dp),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            if (isScanning) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(
                        text = stringResource(R.string.lotto_scanning_in_progress),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.lotto_preview_cd),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            }

            if (rawOcrText.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleRawOcr)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.lotto_raw_ocr_toggle),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = if (showRawOcrText) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (showRawOcrText) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = rawOcrText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            if (gameType == LottoGameType.LOTTO_6AUS49) {
                OutlinedTextField(
                    value = losnummer,
                    onValueChange = { input ->
                        val filtered = input.filter { it.isDigit() }.take(LottoEvaluator.LOSNUMMER_MAX_LENGTH)
                        onUpdateLosnummer(filtered)
                    },
                    label = { Text(stringResource(R.string.lotto_losnummer_label)) },
                    placeholder = { Text(stringResource(R.string.lotto_losnummer_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lotto_losnummer_input")
                )

                if (ticketSuperzahl != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = szContainer
                    ) {
                        Text(
                            text = stringResource(R.string.lotto_ticket_superzahl_badge, ticketSuperzahl),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = szAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = spiel77Enabled,
                        onClick = { onToggleSpiel77(!spiel77Enabled) },
                        label = { Text(stringResource(R.string.lotto_addon_spiel77)) },
                        modifier = Modifier.testTag("lotto_scanner_spiel77_chip")
                    )
                    FilterChip(
                        selected = super6Enabled,
                        onClick = { onToggleSuper6(!super6Enabled) },
                        label = { Text(stringResource(R.string.lotto_addon_super6)) },
                        modifier = Modifier.testTag("lotto_scanner_super6_chip")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.lotto_rows_header, ticketRows.size),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(
                    onClick = onAddRow,
                    enabled = ticketRows.size < LottoEvaluator.MAX_ROWS,
                    modifier = Modifier.testTag("lotto_add_row_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.lotto_add_row),
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }

            if (ticketRows.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.lotto_empty_rows_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                ticketRows.forEachIndexed { index, row ->
                    LottoTicketRowItem(
                        index = index + 1,
                        gameType = gameType,
                        row = row,
                        onEdit = { onEditRow(row) },
                        onDelete = { onDeleteRow(row.id) }
                    )
                }
            }

            if (ticketRows.size < LottoEvaluator.MAX_ROWS) {
                Button(
                    onClick = onAddRow,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MidnightSurfaceVariant,
                        contentColor = PureSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("lotto_add_row_manual_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridOn,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.lotto_add_row_manual_btn),
                        modifier = Modifier.padding(start = 8.dp),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun createTempScanUri(context: Context): Uri? {
    return try {
        val dir = File(context.cacheDir, "lotto_scans").apply { mkdirs() }
        val file = File.createTempFile("lotto_scan_", ".jpg", dir)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    } catch (_: Exception) {
        null
    }
}
