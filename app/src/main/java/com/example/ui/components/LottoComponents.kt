package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.KeyboardType
import com.example.R
import com.example.data.model.AddonLotteryEvaluation
import com.example.data.model.LottoDateUtils
import com.example.data.model.LottoDrawResult
import com.example.data.model.LottoEvaluationSummary
import com.example.data.model.LottoEvaluator
import com.example.data.model.LottoGameType
import com.example.data.model.LottoRowEvaluation
import com.example.data.model.LottoTicketRow
import com.example.data.model.LottoWinCategory
import com.example.ui.theme.CobaltContainerDark
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CobaltPrimaryDark
import com.example.ui.theme.CrispOutline
import com.example.ui.theme.InkOnBackground
import com.example.ui.theme.LottoHitAccentDark
import com.example.ui.theme.LottoHitAccentLight
import com.example.ui.theme.LottoHitContainerDark
import com.example.ui.theme.LottoHitContainerLight
import com.example.ui.theme.LottoSuperzahlAccentDark
import com.example.ui.theme.LottoSuperzahlAccentLight
import com.example.ui.theme.LottoSuperzahlContainerDark
import com.example.ui.theme.LottoSuperzahlContainerLight
import com.example.ui.theme.MidnightSurfaceVariant
import com.example.ui.theme.OnCobaltContainer
import com.example.ui.theme.PureSurface
import com.example.ui.theme.SlateSurfaceVariant
import com.example.ui.theme.SnowOnBackground

enum class LottoBallTone {
    NEUTRAL,
    PRIMARY,
    HIT,
    SUPERZAHL,
    MUTED
}

