package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.isSystemInDarkTheme
import com.example.R
import com.example.data.model.CalendarColorCategory
import com.example.data.model.CalendarEvent
import com.example.data.model.CalendarReminderOption
import com.example.data.model.CalendarViewMode
import com.example.data.model.colorForGoogleColorId
import com.example.ui.state.CalendarUiState
import com.example.ui.state.SeitenWeltViewModel
import com.example.ui.theme.CalendarAccentBlueDark
import com.example.ui.theme.CalendarAccentBlueLight
import com.example.ui.theme.CalendarBadgeBgDark
import com.example.ui.theme.CalendarBadgeBgLight
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    calendarState: CalendarUiState,
    viewMode: CalendarViewMode,
    selectedDateUtcMillis: Long,
    isMutating: Boolean,
    onConnectCalendar: () -> Unit,
    onRefreshEvents: () -> Unit,
    onSetViewMode: (CalendarViewMode) -> Unit,
    onSelectDate: (Long) -> Unit,
    onJumpToToday: () -> Unit,
    onShiftPeriod: (Int) -> Unit,
    onOpenCreateDialog: (Long) -> Unit,
    onEventClick: (CalendarEvent) -> Unit,
    onOpenWebCalendar: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onNavigateBack)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            floatingActionButton = {
                if (calendarState is CalendarUiState.Loaded) {
                    ExtendedFloatingActionButton(
                        onClick = { onOpenCreateDialog(selectedDateUtcMillis) },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null
                            )
                        },
                        text = { Text(stringResource(R.string.calendar_add_event_fab)) },
                        modifier = Modifier.testTag("calendar_add_event_fab")
                    )
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        val darkTheme = isSystemInDarkTheme()
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (darkTheme) CalendarBadgeBgDark else CalendarBadgeBgLight,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = if (darkTheme) CalendarAccentBlueDark else CalendarAccentBlueLight
                                )
                            }
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.calendar_screen_title),
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = stringResource(R.string.calendar_screen_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (calendarState is CalendarUiState.Loaded || calendarState is CalendarUiState.Error) {
                            IconButton(
                                onClick = onRefreshEvents,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("calendar_refresh_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.calendar_refresh_cd)
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenWebCalendar,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("calendar_top_web_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = stringResource(R.string.calendar_open_web_cd)
                            )
                        }
                    }
                }

                if (isMutating) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                when (calendarState) {
                    CalendarUiState.Disconnected -> {
                        CalendarConnectCard(
                            title = stringResource(R.string.calendar_connect_title),
                            subtitle = stringResource(R.string.calendar_connect_subtitle),
                            onConnectClick = onConnectCalendar,
                            onOpenWebClick = onOpenWebCalendar
                        )
                    }

                    CalendarUiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = stringResource(R.string.calendar_loading),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    is CalendarUiState.Error -> {
                        if (calendarState.needsReauth) {
                            CalendarConnectCard(
                                title = stringResource(R.string.calendar_connect_title),
                                subtitle = calendarState.message,
                                onConnectClick = onConnectCalendar,
                                onOpenWebClick = onOpenWebCalendar
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = calendarState.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            textAlign = TextAlign.Center
                                        )
                                        Button(
                                            onClick = onRefreshEvents,
                                            modifier = Modifier.testTag("calendar_error_retry_button")
                                        ) {
                                            Text(stringResource(R.string.bookmarks_error_retry))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    is CalendarUiState.Loaded -> {
                        CalendarInteractiveContent(
                            events = calendarState.events,
                            viewMode = viewMode,
                            selectedDateUtcMillis = selectedDateUtcMillis,
                            onSetViewMode = onSetViewMode,
                            onSelectDate = onSelectDate,
                            onJumpToToday = onJumpToToday,
                            onShiftPeriod = onShiftPeriod,
                            onOpenCreateDialog = onOpenCreateDialog,
                            onEventClick = onEventClick
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarInteractiveContent(
    events: List<CalendarEvent>,
    viewMode: CalendarViewMode,
    selectedDateUtcMillis: Long,
    onSetViewMode: (CalendarViewMode) -> Unit,
    onSelectDate: (Long) -> Unit,
    onJumpToToday: () -> Unit,
    onShiftPeriod: (Int) -> Unit,
    onOpenCreateDialog: (Long) -> Unit,
    onEventClick: (CalendarEvent) -> Unit
) {
    val todayUtcMillis = remember { SeitenWeltViewModel.todayUtcMidnightMillis() }
    val eventsByDayKey = remember(events) { events.groupBy { it.dayKey } }
    val selectedDayKey = remember(selectedDateUtcMillis) { utcMillisToDayKey(selectedDateUtcMillis) }
    val periodTitle = remember(viewMode, selectedDateUtcMillis) {
        formatPeriodTitle(viewMode, selectedDateUtcMillis)
    }

    val monthCells = remember(selectedDateUtcMillis) {
        buildMonthGridDays(selectedDateUtcMillis)
    }
    val weekDays = remember(selectedDateUtcMillis) {
        buildWeekDays(selectedDateUtcMillis)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // View Mode Toggle + Heute + + Neuer Termin quick bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.weight(1f)
                ) {
                    SegmentedButton(
                        selected = viewMode == CalendarViewMode.WEEK,
                        onClick = { onSetViewMode(CalendarViewMode.WEEK) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("calendar_view_week")
                    ) {
                        Text(stringResource(R.string.calendar_view_week))
                    }
                    SegmentedButton(
                        selected = viewMode == CalendarViewMode.MONTH,
                        onClick = { onSetViewMode(CalendarViewMode.MONTH) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("calendar_view_month")
                    ) {
                        Text(stringResource(R.string.calendar_view_month))
                    }
                }

                FilledTonalButton(
                    onClick = onJumpToToday,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("calendar_today_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Today,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.calendar_today_button))
                }
            }
        }

        // Period Navigation Header (< Dezember 2026 >)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { onShiftPeriod(-1) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("calendar_prev_period_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.calendar_prev_period_cd)
                        )
                    }

                    Text(
                        text = periodTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = { onShiftPeriod(1) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("calendar_next_period_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.calendar_next_period_cd)
                        )
                    }
                }
            }
        }

        // Calendar Grid (Month or Week Strip)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WeekdayHeaderRow()

                    if (viewMode == CalendarViewMode.MONTH) {
                        monthCells.chunked(7).forEach { weekRow ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                weekRow.forEach { cell ->
                                    val dayEvents = eventsByDayKey[cell.dayKey].orEmpty()
                                    CalendarDayCell(
                                        dayNumber = cell.dayOfMonth,
                                        isCurrentMonth = cell.isCurrentMonth,
                                        isToday = cell.utcMillis == todayUtcMillis,
                                        isSelected = cell.utcMillis == selectedDateUtcMillis,
                                        dayEvents = dayEvents,
                                        onClick = { onSelectDate(cell.utcMillis) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            weekDays.forEach { cell ->
                                val dayEvents = eventsByDayKey[cell.dayKey].orEmpty()
                                CalendarDayCell(
                                    dayNumber = cell.dayOfMonth,
                                    isCurrentMonth = true,
                                    isToday = cell.utcMillis == todayUtcMillis,
                                    isSelected = cell.utcMillis == selectedDateUtcMillis,
                                    dayEvents = dayEvents,
                                    onClick = { onSelectDate(cell.utcMillis) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Events List for Selected Day (Month Mode) or Full 7-Day Agenda (Week Mode)
        if (viewMode == CalendarViewMode.MONTH) {
            val selectedDayEvents = eventsByDayKey[selectedDayKey].orEmpty()
            item {
                DayAgendaHeaderRow(
                    title = formatSelectedDayTitle(selectedDateUtcMillis, todayUtcMillis),
                    onAddClick = { onOpenCreateDialog(selectedDateUtcMillis) }
                )
            }

            if (selectedDayEvents.isEmpty()) {
                item {
                    EmptyDayCard(
                        message = stringResource(R.string.calendar_no_events_day),
                        onCreateClick = { onOpenCreateDialog(selectedDateUtcMillis) }
                    )
                }
            } else {
                items(selectedDayEvents, key = { it.id }) { event ->
                    CalendarEventCard(
                        event = event,
                        onClick = { onEventClick(event) }
                    )
                }
            }
        } else {
            val weekTotalEvents = weekDays.sumOf { eventsByDayKey[it.dayKey]?.size ?: 0 }
            if (weekTotalEvents == 0) {
                item {
                    EmptyDayCard(
                        message = stringResource(R.string.calendar_no_events_week),
                        onCreateClick = { onOpenCreateDialog(selectedDateUtcMillis) }
                    )
                }
            }

            weekDays.forEach { dayCell ->
                val dayEvents = eventsByDayKey[dayCell.dayKey].orEmpty()
                val isSelected = dayCell.utcMillis == selectedDateUtcMillis
                if (dayEvents.isNotEmpty() || isSelected) {
                    item(key = "week_header_${dayCell.dayKey}") {
                        DayAgendaHeaderRow(
                            title = formatSelectedDayTitle(dayCell.utcMillis, todayUtcMillis),
                            isHighlighted = isSelected,
                            onAddClick = { onOpenCreateDialog(dayCell.utcMillis) }
                        )
                    }
                    if (dayEvents.isEmpty()) {
                        item(key = "week_empty_${dayCell.dayKey}") {
                            EmptyDayCard(
                                message = stringResource(R.string.calendar_no_events_day),
                                onCreateClick = { onOpenCreateDialog(dayCell.utcMillis) }
                            )
                        }
                    } else {
                        items(dayEvents, key = { "week_${dayCell.dayKey}_${it.id}" }) { event ->
                            CalendarEventCard(
                                event = event,
                                onClick = { onEventClick(event) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekdayHeaderRow() {
    val weekdays = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        weekdays.forEach { label ->
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CalendarDayCell(
    dayNumber: Int,
    isCurrentMonth: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    dayEvents: List<CalendarEvent>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.surface
    }
    val textColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        isToday -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val border = if (isToday && !isSelected) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        null
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = border,
        modifier = modifier
            .height(50.dp)
            .alpha(if (isCurrentMonth) 1f else 0.35f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("calendar_day_cell_$dayNumber")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 4.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = dayNumber.toString(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                color = textColor
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                dayEvents.take(3).forEach { event ->
                    val dotColor = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        colorForGoogleColorId(event.colorId, MaterialTheme.colorScheme.primary)
                    }
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }
        }
    }
}

@Composable
private fun DayAgendaHeaderRow(
    title: String,
    isHighlighted: Boolean = false,
    onAddClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = if (isHighlighted) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onBackground
            },
            modifier = Modifier.weight(1f)
        )
        TextButton(
            onClick = onAddClick,
            modifier = Modifier.testTag("calendar_day_quick_add_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.calendar_add_event_fab))
        }
    }
}

@Composable
private fun EmptyDayCard(
    message: String,
    onCreateClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onCreateClick) {
                Text(stringResource(R.string.calendar_dialog_create))
            }
        }
    }
}

@Composable
private fun CalendarEventCard(
    event: CalendarEvent,
    onClick: () -> Unit
) {
    val accentColor = colorForGoogleColorId(event.colorId, MaterialTheme.colorScheme.primary)
    val categoryLabel = CalendarColorCategory.fromColorId(event.colorId)
        .takeIf { it != CalendarColorCategory.STANDARD }
        ?.label

    val reminderText = when {
        event.usesDefaultReminder -> stringResource(R.string.calendar_reminder_default)
        event.reminderMinutes != null -> {
            CalendarReminderOption.entries.firstOrNull { it.minutes == event.reminderMinutes }?.label
                ?: stringResource(R.string.calendar_reminder_custom_minutes, event.reminderMinutes)
        }
        else -> null
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("calendar_event_card_${event.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accentColor)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accentColor.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = event.timeRange,
                                style = MaterialTheme.typography.labelMedium,
                                color = accentColor
                            )
                        }
                    }

                    if (categoryLabel != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = categoryLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (event.location.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = event.location,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (event.description.isNotBlank()) {
                    Text(
                        text = event.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (reminderText != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = reminderText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarConnectCard(
    title: String,
    subtitle: String,
    onConnectClick: () -> Unit,
    onOpenWebClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val darkTheme = isSystemInDarkTheme()
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (darkTheme) CalendarBadgeBgDark else CalendarBadgeBgLight,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = if (darkTheme) CalendarAccentBlueDark else CalendarAccentBlueLight,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onConnectClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("calendar_connect_button")
                ) {
                    Text(stringResource(R.string.calendar_connect_button))
                }

                OutlinedButton(
                    onClick = onOpenWebClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("calendar_open_web_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInBrowser,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(stringResource(R.string.calendar_open_web_button))
                }
            }
        }
    }
}

private data class DayGridCell(
    val utcMillis: Long,
    val dayKey: String,
    val dayOfMonth: Int,
    val isCurrentMonth: Boolean
)

private fun utcMillisToDayKey(utcMillis: Long): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return fmt.format(Date(utcMillis))
}

private fun buildMonthGridDays(anchorUtcMillis: Long): List<DayGridCell> {
    val utc = TimeZone.getTimeZone("UTC")
    val anchorCal = Calendar.getInstance(utc).apply { timeInMillis = anchorUtcMillis }
    val targetMonth = anchorCal.get(Calendar.MONTH)
    val targetYear = anchorCal.get(Calendar.YEAR)

    val firstOfMonth = Calendar.getInstance(utc).apply {
        clear()
        set(targetYear, targetMonth, 1)
    }
    val dayOfWeek = firstOfMonth.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2 .. Sat=7
    val leadingDays = (dayOfWeek - Calendar.MONDAY + 7) % 7
    val daysInMonth = firstOfMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
    val totalCells = if (leadingDays + daysInMonth > 35) 42 else 35

    val cursor = Calendar.getInstance(utc).apply {
        timeInMillis = firstOfMonth.timeInMillis
        add(Calendar.DAY_OF_MONTH, -leadingDays)
    }

    val cells = ArrayList<DayGridCell>(totalCells)
    repeat(totalCells) {
        val millis = cursor.timeInMillis
        cells.add(
            DayGridCell(
                utcMillis = millis,
                dayKey = utcMillisToDayKey(millis),
                dayOfMonth = cursor.get(Calendar.DAY_OF_MONTH),
                isCurrentMonth = cursor.get(Calendar.MONTH) == targetMonth &&
                    cursor.get(Calendar.YEAR) == targetYear
            )
        )
        cursor.add(Calendar.DAY_OF_MONTH, 1)
    }
    return cells
}

private fun buildWeekDays(anchorUtcMillis: Long): List<DayGridCell> {
    val utc = TimeZone.getTimeZone("UTC")
    val cal = Calendar.getInstance(utc).apply {
        timeInMillis = anchorUtcMillis
        firstDayOfWeek = Calendar.MONDAY
    }
    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
    val offsetFromMonday = (dayOfWeek - Calendar.MONDAY + 7) % 7
    cal.add(Calendar.DAY_OF_MONTH, -offsetFromMonday)

    val cells = ArrayList<DayGridCell>(7)
    repeat(7) {
        val millis = cal.timeInMillis
        cells.add(
            DayGridCell(
                utcMillis = millis,
                dayKey = utcMillisToDayKey(millis),
                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
                isCurrentMonth = true
            )
        )
        cal.add(Calendar.DAY_OF_MONTH, 1)
    }
    return cells
}

private fun formatPeriodTitle(viewMode: CalendarViewMode, anchorUtcMillis: Long): String {
    val utc = TimeZone.getTimeZone("UTC")
    return if (viewMode == CalendarViewMode.MONTH) {
        SimpleDateFormat("MMMM yyyy", Locale.GERMAN).apply {
            timeZone = utc
        }.format(Date(anchorUtcMillis)).replaceFirstChar { it.uppercase(Locale.GERMAN) }
    } else {
        val weekDays = buildWeekDays(anchorUtcMillis)
        val start = weekDays.first().utcMillis
        val end = weekDays.last().utcMillis
        val cal = Calendar.getInstance(utc).apply {
            timeInMillis = anchorUtcMillis
            firstDayOfWeek = Calendar.MONDAY
            minimalDaysInFirstWeek = 4
        }
        val kw = cal.get(Calendar.WEEK_OF_YEAR)
        val startFmt = SimpleDateFormat("d. MMM", Locale.GERMAN).apply { timeZone = utc }
        val endFmt = SimpleDateFormat("d. MMM yyyy", Locale.GERMAN).apply { timeZone = utc }
        "${startFmt.format(Date(start))} – ${endFmt.format(Date(end))} · KW $kw"
    }
}

private fun formatSelectedDayTitle(dateUtcMillis: Long, todayUtcMillis: Long): String {
    val utc = TimeZone.getTimeZone("UTC")
    val dayDiff = ((dateUtcMillis - todayUtcMillis) / (24L * 60L * 60L * 1000L)).toInt()
    val shortDate = SimpleDateFormat("EE., d. MMM", Locale.GERMAN).apply { timeZone = utc }
        .format(Date(dateUtcMillis))
    return when (dayDiff) {
        0 -> "Heute · $shortDate"
        1 -> "Morgen · $shortDate"
        else -> SimpleDateFormat("EEEE, d. MMMM", Locale.GERMAN).apply { timeZone = utc }
            .format(Date(dateUtcMillis))
    }
}
