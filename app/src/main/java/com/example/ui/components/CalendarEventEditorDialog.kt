package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CalendarColorCategory
import com.example.data.model.CalendarEvent
import com.example.data.model.CalendarReminderOption
import com.example.data.model.colorForGoogleColorId
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarEventEditorDialog(
    existingEvent: CalendarEvent? = null,
    initialDateUtcMillis: Long? = null,
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        description: String,
        location: String,
        dateMillis: Long,
        isAllDay: Boolean,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        colorId: String?,
        reminderMinutes: Int?
    ) -> Unit,
    onDelete: ((CalendarEvent) -> Unit)? = null,
    onOpenInBrowser: ((String, String) -> Unit)? = null
) {
    val isEditMode = existingEvent != null

    val defaultDateUtcMillis = remember(existingEvent, initialDateUtcMillis) {
        existingEvent?.startDateUtcMillis ?: initialDateUtcMillis ?: run {
            val local = Calendar.getInstance()
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
            }.timeInMillis
        }
    }

    var title by remember(existingEvent) { mutableStateOf(existingEvent?.title.orEmpty()) }
    var location by remember(existingEvent) { mutableStateOf(existingEvent?.location.orEmpty()) }
    var description by remember(existingEvent) { mutableStateOf(existingEvent?.description.orEmpty()) }
    var selectedDateMillis by remember(existingEvent, defaultDateUtcMillis) {
        mutableLongStateOf(defaultDateUtcMillis)
    }
    var isAllDay by remember(existingEvent) { mutableStateOf(existingEvent?.isAllDay ?: false) }

    val defaultStartHour = remember {
        (Calendar.getInstance().get(Calendar.HOUR_OF_DAY) + 1).coerceAtMost(22)
    }
    var startHour by remember(existingEvent) {
        mutableIntStateOf(existingEvent?.startHour ?: defaultStartHour)
    }
    var startMinute by remember(existingEvent) {
        mutableIntStateOf(existingEvent?.startMinute ?: 0)
    }
    var endHour by remember(existingEvent) {
        mutableIntStateOf(existingEvent?.endHour ?: (defaultStartHour + 1).coerceAtMost(23))
    }
    var endMinute by remember(existingEvent) {
        mutableIntStateOf(existingEvent?.endMinute ?: 0)
    }

    var selectedColorId by remember(existingEvent) {
        mutableStateOf(existingEvent?.colorId)
    }
    var selectedReminderMinutes by remember(existingEvent) {
        mutableStateOf(
            when {
                existingEvent == null -> CalendarReminderOption.THIRTY_MINUTES.minutes
                existingEvent.usesDefaultReminder -> CalendarReminderOption.TEN_MINUTES.minutes
                else -> existingEvent.reminderMinutes
            }
        )
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var editingTimeTarget by remember { mutableStateOf<EditorTimeTarget?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val summaryError = stringResource(R.string.calendar_validation_summary)
    val timeRangeError = stringResource(R.string.calendar_validation_time_range)

    val formattedDate = remember(selectedDateMillis) {
        val fmt = SimpleDateFormat("EE., d. MMM yyyy", Locale.GERMAN).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        fmt.format(Date(selectedDateMillis))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isEditMode) {
                        stringResource(R.string.calendar_dialog_edit_title)
                    } else {
                        stringResource(R.string.calendar_dialog_title)
                    },
                    modifier = Modifier.weight(1f)
                )
                val htmlLink = existingEvent?.htmlLink
                if (!htmlLink.isNullOrBlank() && onOpenInBrowser != null) {
                    IconButton(
                        onClick = { onOpenInBrowser(htmlLink, existingEvent.title) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("calendar_detail_open_browser")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInBrowser,
                            contentDescription = stringResource(R.string.calendar_open_event_browser_cd),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorText = null
                    },
                    label = { Text(stringResource(R.string.calendar_dialog_summary_label)) },
                    placeholder = { Text(stringResource(R.string.calendar_dialog_summary_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calendar_event_title_input")
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calendar_event_date_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text("${stringResource(R.string.calendar_dialog_date_label)}: $formattedDate")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.calendar_dialog_all_day),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = isAllDay,
                        onCheckedChange = {
                            isAllDay = it
                            errorText = null
                        },
                        modifier = Modifier.testTag("calendar_event_all_day_switch")
                    )
                }

                if (!isAllDay) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { editingTimeTarget = EditorTimeTarget.START },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calendar_event_start_time_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                            Text(
                                "${stringResource(R.string.calendar_dialog_start_time)}: ${formatEditorTime(startHour, startMinute)}"
                            )
                        }

                        OutlinedButton(
                            onClick = { editingTimeTarget = EditorTimeTarget.END },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calendar_event_end_time_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                            Text(
                                "${stringResource(R.string.calendar_dialog_end_time)}: ${formatEditorTime(endHour, endMinute)}"
                            )
                        }
                    }
                }

                // Farbkategorie
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.calendar_dialog_color_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CalendarColorCategory.entries.forEach { category ->
                            val swatchColor = colorForGoogleColorId(
                                category.colorId,
                                MaterialTheme.colorScheme.primary
                            )
                            val isSelected = selectedColorId == category.colorId
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedColorId = category.colorId },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                    )
                                },
                                label = { Text(category.label) },
                                modifier = Modifier.testTag("calendar_color_chip_${category.name.lowercase()}")
                            )
                        }
                    }
                }

                // Erinnerung
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.calendar_dialog_reminder_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CalendarReminderOption.entries.forEach { option ->
                            FilterChip(
                                selected = selectedReminderMinutes == option.minutes,
                                onClick = { selectedReminderMinutes = option.minutes },
                                label = { Text(option.label) },
                                modifier = Modifier.testTag("calendar_reminder_chip_${option.name.lowercase()}")
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text(stringResource(R.string.calendar_dialog_location_label)) },
                    placeholder = { Text(stringResource(R.string.calendar_dialog_location_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calendar_event_location_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.calendar_dialog_description_label)) },
                    placeholder = { Text(stringResource(R.string.calendar_dialog_description_hint)) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calendar_event_description_input")
                )

                if (isEditMode && existingEvent != null && onDelete != null) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calendar_detail_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.calendar_delete_event_cd))
                    }
                }

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isEmpty() || cleanTitle.length > 200) {
                        errorText = summaryError
                        return@Button
                    }
                    if (!isAllDay && (endHour * 60 + endMinute) <= (startHour * 60 + startMinute)) {
                        errorText = timeRangeError
                        return@Button
                    }
                    onConfirm(
                        cleanTitle,
                        description.trim(),
                        location.trim(),
                        selectedDateMillis,
                        isAllDay,
                        startHour,
                        startMinute,
                        endHour,
                        endMinute,
                        selectedColorId,
                        selectedReminderMinutes
                    )
                },
                modifier = Modifier.testTag("calendar_event_create_confirm")
            ) {
                Text(
                    if (isEditMode) {
                        stringResource(R.string.calendar_dialog_save)
                    } else {
                        stringResource(R.string.calendar_dialog_create)
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { selectedDateMillis = it }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.dialog_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    val target = editingTimeTarget
    if (target != null) {
        val initialHour = if (target == EditorTimeTarget.START) startHour else endHour
        val initialMinute = if (target == EditorTimeTarget.START) startMinute else endMinute
        val timePickerState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { editingTimeTarget = null },
            title = {
                Text(
                    if (target == EditorTimeTarget.START) {
                        stringResource(R.string.calendar_dialog_start_time)
                    } else {
                        stringResource(R.string.calendar_dialog_end_time)
                    }
                )
            },
            text = {
                TimePicker(state = timePickerState)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (target == EditorTimeTarget.START) {
                            startHour = timePickerState.hour
                            startMinute = timePickerState.minute
                            if ((endHour * 60 + endMinute) <= (startHour * 60 + startMinute)) {
                                val nextTotal = (startHour * 60 + startMinute + 60).coerceAtMost(23 * 60 + 59)
                                endHour = nextTotal / 60
                                endMinute = nextTotal % 60
                            }
                        } else {
                            endHour = timePickerState.hour
                            endMinute = timePickerState.minute
                        }
                        errorText = null
                        editingTimeTarget = null
                    }
                ) {
                    Text(stringResource(R.string.dialog_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTimeTarget = null }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        )
    }

    if (showDeleteConfirm && existingEvent != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.calendar_dialog_delete_confirm_title)) },
            text = {
                Text(stringResource(R.string.calendar_dialog_delete_confirm_body, existingEvent.title))
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existingEvent)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("calendar_confirm_delete_button")
                ) {
                    Text(stringResource(R.string.bookmarks_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        )
    }
}

private enum class EditorTimeTarget {
    START,
    END
}

private fun formatEditorTime(hour: Int, minute: Int): String =
    String.format(Locale.GERMAN, "%02d:%02d", hour, minute)
