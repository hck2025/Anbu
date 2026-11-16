package com.kghc4232.anbu.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
import kotlinx.coroutines.flow.first
import androidx.compose.ui.platform.LocalContext
import com.kghc4232.anbu.AnbuApplication
import com.kghc4232.anbu.data.settings.*
import android.Manifest
import android.os.Build
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.Alignment
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.launch
import com.kghc4232.anbu.ui.screens.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kghc4232.anbu.R
import com.kghc4232.anbu.ui.components.AnbuTopBar
import com.kghc4232.anbu.ui.screens.CheckInScreen
import com.kghc4232.anbu.ui.screens.CheckInUiState
import com.kghc4232.anbu.ui.screens.HomeScreen
import com.kghc4232.anbu.ui.screens.HomeUiState
import com.kghc4232.anbu.ui.screens.OnboardingStep
import com.kghc4232.anbu.ui.screens.OnboardingStepScreen
import com.kghc4232.anbu.ui.screens.WelcomeScreen
import com.kghc4232.anbu.ui.screens.defaultWelcomeItems
import com.kghc4232.anbu.ui.theme.Spacing

object AnbuRoutes {
    const val Welcome = "welcome"
    const val Onboarding = "onboarding/{step}"
    const val Home = "home"
    const val CheckIn = "checkin"
    const val Settings = "settings"
    const val Guardian = "settings/guardian"
    const val GuardianOnboarding = "onboarding/guardian"
    const val Detection = "settings/detection"

    fun onboarding(step: OnboardingStep): String = "onboarding/${step.name}"
}

