package com.kghc4232.anbu.ui.navigation

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.*
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.*
import androidx.navigation.compose.*
import com.kghc4232.anbu.*
import com.kghc4232.anbu.R
import com.kghc4232.anbu.collector.CollectorService
import com.kghc4232.anbu.data.settings.*
import com.kghc4232.anbu.logic.*
import com.kghc4232.anbu.notify.SmsGatewayFactory
import com.kghc4232.anbu.notify.TestMessageResult
import com.kghc4232.anbu.ui.*
import com.kghc4232.anbu.ui.components.AnbuButton
import com.kghc4232.anbu.ui.components.AnbuButtonStyle
import com.kghc4232.anbu.ui.theme.Spacing
import com.kghc4232.anbu.ui.screens.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import java.util.Date

object AnbuRoutes {
    const val Welcome = "welcome"
    const val Onboarding = "onboarding/{step}"
    const val Home = "home"
    const val CheckIn = "checkin/{alertId}"
    const val Settings = "settings"
    const val Guardian = "settings/guardian"
    const val GuardianOnboarding = "onboarding/guardian"
    const val ExactAlarmOnboarding = "onboarding/exact-alarm"
    const val Detection = "settings/detection"
    const val ActivityLog = "settings/activity-log"
    fun onboarding(step: OnboardingStep) = "onboarding/${step.name}"
    fun checkIn(id: Long) = "checkin/$id"
}

