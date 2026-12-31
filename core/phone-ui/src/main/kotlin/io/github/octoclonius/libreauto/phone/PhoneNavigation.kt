package io.github.octoclonius.libreauto.phone

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import io.github.octoclonius.libreauto.phone.customization.CustomizationScreen
import io.github.octoclonius.libreauto.phone.customization.CustomizationViewModel
import io.github.octoclonius.libreauto.phone.permissions.PermissionsScreen
import io.github.octoclonius.libreauto.phone.permissions.PermissionsViewModel
import io.github.octoclonius.libreauto.phone.settings.SettingsScreen
import kotlinx.serialization.Serializable

@Serializable private data object Main : NavKey

@Serializable private data object Settings : NavKey

@Serializable private data object Customization : NavKey

@Serializable private data object Permissions : NavKey

@Composable
internal fun PhoneNavigation() {
    val backStack = rememberNavBackStack(Main)
    val onBack: () -> Unit = { backStack.removeLastOrNull() }
    val forward = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1 else -1
    val push: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        slideInHorizontally { it * forward } togetherWith slideOutHorizontally { -it * forward }
    }
    val pop: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        slideInHorizontally { -it * forward } togetherWith slideOutHorizontally { it * forward }
    }
    NavDisplay(
        backStack = backStack,
        onBack = onBack,
        transitionSpec = push,
        popTransitionSpec = pop,
        predictivePopTransitionSpec = { pop() },
        entryProvider =
            entryProvider {
                entry<Main> {
                    val viewModel: MainViewModel = viewModel(factory = MainViewModel.Factory)
                    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.checkCertificate() }
                    MainScreen(
                        uiState = uiState,
                        onRefresh = viewModel::refresh,
                        onOpenCertificatePicker = viewModel::openCertificatePicker,
                        onChooseCertificateProvider = viewModel::chooseCertificateProvider,
                        onCloseCertificatePicker = viewModel::closeCertificatePicker,
                        onRequestPorterPermission = viewModel::requestPorterPermission,
                        onSettingsClick = { backStack.add(Settings) },
                    )
                }
                entry<Settings> {
                    SettingsScreen(
                        onBack = onBack,
                        onCustomizationClick = { backStack.add(Customization) },
                        onPermissionsClick = { backStack.add(Permissions) },
                    )
                }
                entry<Customization> {
                    val viewModel: CustomizationViewModel =
                        viewModel(factory = CustomizationViewModel.Factory)
                    CustomizationScreen(
                        carLauncher = viewModel.carLauncher,
                        carSystemUi = viewModel.carSystemUi,
                        onBack = onBack,
                    )
                }
                entry<Permissions> {
                    val viewModel: PermissionsViewModel =
                        viewModel(factory = PermissionsViewModel.Factory)
                    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                    PermissionsScreen(
                        uiState = uiState,
                        onBack = onBack,
                    )
                }
            },
    )
}
