package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.local.AppBrandingManager
import com.example.data.local.StoredGoogleAccount
import com.example.data.model.Bookmark
import com.example.data.model.BookmarkCategory
import com.example.data.model.HistoryEntry
import com.example.data.repository.TodayDeviceEvent
import com.example.ui.state.SeitenWeltViewModel
import com.example.ui.theme.CalendarAccentBlueDark
import com.example.ui.theme.CalendarAccentBlueLight
import com.example.ui.theme.CalendarBadgeBgDark
import com.example.ui.theme.CalendarBadgeBgLight
import com.example.ui.theme.CalendarBadgeTextDark
import com.example.ui.theme.CalendarBadgeTextLight
import com.example.ui.theme.CalendarCardBorderDark
import com.example.ui.theme.CalendarCardBorderLight
import com.example.ui.theme.CalendarCardSurfaceDark
import com.example.ui.theme.CalendarCardSurfaceLight
import com.example.ui.theme.CalendarIconBoxEndDark
import com.example.ui.theme.CalendarIconBoxEndLight
import com.example.ui.theme.CalendarIconBoxStartDark
import com.example.ui.theme.CalendarIconBoxStartLight
import com.example.ui.theme.FolderSafeAccentDark
import com.example.ui.theme.FolderSafeAccentLight
import com.example.ui.theme.FolderSafeBadgeTextLight
import com.example.ui.theme.FolderSafeContainerDark
import com.example.ui.theme.FolderSafeContainerLight
import com.example.ui.theme.FolderShoppenAccentDark
import com.example.ui.theme.FolderShoppenAccentLight
import com.example.ui.theme.FolderShoppenBadgeTextLight
import com.example.ui.theme.FolderShoppenContainerDark
import com.example.ui.theme.FolderShoppenContainerLight
import com.example.ui.theme.FolderTvAccentDark
import com.example.ui.theme.FolderTvAccentLight
import com.example.ui.theme.FolderTvBadgeTextLight
import com.example.ui.theme.FolderTvContainerDark
import com.example.ui.theme.FolderTvContainerLight
import com.example.ui.theme.GmailAccentRedDark
import com.example.ui.theme.GmailAccentRedLight
import com.example.ui.theme.GmailBadgeBgDark
import com.example.ui.theme.GmailBadgeBgLight
import com.example.ui.theme.GmailBadgeTextDark
import com.example.ui.theme.GmailBadgeTextLight
import com.example.ui.theme.GmailCardBorderDark
import com.example.ui.theme.GmailCardBorderLight
import com.example.ui.theme.GmailCardSurfaceDark
import com.example.ui.theme.GmailCardSurfaceLight
import com.example.ui.theme.GmailIconBoxEndDark
import com.example.ui.theme.GmailIconBoxEndLight
import com.example.ui.theme.GmailIconBoxStartDark
import com.example.ui.theme.GmailIconBoxStartLight
import com.example.ui.theme.LottoActiveTabRed
import com.example.ui.theme.LottoCloverBadgeBgDark
import com.example.ui.theme.LottoCloverBadgeBgLight
import com.example.ui.theme.LottoCloverBadgeTextDark
import com.example.ui.theme.LottoCloverBadgeTextLight
import com.example.ui.theme.LottoCloverBorderDark
import com.example.ui.theme.LottoCloverBorderLight
import com.example.ui.theme.LottoCloverCardSurfaceDark
import com.example.ui.theme.LottoCloverCardSurfaceLight
import com.example.ui.theme.LottoCloverShimmerEndDark
import com.example.ui.theme.LottoCloverShimmerEndLight
import com.example.ui.theme.LottoCloverShimmerMidDark
import com.example.ui.theme.LottoCloverShimmerMidLight
import com.example.ui.theme.LottoCloverShimmerStartDark
import com.example.ui.theme.LottoCloverShimmerStartLight
import com.example.ui.theme.PureSurface
import com.example.ui.theme.SecureGreen
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DiscoverScreen(
    savedBookmarks: List<Bookmark>,
    sessionHistory: List<HistoryEntry>,
    hasCalendarPermission: Boolean,
    todayDeviceEvents: List<TodayDeviceEvent>,
    hasLottoWinAlert: Boolean,
    googleAccount: StoredGoogleAccount = StoredGoogleAccount(),
    isGoogleAuthBusy: Boolean = false,
    onGoogleSignInClick: () -> Unit = {},
    onTodayEventsStripClick: () -> Unit,
    onOpenUrl: (url: String, titleHint: String?) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenMail: () -> Unit,
    onOpenLotto: () -> Unit,
    onOpenNotizen: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenSafeFolder: () -> Unit,
    onOpenShoppenFolder: () -> Unit,
    onOpenTvFolder: () -> Unit,
    onAddBookmarkClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var omniboxInput by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<BookmarkCategory?>(null) }
    val darkTheme = isSystemInDarkTheme()

    var customBannerBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var customLogoBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    val logoVersion by AppBrandingManager.logoVersion.collectAsState()
    val activeIconVariant by AppBrandingManager.activeVariant.collectAsState()
    LaunchedEffect(Unit) {
        AppBrandingManager.getSelectedVariant(context)
        customBannerBitmap = loadCustomBannerBitmap(context)
    }
    LaunchedEffect(logoVersion) {
        customLogoBitmap = AppBrandingManager.loadCustomLogoBitmap(context)
    }
    val bannerPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedBitmap = saveCustomBannerFromUri(context, uri)
                if (savedBitmap != null) {
                    customBannerBitmap = savedBitmap
                }
            }
        }
    }
    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedLogo = AppBrandingManager.saveCustomLogoFromUri(context, uri)
                if (savedLogo != null) {
                    customLogoBitmap = savedLogo
                }
            }
        }
    }

    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            val now = System.currentTimeMillis()
            currentTimeMillis = now
            val millisIntoMinute = now % 60_000L
            val delayUntilNextMinute = (60_000L - millisIntoMinute).coerceIn(500L, 60_000L)
            delay(delayUntilNextMinute + 50L)
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                currentTimeMillis = System.currentTimeMillis()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.GERMANY) }
    val dateFormatter = remember { SimpleDateFormat("EE, d. MMM", Locale.GERMANY) }
    val formattedTime = remember(currentTimeMillis) { timeFormatter.format(Date(currentTimeMillis)) }
    val formattedDate = remember(currentTimeMillis) { dateFormatter.format(Date(currentTimeMillis)) }

    val filteredBookmarks = remember(savedBookmarks, selectedCategory) {
        if (selectedCategory == null) savedBookmarks
        else savedBookmarks.filter { it.category == selectedCategory?.label }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { logoPickerLauncher.launch("image/*") }
                                .testTag("discover_header_logo_button")
                        ) {
                            val headerLogo = customLogoBitmap
                            if (headerLogo != null) {
                                Image(
                                    bitmap = headerLogo,
                                    contentDescription = stringResource(R.string.discover_logo_cd),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = activeIconVariant.previewDrawableRes),
                                    contentDescription = stringResource(R.string.discover_logo_cd),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.56f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(2.dp)
                                    .size(16.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoCamera,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.discover_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.discover_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier.testTag("discover_header_clock")
                        ) {
                            Text(
                                text = formattedTime,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = formattedDate,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("open_settings_button")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = stringResource(R.string.discover_settings_cd),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Top-right Google Account Sign-In / Connected Pill
                if (false) { Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (googleAccount.isSignedIn) {
                            if (darkTheme) CalendarCardSurfaceDark else CalendarCardSurfaceLight
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        tonalElevation = 2.dp,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (googleAccount.isSignedIn) {
                                SecureGreen.copy(alpha = 0.5f)
                            } else {
                                (if (darkTheme) CalendarAccentBlueDark else CalendarAccentBlueLight).copy(alpha = 0.45f)
                            }
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable(
                                enabled = !isGoogleAuthBusy,
                                onClick = {
                                    if (googleAccount.isSignedIn) onOpenSettings() else onGoogleSignInClick()
                                }
                            )
                            .testTag("discover_google_login_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isGoogleAuthBusy) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else if (googleAccount.isSignedIn) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = SecureGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = if (darkTheme) CalendarAccentBlueDark else CalendarAccentBlueLight,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = when {
                                    isGoogleAuthBusy -> stringResource(R.string.google_login_in_progress)
                                    googleAccount.isSignedIn -> googleAccount.label.ifBlank {
                                        stringResource(R.string.google_account_connected_fallback)
                                    }
                                    else -> stringResource(R.string.google_login_button)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 240.dp)
                            )
                        }
                    }
                }
            }}
        }

        // Hero Search / URL Omnibox Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                                )
                            )
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = omniboxInput,
                        onValueChange = { omniboxInput = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.discover_omnibox_hint),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            if (omniboxInput.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        onOpenUrl(omniboxInput, null)
                                        omniboxInput = ""
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("discover_go_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = stringResource(R.string.discover_go_cd),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Go
                        ),
                        keyboardActions = KeyboardActions(
                            onGo = {
                                if (omniboxInput.isNotBlank()) {
                                    onOpenUrl(omniboxInput, null)
                                    omniboxInput = ""
                                }
                            }
                        ),
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("discover_omnibox_input")
                    )
                }
            }
        }

        // Elegant Banner Image Card with custom gallery picker
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .testTag("discover_banner_card")
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    val customBanner = customBannerBitmap
                    if (customBanner != null) {
                        Image(
                            bitmap = customBanner,
                            contentDescription = stringResource(R.string.discover_banner_cd),
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(390.dp)
                                .clip(RoundedCornerShape(24.dp))
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.discover_banner),
                            contentDescription = stringResource(R.string.discover_banner_cd),
                            contentScale = ContentScale.Crop,
                            alignment = BiasAlignment(0f, -0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(390.dp)
                                .clip(RoundedCornerShape(24.dp))
                        )
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (customBanner != null) {
                            Surface(
                                onClick = {
                                    scope.launch {
                                        clearCustomBanner(context)
                                        customBannerBitmap = null
                                    }
                                },
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.48f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("discover_banner_reset_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestartAlt,
                                        contentDescription = stringResource(R.string.discover_banner_reset_cd),
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = { bannerPickerLauncher.launch("image/*") },
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.52f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.38f)),
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("discover_banner_pick_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoCamera,
                                    contentDescription = stringResource(R.string.discover_banner_pick_cd),
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Integrated Apps Section (Google Calendar, Gmail, WireGuard, 2FAS Auth, Shoppen)
        item {
            val allDayLabel = stringResource(R.string.discover_today_events_all_day)
            val formattedEventsSummary = remember(todayDeviceEvents, allDayLabel) {
                todayDeviceEvents.joinToString(separator = " • ") { event ->
                    if (event.isAllDay) {
                        "$allDayLabel ${event.title}"
                    } else {
                        "${event.formattedTime} ${event.title}"
                    }
                }
            }
            val stripText = when {
                !hasCalendarPermission -> stringResource(R.string.discover_today_events_permission)
                todayDeviceEvents.isEmpty() -> stringResource(R.string.discover_today_events_empty)
                else -> stringResource(R.string.discover_today_events_prefix, formattedEventsSummary)
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.discover_apps_title),
                    style = MaterialTheme.typography.titleLarge
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onTodayEventsStripClick)
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .testTag("discover_today_events_strip"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EventNote,
                        contentDescription = null,
                        tint = if (hasCalendarPermission && todayDeviceEvents.isNotEmpty()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(15.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = stripText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (hasCalendarPermission && todayDeviceEvents.isNotEmpty()) {
                                FontWeight.Medium
                            } else {
                                FontWeight.Normal
                            },
                            color = if (hasCalendarPermission && todayDeviceEvents.isNotEmpty()) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                            },
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                val calendarCardBg = if (darkTheme) CalendarCardSurfaceDark else CalendarCardSurfaceLight
                val calendarBorderColor = if (darkTheme) CalendarCardBorderDark else CalendarCardBorderLight
                val calendarIconTint = if (darkTheme) CalendarAccentBlueDark else CalendarAccentBlueLight
                val calendarIconBrush = Brush.linearGradient(
                    colors = listOf(
                        if (darkTheme) CalendarIconBoxStartDark else CalendarIconBoxStartLight,
                        if (darkTheme) CalendarIconBoxEndDark else CalendarIconBoxEndLight
                    )
                )
                IntegratedAppCard(
                    title = stringResource(R.string.calendar_app_name),
                    subtitle = stringResource(R.string.calendar_app_subtitle),
                    icon = Icons.Rounded.CalendarMonth,
                    containerColor = if (darkTheme) CalendarIconBoxStartDark else CalendarIconBoxStartLight,
                    iconTint = calendarIconTint,
                    cardContainerColor = calendarCardBg,
                    cardBorder = BorderStroke(
                        width = 1.5.dp,
                        color = calendarBorderColor.copy(alpha = if (darkTheme) 0.55f else 0.45f)
                    ),
                    iconBoxBrush = calendarIconBrush,
                    iconBoxBorder = BorderStroke(
                        width = 1.dp,
                        color = calendarBorderColor.copy(alpha = 0.4f)
                    ),
                    badgeContainerColor = if (darkTheme) CalendarBadgeBgDark else CalendarBadgeBgLight,
                    badgeContentColor = if (darkTheme) CalendarBadgeTextDark else CalendarBadgeTextLight,
                    testTag = "discover_google_calendar_app_card",
                    onClick = onOpenCalendar
                )

                val gmailCardBg = if (darkTheme) GmailCardSurfaceDark else GmailCardSurfaceLight
                val gmailBorderColor = if (darkTheme) GmailCardBorderDark else GmailCardBorderLight
                val gmailIconTint = if (darkTheme) GmailAccentRedDark else GmailAccentRedLight
                val gmailIconBrush = Brush.linearGradient(
                    colors = listOf(
                        if (darkTheme) GmailIconBoxStartDark else GmailIconBoxStartLight,
                        if (darkTheme) GmailIconBoxEndDark else GmailIconBoxEndLight
                    )
                )
                IntegratedAppCard(
                    title = stringResource(R.string.mail_app_name),
                    subtitle = stringResource(R.string.mail_app_subtitle),
                    icon = Icons.Rounded.Mail,
                    containerColor = if (darkTheme) GmailIconBoxStartDark else GmailIconBoxStartLight,
                    iconTint = gmailIconTint,
                    cardContainerColor = gmailCardBg,
                    cardBorder = BorderStroke(
                        width = 1.5.dp,
                        color = gmailBorderColor.copy(alpha = if (darkTheme) 0.55f else 0.45f)
                    ),
                    iconBoxBrush = gmailIconBrush,
                    iconBoxBorder = BorderStroke(
                        width = 1.dp,
                        color = gmailBorderColor.copy(alpha = 0.4f)
                    ),
                    badgeContainerColor = if (darkTheme) GmailBadgeBgDark else GmailBadgeBgLight,
                    badgeContentColor = if (darkTheme) GmailBadgeTextDark else GmailBadgeTextLight,
                    testTag = "discover_gmail_app_card",
                    onClick = onOpenMail
                )
               Spacer(modifier = Modifier.height(10.dp))

                    IntegratedAppCard(
                        title = "GMX Mail",
                        subtitle = "GMX Postfach öffnen",
                        icon = Icons.Rounded.Mail,
                        containerColor = if (darkTheme) GmailIconBoxStartDark else GmailIconBoxStartLight,
                        iconTint = gmailIconTint,
                        cardContainerColor = gmailCardBg,
                        cardBorder = BorderStroke(
                            width = 1.5.dp,
                            color = gmailBorderColor.copy(alpha = if (darkTheme) 0.55f else 0.45f)
                        ),
                        iconBoxBrush = gmailIconBrush,
                        iconBoxBorder = BorderStroke(
                            width = 1.dp,
                            color = gmailBorderColor.copy(alpha = 0.4f)
                        ),
                        badgeContainerColor = if (darkTheme) GmailBadgeBgDark else GmailBadgeBgLight,
                        badgeContentColor = if (darkTheme) GmailBadgeTextDark else GmailBadgeTextLight,
                        testTag = "discover_gmx_app_card",
                        onClick = { onOpenUrl("https://" + "www.gmx" + ".net", "GMX Mail") }
                    )
                val lottoCardBg = if (darkTheme) LottoCloverCardSurfaceDark else LottoCloverCardSurfaceLight
                val lottoBorderColor = if (darkTheme) LottoCloverBorderDark else LottoCloverBorderLight
                val lottoShimmerBrush = Brush.linearGradient(
                    colors = listOf(
                        if (darkTheme) LottoCloverShimmerStartDark else LottoCloverShimmerStartLight,
                        if (darkTheme) LottoCloverShimmerMidDark else LottoCloverShimmerMidLight,
                        if (darkTheme) LottoCloverShimmerEndDark else LottoCloverShimmerEndLight
                    )
                )
                IntegratedAppCard(
                    title = stringResource(R.string.lotto_app_name),
                    subtitle = stringResource(R.string.lotto_app_subtitle),
                    icon = Icons.Rounded.ConfirmationNumber,
                    containerColor = if (darkTheme) LottoCloverShimmerStartDark else LottoCloverShimmerStartLight,
                    iconTint = lottoBorderColor,
                    cardContainerColor = lottoCardBg,
                    cardBorder = BorderStroke(
                        width = 1.25.dp,
                        color = lottoBorderColor.copy(alpha = 0.42f)
                    ),
                    iconBoxBrush = lottoShimmerBrush,
                    iconBoxBorder = BorderStroke(
                        width = 1.dp,
                        color = lottoBorderColor.copy(alpha = 0.55f)
                    ),
                    customIconContent = {
                        Image(
                            painter = painterResource(id = R.drawable.ic_clover_four_leaf),
                            contentDescription = stringResource(R.string.lotto_clover_cd),
                            modifier = Modifier.size(30.dp)
                        )
                    },
                    badgeText = if (hasLottoWinAlert) stringResource(R.string.discover_lotto_win_badge) else null,
                    badgeContainerColor = if (hasLottoWinAlert) {
                        LottoActiveTabRed
                    } else if (darkTheme) {
                        LottoCloverBadgeBgDark
                    } else {
                        LottoCloverBadgeBgLight
                    },
                    badgeContentColor = if (hasLottoWinAlert) {
                        PureSurface
                    } else if (darkTheme) {
                        LottoCloverBadgeTextDark
                    } else {
                        LottoCloverBadgeTextLight
                    },
                    testTag = "discover_lotto_app_card",
                    onClick = onOpenLotto
                )
                // 1. NEU: Notizen & Blog (Gelb / Amber mit Bleistift-Symbol)
            val notesAccent = Color(0xFFFBBF24)
            val notesBg = if (darkTheme) Color(0xFF2B2310) else Color(0xFFFEF3C7)
            IntegratedAppCard(
                title = "Notizen & Blog",
                subtitle = "Eigene Texte & Gedanken schreiben und dauerhaft speichern",
                icon = Icons.Rounded.Edit,
                containerColor = notesAccent.copy(alpha = 0.22f),
                iconTint = notesAccent,
                cardContainerColor = notesBg,
                cardBorder = BorderStroke(1.5.dp, notesAccent.copy(alpha = if (darkTheme) 0.55f else 0.45f)),
                iconBoxBrush = Brush.linearGradient(
                    listOf(notesAccent.copy(alpha = 0.35f), notesAccent.copy(alpha = 0.15f))
                ),
                iconBoxBorder = BorderStroke(1.dp, notesAccent.copy(alpha = 0.5f)),
                badgeContainerColor = notesAccent.copy(alpha = 0.2f),
                badgeContentColor = notesAccent,
                testTag = "discover_notes_app_card",
                onClick = onOpenNotizen
            )

            // 2. Safe (Gold / Gelb hervorgehoben)
            val safeContainer = if (darkTheme) FolderSafeContainerDark else FolderSafeContainerLight
            val safeCardSurface = if (darkTheme) Color(0xFF2A1A08) else Color(0xFFFFFBEB)
            val safeBorderColor = if (darkTheme) FolderSafeAccentDark else Color(0xFFD97706)
            val safeIconTint = if (darkTheme) FolderSafeAccentDark else FolderSafeAccentLight
            val safeBadgeText = if (darkTheme) FolderSafeAccentDark else FolderSafeBadgeTextLight
            IntegratedAppCard(
                title = stringResource(R.string.safe_folder_name),
                subtitle = stringResource(R.string.safe_folder_subtitle),
                icon = Icons.Rounded.Lock,
                containerColor = safeContainer,
                iconTint = safeIconTint,
                cardContainerColor = safeCardSurface,
                cardBorder = BorderStroke(1.5.dp, safeBorderColor.copy(alpha = if (darkTheme) 0.6f else 0.6f)),
                iconBoxBrush = Brush.linearGradient(
                    listOf(safeBorderColor.copy(alpha = 0.28f), safeContainer)
                ),
                iconBoxBorder = BorderStroke(1.dp, safeBorderColor.copy(alpha = 0.5f)),
                badgeText = stringResource(R.string.discover_folder_apps_count, 2),
                badgeContainerColor = safeContainer,
                badgeContentColor = safeBadgeText,
                isFolder = true,
                testTag = "discover_safe_folder_card",
                onClick = onOpenSafeFolder
            )

            // 3. Shoppen (Orange hervorgehoben)
            val shoppenContainer = if (darkTheme) FolderShoppenContainerDark else FolderShoppenContainerLight
            val shoppenCardSurface = if (darkTheme) Color(0xFF2A1207) else Color(0xFFFFF7ED)
            val shoppenIconTint = if (darkTheme) FolderShoppenAccentDark else FolderShoppenAccentLight
            val shoppenBadgeText = if (darkTheme) FolderShoppenAccentDark else FolderShoppenBadgeTextLight
            IntegratedAppCard(
                title = stringResource(R.string.shoppen_folder_name),
                subtitle = stringResource(R.string.shoppen_folder_subtitle),
                icon = Icons.Rounded.ShoppingBag,
                containerColor = shoppenContainer,
                iconTint = shoppenIconTint,
                cardContainerColor = shoppenCardSurface,
                cardBorder = BorderStroke(1.5.dp, shoppenIconTint.copy(alpha = if (darkTheme) 0.6f else 0.6f)),
                iconBoxBrush = Brush.linearGradient(
                    listOf(shoppenIconTint.copy(alpha = 0.28f), shoppenContainer)
                ),
                iconBoxBorder = BorderStroke(1.dp, shoppenIconTint.copy(alpha = 0.5f)),
                badgeText = stringResource(R.string.discover_folder_apps_count, 5),
                badgeContainerColor = shoppenContainer,
                badgeContentColor = shoppenBadgeText,
                isFolder = true,
                testTag = "discover_shoppen_folder_card",
                onClick = onOpenShoppenFolder
            )

            // 4. TV (Pink / Magenta hervorgehoben)
            val tvContainer = if (darkTheme) FolderTvContainerDark else FolderTvContainerLight
            val tvCardSurface = if (darkTheme) Color(0xFF2A0E1E) else Color(0xFFFDF2F8)
            val tvIconTint = if (darkTheme) FolderTvAccentDark else FolderTvAccentLight
            val tvBadgeText = if (darkTheme) FolderTvAccentDark else FolderTvBadgeTextLight
            IntegratedAppCard(
                title = stringResource(R.string.tv_folder_name),
                subtitle = stringResource(R.string.tv_folder_subtitle),
                icon = Icons.Rounded.Tv,
                containerColor = tvContainer,
                iconTint = tvIconTint,
                cardContainerColor = tvCardSurface,
                cardBorder = BorderStroke(1.5.dp, tvIconTint.copy(alpha = if (darkTheme) 0.6f else 0.6f)),
                iconBoxBrush = Brush.linearGradient(
                    listOf(tvIconTint.copy(alpha = 0.28f), tvContainer)
                ),
                iconBoxBorder = BorderStroke(1.dp, tvIconTint.copy(alpha = 0.5f)),
                badgeText = stringResource(R.string.discover_folder_apps_count, 4),
                badgeContainerColor = tvContainer,
                badgeContentColor = tvBadgeText,
                isFolder = true,
                testTag = "discover_tv_folder_card",
                onClick = onOpenTvFolder
            )
       }

}      
        // Recent Session History Strip (only user's own visited pages)
        if (sessionHistory.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.discover_recent_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(sessionHistory, key = { it.url + it.visitedAtMillis }) { entry ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenUrl(entry.url, entry.title) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Public,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column {
                                        Text(
                                            text = entry.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = entry.domain,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // User's Own Saved Websites Section (no preset sites)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.discover_directory_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                    TextButton(
                        onClick = onAddBookmarkClick,
                        modifier = Modifier.testTag("discover_add_site_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(stringResource(R.string.bookmarks_add_fab))
                    }
                }

                if (savedBookmarks.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text(stringResource(R.string.discover_all_categories)) }
                        )
                        BookmarkCategory.entries.forEach { category ->
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = {
                                    selectedCategory = if (selectedCategory == category) null else category
                                },
                                label = { Text(category.label) }
                            )
                        }
                    }
                }
            }
        }

        if (filteredBookmarks.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmarks,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = stringResource(R.string.discover_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.discover_empty_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = onAddBookmarkClick,
                            modifier = Modifier.testTag("discover_empty_add_button")
                        ) {
                            Text(stringResource(R.string.bookmarks_add_fab))
                        }
                    }
                }
            }
        } else {
            items(filteredBookmarks, key = { it.id }) { bookmark ->
                PersonalSiteCard(
                    bookmark = bookmark,
                    onOpen = { onOpenUrl(bookmark.url, bookmark.title) }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PersonalSiteCard(
    bookmark: Bookmark,
    onOpen: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpen)
            .testTag("personal_site_${bookmark.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = bookmark.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = bookmark.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = SeitenWeltViewModel.extractHost(bookmark.url),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (bookmark.note.isNotBlank()) {
                    Text(
                        text = bookmark.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (bookmark.favorite) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary
                )
            }
        }
    }
}

