package com.example.ui

import com.example.ui.screens.NotizenScreen
import com.example.ui.screens.notebook.NotebookScreen
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Edit
import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.local.LocalAppPreferences
import com.example.data.local.LocalBackupManager
import com.example.data.model.Bookmark
import com.example.data.model.BookmarkCategory
import com.example.data.model.BrowserTab
import com.example.data.model.CalendarEvent
import com.example.data.model.LottoAutoWinMatch
import com.example.data.model.LottoEvaluator
import com.example.data.model.MailMessage
import com.example.data.repository.BookmarkRepository
import com.example.data.repository.DeviceCalendarReader
import com.example.data.repository.LottoTicketRepository
import com.example.data.repository.SafePinManager
import com.example.data.repository.TodayDeviceEvent
import com.example.ui.auth.clearGoogleCredentialState
import com.example.ui.auth.handleCalendarAuthorizationResult
import com.example.ui.auth.handleGmailAuthorizationResult
import com.example.ui.auth.handleGoogleWorkspaceAuthorizationResult
import com.example.ui.auth.requestCalendarAuthorization
import com.example.ui.auth.requestGmailAuthorization
import com.example.ui.auth.signInWithGoogleAndAuthorizeWorkspace
import com.example.ui.auth.trySilentWorkspaceAuthorization
import com.example.ui.components.BookmarkEditorDialog
import com.example.ui.components.CalendarEventEditorDialog
import com.example.ui.components.MailComposeDialog
import com.example.ui.components.MailDetailDialog
import com.example.ui.components.SafeFolderDialog
import com.example.ui.components.SafePinDialog
import com.example.ui.components.SafePinMode
import com.example.ui.components.ShoppenFolderDialog
import com.example.ui.components.TabsBottomSheet
import com.example.ui.components.TvFolderDialog
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.BrowserScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.LottoScreen
import com.example.ui.screens.MailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.state.AppDestination
import com.example.ui.state.SeitenWeltViewModel
import com.example.ui.state.UiState
import com.example.ui.theme.LottoActiveTabRed
import com.example.ui.theme.PureSurface
import kotlinx.coroutines.launch

@Composable
fun SeitenWeltApp() {
    SeitenWeltShell()
}

