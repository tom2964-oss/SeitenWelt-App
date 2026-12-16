package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Switch
import com.example.R
import com.example.data.model.LottoDateUtils
import com.example.data.model.LottoDrawResult
import com.example.data.model.LottoDrawSchedule
import com.example.data.model.LottoEvaluator
import com.example.data.model.LottoGameType
import com.example.data.model.LottoTicketRow
import com.example.data.model.LottoWinCategory
import com.example.data.model.SavedLottoTicket
import com.example.data.repository.LottoDrawRepository
import com.example.ui.theme.CobaltContainerDark
import com.example.ui.theme.LottoSuperzahlAccentDark
import com.example.ui.theme.LottoSuperzahlAccentLight
import com.example.ui.theme.LottoSuperzahlContainerDark
import com.example.ui.theme.LottoSuperzahlContainerLight
import com.example.ui.theme.PureSurface
import kotlinx.coroutines.launch

@Composable
fun LottoGameChoiceDialog(
    onDismiss: () -> Unit,
    onSelectGameType: (LottoGameType) -> Unit
) {
    val darkTheme = isSystemInDarkTheme()
    val ejContainer = if (darkTheme) LottoSuperzahlContainerDark else LottoSuperzahlContainerLight
    val ejAccent = if (darkTheme) LottoSuperzahlAccentDark else LottoSuperzahlAccentLight

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 420.dp)
                .testTag("lotto_game_choice_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.lotto_game_choice_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.lotto_picker_cancel)
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.lotto_game_choice_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelectGameType(LottoGameType.LOTTO_6AUS49) }
                        .testTag("lotto_choice_6aus49")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.lotto_game_6aus49_label),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${stringResource(R.string.lotto_game_6aus49_hint)} • ${LottoDrawSchedule.MI_SA.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ejContainer,
                    border = BorderStroke(1.5.dp, ejAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelectGameType(LottoGameType.EUROJACKPOT) }
                        .testTag("lotto_choice_eurojackpot")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.lotto_game_eurojackpot_label),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ejAccent
                        )
                        Text(
                            text = "${stringResource(R.string.lotto_game_eurojackpot_hint)} • ${LottoDrawSchedule.DI_FR.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ejAccent.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }
    }
}

private sealed interface TicketEditorRowPicker {
    data object Add : TicketEditorRowPicker
    data class Edit(val row: LottoTicketRow) : TicketEditorRowPicker
}