@Composable
private fun IntegratedAppCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    iconTint: Color,
    testTag: String,
    cardContainerColor: Color = MaterialTheme.colorScheme.surface,
    cardBorder: BorderStroke? = null,
    iconBoxBrush: Brush? = null,
    iconBoxBorder: BorderStroke? = null,
    customIconContent: (@Composable () -> Unit)? = null,
    badgeText: String? = null,
    badgeContainerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    badgeContentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    isFolder: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardContainerColor,
        tonalElevation = 2.dp,
        border = cardBorder,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val iconShape = RoundedCornerShape(14.dp)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(iconShape)
                    .then(
                        if (iconBoxBrush != null) {
                            Modifier.background(iconBoxBrush)
                        } else {
                            Modifier.background(containerColor)
                        }
                    )
                    .then(
                        if (iconBoxBorder != null) {
                            Modifier.border(iconBoxBorder, iconShape)
                        } else {
                            Modifier
                        }
                    )
            ) {
                if (customIconContent != null) {
                    customIconContent()
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = badgeContainerColor
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = if (isFolder) 10.dp else 12.dp,
                        vertical = if (isFolder) 6.dp else 8.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = badgeText ?: stringResource(R.string.calendar_open_app),
                        style = if (isFolder) {
                            MaterialTheme.typography.labelMedium
                        } else {
                            MaterialTheme.typography.labelLarge
                        },
                        fontWeight = FontWeight.SemiBold,
                        color = badgeContentColor,
                        maxLines = 1,
                        softWrap = false
                    )
                    Icon(
                        imageVector = if (isFolder) {
                            Icons.Rounded.KeyboardArrowDown
                        } else {
                            Icons.AutoMirrored.Rounded.ArrowForward
                        },
                        contentDescription = null,
                        tint = badgeContentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

private const val BANNER_PREFS_NAME = "seitenwelt_banner_prefs"
private const val BANNER_PREFS_PATH_KEY = "banner_image_path"
private const val BANNER_FILE_NAME = "custom_discover_banner.jpg"
private const val BANNER_MAX_DIM_PX = 1600

private suspend fun loadCustomBannerBitmap(context: Context): ImageBitmap? = withContext(Dispatchers.IO) {
    try {
        val prefs = context.getSharedPreferences(BANNER_PREFS_NAME, Context.MODE_PRIVATE)
        val savedPath = prefs.getString(BANNER_PREFS_PATH_KEY, null)?.takeIf { it.isNotBlank() }
            ?: return@withContext null
        val file = File(savedPath)
        if (!file.exists()) return@withContext null
        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
    } catch (_: Throwable) {
        null
    }
}

private suspend fun saveCustomBannerFromUri(context: Context, uri: Uri): ImageBitmap? = withContext(Dispatchers.IO) {
    try {
        val decoded: Bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val width = info.size.width
                val height = info.size.height
                val maxSide = maxOf(width, height)
                if (maxSide > BANNER_MAX_DIM_PX && maxSide > 0) {
                    val scale = BANNER_MAX_DIM_PX.toFloat() / maxSide.toFloat()
                    decoder.setTargetSize(
                        (width * scale).toInt().coerceAtLeast(1),
                        (height * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            var inSampleSize = 1
            val maxSide = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            while (maxSide / inSampleSize > BANNER_MAX_DIM_PX) {
                inSampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null
        }

        val destFile = File(context.filesDir, BANNER_FILE_NAME)
        FileOutputStream(destFile).use { out ->
            decoded.compress(Bitmap.CompressFormat.JPEG, 90, out)
            out.flush()
        }

        context.getSharedPreferences(BANNER_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(BANNER_PREFS_PATH_KEY, destFile.absolutePath)
            .apply()

        decoded.asImageBitmap()
    } catch (_: Throwable) {
        null
    }
}

private suspend fun clearCustomBanner(context: Context) = withContext(Dispatchers.IO) {
    try {
        context.getSharedPreferences(BANNER_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(BANNER_PREFS_PATH_KEY)
            .apply()
        val file = File(context.filesDir, BANNER_FILE_NAME)
        if (file.exists()) {
            file.delete()
        }
    } catch (_: Throwable) {
        // Ignorieren
    }
}