@Composable
fun LottoNumberBall(
    text: String,
    tone: LottoBallTone,
    modifier: Modifier = Modifier
) {
    val darkTheme = isSystemInDarkTheme()
    val containerColor = when (tone) {
        LottoBallTone.NEUTRAL -> PureSurface
        LottoBallTone.PRIMARY -> PureSurface
        LottoBallTone.HIT -> if (darkTheme) LottoHitContainerDark else LottoHitContainerLight
        LottoBallTone.SUPERZAHL -> if (darkTheme) LottoSuperzahlContainerDark else LottoSuperzahlContainerLight
        LottoBallTone.MUTED -> if (darkTheme) MidnightSurfaceVariant else SlateSurfaceVariant
    }
    val contentColor = when (tone) {
        LottoBallTone.NEUTRAL -> InkOnBackground
        LottoBallTone.PRIMARY -> OnCobaltContainer
        LottoBallTone.HIT -> if (darkTheme) LottoHitAccentDark else LottoHitAccentLight
        LottoBallTone.SUPERZAHL -> if (darkTheme) LottoSuperzahlAccentDark else LottoSuperzahlAccentLight
        LottoBallTone.MUTED -> if (darkTheme) {
            SnowOnBackground.copy(alpha = 0.82f)
        } else {
            InkOnBackground.copy(alpha = 0.72f)
        }
    }
    val border = when (tone) {
        LottoBallTone.PRIMARY -> BorderStroke(1.5.dp, CobaltPrimary.copy(alpha = 0.75f))
        LottoBallTone.NEUTRAL -> BorderStroke(1.dp, CrispOutline)
        LottoBallTone.HIT, LottoBallTone.SUPERZAHL -> BorderStroke(1.5.dp, contentColor.copy(alpha = 0.75f))
        LottoBallTone.MUTED -> null
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = border,
        modifier = modifier
            .height(36.dp)
            .widthIn(min = 36.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = if (text.length > 2) 10.dp else 0.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (tone == LottoBallTone.HIT || tone == LottoBallTone.SUPERZAHL || tone == LottoBallTone.PRIMARY) {
                    FontWeight.Bold
                } else {
                    FontWeight.SemiBold
                },
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun LottoTicketRowItem(
    index: Int,
    gameType: LottoGameType,
    row: LottoTicketRow,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onEdit)
            .testTag("lotto_ticket_row_$index")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.lotto_row_label, index),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lotto_edit_row_$index")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.lotto_edit_row_cd),
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lotto_delete_row_$index")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.lotto_delete_row_cd),
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                row.numbers.forEach { number ->
                    LottoNumberBall(
                        text = number.toString(),
                        tone = LottoBallTone.NEUTRAL
                    )
                }
                if (gameType == LottoGameType.EUROJACKPOT) {
                    Text(
                        text = "+",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    for (slot in 0 until gameType.euroCount) {
                        val ez = row.eurozahlen.getOrNull(slot)
                        LottoNumberBall(
                            text = ez?.toString() ?: "?",
                            tone = if (ez != null) LottoBallTone.SUPERZAHL else LottoBallTone.MUTED
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LottoDrawCard(
    gameType: LottoGameType,
    drawResult: LottoDrawResult,
    onPickWinningNumbers: () -> Unit,
    onSelectSuperzahl: (Int?) -> Unit,
    onToggleWinningEurozahl: (Int) -> Unit,
    onClearDraw: () -> Unit,
    isFetchingDraw: Boolean = false,
    fetchedDrawMeta: String? = null,
    onFetchLatestDraw: (() -> Unit)? = null,
    onUpdateAddonNumbers: ((spiel77: String?, super6: String?) -> Unit)? = null,
    onUpdateDrawDate: ((String) -> Unit)? = null
) {
    val hasAnyValue = drawResult.winningNumbers.isNotEmpty() ||
        drawResult.superzahl != null ||
        drawResult.winningEurozahlen.isNotEmpty() ||
        drawResult.spiel77Number.isNotBlank() ||
        drawResult.super6Number.isNotBlank()
    val darkTheme = isSystemInDarkTheme()
    val szContainer = if (darkTheme) LottoSuperzahlContainerDark else LottoSuperzahlContainerLight
    val szAccent = if (darkTheme) LottoSuperzahlAccentDark else LottoSuperzahlAccentLight
    val hitContainer = if (darkTheme) LottoHitContainerDark else LottoHitContainerLight
    val hitAccent = if (darkTheme) LottoHitAccentDark else LottoHitAccentLight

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
                    text = stringResource(R.string.lotto_draw_card_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (hasAnyValue) {
                    TextButton(
                        onClick = onClearDraw,
                        modifier = Modifier.testTag("lotto_draw_clear_button")
                    ) {
                        Text(stringResource(R.string.lotto_draw_clear_button))
                    }
                }
            }

            Text(
                text = stringResource(
                    if (gameType == LottoGameType.EUROJACKPOT) {
                        R.string.lotto_draw_card_subtitle_ej
                    } else {
                        R.string.lotto_draw_card_subtitle_6aus49
                    }
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (onFetchLatestDraw != null) {
                Button(
                    onClick = onFetchLatestDraw,
                    enabled = !isFetchingDraw,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CobaltContainerDark,
                        contentColor = PureSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("lotto_draw_fetch_button")
                ) {
                    if (isFetchingDraw) {
                        CircularProgressIndicator(
                            color = PureSurface,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.lotto_draw_fetching),
                            modifier = Modifier.padding(start = 8.dp),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.lotto_draw_fetch_latest),
                            modifier = Modifier.padding(start = 8.dp),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            if (!fetchedDrawMeta.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = hitContainer
                ) {
                    Text(
                        text = stringResource(R.string.lotto_draw_loaded_meta, fetchedDrawMeta),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = hitAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onPickWinningNumbers)
                    .testTag("lotto_draw_pick_button")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (slot in 0 until gameType.mainCount) {
                            val num = drawResult.winningNumbers.getOrNull(slot)
                            LottoNumberBall(
                                text = num?.toString() ?: "?",
                                tone = if (num != null) LottoBallTone.PRIMARY else LottoBallTone.MUTED
                            )
                        }
                        if (gameType == LottoGameType.EUROJACKPOT) {
                            Text(
                                text = "+",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            )
                            for (slot in 0 until gameType.euroCount) {
                                val ez = drawResult.winningEurozahlen.getOrNull(slot)
                                LottoNumberBall(
                                    text = ez?.toString() ?: "?",
                                    tone = if (ez != null) LottoBallTone.SUPERZAHL else LottoBallTone.MUTED
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(
                                if (gameType == LottoGameType.EUROJACKPOT) {
                                    R.string.lotto_draw_pick_button_ej
                                } else {
                                    R.string.lotto_draw_pick_button_6aus49
                                }
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (darkTheme) CobaltPrimaryDark else CobaltPrimary
                        )
                    }
                }
            }

            if (gameType == LottoGameType.LOTTO_6AUS49) {
                Text(
                    text = stringResource(R.string.lotto_superzahl_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (sz in LottoEvaluator.SUPERZAHL_MIN..LottoEvaluator.SUPERZAHL_MAX) {
                        val selected = drawResult.superzahl == sz
                        val container = if (selected) szContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        val content = if (selected) szAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        Surface(
                            shape = CircleShape,
                            color = container,
                            border = if (selected) BorderStroke(1.5.dp, content) else null,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { onSelectSuperzahl(if (selected) null else sz) }
                                .testTag("lotto_superzahl_chip_$sz")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = sz.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = content
                                )
                            }
                        }
                    }
                }

                if (onUpdateAddonNumbers != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = drawResult.spiel77Number,
                            onValueChange = { input ->
                                onUpdateAddonNumbers(
                                    input.filter { it.isDigit() }.take(LottoEvaluator.LOSNUMMER_MAX_LENGTH),
                                    null
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.lotto_addon_spiel77),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            placeholder = { Text("7 Ziffern") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lotto_draw_spiel77_input")
                        )
                        OutlinedTextField(
                            value = drawResult.super6Number,
                            onValueChange = { input ->
                                onUpdateAddonNumbers(
                                    null,
                                    input.filter { it.isDigit() }.take(LottoEvaluator.SUPER6_DIGITS)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.lotto_addon_super6),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            placeholder = { Text("6 Ziffern") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lotto_draw_super6_input")
                        )
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.lotto_eurozahlen_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (ez in 1..LottoEvaluator.EUROJACKPOT_EURO_MAX) {
                        val selected = ez in drawResult.winningEurozahlen
                        val canToggleOn = drawResult.winningEurozahlen.size < gameType.euroCount
                        val container = if (selected) szContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        val content = if (selected) {
                            szAccent
                        } else if (canToggleOn) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        }
                        Surface(
                            shape = CircleShape,
                            color = container,
                            border = if (selected) BorderStroke(1.5.dp, szAccent) else null,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable(enabled = selected || canToggleOn) {
                                    onToggleWinningEurozahl(ez)
                                }
                                .testTag("lotto_draw_eurozahl_chip_$ez")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = ez.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = content
                                )
                            }
                        }
                    }
                }
            }

            if (onUpdateDrawDate != null) {
                val dateText = drawResult.drawDateDisplay.ifBlank {
                    LottoDateUtils.isoToGermanDisplay(drawResult.drawDateIso)
                }
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { onUpdateDrawDate(it) },
                    label = { Text(stringResource(R.string.lotto_draw_date_label)) },
                    placeholder = { Text(LottoDateUtils.isoToGermanDisplay(LottoDateUtils.todayIso())) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lotto_draw_date_input")
                )
            }
        }
    }
}

@Composable
fun LottoEvaluationCard(
    gameType: LottoGameType,
    ticketRowsCount: Int,
    summary: LottoEvaluationSummary
) {
    val darkTheme = isSystemInDarkTheme()
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lotto_evaluation_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.lotto_eval_card_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            if (ticketRowsCount == 0 || !summary.isDrawComplete) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(
                            if (gameType == LottoGameType.EUROJACKPOT) {
                                R.string.lotto_eval_needs_input_ej
                            } else {
                                R.string.lotto_eval_needs_input_6aus49
                            }
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                val hasWinner = summary.hasAnyWin
                val bannerContainer = if (hasWinner) {
                    if (darkTheme) LottoHitContainerDark else LottoHitContainerLight
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                }
                val bannerAccent = if (hasWinner) {
                    if (darkTheme) LottoHitAccentDark else LottoHitAccentLight
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = bannerContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lotto_eval_summary_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (hasWinner) Icons.Rounded.EmojiEvents else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = bannerAccent,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            val best = summary.bestRowEvaluation
                            val bestLabel = formatHitsLabel(gameType = gameType, eval = best)
                            Text(
                                text = "${stringResource(R.string.lotto_eval_best_prefix)} $bestLabel",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = bannerAccent
                            )
                            Text(
                                text = if (summary.winningRowsCount > 0) {
                                    stringResource(
                                        R.string.lotto_eval_winning_rows,
                                        summary.winningRowsCount,
                                        summary.evaluations.size
                                    )
                                } else {
                                    stringResource(
                                        R.string.lotto_eval_no_win_rows,
                                        summary.evaluations.size
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = bannerAccent.copy(alpha = 0.9f)
                            )
                            val detailText = if (gameType == LottoGameType.EUROJACKPOT) {
                                stringResource(R.string.lotto_eval_ej_subtitle)
                            } else {
                                when {
                                    summary.ticketSuperzahl == null -> stringResource(R.string.lotto_eval_superzahl_none)
                                    summary.superzahlMatched -> stringResource(
                                        R.string.lotto_eval_superzahl_hit,
                                        summary.ticketSuperzahl
                                    )
                                    else -> stringResource(
                                        R.string.lotto_eval_superzahl_miss,
                                        summary.ticketSuperzahl
                                    )
                                }
                            }
                            Text(
                                text = detailText,
                                style = MaterialTheme.typography.labelSmall,
                                color = bannerAccent.copy(alpha = 0.85f)
                            )
                            if (hasWinner && summary.totalEstimatedWinEuros > 0.0) {
                                Text(
                                    text = stringResource(
                                        R.string.lotto_eval_total_prize,
                                        LottoEvaluator.formatEuroAmount(summary.totalEstimatedWinEuros)
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = bannerAccent
                                )
                                Text(
                                    text = stringResource(R.string.lotto_eval_prize_disclaimer),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = bannerAccent.copy(alpha = 0.78f)
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.lotto_eval_no_prize),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = bannerAccent.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }

                summary.spiel77Evaluation?.let { s77 ->
                    LottoAddonEvaluationItem(evaluation = s77)
                }
                summary.super6Evaluation?.let { s6 ->
                    LottoAddonEvaluationItem(evaluation = s6)
                }

                summary.evaluations.forEach { eval ->
                    LottoEvaluationRowItem(
                        gameType = gameType,
                        evaluation = eval
                    )
                }
            }
        }
    }
}

@Composable
private fun LottoAddonEvaluationItem(evaluation: AddonLotteryEvaluation) {
    val darkTheme = isSystemInDarkTheme()
    val hitContainer = if (darkTheme) LottoHitContainerDark else LottoHitContainerLight
    val hitAccent = if (darkTheme) LottoHitAccentDark else LottoHitAccentLight
    val szContainer = if (darkTheme) LottoSuperzahlContainerDark else LottoSuperzahlContainerLight
    val szAccent = if (darkTheme) LottoSuperzahlAccentDark else LottoSuperzahlAccentLight
    val hasHit = evaluation.gewinnklasse != null

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (hasHit) hitContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = if (hasHit) BorderStroke(1.dp, hitAccent.copy(alpha = 0.55f)) else null,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lotto_eval_addon_${evaluation.category.name}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (evaluation.matchedRightDigits > 0) {
                        stringResource(
                            R.string.lotto_addon_hits_label,
                            evaluation.category.displayName,
                            evaluation.matchedRightDigits
                        )
                    } else {
                        stringResource(R.string.lotto_addon_no_hit, evaluation.category.displayName)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (hasHit) hitAccent else MaterialTheme.colorScheme.onSurface
                )
                val gk = evaluation.gewinnklasse
                if (gk != null) {
                    val prizeLabel = evaluation.prizeInfo?.label?.let { "GK $gk • $it" } ?: "GK $gk"
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = szContainer
                    ) {
                        Text(
                            text = prizeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = szAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val totalLen = evaluation.ticketNumber.length
                evaluation.ticketNumber.forEachIndexed { idx, ch ->
                    val fromRight = totalLen - idx
                    val isMatchedDigit = fromRight <= evaluation.matchedRightDigits
                    LottoNumberBall(
                        text = ch.toString(),
                        tone = if (isMatchedDigit) LottoBallTone.HIT else LottoBallTone.MUTED
                    )
                }
            }
        }
    }
}

@Composable
private fun formatHitsLabel(
    gameType: LottoGameType,
    eval: LottoRowEvaluation?
): String {
    val matches = eval?.matchCount ?: 0
    return when (gameType) {
        LottoGameType.LOTTO_6AUS49 -> {
            if (eval?.superzahlMatched == true) {
                stringResource(R.string.lotto_hits_with_sz_label, matches)
            } else {
                stringResource(R.string.lotto_hits_label, matches)
            }
        }
        LottoGameType.EUROJACKPOT -> {
            val ezHits = eval?.eurozahlMatchCount ?: 0
            if (ezHits > 0) {
                stringResource(R.string.lotto_hits_with_ez_label, matches, ezHits)
            } else {
                stringResource(R.string.lotto_hits_label, matches)
            }
        }
    }
}

@Composable
private fun LottoEvaluationRowItem(
    gameType: LottoGameType,
    evaluation: LottoRowEvaluation
) {
    val darkTheme = isSystemInDarkTheme()
    val hitContainer = if (darkTheme) LottoHitContainerDark else LottoHitContainerLight
    val hitAccent = if (darkTheme) LottoHitAccentDark else LottoHitAccentLight
    val szContainer = if (darkTheme) LottoSuperzahlContainerDark else LottoSuperzahlContainerLight
    val szAccent = if (darkTheme) LottoSuperzahlAccentDark else LottoSuperzahlAccentLight

    val hasAnyHit = evaluation.matchCount > 0 || evaluation.eurozahlMatchCount > 0 || evaluation.superzahlMatched

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = if (evaluation.gewinnklasse != null) {
            BorderStroke(1.dp, hitAccent.copy(alpha = 0.45f))
        } else {
            null
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lotto_eval_row_${evaluation.rowIndex}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.lotto_row_label, evaluation.rowIndex),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val hitsText = formatHitsLabel(gameType = gameType, eval = evaluation)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (hasAnyHit) hitContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = hitsText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasAnyHit) hitAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (evaluation.gewinnklasse != null) {
                        val klasseText = evaluation.prizeInfo?.let { prize ->
                            "${stringResource(R.string.lotto_klasse_label, evaluation.gewinnklasse)} • ${prize.label}"
                        } ?: stringResource(R.string.lotto_klasse_label, evaluation.gewinnklasse)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = szContainer
                        ) {
                            Text(
                                text = klasseText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = szAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                evaluation.row.numbers.forEach { number ->
                    val isHit = number in evaluation.matchedNumbers
                    LottoNumberBall(
                        text = number.toString(),
                        tone = if (isHit) LottoBallTone.HIT else LottoBallTone.MUTED
                    )
                }
                if (gameType == LottoGameType.LOTTO_6AUS49) {
                    if (evaluation.ticketSuperzahl != null) {
                        LottoNumberBall(
                            text = "SZ ${evaluation.ticketSuperzahl}",
                            tone = if (evaluation.superzahlMatched) LottoBallTone.SUPERZAHL else LottoBallTone.MUTED
                        )
                    }
                } else {
                    Text(
                        text = "+",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    for (slot in 0 until gameType.euroCount) {
                        val ez = evaluation.row.eurozahlen.getOrNull(slot)
                        val isEzHit = ez != null && ez in evaluation.matchedEurozahlen
                        LottoNumberBall(
                            text = ez?.toString() ?: "?",
                            tone = if (isEzHit) LottoBallTone.SUPERZAHL else LottoBallTone.MUTED
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LottoGeneratorTabContent(
    gameType: LottoGameType,
    rowCount: Int,
    generatedRows: List<LottoTicketRow>,
    generatedLosnummer: String,
    onSelectRowCount: (Int) -> Unit,
    onRollNumbers: () -> Unit,
    onTransferToChecker: () -> Unit
) {
    val superzahl = LottoEvaluator.extractSuperzahlFromLosnummer(generatedLosnummer) ?: 0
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.lotto_generator_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(
                        if (gameType == LottoGameType.EUROJACKPOT) {
                            R.string.lotto_generator_subtitle_ej
                        } else {
                            R.string.lotto_generator_subtitle_6aus49
                        }
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = stringResource(R.string.lotto_generator_rows_label, rowCount),
                style = MaterialTheme.typography.labelLarge
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (count in 1..6) {
                    FilterChip(
                        selected = rowCount == count,
                        onClick = { onSelectRowCount(count) },
                        label = { Text(count.toString()) },
                        modifier = Modifier.testTag("lotto_gen_count_$count")
                    )
                }
            }

            Button(
                onClick = onRollNumbers,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CobaltContainerDark,
                    contentColor = PureSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("lotto_gen_roll_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Casino,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(stringResource(R.string.lotto_generator_roll_button))
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            if (gameType == LottoGameType.LOTTO_6AUS49) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.lotto_generator_losnummer, generatedLosnummer),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = szContainer
                    ) {
                        Text(
                            text = stringResource(R.string.lotto_generator_superzahl_chip, superzahl),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = szAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            generatedRows.forEachIndexed { idx, row ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.lotto_row_label, idx + 1),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (darkTheme) CobaltPrimaryDark else CobaltPrimary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        row.numbers.forEach { num ->
                            LottoNumberBall(
                                text = num.toString(),
                                tone = LottoBallTone.PRIMARY
                            )
                        }
                        if (gameType == LottoGameType.EUROJACKPOT) {
                            Text(
                                text = "+",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            )
                            row.eurozahlen.forEach { ez ->
                                LottoNumberBall(
                                    text = ez.toString(),
                                    tone = LottoBallTone.SUPERZAHL
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onTransferToChecker,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MidnightSurfaceVariant,
                    contentColor = PureSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("lotto_gen_transfer_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(stringResource(R.string.lotto_generator_transfer_button))
            }
        }
    }
}