@Composable
fun LottoTicketEditorDialog(
    gameType: LottoGameType,
    existingTicket: SavedLottoTicket?,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onSave: (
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
        durationWeeks: Int
    ) -> Unit
) {
    val darkTheme = isSystemInDarkTheme()
    val szContainer = if (darkTheme) LottoSuperzahlContainerDark else LottoSuperzahlContainerLight
    val szAccent = if (darkTheme) LottoSuperzahlAccentDark else LottoSuperzahlAccentLight

    val defaultTitle = if (gameType == LottoGameType.EUROJACKPOT) {
        stringResource(R.string.lotto_game_eurojackpot_label)
    } else {
        stringResource(R.string.lotto_game_6aus49_label)
    }

    var title by remember(existingTicket?.id, gameType) {
        mutableStateOf(existingTicket?.title ?: "")
    }
    var schedule by remember(existingTicket?.id, gameType) {
        mutableStateOf(
            existingTicket?.resolvedSchedule()?.takeIf { it.gameType == gameType }
                ?: LottoDrawSchedule.defaultFor(gameType)
        )
    }
    var weekLabel by remember(existingTicket?.id, gameType) {
        mutableStateOf(
            existingTicket?.weekLabel?.ifBlank { LottoEvaluator.currentWeekDefaultLabel() }
                ?: LottoEvaluator.currentWeekDefaultLabel()
        )
    }
    var durationWeeks by remember(existingTicket?.id, gameType) {
        mutableIntStateOf((existingTicket?.durationWeeks ?: 1).coerceIn(1, 52))
    }
    var losnummer by remember(existingTicket?.id, gameType) {
        mutableStateOf(existingTicket?.losnummer ?: "")
    }
    var superzahl by remember(existingTicket?.id, gameType) {
        mutableStateOf(existingTicket?.effectiveSuperzahl())
    }
    var spiel77Enabled by remember(existingTicket?.id, gameType) {
        mutableStateOf(existingTicket?.spiel77Enabled ?: false)
    }
    var super6Enabled by remember(existingTicket?.id, gameType) {
        mutableStateOf(existingTicket?.super6Enabled ?: false)
    }
    var stakeInput by remember(existingTicket?.id, gameType) {
        mutableStateOf(
            existingTicket?.stakeEuros?.takeIf { it > 0.0 }?.let {
                String.format(java.util.Locale.GERMANY, "%.2f", it)
            } ?: ""
        )
    }
    var rows by remember(existingTicket?.id, gameType) {
        mutableStateOf(existingTicket?.toTicketRows().orEmpty())
    }
    var rowPicker by remember { mutableStateOf<TicketEditorRowPicker?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 460.dp)
                .testTag("lotto_ticket_editor_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (existingTicket == null) {
                            stringResource(R.string.lotto_ticket_editor_create_title, defaultTitle)
                        } else {
                            stringResource(R.string.lotto_ticket_editor_edit_title, defaultTitle)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.lotto_picker_cancel)
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text(stringResource(R.string.lotto_ticket_name_label)) },
                    placeholder = { Text(stringResource(R.string.lotto_ticket_name_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lotto_ticket_title_input")
                )

                Text(
                    text = stringResource(R.string.lotto_ticket_schedule_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LottoDrawSchedule.optionsFor(gameType).forEach { option ->
                        FilterChip(
                            selected = schedule == option,
                            onClick = { schedule = option },
                            label = { Text(option.label) },
                            modifier = Modifier.testTag("lotto_schedule_${option.name}")
                        )
                    }
                }

                OutlinedTextField(
                    value = weekLabel,
                    onValueChange = { weekLabel = it.take(60) },
                    label = { Text(stringResource(R.string.lotto_ticket_week_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lotto_ticket_week_input")
                )

                Text(
                    text = stringResource(R.string.lotto_ticket_duration_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                val durationOptions = listOf(
                    1 to R.string.lotto_ticket_duration_1w,
                    2 to R.string.lotto_ticket_duration_2w,
                    4 to R.string.lotto_ticket_duration_4w,
                    8 to R.string.lotto_ticket_duration_8w
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    durationOptions.forEach { (weeks, labelRes) ->
                        FilterChip(
                            selected = durationWeeks == weeks,
                            onClick = { durationWeeks = weeks },
                            label = { Text(stringResource(labelRes)) },
                            modifier = Modifier.testTag("lotto_duration_${weeks}w")
                        )
                    }
                }

                if (gameType == LottoGameType.LOTTO_6AUS49) {
                    OutlinedTextField(
                        value = losnummer,
                        onValueChange = { input ->
                            val filtered = input.filter { it.isDigit() }
                                .take(LottoEvaluator.LOSNUMMER_MAX_LENGTH)
                            losnummer = filtered
                            LottoEvaluator.extractSuperzahlFromLosnummer(filtered)?.let {
                                superzahl = it
                            }
                        },
                        label = { Text(stringResource(R.string.lotto_losnummer_label)) },
                        placeholder = { Text(stringResource(R.string.lotto_losnummer_hint)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lotto_ticket_losnummer_input")
                    )

                    Text(
                        text = stringResource(R.string.lotto_ticket_superzahl_pick),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (sz in LottoEvaluator.SUPERZAHL_MIN..LottoEvaluator.SUPERZAHL_MAX) {
                            val selected = superzahl == sz
                            Surface(
                                shape = CircleShape,
                                color = if (selected) {
                                    szContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                },
                                border = if (selected) BorderStroke(1.5.dp, szAccent) else null,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable { superzahl = if (selected) null else sz }
                                    .testTag("lotto_ticket_sz_$sz")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = sz.toString(),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) szAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = spiel77Enabled,
                            onClick = { spiel77Enabled = !spiel77Enabled },
                            label = { Text(stringResource(R.string.lotto_addon_spiel77)) },
                            modifier = Modifier.testTag("lotto_ticket_spiel77_chip")
                        )
                        FilterChip(
                            selected = super6Enabled,
                            onClick = { super6Enabled = !super6Enabled },
                            label = { Text(stringResource(R.string.lotto_addon_super6)) },
                            modifier = Modifier.testTag("lotto_ticket_super6_chip")
                        )
                    }
                }

                OutlinedTextField(
                    value = stakeInput,
                    onValueChange = { stakeInput = it.take(12) },
                    label = { Text(stringResource(R.string.lotto_ticket_stake_label)) },
                    placeholder = { Text("z. B. 12,40") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lotto_ticket_stake_input")
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.lotto_rows_header, rows.size),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = {
                                if (rows.size < LottoEvaluator.MAX_ROWS) {
                                    rows = rows + LottoEvaluator.generateRow(gameType)
                                }
                            },
                            enabled = rows.size < LottoEvaluator.MAX_ROWS,
                            modifier = Modifier.testTag("lotto_ticket_random_row_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Casino,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.lotto_ticket_quick_random),
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                        TextButton(
                            onClick = { rowPicker = TicketEditorRowPicker.Add },
                            enabled = rows.size < LottoEvaluator.MAX_ROWS,
                            modifier = Modifier.testTag("lotto_ticket_add_row_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.lotto_add_row),
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                    }
                }

                if (rows.isEmpty()) {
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
                    rows.forEachIndexed { idx, row ->
                        LottoTicketRowItem(
                            index = idx + 1,
                            gameType = gameType,
                            row = row,
                            onEdit = { rowPicker = TicketEditorRowPicker.Edit(row) },
                            onDelete = { rows = rows.filterNot { it.id == row.id } }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isMutating,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(stringResource(R.string.lotto_picker_cancel))
                    }
                    Button(
                        onClick = {
                            val parsedStake = stakeInput.trim().replace(',', '.').toDoubleOrNull() ?: 0.0
                            onSave(
                                title,
                                gameType,
                                rows,
                                losnummer,
                                superzahl,
                                gameType == LottoGameType.LOTTO_6AUS49 && spiel77Enabled,
                                gameType == LottoGameType.LOTTO_6AUS49 && super6Enabled,
                                parsedStake.coerceAtLeast(0.0),
                                schedule,
                                weekLabel,
                                durationWeeks
                            )
                        },
                        enabled = rows.isNotEmpty() && !isMutating,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CobaltContainerDark,
                            contentColor = PureSurface
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lotto_ticket_save_button")
                    ) {
                        Text(stringResource(R.string.lotto_ticket_save_button))
                    }
                }
            }
        }
    }

    when (val picker = rowPicker) {
        TicketEditorRowPicker.Add -> {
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
                onDismiss = { rowPicker = null },
                onConfirm = { mainNumbers, eurozahlen ->
                    if (rows.size < LottoEvaluator.MAX_ROWS) {
                        rows = rows + LottoTicketRow(numbers = mainNumbers, eurozahlen = eurozahlen)
                    }
                    rowPicker = null
                }
            )
        }

        is TicketEditorRowPicker.Edit -> {
            LottoNumberPickerDialog(
                title = stringResource(
                    if (gameType == LottoGameType.EUROJACKPOT) {
                        R.string.lotto_picker_row_title_ej
                    } else {
                        R.string.lotto_picker_row_title_6aus49
                    }
                ),
                gameType = gameType,
                initialNumbers = picker.row.numbers,
                initialEurozahlen = picker.row.eurozahlen,
                onDismiss = { rowPicker = null },
                onConfirm = { mainNumbers, eurozahlen ->
                    rows = rows.map { existing ->
                        if (existing.id == picker.row.id) {
                            existing.copy(numbers = mainNumbers, eurozahlen = eurozahlen)
                        } else {
                            existing
                        }
                    }
                    rowPicker = null
                }
            )
        }

        null -> Unit
    }
}

@Composable
fun LottoSavedTicketEvaluateDialog(
    ticket: SavedLottoTicket,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onSaveEvaluation: (
        ticketId: String,
        gameType: LottoGameType,
        draw: LottoDrawResult,
        bestKlasse: Int?
    ) -> Unit,
    preloadedDrawResult: LottoDrawResult? = null,
    preloadedDrawMeta: String? = null
) {
    val gameType = ticket.resolvedGameType()
    val schedule = ticket.resolvedSchedule()
    val ticketRows = remember(ticket) { ticket.toTicketRows() }
    val explicitSuperzahl = remember(ticket) { ticket.effectiveSuperzahl() }
    val drawRepository = remember { LottoDrawRepository() }
    val coroutineScope = rememberCoroutineScope()
    val errorFallbackMsg = stringResource(R.string.lotto_draw_fetch_error_msg)

    var drawResult by remember(ticket.id, preloadedDrawResult) {
        mutableStateOf(preloadedDrawResult ?: ticket.toLastDrawResult())
    }
    var showDrawNumberPicker by remember { mutableStateOf(false) }
    var isFetchingDraw by remember(ticket.id) { mutableStateOf(false) }
    var fetchedDrawMeta by remember(ticket.id, preloadedDrawMeta) {
        mutableStateOf(preloadedDrawMeta)
    }
    var fetchErrorMessage by remember(ticket.id) { mutableStateOf<String?>(null) }

    val summary = remember(
        ticketRows,
        ticket.losnummer,
        explicitSuperzahl,
        drawResult,
        gameType,
        ticket.spiel77Enabled,
        ticket.super6Enabled
    ) {
        LottoEvaluator.evaluate(
            rows = ticketRows,
            losnummer = ticket.losnummer,
            draw = drawResult,
            gameType = gameType,
            explicitTicketSuperzahl = explicitSuperzahl,
            spiel77Enabled = ticket.spiel77Enabled,
            super6Enabled = ticket.super6Enabled
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 520.dp)
                .testTag("lotto_eval_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.lotto_eval_dialog_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${ticket.title} • ${schedule.label} • ${ticket.weekLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.lotto_picker_cancel)
                        )
                    }
                }

                LottoDrawCard(
                    gameType = gameType,
                    drawResult = drawResult,
                    isFetchingDraw = isFetchingDraw,
                    fetchedDrawMeta = fetchedDrawMeta,
                    onFetchLatestDraw = {
                        if (!isFetchingDraw) {
                            coroutineScope.launch {
                                isFetchingDraw = true
                                fetchErrorMessage = null
                                try {
                                    val result = drawRepository.fetchLatestDraw(gameType)
                                    result.onSuccess { fetched ->
                                        drawResult = fetched.drawResult
                                        fetchedDrawMeta = fetched.formattedSummaryLabel()
                                    }.onFailure {
                                        fetchErrorMessage = errorFallbackMsg
                                    }
                                } catch (e: kotlinx.coroutines.CancellationException) {
                                    throw e
                                } catch (_: Throwable) {
                                    fetchErrorMessage = errorFallbackMsg
                                } finally {
                                    isFetchingDraw = false
                                }
                            }
                        }
                    },
                    onPickWinningNumbers = { showDrawNumberPicker = true },
                    onSelectSuperzahl = { sz ->
                        fetchedDrawMeta = null
                        drawResult = drawResult.copy(superzahl = sz)
                    },
                    onToggleWinningEurozahl = { ez ->
                        val updated = if (ez in drawResult.winningEurozahlen) {
                            drawResult.winningEurozahlen - ez
                        } else if (drawResult.winningEurozahlen.size < gameType.euroCount) {
                            (drawResult.winningEurozahlen + ez).sorted()
                        } else {
                            drawResult.winningEurozahlen
                        }
                        fetchedDrawMeta = null
                        drawResult = drawResult.copy(winningEurozahlen = updated)
                    },
                    onClearDraw = {
                        fetchedDrawMeta = null
                        fetchErrorMessage = null
                        drawResult = LottoDrawResult()
                    },
                    onUpdateAddonNumbers = { s77, s6 ->
                        drawResult = drawResult.copy(
                            spiel77Number = s77 ?: drawResult.spiel77Number,
                            super6Number = s6 ?: drawResult.super6Number
                        )
                    },
                    onUpdateDrawDate = { raw ->
                        val iso = LottoDateUtils.parseGermanOrIsoToIso(raw)
                        drawResult = drawResult.copy(
                            drawDateDisplay = raw,
                            drawDateIso = iso
                        )
                    }
                )

                if (!fetchErrorMessage.isNullOrBlank()) {
                    Text(
                        text = fetchErrorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium
                    )
                }

                LottoEvaluationCard(
                    gameType = gameType,
                    ticketRowsCount = ticketRows.size,
                    summary = summary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isMutating,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(stringResource(R.string.lotto_picker_cancel))
                    }
                    Button(
                        onClick = {
                            onSaveEvaluation(
                                ticket.id,
                                gameType,
                                drawResult,
                                summary.bestRowEvaluation?.gewinnklasse
                            )
                        },
                        enabled = summary.isDrawComplete && !isMutating,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CobaltContainerDark,
                            contentColor = PureSurface
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lotto_eval_dialog_save_btn")
                    ) {
                        Text(stringResource(R.string.lotto_eval_dialog_save_btn))
                    }
                }
            }
        }
    }

    if (showDrawNumberPicker) {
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
            onDismiss = { showDrawNumberPicker = false },
            onConfirm = { mainNumbers, eurozahlen ->
                fetchedDrawMeta = null
                drawResult = drawResult.copy(
                    winningNumbers = mainNumbers,
                    winningEurozahlen = if (gameType == LottoGameType.EUROJACKPOT) {
                        eurozahlen
                    } else {
                        drawResult.winningEurozahlen
                    }
                )
                showDrawNumberPicker = false
            }
        )
    }
}

@Composable
fun LottoManualWinDialog(
    ticket: SavedLottoTicket,
    selectedYear: Int,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onSaveManualWin: (
        ticketId: String,
        ticketTitle: String,
        category: LottoWinCategory,
        drawDateIso: String,
        amountEuros: Double,
        gewinnklasse: Int?,
        note: String,
        replaceAutoForDraw: Boolean
    ) -> Unit
) {
    val gameType = ticket.resolvedGameType()
    val categoryOptions = remember(gameType) {
        if (gameType == LottoGameType.EUROJACKPOT) {
            listOf(LottoWinCategory.EUROJACKPOT)
        } else {
            listOf(LottoWinCategory.LOTTO_6AUS49, LottoWinCategory.SPIEL_77, LottoWinCategory.SUPER_6)
        }
    }
    var selectedCategory by remember(ticket.id) {
        mutableStateOf(categoryOptions.first())
    }
    val initialDateDisplay = remember(ticket.id, selectedYear) {
        if (ticket.lastDrawDate.isNotBlank()) {
            LottoDateUtils.isoToGermanDisplay(ticket.lastDrawDate)
        } else {
            val today = LottoDateUtils.todayIso()
            val todayDisplay = LottoDateUtils.isoToGermanDisplay(today)
            if (LottoDateUtils.extractYear(today) == selectedYear) {
                todayDisplay
            } else {
                "01.01.$selectedYear"
            }
        }
    }
    var dateInput by remember(ticket.id, selectedYear) { mutableStateOf(initialDateDisplay) }
    var amountInput by remember(ticket.id) { mutableStateOf("") }
    var klasseInput by remember(ticket.id) { mutableStateOf("") }
    var noteInput by remember(ticket.id) { mutableStateOf("") }
    var replaceAutoForDraw by remember(ticket.id) { mutableStateOf(true) }
    var validationError by remember { mutableStateOf<String?>(null) }
    val invalidAmountMsg = stringResource(R.string.lotto_manual_win_invalid_amount)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 460.dp)
                .testTag("lotto_manual_win_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.lotto_manual_win_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = ticket.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.lotto_picker_cancel)
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.lotto_manual_win_category),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categoryOptions.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.displayName) },
                            modifier = Modifier.testTag("lotto_manual_win_cat_${cat.name}")
                        )
                    }
                }

                OutlinedTextField(
                    value = dateInput,
                    onValueChange = { dateInput = it.take(20) },
                    label = { Text(stringResource(R.string.lotto_manual_win_date)) },
                    placeholder = { Text("14.12.$selectedYear") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lotto_manual_win_date_input")
                )

                OutlinedTextField(
                    value = amountInput,
                    onValueChange = {
                        amountInput = it.take(14)
                        validationError = null
                    },
                    label = { Text(stringResource(R.string.lotto_manual_win_amount)) },
                    placeholder = { Text("z. B. 22,50") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lotto_manual_win_amount_input")
                )

                OutlinedTextField(
                    value = klasseInput,
                    onValueChange = { input ->
                        klasseInput = input.filter { it.isDigit() }.take(2)
                    },
                    label = { Text(stringResource(R.string.lotto_manual_win_klasse)) },
                    placeholder = { Text("z. B. 7") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lotto_manual_win_klasse_input")
                )

                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it.take(160) },
                    label = { Text(stringResource(R.string.lotto_manual_win_note)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lotto_manual_win_note_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.lotto_manual_win_replace_auto),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )
                    Switch(
                        checked = replaceAutoForDraw,
                        onCheckedChange = { replaceAutoForDraw = it }
                    )
                }

                if (!validationError.isNullOrBlank()) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isMutating,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(stringResource(R.string.lotto_picker_cancel))
                    }
                    Button(
                        onClick = {
                            val parsedAmount = amountInput.trim().replace(',', '.').toDoubleOrNull()
                            if (parsedAmount == null || parsedAmount < 0.0) {
                                validationError = invalidAmountMsg
                                return@Button
                            }
                            val isoDate = LottoDateUtils.parseGermanOrIsoToIso(dateInput)
                                .ifBlank { LottoDateUtils.todayIso() }
                            val gk = klasseInput.toIntOrNull()?.takeIf { it in 1..12 }
                            onSaveManualWin(
                                ticket.id,
                                ticket.title,
                                selectedCategory,
                                isoDate,
                                parsedAmount,
                                gk,
                                noteInput,
                                replaceAutoForDraw
                            )
                        },
                        enabled = !isMutating,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CobaltContainerDark,
                            contentColor = PureSurface
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lotto_manual_win_save_button")
                    ) {
                        Text(stringResource(R.string.lotto_manual_win_save))
                    }
                }
            }
        }
    }
}