@Composable
fun AnbuNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = AnbuRoutes.Welcome
) {
    fun close() {
        if (!navController.popBackStack()) navController.navigate(AnbuRoutes.Home) { launchSingleTop = true }
    }
    // WP-05 demo state only; persistent settings and permissions are connected in WP-11 (#9).
    val context = LocalContext.current
    val repository = (context.applicationContext as AnbuApplication).container.settings
    var stepAllowed by remember { mutableStateOf(Build.VERSION.SDK_INT < 29 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED) }
    val requestOptionalSteps = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { stepAllowed = it }
    val persisted by repository.settings.collectAsState(initial = SettingsSnapshot())
    val guardianSaver = listSaver<List<Guardian>, String>(
        save = { it.flatMap { g -> listOf(g.name, g.phone) } },
        restore = { it.chunked(2).map { pair -> Guardian(pair[0], pair[1]) } })
    var guardians by rememberSaveable(stateSaver = guardianSaver) { mutableStateOf(listOf(Guardian())) }
    var guardiansLoaded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!guardiansLoaded) {
            guardians = repository.settings.first().guardians.ifEmpty { listOf(Guardian()) }
            guardiansLoaded = true
        }
    }
    var attemptedSave by rememberSaveable { mutableStateOf(false) }
    var threshold by rememberSaveable { mutableIntStateOf(360) }
    var sleepStart by rememberSaveable { mutableIntStateOf(1380) }
    var sleepEnd by rememberSaveable { mutableIntStateOf(420) }
    var wait by rememberSaveable { mutableIntStateOf(3) }
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val saved = stringResource(R.string.settings_saved)
    val preparing = stringResource(R.string.settings_preparing)
    val testPreparing = stringResource(R.string.guardian_test_preparing_multi)
    fun unavailable() { scope.launch { snack.showSnackbar(preparing) } }
    Box(modifier.fillMaxSize()) {
    // TODO(WP-11, #12): 온보딩 완료 여부와 열린 알림에 따른 실제 시작 화면 분기.
    NavHost(navController, startDestination = startDestination, modifier = Modifier) {
        composable(AnbuRoutes.Home) {
            // TODO(WP-11, #9): 실제 상태 연결. 예시 값과 감지 토글 콜백을 교체한다.
            HomeScreen(HomeUiState.Normal(stringResource(R.string.sample_last_activity), stringResource(R.string.sample_steps)),
                onToggle = {}, onOpenSettings = { navController.navigate(AnbuRoutes.Settings) },
                onOpenGuardian = { navController.navigate(AnbuRoutes.Guardian) })
        }
        composable(AnbuRoutes.CheckIn) {
            // TODO(WP-11, #9): 실제 상태 연결. 예시 대기 상태와 응답 콜백을 교체한다.
            CheckInScreen(CheckInUiState.Waiting(180, 180), onConfirm = {}, onClose = ::close)
        }
        composable(AnbuRoutes.Welcome) {
            // TODO(WP-11, #12): 기기에 따라 필요한 항목을 선택한다. 현재는 세 항목 모두 표시.
            WelcomeScreen(defaultWelcomeItems(), onStart = {
                navController.navigate(AnbuRoutes.onboarding(OnboardingStep.STEPS)) { launchSingleTop = true }
            })
        }
        composable(AnbuRoutes.Onboarding, arguments = listOf(navArgument("step") { type = NavType.StringType })) { entry ->
            val steps = OnboardingStep.entries
            val step = steps.firstOrNull { it.name == entry.arguments?.getString("step") }
            if (step == null) {
                PlaceholderScreen(stringResource(R.string.onboarding_title), ::close)
            } else {
                fun advance() {
                    val next = steps.getOrNull(step.ordinal + 1)
                    if (next != null) {
                        navController.navigate(AnbuRoutes.onboarding(next)) { launchSingleTop = true }
                    } else {
                        navController.navigate(AnbuRoutes.GuardianOnboarding) {
                            popUpTo(AnbuRoutes.Welcome) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
                // TODO(WP-11, #12): onAllow에서 권한 요청, 기기별 단계 건너뛰기와 완료 상태 저장을 구현한다.
                // 현재 onAllow/onLater는 모두 다음 화면 이동만 수행한다.
                val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { advance() }
                OnboardingStepScreen(step, step.ordinal + 1, steps.size,
                    onAllow = { if (step == OnboardingStep.STEPS && Build.VERSION.SDK_INT >= 29)
                        permission.launch(Manifest.permission.ACTIVITY_RECOGNITION) else advance() }, onLater = ::advance, onBack = ::close)
            }
        }
        composable(AnbuRoutes.Settings) {
            SettingsMainScreen(SettingsUiState(guardianSummary = persisted.guardians.joinToString { it.name }, thresholdMinutes = threshold,
                sleepStartMinutes = sleepStart, sleepEndMinutes = sleepEnd, waitMinutes = wait,
                stepsAllowed = stepAllowed, signalLevel = SettingsSignalLevel.valueOf(persisted.signalLevel.name)), ::close,
                { navController.navigate(AnbuRoutes.Guardian) }, { navController.navigate(AnbuRoutes.Detection) },
                ::unavailable, ::unavailable, ::unavailable, ::unavailable,
                onStepPermission = { if (Build.VERSION.SDK_INT >= 29) requestOptionalSteps.launch(Manifest.permission.ACTIVITY_RECOGNITION) })
        }
        listOf(AnbuRoutes.Guardian, AnbuRoutes.GuardianOnboarding).forEach { route ->
            composable(route) {
                MultiGuardianScreen(guardians, { guardians = it }, attemptedSave,
                    onboarding = route == AnbuRoutes.GuardianOnboarding,
                    onSave = { attemptedSave = true; scope.launch {
                        if (repository.setGuardians(guardians) is ValidationResult.Success) {
                            snack.showSnackbar(saved)
                            if (route == AnbuRoutes.GuardianOnboarding) navController.navigate(AnbuRoutes.Home) else close()
                        }
                    } }, onTest = { scope.launch { snack.showSnackbar(testPreparing) } }, onBack = ::close)
            }
        }
        composable(AnbuRoutes.Detection) {
            DetectionSettingsScreen(threshold, sleepStart, sleepEnd, wait, { threshold = it }, { sleepStart = it },
                { sleepEnd = it }, { wait = it }, { scope.launch { snack.showSnackbar(saved) } }, ::close)
        }
    }
    SnackbarHost(snack, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun PlaceholderScreen(title: String, onBack: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.safeDrawingPadding().padding(horizontal = Spacing.screenMargin)) {
            AnbuTopBar(title, onBack)
            Text(stringResource(R.string.placeholder_message),
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = Spacing.lg),
                style = MaterialTheme.typography.bodyLarge)
        }
    }
}
