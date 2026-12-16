package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VpnLock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R

enum class SafePinMode {
    SETUP,
    UNLOCK,
    CHANGE
}

private const val PIN_LENGTH = 4

@Composable
fun SafePinDialog(
    mode: SafePinMode,
    verifyCurrentPin: (String) -> Boolean,
    onPinSaved: (String) -> Unit,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit
) {
    var enteredPin by remember(mode) { mutableStateOf("") }
    var pendingFirstPin by remember(mode) { mutableStateOf<String?>(null) }
    var errorMessage by remember(mode) { mutableStateOf<String?>(null) }

    val wrongPinMsg = stringResource(R.string.safe_pin_error_wrong)
    val mismatchPinMsg = stringResource(R.string.safe_pin_error_mismatch)

    val isConfirmStep = (mode == SafePinMode.SETUP || mode == SafePinMode.CHANGE) && pendingFirstPin != null

    val titleText = when (mode) {
        SafePinMode.SETUP -> if (isConfirmStep) {
            stringResource(R.string.safe_pin_setup_confirm_title)
        } else {
            stringResource(R.string.safe_pin_setup_title)
        }
        SafePinMode.CHANGE -> if (isConfirmStep) {
            stringResource(R.string.safe_pin_change_confirm_title)
        } else {
            stringResource(R.string.safe_pin_change_title)
        }
        SafePinMode.UNLOCK -> stringResource(R.string.safe_pin_unlock_title)
    }

    val subtitleText = when (mode) {
        SafePinMode.SETUP -> if (isConfirmStep) {
            stringResource(R.string.safe_pin_setup_confirm_subtitle)
        } else {
            stringResource(R.string.safe_pin_setup_subtitle)
        }
        SafePinMode.CHANGE -> if (isConfirmStep) {
            stringResource(R.string.safe_pin_setup_confirm_subtitle)
        } else {
            stringResource(R.string.safe_pin_change_subtitle)
        }
        SafePinMode.UNLOCK -> stringResource(R.string.safe_pin_unlock_subtitle)
    }

    val onDigitClick: (String) -> Unit = { digit ->
        if (enteredPin.length < PIN_LENGTH) {
            errorMessage = null
            val updated = enteredPin + digit
            if (updated.length < PIN_LENGTH) {
                enteredPin = updated
            } else {
                when (mode) {
                    SafePinMode.UNLOCK -> {
                        if (verifyCurrentPin(updated)) {
                            enteredPin = ""
                            onUnlocked()
                        } else {
                            enteredPin = ""
                            errorMessage = wrongPinMsg
                        }
                    }
                    SafePinMode.SETUP,
                    SafePinMode.CHANGE -> {
                        val first = pendingFirstPin
                        if (first == null) {
                            pendingFirstPin = updated
                            enteredPin = ""
                        } else if (first == updated) {
                            enteredPin = ""
                            pendingFirstPin = null
                            onPinSaved(updated)
                        } else {
                            pendingFirstPin = null
                            enteredPin = ""
                            errorMessage = mismatchPinMsg
                        }
                    }
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 4-digit PIN dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(top = 6.dp, bottom = 2.dp)
                        .testTag("safe_pin_dots")
                ) {
                    repeat(PIN_LENGTH) { index ->
                        val filled = index < enteredPin.length
                        val hasError = errorMessage != null
                        val dotColor = when {
                            hasError -> MaterialTheme.colorScheme.error
                            filled -> MaterialTheme.colorScheme.primary
                            else -> Color.Transparent
                        }
                        val borderColor = when {
                            hasError -> MaterialTheme.colorScheme.error
                            filled -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.outline
                        }
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                                .border(2.dp, borderColor, CircleShape)
                        )
                    }
                }

                // Error feedback (compact fixed height avoids layout jitter)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val activeError = errorMessage
                    if (activeError != null) {
                        Text(
                            text = activeError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("safe_pin_error_text")
                        )
                    }
                }

                // Numeric keypad 0-9
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val digitRows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9")
                    )
                    digitRows.forEach { rowDigits ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            rowDigits.forEach { digit ->
                                PinDigitKey(
                                    digit = digit,
                                    onClick = { onDigitClick(digit) }
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val clearCd = stringResource(R.string.safe_pin_clear_cd)
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(58.dp)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .semantics { contentDescription = clearCd }
                                .clickable(
                                    role = Role.Button,
                                    onClick = {
                                        enteredPin = ""
                                        errorMessage = null
                                    }
                                )
                                .testTag("safe_pin_key_clear")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(R.string.safe_pin_clear),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        PinDigitKey(
                            digit = "0",
                            onClick = { onDigitClick("0") }
                        )

                        val backspaceCd = stringResource(R.string.safe_pin_backspace_cd)
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(58.dp)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(
                                    role = Role.Button,
                                    onClick = {
                                        if (enteredPin.isNotEmpty()) {
                                            enteredPin = enteredPin.dropLast(1)
                                            errorMessage = null
                                        }
                                    }
                                )
                                .testTag("safe_pin_key_backspace")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = backspaceCd,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("safe_pin_cancel_button")
            ) {
                Text(stringResource(R.string.safe_pin_cancel))
            }
        }
    )
}

@Composable
private fun PinDigitKey(
    digit: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
        tonalElevation = 1.dp,
        modifier = Modifier
            .size(58.dp)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("safe_pin_key_$digit")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
fun SafeFolderDialog(
    onDismiss: () -> Unit,
    onChangePin: () -> Unit,
    onOpenWireGuard: () -> Unit,
    onOpenTwoFas: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.safe_folder_name),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.safe_dialog_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onChangePin,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("safe_change_pin_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.safe_change_pin_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("safe_dialog_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.safe_close_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SafeAppItemCard(
                    title = stringResource(R.string.wireguard_app_name),
                    subtitle = stringResource(R.string.wireguard_app_subtitle),
                    icon = Icons.Rounded.VpnLock,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                    testTag = "safe_item_wireguard",
                    onClick = onOpenWireGuard
                )
                SafeAppItemCard(
                    title = stringResource(R.string.twofas_app_name),
                    subtitle = stringResource(R.string.twofas_app_subtitle),
                    icon = Icons.Rounded.Security,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                    testTag = "safe_item_twofas",
                    onClick = onOpenTwoFas
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
        },
        confirmButton = {}
    )
}

@Composable
private fun SafeAppItemCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    iconTint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = containerColor,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
