package com.kghc4232.anbu.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.kghc4232.anbu.ui.theme.Spacing

object AnbuRoutes {
    const val Welcome = "welcome"
    const val Onboarding = "onboarding/{step}"
    const val Home = "home"
    const val CheckIn = "checkin"
    const val Settings = "settings"
    const val Guardian = "settings/guardian"
    const val Detection = "settings/detection"
}

@Composable
fun AnbuNavHost(modifier: Modifier = Modifier, navController: NavHostController = rememberNavController()) {
    fun close() {
        if (!navController.popBackStack()) navController.navigate(AnbuRoutes.Home) { launchSingleTop = true }
    }
    // TODO(WP-11, #9): 실제 상태 연결. 온보딩 완료 여부와 열린 알림에 따른 시작 화면 분기.
    NavHost(navController, startDestination = AnbuRoutes.Home, modifier = modifier) {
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
            // TODO(WP-11, #9): 실제 상태 연결. WP-04 환영 화면을 연결한다.
            PlaceholderScreen(stringResource(R.string.welcome_title), ::close)
        }
        composable(AnbuRoutes.Onboarding, arguments = listOf(navArgument("step") { type = NavType.StringType })) {
            // TODO(WP-11, #9): 실제 상태 연결. WP-04 온보딩 단계 화면을 연결한다.
            PlaceholderScreen(stringResource(R.string.onboarding_title), ::close)
        }
        composable(AnbuRoutes.Settings) {
            // TODO(WP-11, #9): 실제 상태 연결. WP-05 설정 화면을 연결한다.
            PlaceholderScreen(stringResource(R.string.settings_title), ::close)
        }
        composable(AnbuRoutes.Guardian) {
            // TODO(WP-11, #9): 실제 상태 연결. WP-05 보호자 설정 화면을 연결한다.
            PlaceholderScreen(stringResource(R.string.guardian_settings_title), ::close)
        }
        composable(AnbuRoutes.Detection) {
            // TODO(WP-11, #9): 실제 상태 연결. WP-05 감지 설정 화면을 연결한다.
            PlaceholderScreen(stringResource(R.string.detection_settings_title), ::close)
        }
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
