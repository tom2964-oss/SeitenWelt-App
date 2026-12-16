package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LottoEvaluator
import com.example.data.model.LottoGameType
import com.example.data.model.SavedLottoTicket
import com.example.ui.state.UiState
import com.example.ui.theme.CobaltContainerDark
import com.example.ui.theme.LottoHitAccentDark
import com.example.ui.theme.LottoHitAccentLight
import com.example.ui.theme.LottoHitContainerDark
import com.example.ui.theme.LottoHitContainerLight
import com.example.ui.theme.LottoSuperzahlAccentDark
import com.example.ui.theme.LottoSuperzahlAccentLight
import com.example.ui.theme.LottoSuperzahlContainerDark
import com.example.ui.theme.LottoSuperzahlContainerLight
import com.example.ui.theme.PureSurface

@Composable
fun LottoMyTicketsHeaderCard(
    onNewTicketClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.lotto_my_tickets_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.lotto_my_tickets_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = onNewTicketClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CobaltContainerDark,
                    contentColor = PureSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("lotto_my_tickets_new_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.lotto_my_tickets_new_button),
                    modifier = Modifier.padding(start = 6.dp),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun LottoMyTicketsStatusCard(
    state: UiState<List<SavedLottoTicket>>,
    onNewTicketClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (state) {
        UiState.Loading -> {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }

        is UiState.Error -> {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = modifier.fillMaxWidth()
            ) {
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        is UiState.Success -> {
            if (state.data.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = modifier
                        .fillMaxWidth()
                        .testTag("lotto_my_tickets_empty_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ConfirmationNumber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = stringResource(R.string.lotto_my_tickets_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.lotto_my_tickets_empty_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        FilledTonalButton(
                            onClick = onNewTicketClick,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(stringResource(R.string.lotto_my_tickets_new_button))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SavedLottoTicketCard(
    ticket: SavedLottoTicket,
    isMutating: Boolean,
    onEvaluateDraw: () -> Unit,
    onManualWin: () -> Unit,
    onEditTicket: () -> Unit,
    onDeleteTicket: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gameType = ticket.resolvedGameType()
    val schedule = ticket.resolvedSchedule()
    val ticketRows = remember(ticket) { ticket.toTicketRows() }
    val ticketSuperzahl = remember(ticket) { ticket.effectiveSuperzahl() }
    val lastSummary = remember(ticket) {
        if (ticket.lastDrawNumbers.isNotEmpty()) {
            LottoEvaluator.evaluate(
                rows = ticketRows,
                losnummer = ticket.losnummer,
                draw = ticket.toLastDrawResult(),
                gameType = gameType,
                explicitTicketSuperzahl = ticketSuperzahl,
                spiel77Enabled = ticket.spiel77Enabled,
                super6Enabled = ticket.super6Enabled
            )
        } else {
            null
        }
    }

    val darkTheme = isSystemInDarkTheme()
    val ejContainer = if (darkTheme) LottoSuperzahlContainerDark else LottoSuperzahlContainerLight
    val ejAccent = if (darkTheme) LottoSuperzahlAccentDark else LottoSuperzahlAccentLight
    val hitContainer = if (darkTheme) LottoHitContainerDark else LottoHitContainerLight
    val hitAccent = if (darkTheme) LottoHitAccentDark else LottoHitAccentLight

    val badgeContainer = if (gameType == LottoGameType.EUROJACKPOT) {
        ejContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val badgeContent = if (gameType == LottoGameType.EUROJACKPOT) {
        ejAccent
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("lotto_saved_ticket_card_${ticket.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top badges + actions row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = badgeContainer
                    ) {
                        Text(
                            text = stringResource(
                                if (gameType == LottoGameType.EUROJACKPOT) {
                                    R.string.lotto_game_eurojackpot_label
                                } else {
                                    R.string.lotto_game_6aus49_label
                                }
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeContent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = stringResource(R.string.lotto_ticket_duration_badge, ticket.durationWeeks),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEditTicket,
                        enabled = !isMutating,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lotto_edit_ticket_${ticket.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.lotto_ticket_edit_cd),
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDeleteTicket,
                        enabled = !isMutating,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lotto_delete_ticket_${ticket.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.lotto_ticket_delete_cd),
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Ticket title & schedule metadata
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = ticket.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${schedule.label} • ${ticket.weekLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (gameType == LottoGameType.LOTTO_6AUS49 &&
                (ticketSuperzahl != null || ticket.losnummer.isNotBlank() || ticket.spiel77Enabled || ticket.super6Enabled)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (ticketSuperzahl != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ejContainer
                        ) {
                            Text(
                                text = stringResource(R.string.lotto_generator_superzahl_chip, ticketSuperzahl),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ejAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (ticket.spiel77Enabled) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = stringResource(R.string.lotto_addon_spiel77),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (ticket.super6Enabled) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = stringResource(R.string.lotto_addon_super6),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (ticket.losnummer.isNotBlank()) {
                        Text(
                            text = stringResource(R.string.lotto_generator_losnummer, ticket.losnummer),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = stringResource(
                    R.string.lotto_ticket_stake_badge,
                    LottoEvaluator.formatEuroAmount(ticket.resolvedStakeEuros())
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Saved rows (highlighted with hits if draw already evaluated)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ticketRows.forEachIndexed { idx, row ->
                    val rowEval = lastSummary?.evaluations?.getOrNull(idx)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${idx + 1}.",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 2.dp)
                        )
                        row.numbers.forEach { num ->
                            val isHit = rowEval != null && num in rowEval.matchedNumbers
                            LottoNumberBall(
                                text = num.toString(),
                                tone = if (isHit) LottoBallTone.HIT else LottoBallTone.NEUTRAL
                            )
                        }
                        if (gameType == LottoGameType.EUROJACKPOT) {
                            Text(
                                text = "+",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            )
                            row.eurozahlen.forEach { ez ->
                                val isEzHit = rowEval != null && ez in rowEval.matchedEurozahlen
                                LottoNumberBall(
                                    text = ez.toString(),
                                    tone = if (isEzHit) LottoBallTone.SUPERZAHL else LottoBallTone.MUTED
                                )
                            }
                        }
                    }
                }
            }

            if (lastSummary != null && lastSummary.isDrawComplete) {
                val hasWin = lastSummary.hasAnyWin
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (hasWin) hitContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (hasWin) Icons.Rounded.EmojiEvents else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (hasWin) hitAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        val bestKlasse = lastSummary.bestRowEvaluation?.gewinnklasse
                        val statusText = if (hasWin) {
                            val totalStr = LottoEvaluator.formatEuroAmount(lastSummary.totalEstimatedWinEuros)
                            if (bestKlasse != null) {
                                "${stringResource(R.string.lotto_ticket_last_eval_win, bestKlasse)} • $totalStr"
                            } else {
                                "Zusatzlotterie-Treffer • $totalStr"
                            }
                        } else {
                            stringResource(R.string.lotto_ticket_last_eval_nowin)
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasWin) hitAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onEvaluateDraw,
                    enabled = !isMutating,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CobaltContainerDark,
                        contentColor = PureSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("lotto_evaluate_ticket_${ticket.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.lotto_ticket_evaluate_button),
                        modifier = Modifier.padding(start = 6.dp),
                        fontWeight = FontWeight.SemiBold
                    )
                }

                FilledTonalButton(
                    onClick = onManualWin,
                    enabled = !isMutating,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("lotto_manual_win_ticket_${ticket.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Payments,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.lotto_ticket_manual_win_btn),
                        modifier = Modifier.padding(start = 6.dp),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