@Composable
private fun SeitenWeltShell() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val viewModel: SeitenWeltViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY fehlt in CreationExtras"
                }
                val bookmarkRepo = BookmarkRepository(app)
                val lottoRepo = LottoTicketRepository(app)
                val prefs = LocalAppPreferences(app)
                val backup = LocalBackupManager(app, bookmarkRepo, lottoRepo)
                SeitenWeltViewModel(
                    repository = bookmarkRepo,
                    lottoTicketRepository = lottoRepo,
                    localPreferences = prefs,
                    backupManager = backup
                )
            }
        }
    )

    val destination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeTabId by viewModel.activeTabId.collectAsStateWithLifecycle()
    val sessionHistory by viewModel.sessionHistory.collectAsStateWithLifecycle()
    val bookmarksState by viewModel.bookmarksState.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val isBackupBusy by viewModel.isBackupBusy.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val googleAccount by viewModel.googleAccountState.collectAsStateWithLifecycle()
    val isGoogleAuthBusy by viewModel.isGoogleAuthBusy.collectAsStateWithLifecycle()
    val isCalendarConnected by viewModel.isCalendarConnected.collectAsStateWithLifecycle()
    val isGmailConnected by viewModel.isGmailConnected.collectAsStateWithLifecycle()
    val calendarState by viewModel.calendarState.collectAsStateWithLifecycle()
    val calendarViewMode by viewModel.calendarViewMode.collectAsStateWithLifecycle()
    val selectedDateUtcMillis by viewModel.selectedDateUtcMillis.collectAsStateWithLifecycle()
    val isCalendarMutating by viewModel.isCalendarMutating.collectAsStateWithLifecycle()
    val mailState by viewModel.mailState.collectAsStateWithLifecycle()
    val mailSearchQuery by viewModel.mailSearchQuery.collectAsStateWithLifecycle()
    val isMailMutating by viewModel.isMailMutating.collectAsStateWithLifecycle()
    val lottoGameType by viewModel.lottoGameType.collectAsStateWithLifecycle()
    val lottoTicketRows by viewModel.lottoTicketRows.collectAsStateWithLifecycle()
    val lottoLosnummer by viewModel.lottoLosnummer.collectAsStateWithLifecycle()
    val lottoSpiel77Enabled by viewModel.lottoSpiel77Enabled.collectAsStateWithLifecycle()
    val lottoSuper6Enabled by viewModel.lottoSuper6Enabled.collectAsStateWithLifecycle()
    val lottoDrawResult by viewModel.lottoDrawResult.collectAsStateWithLifecycle()
    val lottoEvaluationSummary by viewModel.lottoEvaluationSummary.collectAsStateWithLifecycle()
    val lottoIsScanning by viewModel.lottoIsScanning.collectAsStateWithLifecycle()
    val lottoRawOcrText by viewModel.lottoRawOcrText.collectAsStateWithLifecycle()
    val lottoScannedImageUri by viewModel.lottoScannedImageUri.collectAsStateWithLifecycle()
    val lottoGeneratedRows by viewModel.lottoGeneratedRows.collectAsStateWithLifecycle()
    val lottoGeneratedLosnummer by viewModel.lottoGeneratedLosnummer.collectAsStateWithLifecycle()
    val lottoGeneratorRowCount by viewModel.lottoGeneratorRowCount.collectAsStateWithLifecycle()
    val savedLottoTicketsState by viewModel.savedLottoTicketsState.collectAsStateWithLifecycle()
    val isLottoMutating by viewModel.isLottoMutating.collectAsStateWithLifecycle()
    val lottoIsFetchingDraw by viewModel.lottoIsFetchingDraw.collectAsStateWithLifecycle()
    val lottoDrawMeta by viewModel.lottoDrawMeta.collectAsStateWithLifecycle()
    val selectedLottoYear by viewModel.selectedLottoYear.collectAsStateWithLifecycle()
    val availableLottoYears by viewModel.availableLottoYears.collectAsStateWithLifecycle()
    val allWinEntries by viewModel.allWinEntries.collectAsStateWithLifecycle()
    val annualLottoBalance by viewModel.annualLottoBalance.collectAsStateWithLifecycle()
    val autoWinMatches by viewModel.autoWinMatches.collectAsStateWithLifecycle()
    val pendingWinJump by viewModel.pendingWinJump.collectAsStateWithLifecycle()

    val activeTab = remember(tabs, activeTabId) {
        tabs.firstOrNull { it.id == activeTabId }
            ?: tabs.firstOrNull()
            ?: BrowserTab(id = "fallback_tab", url = "", title = "Neuer Tab")
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.uiMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Persistent WebView registry across tab/screen switches
    val webViewRegistry = remember { mutableStateMapOf<String, WebView>() }
    LaunchedEffect(tabs) {
        val activeIds = tabs.map { it.id }.toSet()
        val staleIds = webViewRegistry.keys.filter { it !in activeIds }
        staleIds.forEach { staleId ->
            webViewRegistry.remove(staleId)?.let { wv ->
                wv.stopLoading()
                (wv.parent as? ViewGroup)?.removeView(wv)
                wv.destroy()
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            webViewRegistry.values.forEach { wv ->
                wv.stopLoading()
                (wv.parent as? ViewGroup)?.removeView(wv)
                wv.destroy()
            }
            webViewRegistry.clear()
        }
    }

    var showTabsSheet by remember { mutableStateOf(false) }
    var showShoppenDialog by remember { mutableStateOf(false) }
    var showTvDialog by remember { mutableStateOf(false) }
    var zeigeNotizen by remember { mutableStateOf(false) }
    var safeDialogState by remember { mutableStateOf<SafeDialogState>(SafeDialogState.Closed) }
    var fullscreenCustomView by remember { mutableStateOf<View?>(null) }
    var fullscreenViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var calendarEditorMode by remember { mutableStateOf<CalendarEditorMode?>(null) }
    var selectedMailMessage by remember { mutableStateOf<MailMessage?>(null) }
    var mailComposeMode by remember { mutableStateOf<MailComposeMode?>(null) }
    var dialogState by remember { mutableStateOf<BookmarkDialogMode?>(null) }

    LaunchedEffect(destination) {
        if (destination != AppDestination.BROWSER && fullscreenCustomView != null) {
            val callback = fullscreenViewCallback
            fullscreenCustomView = null
            fullscreenViewCallback = null
            try {
                callback?.onCustomViewHidden()
            } catch (_: Exception) {
            }
        }
    }

    val savedSuccessMsg = stringResource(R.string.msg_bookmark_saved)
    val updatedSuccessMsg = stringResource(R.string.msg_bookmark_updated)
    val deletedSuccessMsg = stringResource(R.string.msg_bookmark_deleted)
    val calendarAuthCancelledMsg = stringResource(R.string.calendar_auth_cancelled)
    val calendarCreatedMsg = stringResource(R.string.calendar_msg_created)
    val calendarUpdatedMsg = stringResource(R.string.calendar_msg_updated)
    val calendarDeletedMsg = stringResource(R.string.calendar_msg_deleted)
    val mailAuthCancelledMsg = stringResource(R.string.mail_auth_cancelled)
    val mailSentMsg = stringResource(R.string.mail_msg_sent)
    val mailDeletedMsg = stringResource(R.string.mail_msg_deleted)
    val wireguardNotInstalledMsg = stringResource(R.string.wireguard_not_installed)
    val wireguardInstallActionLabel = stringResource(R.string.wireguard_install_action)
    val wireguardLaunchFailedMsg = stringResource(R.string.wireguard_launch_failed)
    val twofasNotInstalledMsg = stringResource(R.string.twofas_not_installed)
    val twofasLaunchFailedMsg = stringResource(R.string.twofas_launch_failed)
    val safePinSavedMsg = stringResource(R.string.safe_pin_saved_msg)
    val safePinUpdatedMsg = stringResource(R.string.safe_pin_updated_msg)
    val googleCalendarAppNotInstalledMsg = stringResource(R.string.google_calendar_app_not_installed)
    val googleCalendarAppLaunchFailedMsg = stringResource(R.string.google_calendar_app_launch_failed)
    val calendarPermissionSettingsMsg = stringResource(R.string.discover_today_events_permission_settings)
    val calendarSettingsActionLabel = stringResource(R.string.discover_today_events_settings_action)
    val lottoScanSuccessTemplate = stringResource(R.string.lotto_scan_success_game_msg)
    val lottoLabel6aus49 = stringResource(R.string.lotto_game_6aus49_label)
    val lottoLabelEurojackpot = stringResource(R.string.lotto_game_eurojackpot_label)
    val lottoScanEmptyMsg = stringResource(R.string.lotto_scan_empty_msg)
    val lottoScanErrorMsg = stringResource(R.string.lotto_scan_error_msg)
    val lottoTicketSavedMsg = stringResource(R.string.lotto_ticket_saved_msg)
    val lottoTicketUpdatedMsg = stringResource(R.string.lotto_ticket_updated_msg)
    val lottoTicketDeletedMsg = stringResource(R.string.lotto_ticket_deleted_msg)
    val lottoTicketEvalSavedMsg = stringResource(R.string.lotto_ticket_eval_saved_msg)
    val lottoDrawFetchedMsg = stringResource(R.string.lotto_draw_fetched_msg)
    val lottoDrawFetchErrorMsg = stringResource(R.string.lotto_draw_fetch_error_msg)
    val lottoManualWinSavedMsg = stringResource(R.string.lotto_manual_win_saved_msg)
    val lottoWinEntryDeletedMsg = stringResource(R.string.lotto_win_entry_deleted_msg)
    val backupExportSuccessTemplate = stringResource(R.string.settings_backup_export_success)
    val backupExportErrorMsg = stringResource(R.string.settings_backup_export_error)
    val backupImportSuccessTemplate = stringResource(R.string.settings_backup_import_success)
    val backupImportErrorMsg = stringResource(R.string.settings_backup_import_error)
    val googleLoginSuccessFullMsg = stringResource(R.string.google_login_success_full)
    val googleLoginSuccessAccountOnlyMsg = stringResource(R.string.google_login_success_account_only)
    val googleLoginCancelledMsg = stringResource(R.string.google_login_cancelled)
    val googleLogoutSuccessMsg = stringResource(R.string.google_logout_success)

    var hasCalendarPermission by remember {
        mutableStateOf(DeviceCalendarReader.hasCalendarPermission(context))
    }
    var todayDeviceEvents by remember { mutableStateOf<List<TodayDeviceEvent>>(emptyList()) }
    var hasPromptedCalendarPermission by rememberSaveable { mutableStateOf(false) }
    var userTriggeredCalendarPrompt by remember { mutableStateOf(false) }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCalendarPermission = granted
        if (granted) {
            userTriggeredCalendarPrompt = false
            scope.launch {
                todayDeviceEvents = DeviceCalendarReader.loadTodayGoogleEvents(context)
            }
        } else {
            todayDeviceEvents = emptyList()
            if (userTriggeredCalendarPrompt) {
                userTriggeredCalendarPrompt = false
                scope.launch {
                    val result = snackbarHostState.showSnackbar(
                        message = calendarPermissionSettingsMsg,
                        actionLabel = calendarSettingsActionLabel
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        val settingsIntent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        try {
                            context.startActivity(settingsIntent)
                        } catch (_: ActivityNotFoundException) {
                            // Ignore if settings activity cannot be resolved
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(destination, hasCalendarPermission) {
        if (destination == AppDestination.DISCOVER) {
            if (!hasCalendarPermission && !hasPromptedCalendarPermission) {
                hasPromptedCalendarPermission = true
                userTriggeredCalendarPrompt = false
                try {
                    calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                } catch (_: Throwable) {
                    // Ignore if permission dialog cannot be launched
                }
            } else if (hasCalendarPermission) {
                todayDeviceEvents = try {
                    DeviceCalendarReader.loadTodayGoogleEvents(context)
                } catch (_: Throwable) {
                    emptyList()
                }
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val grantedNow = try {
                    DeviceCalendarReader.hasCalendarPermission(context)
                } catch (_: Throwable) {
                    false
                }
                hasCalendarPermission = grantedNow
                if (grantedNow) {
                    scope.launch {
                        todayDeviceEvents = try {
                            DeviceCalendarReader.loadTodayGoogleEvents(context)
                        } catch (_: Throwable) {
                            emptyList()
                        }
                    }
                } else {
                    todayDeviceEvents = emptyList()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val launchExternalApp: (
        packageName: String,
        notInstalledMsg: String?,
        launchFailedMsg: String,
        fallbackUrl: String?,
        fallbackTitle: String?
    ) -> Unit = { targetPackage, notInstalledMsg, launchFailedMsg, fallbackUrl, fallbackTitle ->
        val launchIntent = context.packageManager.getLaunchIntentForPackage(targetPackage)
        if (launchIntent != null) {
            try {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
            } catch (_: ActivityNotFoundException) {
                if (fallbackUrl != null) {
                    viewModel.openUrlInActiveTab(fallbackUrl, fallbackTitle)
                } else {
                    viewModel.emitUiMessage(launchFailedMsg)
                }
            }
        } else if (fallbackUrl != null) {
            viewModel.openUrlInActiveTab(fallbackUrl, fallbackTitle)
        } else if (notInstalledMsg != null) {
            scope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = notInstalledMsg,
                    actionLabel = wireguardInstallActionLabel
                )
                if (result == SnackbarResult.ActionPerformed) {
                    val marketIntent = Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("market://details?id=$targetPackage")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    try {
                        context.startActivity(marketIntent)
                    } catch (_: ActivityNotFoundException) {
                        val webIntent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://play.google.com/store/apps/details?id=$targetPackage")
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        try {
                            context.startActivity(webIntent)
                        } catch (_: ActivityNotFoundException) {
                            viewModel.emitUiMessage(launchFailedMsg)
                        }
                    }
                }
            }
        }
    }

    val calendarAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        handleCalendarAuthorizationResult(
            context = context,
            resultCode = activityResult.resultCode,
            data = activityResult.data,
            onTokenAcquired = { token ->
                viewModel.onCalendarTokenAcquired(token)
            },
            onCancelled = {
                viewModel.emitUiMessage(calendarAuthCancelledMsg)
            },
            onError = { errorMsg ->
                viewModel.emitUiMessage(errorMsg)
            }
        )
    }

    val connectGoogleCalendar: () -> Unit = {
        requestCalendarAuthorization(
            context = context,
            onTokenAcquired = { token ->
                viewModel.onCalendarTokenAcquired(token)
            },
            onResolutionRequired = { pendingIntent ->
                calendarAuthLauncher.launch(
                    IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                )
            },
            onError = { errorMsg ->
                viewModel.emitUiMessage(errorMsg)
            }
        )
    }

    val gmailAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        handleGmailAuthorizationResult(
            context = context,
            resultCode = activityResult.resultCode,
            data = activityResult.data,
            onTokenAcquired = { token ->
                viewModel.onGmailTokenAcquired(token)
            },
            onCancelled = {
                viewModel.emitUiMessage(mailAuthCancelledMsg)
            },
            onError = { errorMsg ->
                viewModel.emitUiMessage(errorMsg)
            }
        )
    }

    val connectGmail: () -> Unit = {
        requestGmailAuthorization(
            context = context,
            onTokenAcquired = { token ->
                viewModel.onGmailTokenAcquired(token)
            },
            onResolutionRequired = { pendingIntent ->
                gmailAuthLauncher.launch(
                    IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                )
            },
            onError = { errorMsg ->
                viewModel.emitUiMessage(errorMsg)
            }
        )
    }

    val googleWorkspaceAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        viewModel.setGoogleAuthBusy(false)
        handleGoogleWorkspaceAuthorizationResult(
            context = context,
            resultCode = activityResult.resultCode,
            data = activityResult.data,
            onTokenAcquired = { token ->
                viewModel.onGoogleWorkspaceTokenAcquired(
                    accessToken = token,
                    successMessage = googleLoginSuccessFullMsg
                )
            },
            onCancelled = { detail ->
                if (viewModel.googleAccountState.value.isSignedIn) {
                    viewModel.emitUiMessage(googleLoginSuccessAccountOnlyMsg)
                } else {
                    val msg = if (!detail.isNullOrBlank()) {
                        "Google-Anmeldung abgebrochen ($detail)."
                    } else {
                        googleLoginCancelledMsg
                    }
                    viewModel.emitUiMessage(msg)
                }
            },
            onError = { errorMsg ->
                viewModel.emitUiMessage(errorMsg)
            }
        )
    }

    val triggerGoogleSignIn: () -> Unit = {
        if (!isGoogleAuthBusy) {
            viewModel.setGoogleAuthBusy(true)
            scope.launch {
                try {
                    signInWithGoogleAndAuthorizeWorkspace(
                        context = context,
                        onAccountSignedIn = { email, displayName ->
                            viewModel.onGoogleAccountSignedIn(email, displayName)
                        },
                        onWorkspaceTokenAcquired = { token ->
                            viewModel.onGoogleWorkspaceTokenAcquired(
                                accessToken = token,
                                successMessage = googleLoginSuccessFullMsg
                            )
                        },
                        onWorkspaceResolutionRequired = { pendingIntent ->
                            try {
                                googleWorkspaceAuthLauncher.launch(
                                    IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                                )
                            } catch (t: Throwable) {
                                viewModel.setGoogleAuthBusy(false)
                                val detail = "${t::class.java.simpleName}: ${t.message ?: t.localizedMessage ?: "unbekannt"}"
                                viewModel.emitUiMessage("Google-Anmeldung abgebrochen ($detail).")
                            }
                        },
                        onCancelled = { detail ->
                            viewModel.setGoogleAuthBusy(false)
                            val msg = if (!detail.isNullOrBlank()) {
                                "Google-Anmeldung abgebrochen ($detail)."
                            } else {
                                googleLoginCancelledMsg
                            }
                            viewModel.emitUiMessage(msg)
                        },
                        onError = { errorMsg ->
                            viewModel.setGoogleAuthBusy(false)
                            viewModel.emitUiMessage(errorMsg)
                        }
                    )
                } catch (e: kotlinx.coroutines.CancellationException) {
                    viewModel.setGoogleAuthBusy(false)
                    throw e
                } catch (t: Throwable) {
                    viewModel.setGoogleAuthBusy(false)
                    val detail = "${t::class.java.simpleName}: ${t.message ?: t.localizedMessage ?: "unbekannt"}"
                    viewModel.emitUiMessage("Google-Anmeldung abgebrochen ($detail).")
                }
            }
        }
    }

    val triggerGoogleSignOut: () -> Unit = {
        scope.launch {
            clearGoogleCredentialState(context)
            viewModel.signOutGoogleAccount(googleLogoutSuccessMsg)
        }
    }

    LaunchedEffect(googleAccount.isSignedIn) {
        if (googleAccount.isSignedIn && (!viewModel.hasCalendarToken() || !viewModel.hasGmailToken())) {
            trySilentWorkspaceAuthorization(context) { token ->
                viewModel.onGoogleWorkspaceTokenAcquired(accessToken = token)
            }
        }
    }

    val savedBookmarks = (bookmarksState as? UiState.Success)?.data.orEmpty()
    val isCurrentUrlBookmarked = remember(savedBookmarks, activeTab.url) {
        activeTab.url.isNotBlank() && savedBookmarks.any { it.url.equals(activeTab.url, ignoreCase = true) }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        var isBottomBarVisible by remember { mutableStateOf(false) }

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight()
                ) {
                    SeitenWeltNavItems.entries.forEach { item ->
                        val selected = destination == item.destination
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.navigateTo(item.destination) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = stringResource(item.labelRes)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(item.labelRes),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
            ) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .pointerInput(isBottomBarVisible, useRail) {
                                if (!useRail && isBottomBarVisible) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(
                                            requireUnconsumed = false,
                                            pass = PointerEventPass.Initial
                                        )
                                        val up = waitForUpOrCancellation(pass = PointerEventPass.Initial)
                                        if (up != null) {
                                            val distance = (up.position - down.position).getDistance()
                                            if (distance < viewConfiguration.touchSlop) {
                                                isBottomBarVisible = false
                                            }
                                        }
                                    }
                                }
                            }
                    ) {
                        AnimatedVisibility(
                            visible = autoWinMatches.isNotEmpty(),
                            enter = expandVertically(tween(240)) + fadeIn(tween(240)),
                            exit = shrinkVertically(tween(200)) + fadeOut(tween(180))
                        ) {
                            LottoWinNotificationBanner(
                                matches = autoWinMatches,
                                onClick = { viewModel.onWinBannerClicked() }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                        when (destination) {
                    AppDestination.DISCOVER -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            DiscoverScreen(
                                savedBookmarks = savedBookmarks,
                                sessionHistory = sessionHistory,
                                hasCalendarPermission = hasCalendarPermission,
                                todayDeviceEvents = todayDeviceEvents,
                                hasLottoWinAlert = autoWinMatches.isNotEmpty(),
                                googleAccount = googleAccount,
                                isGoogleAuthBusy = isGoogleAuthBusy,
                                onGoogleSignInClick = triggerGoogleSignIn,
                                onTodayEventsStripClick = {
                                    if (!DeviceCalendarReader.hasCalendarPermission(context)) {
                                        hasCalendarPermission = false
                                        userTriggeredCalendarPrompt = true
                                        calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                                    } else {
                                        hasCalendarPermission = true
                                        launchExternalApp(
                                            "com.google.android.calendar",
                                            googleCalendarAppNotInstalledMsg,
                                            googleCalendarAppLaunchFailedMsg,
                                            null,
                                            null
                                        )
                                    }
                                },
                                onOpenUrl = { url, titleHint ->
                                    viewModel.openUrlInActiveTab(url, titleHint)
                                },
                                onOpenCalendar = {
                                    viewModel.navigateTo(AppDestination.CALENDAR)
                                },
                                onOpenMail = {
                                    viewModel.navigateTo(AppDestination.MAIL)
                                },
                                onOpenLotto = {
                                    viewModel.navigateTo(AppDestination.LOTTO)
                                },
                                onOpenNotizen = {
                            zeigeNotizen = true
                                },
                                onOpenSettings = {
                                    viewModel.navigateTo(AppDestination.SETTINGS)
                                },
                                onOpenSafeFolder = {
                                    safeDialogState = if (SafePinManager.hasPin(context)) {
                                        SafeDialogState.PinPrompt(SafePinMode.UNLOCK)
                                    } else {
                                        SafeDialogState.PinPrompt(SafePinMode.SETUP)
                                    }
                                },
                                onOpenShoppenFolder = {
                                    showShoppenDialog = true
                                },
                                onOpenTvFolder = {
                                    showTvDialog = true
                                },
                                onAddBookmarkClick = {
                                    dialogState = BookmarkDialogMode.Create()
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 840.dp)
                            )
                        }
                    }

                    AppDestination.BROWSER -> {
                        BrowserScreen(
                            activeTab = activeTab,
                            tabCount = tabs.size,
                            isCurrentUrlBookmarked = isCurrentUrlBookmarked,
                            webViewRegistry = webViewRegistry,
                            onNavigateUrl = { input ->
                                viewModel.openUrlInActiveTab(input)
                            },
                            onTabStateChanged = { tabId, url, title, progress, isLoading, canGoBack, canGoForward, errorMessage, clearError ->
                                viewModel.updateTabState(
                                    tabId = tabId,
                                    url = url,
                                    title = title,
                                    progress = progress,
                                    isLoading = isLoading,
                                    canGoBack = canGoBack,
                                    canGoForward = canGoForward,
                                    errorMessage = errorMessage,
                                    clearError = clearError
                                )
                            },
                            onRecordVisit = { url, title ->
                                viewModel.recordVisit(url, title)
                            },
                            onBookmarkClick = {
                                val existing = savedBookmarks.firstOrNull {
                                    it.url.equals(activeTab.url, ignoreCase = true)
                                }
                                dialogState = if (existing != null) {
                                    BookmarkDialogMode.Edit(existing)
                                } else {
                                    BookmarkDialogMode.Create(
                                        initialTitle = activeTab.title,
                                        initialUrl = activeTab.url,
                                        initialCategory = BookmarkCategory.ALLGEMEIN
                                    )
                                }
                            },
                            onOpenTabsSheet = { showTabsSheet = true },
                            onToggleDesktopMode = { viewModel.toggleDesktopMode(activeTab.id) },
                            onNavigateHome = { viewModel.navigateTo(AppDestination.DISCOVER) },
                            onShowCustomView = { view, callback ->
                                if (fullscreenCustomView != null) {
                                    try {
                                        callback.onCustomViewHidden()
                                    } catch (_: Exception) {
                                    }
                                } else {
                                    fullscreenCustomView = view
                                    fullscreenViewCallback = callback
                                }
                            },
                            onHideCustomView = {
                                val currentView = fullscreenCustomView
                                (currentView?.parent as? ViewGroup)?.removeView(currentView)
                                fullscreenCustomView = null
                                fullscreenViewCallback = null
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    AppDestination.BOOKMARKS -> {
                        BookmarksScreen(
                            bookmarksState = bookmarksState,
                            isMutating = isMutating,
                            onOpenBookmark = { bookmark ->
                                viewModel.openUrlInActiveTab(bookmark.url, bookmark.title)
                            },
                            onAddBookmarkClick = {
                                dialogState = BookmarkDialogMode.Create()
                            },
                            onEditBookmark = { bookmark ->
                                dialogState = BookmarkDialogMode.Edit(bookmark)
                            },
                            onToggleFavorite = { bookmark ->
                                viewModel.toggleFavorite(bookmark.id, !bookmark.favorite)
                            },
                            onDeleteBookmark = { bookmark ->
                                viewModel.deleteBookmark(bookmark.id, deletedSuccessMsg)
                            },
                            onNavigateBack = {
                                viewModel.navigateTo(AppDestination.DISCOVER)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    AppDestination.CALENDAR -> {
                        CalendarScreen(
                            calendarState = calendarState,
                            viewMode = calendarViewMode,
                            selectedDateUtcMillis = selectedDateUtcMillis,
                            isMutating = isCalendarMutating,
                            onConnectCalendar = connectGoogleCalendar,
                            onRefreshEvents = {
                                if (viewModel.hasCalendarToken()) {
                                    viewModel.refreshCalendarEvents()
                                } else {
                                    connectGoogleCalendar()
                                }
                            },
                            onSetViewMode = { viewModel.setCalendarViewMode(it) },
                            onSelectDate = { viewModel.selectCalendarDate(it) },
                            onJumpToToday = { viewModel.jumpCalendarToToday() },
                            onShiftPeriod = { viewModel.shiftCalendarPeriod(it) },
                            onOpenCreateDialog = { initialDate ->
                                calendarEditorMode = CalendarEditorMode.Create(initialDate)
                            },
                            onEventClick = { event ->
                                calendarEditorMode = CalendarEditorMode.Edit(event)
                            },
                            onOpenWebCalendar = { viewModel.openGoogleCalendarWeb() },
                            onNavigateBack = {
                                viewModel.navigateTo(AppDestination.DISCOVER)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    AppDestination.MAIL -> {
                        MailScreen(
                            mailState = mailState,
                            searchQuery = mailSearchQuery,
                            isMutating = isMailMutating,
                            onConnectGmail = connectGmail,
                            onRefreshMessages = {
                                if (viewModel.hasGmailToken()) {
                                    viewModel.refreshMailMessages()
                                } else {
                                    connectGmail()
                                }
                            },
                            onSearchQueryChange = { viewModel.updateMailSearchQuery(it) },
                            onSearchSubmit = { query ->
                                if (viewModel.hasGmailToken()) {
                                    viewModel.searchMail(query)
                                } else {
                                    connectGmail()
                                }
                            },
                            onOpenMessage = { message ->
                                viewModel.markMailAsRead(message.id)
                                selectedMailMessage = message.copy(isUnread = false)
                            },
                            onOpenCompose = {
                                mailComposeMode = MailComposeMode.New
                            },
                            onOpenWebMail = { viewModel.openGmailWeb() },
                            onNavigateBack = {
                                viewModel.navigateTo(AppDestination.DISCOVER)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                        AppDestination.NOTEBOOK -> NotebookScreen() 
                        AppDestination.LOTTO -> {
                        LottoScreen(
                            gameType = lottoGameType,
                            ticketRows = lottoTicketRows,
                            losnummer = lottoLosnummer,
                            spiel77Enabled = lottoSpiel77Enabled,
                            super6Enabled = lottoSuper6Enabled,
                            drawResult = lottoDrawResult,
                            evaluationSummary = lottoEvaluationSummary,
                            isScanning = lottoIsScanning,
                            rawOcrText = lottoRawOcrText,
                            scannedImageUri = lottoScannedImageUri,
                            generatedRows = lottoGeneratedRows,
                            generatedLosnummer = lottoGeneratedLosnummer,
                            generatorRowCount = lottoGeneratorRowCount,
                            annualBalance = annualLottoBalance,
                            selectedYear = selectedLottoYear,
                            availableYears = availableLottoYears,
                            hasWinAlert = autoWinMatches.isNotEmpty(),
                            pendingWinJump = pendingWinJump,
                            onConsumeWinJump = { viewModel.consumePendingWinJump() },
                            onSelectYear = { viewModel.selectLottoYear(it) },
                            onDeleteWinEntry = { entryId ->
                                viewModel.deleteWinEntry(entryId, lottoWinEntryDeletedMsg)
                            },
                            onNavigateBack = {
                                viewModel.navigateTo(AppDestination.DISCOVER)
                            },
                            onSelectGameType = { viewModel.selectLottoGameType(it) },
                            onScanImageUri = { ctx, uri ->
                                viewModel.scanLottoTicket(
                                    context = ctx,
                                    uri = uri,
                                    gameLabel6aus49 = lottoLabel6aus49,
                                    gameLabelEurojackpot = lottoLabelEurojackpot,
                                    successTemplate = lottoScanSuccessTemplate,
                                    emptyMessage = lottoScanEmptyMsg,
                                    errorMessage = lottoScanErrorMsg
                                )
                            },
                            onEmitMessage = { msg -> viewModel.emitUiMessage(msg) },
                            onUpdateLosnummer = { viewModel.updateLottoLosnummer(it) },
                            onToggleSpiel77 = { viewModel.toggleLottoSpiel77(it) },
                            onToggleSuper6 = { viewModel.toggleLottoSuper6(it) },
                            onUpdateAddonDrawNumbers = { s77, s6 ->
                                viewModel.updateLottoAddonWinningNumbers(s77, s6)
                            },
                            onUpdateDrawDate = { viewModel.updateLottoDrawDate(it) },
                            onAddTicketRow = { main, euro -> viewModel.addLottoTicketRow(main, euro) },
                            onUpdateTicketRow = { id, main, euro -> viewModel.updateLottoTicketRow(id, main, euro) },
                            onDeleteTicketRow = { viewModel.deleteLottoTicketRow(it) },
                            onClearTicket = { viewModel.clearLottoTicket() },
                            onUpdateWinningResult = { main, euro -> viewModel.updateLottoWinningResult(main, euro) },
                            onUpdateSuperzahl = { viewModel.updateLottoSuperzahl(it) },
                            onToggleWinningEurozahl = { viewModel.toggleLottoWinningEurozahl(it) },
                            onClearDraw = { viewModel.clearLottoDraw() },
                            onSetGeneratorRowCount = { viewModel.setLottoGeneratorRowCount(it) },
                            onRollGenerator = { viewModel.rollLottoGenerator() },
                            onTransferGeneratedToChecker = { msg -> viewModel.transferGeneratedToChecker(msg) },
                            isFetchingDraw = lottoIsFetchingDraw,
                            latestDrawMeta = lottoDrawMeta,
                            onFetchLatestDraw = {
                                viewModel.fetchLatestLottoDraw(
                                    successTemplate = lottoDrawFetchedMsg,
                                    errorFallback = lottoDrawFetchErrorMsg
                                )
                            },
                            savedTicketsState = savedLottoTicketsState,
                            isLottoMutating = isLottoMutating,
                            onSaveNewTicket = { title, type, rows, los, sz, s77, s6, stake, schedule, week, duration, onDone ->
                                viewModel.saveLottoTicket(
                                    title = title,
                                    gameType = type,
                                    rows = rows,
                                    losnummer = los,
                                    superzahl = sz,
                                    spiel77Enabled = s77,
                                    super6Enabled = s6,
                                    stakeEuros = stake,
                                    schedule = schedule,
                                    weekLabel = week,
                                    durationWeeks = duration,
                                    successMessage = lottoTicketSavedMsg,
                                    onSuccessComplete = onDone
                                )
                            },
                            onUpdateSavedTicket = { ticketId, title, type, rows, los, sz, s77, s6, stake, schedule, week, duration, onDone ->
                                viewModel.updateSavedLottoTicket(
                                    ticketId = ticketId,
                                    title = title,
                                    gameType = type,
                                    rows = rows,
                                    losnummer = los,
                                    superzahl = sz,
                                    spiel77Enabled = s77,
                                    super6Enabled = s6,
                                    stakeEuros = stake,
                                    schedule = schedule,
                                    weekLabel = week,
                                    durationWeeks = duration,
                                    successMessage = lottoTicketUpdatedMsg,
                                    onSuccessComplete = onDone
                                )
                            },
                            onSaveTicketEvaluation = { ticketId, type, draw, bestKlasse, onDone ->
                                viewModel.saveLottoTicketDrawEvaluation(
                                    ticketId = ticketId,
                                    gameType = type,
                                    draw = draw,
                                    bestKlasse = bestKlasse,
                                    successMessage = lottoTicketEvalSavedMsg,
                                    onSuccessComplete = onDone
                                )
                            },
                            onSaveManualWin = { ticketId, title, category, drawDateIso, amount, gk, note, replaceAuto, onDone ->
                                viewModel.saveManualTicketWin(
                                    ticketId = ticketId,
                                    ticketTitle = title,
                                    category = category,
                                    drawDateIso = drawDateIso,
                                    amountEuros = amount,
                                    gewinnklasse = gk,
                                    note = note,
                                    replaceAutoForDraw = replaceAuto,
                                    successMessage = lottoManualWinSavedMsg,
                                    onSuccessComplete = onDone
                                )
                            },
                            onDeleteSavedTicket = { ticketId ->
                                viewModel.deleteSavedLottoTicket(ticketId, lottoTicketDeletedMsg)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    AppDestination.SETTINGS -> {
                        val savedTicketsCount = (savedLottoTicketsState as? UiState.Success)?.data?.size ?: 0
                        val storedNotesCount = remember(destination, isBackupBusy) {
                            LocalBackupManager.countAllStoredNotes(context)
                        }
                        SettingsScreen(
                            settings = appSettings,
                            googleAccount = googleAccount,
                            isGoogleAuthBusy = isGoogleAuthBusy,
                            isCalendarConnected = isCalendarConnected,
                            isGmailConnected = isGmailConnected,
                            onGoogleSignInClick = triggerGoogleSignIn,
                            onGoogleSignOutClick = triggerGoogleSignOut,
                            bookmarkCount = savedBookmarks.size,
                            noteCount = storedNotesCount,
                            ticketCount = savedTicketsCount,
                            winEntryCount = allWinEntries.size,
                            isBackupBusy = isBackupBusy,
                            onToggleAutoCheckLottoWins = { viewModel.setAutoCheckLottoWins(it) },
                            onExportBackup = { uri ->
                                viewModel.exportLocalBackup(
                                    uri = uri,
                                    successTemplate = backupExportSuccessTemplate,
                                    errorFallback = backupExportErrorMsg
                                )
                            },
                            onImportBackup = { uri ->
                                viewModel.importLocalBackup(
                                    uri = uri,
                                    successTemplate = backupImportSuccessTemplate,
                                    errorFallback = backupImportErrorMsg
                                )
                            },
                            onNavigateBack = { viewModel.navigateTo(AppDestination.DISCOVER) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                        }
                        }
                    }
                }

                if (!useRail) {
                    androidx.compose.foundation.layout.Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        BottomNavToggleHandle(
                            isExpanded = isBottomBarVisible,
                            onToggle = { isBottomBarVisible = !isBottomBarVisible },
                            modifier = Modifier
                                .then(
                                    if (!isBottomBarVisible) {
                                        Modifier.navigationBarsPadding()
                                    } else {
                                        Modifier
                                    }
                                )
                                .testTag("bottom_nav_reveal_indicator")
                        )

                        androidx.compose.animation.AnimatedVisibility(
                            visible = isBottomBarVisible,
                            enter = fadeIn(tween(220)) + slideInVertically(tween(260)) { it },
                            exit = fadeOut(tween(180)) + slideOutVertically(tween(220)) { it }
                        ) {
                            NavigationBar {
                                SeitenWeltNavItems.entries.forEach { item ->
                                    val selected = destination == item.destination
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            viewModel.navigateTo(item.destination)
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = stringResource(item.labelRes)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(item.labelRes),
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag(item.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val activeFullscreenView = fullscreenCustomView
        if (activeFullscreenView != null) {
            val activity = remember(context) { context.findActivity() }
            DisposableEffect(activeFullscreenView, activity) {
                val previousOrientation = activity?.requestedOrientation
                    ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                if (activity != null) {
                    activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    val insetsController = WindowInsetsControllerCompat(
                        activity.window,
                        activity.window.decorView
                    )
                    insetsController.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    insetsController.hide(WindowInsetsCompat.Type.systemBars())
                }
                onDispose {
                    if (activity != null) {
                        activity.requestedOrientation = previousOrientation
                        WindowInsetsControllerCompat(
                            activity.window,
                            activity.window.decorView
                        ).show(WindowInsetsCompat.Type.systemBars())
                    }
                }
            }

            BackHandler {
                val callback = fullscreenViewCallback
                fullscreenCustomView = null
                fullscreenViewCallback = null
                try {
                    callback?.onCustomViewHidden()
                } catch (_: Exception) {
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .testTag("browser_fullscreen_overlay")
            ) {
                key(activeFullscreenView) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            FrameLayout(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                (activeFullscreenView.parent as? ViewGroup)?.removeView(activeFullscreenView)
                                addView(
                                    activeFullscreenView,
                                    FrameLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                )
                            }
                        },
                        onRelease = { container ->
                            container.removeAllViews()
                        }
                    )
                }
            }
        }
    }

    if (showTabsSheet) {
        TabsBottomSheet(
            tabs = tabs,
            activeTabId = activeTabId,
            onSelectTab = { viewModel.selectTab(it) },
            onCloseTab = { viewModel.closeTab(it) },
            onNewTab = { viewModel.openNewTab() },
            onDismiss = { showTabsSheet = false }
        )
    }
    if (zeigeNotizen) {
            NotizenScreen(
                onBack = { zeigeNotizen = false }
            )
        }
    if (showShoppenDialog) {
        ShoppenFolderDialog(
            onDismiss = { showShoppenDialog = false },
            onSelectShop = { entry ->
                showShoppenDialog = false
                val shopTitle = context.getString(entry.titleRes)
                val targetPackage = entry.packageName
                if (targetPackage != null) {
                    launchExternalApp(
                        targetPackage,
                        null,
                        "",
                        entry.fallbackUrl,
                        shopTitle
                    )
                } else {
                    viewModel.openUrlInActiveTab(entry.fallbackUrl, shopTitle)
                }
            }
        )
    }

    if (showTvDialog) {
        TvFolderDialog(
            onDismiss = { showTvDialog = false },
            onSelectService = { entry ->
                showTvDialog = false
                val tvTitle = context.getString(entry.titleRes)
                launchExternalApp(
                    entry.packageName,
                    null,
                    "",
                    entry.fallbackUrl,
                    tvTitle
                )
            }
        )
    }

    when (val safeState = safeDialogState) {
        SafeDialogState.Closed -> Unit

        is SafeDialogState.PinPrompt -> {
            SafePinDialog(
                mode = safeState.mode,
                verifyCurrentPin = { pin -> SafePinManager.verifyPin(context, pin) },
                onPinSaved = { newPin ->
                    if (SafePinManager.savePin(context, newPin)) {
                        val message = if (safeState.mode == SafePinMode.CHANGE) {
                            safePinUpdatedMsg
                        } else {
                            safePinSavedMsg
                        }
                        viewModel.emitUiMessage(message)
                        safeDialogState = SafeDialogState.FolderOpen
                    }
                },
                onUnlocked = {
                    safeDialogState = SafeDialogState.FolderOpen
                },
                onDismiss = {
                    safeDialogState = if (safeState.mode == SafePinMode.CHANGE) {
                        SafeDialogState.FolderOpen
                    } else {
                        SafeDialogState.Closed
                    }
                }
            )
        }

        SafeDialogState.FolderOpen -> {
            SafeFolderDialog(
                onDismiss = { safeDialogState = SafeDialogState.Closed },
                onChangePin = { safeDialogState = SafeDialogState.PinPrompt(SafePinMode.CHANGE) },
                onOpenWireGuard = {
                    safeDialogState = SafeDialogState.Closed
                    launchExternalApp(
                        "com.wireguard.android",
                        wireguardNotInstalledMsg,
                        wireguardLaunchFailedMsg,
                        null,
                        null
                    )
                },
                onOpenTwoFas = {
                    safeDialogState = SafeDialogState.Closed
                    launchExternalApp(
                        "com.twofasapp",
                        twofasNotInstalledMsg,
                        twofasLaunchFailedMsg,
                        null,
                        null
                    )
                }
            )
        }
    }

    when (val mode = dialogState) {
        is BookmarkDialogMode.Create -> {
            BookmarkEditorDialog(
                initialTitle = mode.initialTitle,
                initialUrl = mode.initialUrl,
                initialCategory = mode.initialCategory,
                onDismiss = { dialogState = null },
                onConfirm = { title, url, category, note, favorite ->
                    viewModel.saveBookmark(
                        title = title,
                        url = url,
                        category = category,
                        note = note,
                        favorite = favorite,
                        successMessage = savedSuccessMsg
                    )
                    dialogState = null
                }
            )
        }

        is BookmarkDialogMode.Edit -> {
            BookmarkEditorDialog(
                existingBookmark = mode.bookmark,
                onDismiss = { dialogState = null },
                onConfirm = { title, url, category, note, favorite ->
                    viewModel.updateBookmark(
                        bookmarkId = mode.bookmark.id,
                        title = title,
                        url = url,
                        category = category,
                        note = note,
                        favorite = favorite,
                        successMessage = updatedSuccessMsg
                    )
                    dialogState = null
                }
            )
        }

        null -> Unit
    }

    when (val editor = calendarEditorMode) {
        is CalendarEditorMode.Create -> {
            CalendarEventEditorDialog(
                initialDateUtcMillis = editor.initialDateUtcMillis,
                onDismiss = { calendarEditorMode = null },
                onConfirm = { title, description, location, dateMillis, isAllDay, startHour, startMinute, endHour, endMinute, colorId, reminderMinutes ->
                    viewModel.createCalendarEvent(
                        title = title,
                        description = description,
                        location = location,
                        dateMillis = dateMillis,
                        isAllDay = isAllDay,
                        startHour = startHour,
                        startMinute = startMinute,
                        endHour = endHour,
                        endMinute = endMinute,
                        colorId = colorId,
                        reminderMinutes = reminderMinutes,
                        successMessage = calendarCreatedMsg
                    )
                    calendarEditorMode = null
                }
            )
        }

        is CalendarEditorMode.Edit -> {
            CalendarEventEditorDialog(
                existingEvent = editor.event,
                onDismiss = { calendarEditorMode = null },
                onConfirm = { title, description, location, dateMillis, isAllDay, startHour, startMinute, endHour, endMinute, colorId, reminderMinutes ->
                    viewModel.updateCalendarEvent(
                        eventId = editor.event.id,
                        title = title,
                        description = description,
                        location = location,
                        dateMillis = dateMillis,
                        isAllDay = isAllDay,
                        startHour = startHour,
                        startMinute = startMinute,
                        endHour = endHour,
                        endMinute = endMinute,
                        colorId = colorId,
                        reminderMinutes = reminderMinutes,
                        successMessage = calendarUpdatedMsg
                    )
                    calendarEditorMode = null
                },
                onDelete = { event ->
                    viewModel.deleteCalendarEvent(event.id, calendarDeletedMsg)
                    calendarEditorMode = null
                },
                onOpenInBrowser = { url, title ->
                    calendarEditorMode = null
                    viewModel.openUrlInActiveTab(url, title)
                }
            )
        }

        null -> Unit
    }

    val mailDetail = selectedMailMessage
    if (mailDetail != null) {
        MailDetailDialog(
            message = mailDetail,
            onDismiss = { selectedMailMessage = null },
            onReply = { replyMsg ->
                selectedMailMessage = null
                mailComposeMode = MailComposeMode.Reply(replyMsg)
            },
            onDelete = { deleteMsg ->
                selectedMailMessage = null
                viewModel.deleteMail(deleteMsg.id, mailDeletedMsg)
            }
        )
    }

    when (val compose = mailComposeMode) {
        is MailComposeMode.New -> {
            MailComposeDialog(
                onDismiss = { mailComposeMode = null },
                onSend = { to, subject, body, threadId, inReplyTo ->
                    viewModel.sendMail(
                        to = to,
                        subject = subject,
                        body = body,
                        replyToThreadId = threadId,
                        inReplyToMessageId = inReplyTo,
                        successMessage = mailSentMsg
                    )
                    mailComposeMode = null
                }
            )
        }

        is MailComposeMode.Reply -> {
            MailComposeDialog(
                replyTo = compose.message,
                onDismiss = { mailComposeMode = null },
                onSend = { to, subject, body, threadId, inReplyTo ->
                    viewModel.sendMail(
                        to = to,
                        subject = subject,
                        body = body,
                        replyToThreadId = threadId,
                        inReplyToMessageId = inReplyTo,
                        successMessage = mailSentMsg
                    )
                    mailComposeMode = null
                }
            )
        }

        null -> Unit
    }
}

private sealed interface MailComposeMode {
    data object New : MailComposeMode
    data class Reply(val message: MailMessage) : MailComposeMode
}

private sealed interface CalendarEditorMode {
    data class Create(val initialDateUtcMillis: Long) : CalendarEditorMode
    data class Edit(val event: CalendarEvent) : CalendarEditorMode
}

private sealed interface SafeDialogState {
    data object Closed : SafeDialogState
    data class PinPrompt(val mode: SafePinMode) : SafeDialogState
    data object FolderOpen : SafeDialogState
}

private sealed interface BookmarkDialogMode {
    data class Create(
        val initialTitle: String = "",
        val initialUrl: String = "",
        val initialCategory: BookmarkCategory = BookmarkCategory.ALLGEMEIN
    ) : BookmarkDialogMode

    data class Edit(val bookmark: Bookmark) : BookmarkDialogMode
}

private enum class SeitenWeltNavItems(
    val destination: AppDestination,
    val labelRes: Int,
    val selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val testTag: String
) {
    DISCOVER(
        destination = AppDestination.DISCOVER,
        labelRes = R.string.nav_discover,
        selectedIcon = Icons.Rounded.Explore,
        unselectedIcon = Icons.Outlined.Explore,
        testTag = "nav_discover"
    ),
    BROWSER(
        destination = AppDestination.BROWSER,
        labelRes = R.string.nav_browser,
        selectedIcon = Icons.Rounded.Public,
        unselectedIcon = Icons.Outlined.Public,
        testTag = "nav_browser"
    ),
    BOOKMARKS(
        destination = AppDestination.BOOKMARKS,
        labelRes = R.string.nav_bookmarks,
        selectedIcon = Icons.Rounded.Bookmarks,
        unselectedIcon = Icons.Outlined.Bookmarks,
        testTag = "nav_bookmarks"
    ),
    CALENDAR(
        destination = AppDestination.CALENDAR,
        labelRes = R.string.nav_calendar,
        selectedIcon = Icons.Rounded.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_calendar"
    ),
    MAIL(
        destination = AppDestination.MAIL,
        labelRes = R.string.nav_mail,
        selectedIcon = Icons.Rounded.Mail,
        unselectedIcon = Icons.Outlined.Mail,
        testTag = "nav_mail"
    ),
    NOTEBOOK(
    destination = AppDestination.NOTEBOOK,
    labelRes = R.string.nav_notebook,
    selectedIcon = Icons.Rounded.Edit,
    unselectedIcon = Icons.Outlined.Edit,
    testTag = "nav_notebook"
)
}

@Composable
private fun BottomNavToggleHandle(
    isExpanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val contentDesc = stringResource(
        if (isExpanded) R.string.nav_hide_cd else R.string.nav_reveal_cd
    )
    Box(
        modifier = modifier
            .width(128.dp)
            .height(48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = contentDesc,
                onClick = onToggle
            )
            .pointerInput(isExpanded) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (!isExpanded && dragAmount < -8f) {
                        onToggle()
                    } else if (isExpanded && dragAmount > 8f) {
                        onToggle()
                    }
                }
            }
            .padding(bottom = 6.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            tonalElevation = 4.dp,
            shadowElevation = 2.dp,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
            ),
            modifier = Modifier
                .width(56.dp)
                .height(22.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    imageVector = if (isExpanded) {
                        Icons.Rounded.KeyboardArrowDown
                    } else {
                        Icons.Rounded.KeyboardArrowUp
                    },
                    contentDescription = contentDesc,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun LottoWinNotificationBanner(
    matches: List<LottoAutoWinMatch>,
    onClick: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "win_banner_blink")
    val bannerColor by transition.animateColor(
        initialValue = LottoActiveTabRed,
        targetValue = Color(0xFF991B1B),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "win_banner_color"
    )
    val totalEuros = remember(matches) {
        matches.sumOf { it.summary.totalEstimatedWinEuros }
    }

    Surface(
        color = bannerColor,
        contentColor = PureSurface,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("lotto_top_win_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = PureSurface,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.lotto_win_banner_text),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = PureSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(
                        R.string.lotto_win_banner_detail,
                        matches.size,
                        LottoEvaluator.formatEuroAmount(totalEuros)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = PureSurface.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = PureSurface,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
