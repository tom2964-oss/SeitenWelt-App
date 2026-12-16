package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.LottoEvaluator
import com.example.data.model.LottoGameType
import com.example.ui.theme.CobaltContainerDark
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CrispOutline
import com.example.ui.theme.DarkOutline
import com.example.ui.theme.InkOnBackground
import com.example.ui.theme.LottoActiveTabRed
import com.example.ui.theme.LottoSuperzahlAccentDark
import com.example.ui.theme.LottoSuperzahlAccentLight
import com.example.ui.theme.LottoSuperzahlContainerDark
import com.example.ui.theme.LottoSuperzahlContainerLight
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MidnightSurfaceVariant
import com.example.ui.theme.OnCobaltContainer
import com.example.ui.theme.PureSurface
import com.example.ui.theme.SnowOnBackground

@Composable
fun LottoNumberPickerDialog(
    title: String,
    gameType: LottoGameType,
    initialNumbers: List<Int>,
    initialEurozahlen: List<Int> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (mainNumbers: List<Int>, eurozahlen: List<Int>) -> Unit
) {
    val darkTheme = isSystemInDarkTheme()
    val szContainer = if (darkTheme) LottoSuperzahlContainerDark else LottoSuperzahlContainerLight
    val szAccent = if (darkTheme) LottoSuperzahlAccentDark else LottoSuperzahlAccentLight

    var selectedMain by remember(gameType, initialNumbers) {
        mutableStateOf(LottoEvaluator.normalizeRow(initialNumbers, gameType))
    }
    var selectedEuro by remember(gameType, initialEurozahlen) {
        mutableStateOf(
            if (gameType == LottoGameType.EUROJACKPOT) {
                LottoEvaluator.normalizeEurozahlen(initialEurozahlen)
            } else {
                emptyList()
            }
        )
    }

    val formatQuickInput: (List<Int>, List<Int>) -> String = { main, euro ->
        if (gameType == LottoGameType.EUROJACKPOT && euro.isNotEmpty()) {
            "${main.joinToString(", ")} + ${euro.joinToString(", ")}"
        } else {
            main.joinToString(", ")
        }
    }

    var quickInput by remember(gameType, initialNumbers, initialEurozahlen) {
        mutableStateOf(formatQuickInput(selectedMain, selectedEuro))
    }

    val applyQuickInput: () -> Unit = {
        val parts = quickInput.split("+")
        val mainTokens = Regex("""\d{1,2}""")
            .findAll(parts.firstOrNull().orEmpty())
            .mapNotNull { it.value.toIntOrNull() }
            .toList()
        val parsedMain = LottoEvaluator.normalizeRow(mainTokens, gameType)

        val parsedEuro = if (gameType == LottoGameType.EUROJACKPOT) {
            val euroSource = if (parts.size > 1) {
                Regex("""\d{1,2}""")
                    .findAll(parts[1])
                    .mapNotNull { it.value.toIntOrNull() }
                    .toList()
            } else {
                mainTokens.drop(gameType.mainCount)
            }
            LottoEvaluator.normalizeEurozahlen(euroSource)
        } else {
            emptyList()
        }

        if (parsedMain.isNotEmpty() || parsedEuro.isNotEmpty()) {
            if (parsedMain.isNotEmpty()) selectedMain = parsedMain
            if (parsedEuro.isNotEmpty()) selectedEuro = parsedEuro
            quickInput = formatQuickInput(
                if (parsedMain.isNotEmpty()) parsedMain else selectedMain,
                if (parsedEuro.isNotEmpty()) parsedEuro else selectedEuro
            )
        }
    }

    val isReadyToSave = selectedMain.size == gameType.mainCount &&
        (gameType.euroCount == 0 || selectedEuro.size == gameType.euroCount)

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
                .widthIn(max = 430.dp)
                .testTag("lotto_number_picker_dialog")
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
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                R.string.lotto_picker_counter,
                                selectedMain.size,
                                gameType.mainCount
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (selectedMain.size == gameType.mainCount) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lotto_picker_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.lotto_picker_cancel)
                        )
                    }
                }

                // Selected ball slots preview
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (slot in 0 until gameType.mainCount) {
                        val number = selectedMain.getOrNull(slot)
                        Surface(
                            shape = CircleShape,
                            color = if (number != null) {
                                PureSurface
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = if (number != null) {
                                BorderStroke(1.5.dp, CobaltPrimary.copy(alpha = 0.75f))
                            } else {
                                null
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = number?.toString() ?: "–",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (number != null) {
                                        OnCobaltContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }

                    if (gameType == LottoGameType.EUROJACKPOT) {
                        Text(
                            text = "+",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                        for (slot in 0 until gameType.euroCount) {
                            val ez = selectedEuro.getOrNull(slot)
                            Surface(
                                shape = CircleShape,
                                color = if (ez != null) szContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = if (ez != null) BorderStroke(1.5.dp, szAccent) else null,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = ez?.toString() ?: "–",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (ez != null) szAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Real German lottery ticket Tippfeld (1..49 in 7x7 grid, or 1..50 in 7 columns)
                val gridRows = (gameType.mainMax + 6) / 7
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (darkTheme) MidnightSurface else PureSurface,
                    border = BorderStroke(1.5.dp, LottoActiveTabRed.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(
                                if (gameType == LottoGameType.EUROJACKPOT) {
                                    R.string.lotto_picker_tippfeld_hint_ej
                                } else {
                                    R.string.lotto_picker_tippfeld_hint_6aus49
                                }
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = LottoActiveTabRed
                        )
                        for (rowIndex in 0 until gridRows) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                for (colIndex in 0 until 7) {
                                    val number = rowIndex * 7 + colIndex + 1
                                    if (number > gameType.mainMax) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    } else {
                                        val isSelected = number in selectedMain
                                        val canToggleOn = selectedMain.size < gameType.mainCount
                                        val tileBg = when {
                                            isSelected -> LottoActiveTabRed
                                            darkTheme -> MidnightSurfaceVariant
                                            else -> PureSurface
                                        }
                                        val tileBorder = when {
                                            isSelected -> LottoActiveTabRed
                                            darkTheme -> DarkOutline
                                            else -> CrispOutline
                                        }
                                        val tileText = when {
                                            isSelected -> PureSurface
                                            canToggleOn && darkTheme -> SnowOnBackground
                                            canToggleOn -> InkOnBackground
                                            darkTheme -> SnowOnBackground.copy(alpha = 0.35f)
                                            else -> InkOnBackground.copy(alpha = 0.35f)
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = tileBg,
                                            border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, tileBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable(enabled = isSelected || canToggleOn) {
                                                    val updated = if (isSelected) {
                                                        selectedMain - number
                                                    } else {
                                                        (selectedMain + number).sorted()
                                                    }
                                                    selectedMain = updated
                                                    quickInput = formatQuickInput(updated, selectedEuro)
                                                }
                                                .testTag("lotto_grid_number_$number")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = number.toString(),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                    color = tileText
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Eurozahlen 2 out of 12 picker section for Eurojackpot
                if (gameType == LottoGameType.EUROJACKPOT) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.lotto_picker_euro_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.lotto_picker_euro_counter, selectedEuro.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selectedEuro.size == gameType.euroCount) szAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (rowIndex in 0 until 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (colIndex in 0 until 6) {
                                    val ezNumber = rowIndex * 6 + colIndex + 1
                                    val isSelected = ezNumber in selectedEuro
                                    val canToggleOn = selectedEuro.size < gameType.euroCount
                                    val ezBg = when {
                                        isSelected -> szContainer
                                        darkTheme -> MidnightSurfaceVariant
                                        else -> PureSurface
                                    }
                                    val ezText = when {
                                        isSelected -> szAccent
                                        canToggleOn && darkTheme -> SnowOnBackground
                                        canToggleOn -> InkOnBackground
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = ezBg,
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) {
                                                szAccent
                                            } else if (darkTheme) {
                                                DarkOutline
                                            } else {
                                                CrispOutline
                                            }
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(enabled = isSelected || canToggleOn) {
                                                val updated = if (isSelected) {
                                                    selectedEuro - ezNumber
                                                } else {
                                                    (selectedEuro + ezNumber).sorted()
                                                }
                                                selectedEuro = updated
                                                quickInput = formatQuickInput(selectedMain, updated)
                                            }
                                            .testTag("lotto_grid_euro_$ezNumber")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = ezNumber.toString(),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                color = ezText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick manual input fallback
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = quickInput,
                        onValueChange = { quickInput = it },
                        label = {
                            Text(
                                text = stringResource(
                                    if (gameType == LottoGameType.EUROJACKPOT) {
                                        R.string.lotto_picker_quick_label_ej
                                    } else {
                                        R.string.lotto_picker_quick_label_6aus49
                                    }
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { applyQuickInput() }),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("lotto_picker_quick_input")
                    )
                    TextButton(
                        onClick = applyQuickInput,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lotto_picker_quick_apply")
                    ) {
                        Text(stringResource(R.string.lotto_picker_quick_apply))
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lotto_picker_cancel")
                    ) {
                        Text(stringResource(R.string.lotto_picker_cancel))
                    }
                    Button(
                        onClick = { onConfirm(selectedMain, selectedEuro) },
                        enabled = isReadyToSave,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CobaltContainerDark,
                            contentColor = PureSurface
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lotto_picker_save")
                    ) {
                        Text(stringResource(R.string.lotto_picker_save))
                    }
                }
            }
        }
    }
}