@Composable
fun AnbuNavHost(onExit: () -> Unit, modifier: Modifier = Modifier, navController: NavHostController = rememberNavController(),
    startDestination: String? = null, requestedAlertId: Long? = null) {
    val context = LocalContext.current
    val container = (context.applicationContext as AnbuApplication).container
    val repository = container.settings
    val persistedOrNull: SettingsSnapshot? by repository.settings.collectAsState(initial = null)
    val persisted = persistedOrNull
    if (persisted == null) { Surface { Text(stringResource(R.string.settings_loading)) }; return }
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    val savedMessage = stringResource(R.string.settings_saved)
    val preparing = stringResource(R.string.settings_preparing)
    val testUnavailable = stringResource(R.string.sms_app_unavailable)
    val testOpened = stringResource(R.string.sms_app_opened)
    val guardianListError = stringResource(R.string.guardian_list_error)
    val notificationNeeded = stringResource(R.string.monitoring_notification_needed)
    val startFailed = stringResource(R.string.monitoring_start_failed)
    fun unavailable() { scope.launch { snack.showSnackbar(preparing) } }
    fun close() { if (!navController.popBackStack()) navController.navigate(AnbuRoutes.Home) { launchSingleTop = true } }
    fun hasNotifications() = NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
    var notifications by remember { mutableStateOf(hasNotifications()) }
    var stepsAllowed by remember { mutableStateOf(Build.VERSION.SDK_INT < 29 || ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED) }
    val owner = LocalLifecycleOwner.current
    val visibleNow = rememberVisibleTime(container.clock)
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) {
            notifications = hasNotifications()
            stepsAllowed = Build.VERSION.SDK_INT < 29 || ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        } }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    fun startMonitoring() { scope.launch {
        if (!owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return@launch
        if (!hasNotifications()) { snack.showSnackbar(notificationNeeded); return@launch }
        if (repository.settings.first().guardians.isEmpty()) {
            navController.navigate(AnbuRoutes.GuardianOnboarding); return@launch
        }
        repository.setPausedUntilTs(0)
        try { ContextCompat.startForegroundService(context, Intent(context, CollectorService::class.java)) }
        catch (_: IllegalStateException) { repository.setMonitoringEnabled(false); snack.showSnackbar(startFailed) }
        catch (_: SecurityException) { repository.setMonitoringEnabled(false); snack.showSnackbar(startFailed) }
    } }
    var pendingEnable by rememberSaveable { mutableStateOf(false) }
    val notificationRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        notifications = allowed && hasNotifications()
        if (pendingEnable) { pendingEnable = false; if (notifications) startMonitoring() else scope.launch { snack.showSnackbar(notificationNeeded) } }
    }
    val optionalSteps = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { stepsAllowed = it }
    LaunchedEffect(stepsAllowed) {
        if (container.collectorState.value.running) context.startService(Intent(context,CollectorService::class.java).setAction(CollectorService.ACTION_REFRESH_PERMISSIONS))
    }
    fun askNotifications() {
        if (Build.VERSION.SDK_INT >= 33) notificationRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
        else context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
    }
    val guardianSaver = listSaver<List<Guardian>, String>(save = { it.flatMap { g -> listOf(g.name,g.phone) } },
        restore = { it.chunked(2).map { g -> Guardian(g[0],g[1]) } })
    var guardians by rememberSaveable(stateSaver = guardianSaver) { mutableStateOf(persisted.guardians.ifEmpty { listOf(Guardian()) }) }
    var attempted by rememberSaveable { mutableStateOf(false) }
    var threshold by rememberSaveable { mutableIntStateOf(persisted.baseThresholdMin) }
    var sleepStart by rememberSaveable { mutableIntStateOf(persisted.sleepStartMin) }
    var sleepEnd by rememberSaveable { mutableIntStateOf(persisted.sleepEndMin) }
    var wait by rememberSaveable { mutableIntStateOf(persisted.waitMinutes) }
    val home: HomeViewModel = viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST") override fun <T: ViewModel> create(modelClass: Class<T>): T = HomeViewModel(container) as T
    })
    val homeState by home.state.collectAsState()
    val initial = remember { startDestination ?: if (persisted.onboardingCompleted) AnbuRoutes.Home else AnbuRoutes.Welcome }
    LaunchedEffect(requestedAlertId) { requestedAlertId?.takeIf { it > 0 }?.let { navController.navigate(AnbuRoutes.checkIn(it)) { launchSingleTop = true } } }
    LaunchedEffect(homeState.openAlert?.id, persisted.onboardingCompleted) {
        if (persisted.onboardingCompleted) homeState.openAlert?.let { navController.navigate(AnbuRoutes.checkIn(it.id)) { launchSingleTop = true } }
    }
    val setup = remember { onboardingPermissions(Build.VERSION.SDK_INT).map {
        if (it == SetupPermission.STEPS) OnboardingStep.STEPS else OnboardingStep.NOTIFICATION
    } }
    val variantOnboarding = remember { SmsGatewayFactory.onboardingSteps() }
    val variantSettings = remember { SmsGatewayFactory.settingsSteps() }
    fun finishOnboarding() { scope.launch {
        repository.setOnboardingCompleted(true)
        navController.navigate(AnbuRoutes.Home) { popUpTo(initial) { inclusive = true }; launchSingleTop = true }
        if (hasNotifications()) startMonitoring() else snack.showSnackbar(notificationNeeded)
    } }
    Box(modifier.fillMaxSize()) {
        NavHost(navController, startDestination = initial) {
            composable(AnbuRoutes.Home) {
                var confirmExit by rememberSaveable { mutableStateOf(false) }
                BackHandler { confirmExit = true }
                if (confirmExit) AlertDialog(
                    onDismissRequest = { confirmExit = false },
                    title = { Text(stringResource(R.string.exit_confirmation_title)) },
                    text = { Text(stringResource(R.string.exit_confirmation_message), style = MaterialTheme.typography.bodyMedium) },
                    confirmButton = {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            AnbuButton(stringResource(R.string.exit_yes), { confirmExit = false; onExit() }, Modifier.weight(1f))
                            AnbuButton(stringResource(R.string.exit_no), { confirmExit = false }, Modifier.weight(1f), style = AnbuButtonStyle.Outlined)
                        }
                    }
                )
                val snapshot = homeState
                val state = when (homePhase(snapshot.settings.monitoringEnabled, snapshot.settings.pausedUntilTs,
                    snapshot.live.running, container.clock.nowMillis())) {
                    HomePhase.OFF -> HomeUiState.Off
                    HomePhase.PAUSED -> HomeUiState.Paused(android.text.format.DateFormat.getTimeFormat(context).format(Date(snapshot.settings.pausedUntilTs)))
                    HomePhase.INTERRUPTED -> HomeUiState.Interrupted
                    HomePhase.RUNNING -> HomeUiState.Normal(
                        if (maxOf(snapshot.live.lastActivity, snapshot.settings.lastActivityTs) > 0)
                            stringResource(R.string.activity_relative_time,
                                minutesAgo(maxOf(snapshot.live.lastActivity, snapshot.settings.lastActivityTs), visibleNow),
                                android.text.format.DateFormat.getTimeFormat(context).format(Date(maxOf(snapshot.live.lastActivity, snapshot.settings.lastActivityTs))))
                        else stringResource(R.string.home_unavailable),
                        if (maxOf(snapshot.live.lastMovement, snapshot.settings.lastMovementTs) > 0)
                            stringResource(R.string.activity_relative_time,
                                minutesAgo(maxOf(snapshot.live.lastMovement, snapshot.settings.lastMovementTs), visibleNow),
                                android.text.format.DateFormat.getTimeFormat(context).format(Date(maxOf(snapshot.live.lastMovement, snapshot.settings.lastMovementTs))))
                        else stringResource(R.string.home_movement_none))
                }
                HomeScreen(state, { enabled -> if (enabled) {
                    if (hasNotifications()) startMonitoring() else { pendingEnable = true; askNotifications() }
                } else scope.launch {
                    repository.setMonitoringEnabled(false)
                    context.stopService(Intent(context, CollectorService::class.java))
                    container.ladder.check()
                } }, { navController.navigate(AnbuRoutes.Settings) }, { navController.navigate(AnbuRoutes.Guardian) })
            }
            // Manifest URI is validated once by MainActivity; the graph handles only the internal route.
            composable(AnbuRoutes.CheckIn, arguments = listOf(navArgument("alertId") { type = NavType.LongType })) { entry ->
                CheckInRoute(container, entry.arguments?.getLong("alertId") ?: 0, ::close)
            }
            composable(AnbuRoutes.Welcome) {
                val items = defaultWelcomeItems().filterIndexed { index, _ ->
                    (index == 0 && OnboardingStep.STEPS in setup) || (index == 1 && OnboardingStep.NOTIFICATION in setup) || index == 2 } +
                    WelcomeItem(painterResource(R.drawable.ic_schedule), stringResource(R.string.exact_alarm_title),
                        stringResource(R.string.exact_alarm_description))
                WelcomeScreen(items, { navController.navigate(setup.firstOrNull()?.let(AnbuRoutes::onboarding) ?: AnbuRoutes.GuardianOnboarding) })
            }
            composable(AnbuRoutes.Onboarding, arguments = listOf(navArgument("step") { type = NavType.StringType })) { entry ->
                val step = setup.firstOrNull { it.name == entry.arguments?.getString("step") }
                if (step != null) {
                    fun advance() { navController.navigate(setup.getOrNull(setup.indexOf(step)+1)?.let(AnbuRoutes::onboarding) ?: AnbuRoutes.GuardianOnboarding) }
                    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { advance() }
                    OnboardingStepScreen(step, setup.indexOf(step)+1, setup.size+2+variantOnboarding.size, onAllow = {
                        if (step == OnboardingStep.STEPS) permission.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                        else permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }, onLater = ::advance, onBack = ::close)
                }
            }
            composable(AnbuRoutes.Settings) {
                SettingsMainScreen(SettingsUiState(guardianSummary = persisted.guardians.joinToString { it.name },
                    thresholdMinutes = persisted.baseThresholdMin, sleepStartMinutes = persisted.sleepStartMin,
                    sleepEndMinutes = persisted.sleepEndMin, waitMinutes = persisted.waitMinutes,
                    stepsAllowed = stepsAllowed, notificationsAllowed = notifications,
                    signalLevel = SettingsSignalLevel.valueOf(persisted.signalLevel.name), versionName = BuildConfig.VERSION_NAME),
                    ::close, { guardians=persisted.guardians.ifEmpty { listOf(Guardian()) }; attempted=false; navController.navigate(AnbuRoutes.Guardian) },
                    { threshold=persisted.baseThresholdMin; sleepStart=persisted.sleepStartMin; sleepEnd=persisted.sleepEndMin; wait=persisted.waitMinutes; navController.navigate(AnbuRoutes.Detection) },
                    ::askNotifications, {
                        try { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                        catch (_: android.content.ActivityNotFoundException) { scope.launch { snack.showSnackbar(startFailed) } }
                    },
                    ::unavailable, { scope.launch { snack.showSnackbar(BuildConfig.VERSION_NAME) } },
                    onStepPermission = { if (Build.VERSION.SDK_INT >= 29) optionalSteps.launch(Manifest.permission.ACTIVITY_RECOGNITION) },
                    variantSteps = variantSettings,
                    onVariantStep = { navController.navigate("variant/settings/$it") },
                    onActivityLog = { navController.navigate(AnbuRoutes.ActivityLog) })
            }
            composable(AnbuRoutes.ActivityLog) {
                val events by container.activityLogs.events.collectAsState(initial = emptyList())
                ActivityLogScreen(events,
                    detectionServiceRunning(homeState.live.running && persisted.monitoringEnabled, persisted.lastHeartbeatTs, visibleNow),
                    persisted.lastHeartbeatTs, ::startMonitoring, {
                        scope.launch { container.monitoringMutex.withLock {
                            // Flush buffered movement before deleting so cleared rows cannot reappear.
                            container.collectorHeartbeat?.invoke(false)
                            container.activityLogs.clear()
                        } }
                    }, ::close)
            }
            listOf(AnbuRoutes.Guardian, AnbuRoutes.GuardianOnboarding).forEach { route -> composable(route) {
                MultiGuardianScreen(guardians, { guardians = it }, attempted, route == AnbuRoutes.GuardianOnboarding,
                    onSave = { attempted = true; scope.launch {
                        if (repository.setGuardians(guardians) is ValidationResult.Success) {
                            if (route == AnbuRoutes.GuardianOnboarding) {
                                navController.navigate(AnbuRoutes.ExactAlarmOnboarding)
                            } else { close(); snack.showSnackbar(savedMessage) }
                        }
                    } }, onTest = { guardian ->
                        if (validateGuardians(listOf(guardian)) is ValidationResult.Success) {
                            val result = SmsGatewayFactory.testMessage(context).open(guardian)
                            scope.launch { snack.showSnackbar(if (result == TestMessageResult.OPENED) testOpened else testUnavailable) }
                        } else { attempted = true; scope.launch { snack.showSnackbar(guardianListError) } }
                    }, onBack = ::close,
                    onboardingTotal = setup.size+2+variantOnboarding.size, onboardingIndex = setup.size+1)
            } }
            composable(AnbuRoutes.ExactAlarmOnboarding) {
                ExactAlarmOnboardingScreen(setup.size+2, setup.size+2+variantOnboarding.size, onNext = {
                    val firstVariantStep = variantOnboarding.firstOrNull()
                    if (firstVariantStep == null) finishOnboarding()
                    else navController.navigate("variant/onboarding/${firstVariantStep.id}")
                }, onBack = ::close)
            }
            variantOnboarding.forEachIndexed { index, step -> composable("variant/onboarding/${step.id}") {
                step.content({
                    val next = variantOnboarding.getOrNull(index + 1)
                    if (next == null) finishOnboarding() else navController.navigate("variant/onboarding/${next.id}")
                }, ::close)
            } }
            variantSettings.forEach { step -> composable("variant/settings/${step.id}") { step.content(::close, ::close) } }
            composable(AnbuRoutes.Detection) {
                DetectionSettingsScreen(threshold, sleepStart, sleepEnd, wait, { threshold=it }, { sleepStart=it }, { sleepEnd=it }, { wait=it },
                    onSave = { scope.launch {
                        if (repository.saveDetection(threshold,sleepStart,sleepEnd,wait) is ValidationResult.Success) {
                            container.ladder.check(forceReschedule = true); close(); snack.showSnackbar(savedMessage)
                        }
                    } }, onBack = ::close)
            }
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter))
    }
}
