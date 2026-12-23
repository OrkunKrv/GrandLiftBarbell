package com.example.grandliftbarbell.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.grandliftbarbell.ui.auth.AuthNavHost
import com.example.grandliftbarbell.ui.calendar.CalendarRoute
import com.example.grandliftbarbell.ui.exercise.deleted.DeletedExercisesRoute
import com.example.grandliftbarbell.ui.exercise.detail.ExerciseDetailRoute
import com.example.grandliftbarbell.ui.exercise.edit.ExerciseEditRoute
import com.example.grandliftbarbell.ui.exercise.list.ExerciseListRoute
import com.example.grandliftbarbell.ui.exercise.picker.ExercisePickerRoute
import com.example.grandliftbarbell.ui.exercise.picker.PICKED_EXERCISES_KEY
import com.example.grandliftbarbell.ui.form.FormAnalysisRoute
import com.example.grandliftbarbell.ui.home.HomeRoute
import com.example.grandliftbarbell.ui.navigation.Routes
import com.example.grandliftbarbell.ui.navigation.TopLevelDestination
import com.example.grandliftbarbell.ui.onboarding.OnboardingRoute
import com.example.grandliftbarbell.ui.profile.ProfileRoute
import com.example.grandliftbarbell.ui.routine.RoutineEditRoute
import com.example.grandliftbarbell.ui.settings.SettingsRoute
import com.example.grandliftbarbell.ui.stats.StatsRoute
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import com.example.grandliftbarbell.ui.workout.WorkoutTabRoute
import com.example.grandliftbarbell.ui.workout.active.ActiveWorkoutRoute
import com.example.grandliftbarbell.ui.workout.detail.WorkoutDetailRoute

/**
 * Uygulamanın kökü. Sırayla: oturum yoksa hesap ekranları, profil yoksa onboarding, varsa ana uygulama.
 *
 * Giriş ve kayıt ekranları başarıdan sonra navigasyon yapmaz; buradaki `when` oturumu görünce
 * kendiliğinden bir sonraki adıma geçer.
 *
 * Her şey bir [Surface] içinde: zemini boyamanın yanında içerik rengini de (onBackground) kurar.
 * Ekranlardaki `background()` modifier'ı tek başına bunu yapmaz, rengi açıkça verilmeyen yazı ve
 * ikonlar Compose'un varsayılanı olan siyahta kalıp koyu zeminde okunmaz. Ana uygulama bu rengi
 * zaten Scaffold'undan alıyordu; hesap ve onboarding grafiklerinin Scaffold'u yok.
 */
@Composable
fun GrandLiftApp(appViewModel: AppViewModel = viewModel(factory = AppViewModel.Factory)) {
    val start by appViewModel.start.collectAsStateWithLifecycle()
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        when (val current = start) {
            // Oturum ve profil okunana kadar boş zemin; giriş ekranı bir an görünüp kaybolmasın.
            AppStart.Loading -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
            AppStart.Auth -> AuthNavHost()
            is AppStart.Onboarding -> OnboardingRoute(userId = current.userId)
            AppStart.Ready -> MainApp()
        }
    }
}

/** Ekranlar arası geçişin süreleri. Kısa tutuldu: her dokunuşta beklenen bir animasyon can sıkar. */
private const val NavSlideMs = 260
private const val NavFadeMs = 180

/** Alt bar + ekranlar arası geçiş. */
@Composable
private fun MainApp(navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    // Alt bar sadece sekme ekranlarında görünür; aktif antrenman, hareket detayı gibi ekranlarda gizlenir.
    val showBottomBar = TopLevelDestination.entries.any { currentDestination.isOn(it) }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                BottomBar(
                    currentDestination = currentDestination,
                    onSelect = { navController.navigateToTab(it) },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.Home,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            // Alt ekranlar yandan girip yandan çıkar: "içeri girdim / geri döndüm" hissini veren
            // şey bu. Kayma mesafesi bilerek kısa (ekranın 1/6'sı), tam genişlik kaydırma uzun
            // ve yavaş duruyor.
            enterTransition = { slideInHorizontally(tween(NavSlideMs)) { it / 6 } + fadeIn(tween(NavFadeMs)) },
            exitTransition = { fadeOut(tween(NavFadeMs)) },
            popEnterTransition = { fadeIn(tween(NavFadeMs)) },
            popExitTransition = { slideOutHorizontally(tween(NavSlideMs)) { it / 6 } + fadeOut(tween(NavFadeMs)) },
        ) {
            // Sekmeler arasında kayma yok: sekmeler yan yana değil eşit seviyede, kaydırmak
            // aralarında bir sıra varmış gibi gösterirdi. Yumuşak geçiş yeterli.
            composable<Routes.Home>(
                enterTransition = { fadeIn(tween(NavFadeMs)) },
                popEnterTransition = { fadeIn(tween(NavFadeMs)) },
            ) {
                HomeRoute(onWorkoutClick = { navController.navigate(Routes.WorkoutDetail(it)) })
            }
            composable<Routes.Workout>(
                enterTransition = { fadeIn(tween(NavFadeMs)) },
                popEnterTransition = { fadeIn(tween(NavFadeMs)) },
            ) {
                WorkoutTabRoute(
                    onStartEmptyWorkout = { navController.navigate(Routes.ActiveWorkout()) },
                    onNewRoutine = { navController.navigate(Routes.RoutineEdit()) },
                    onEditRoutine = { navController.navigate(Routes.RoutineEdit(it)) },
                    onStartRoutine = { navController.navigate(Routes.ActiveWorkout(it)) },
                )
            }
            composable<Routes.Profile>(
                enterTransition = { fadeIn(tween(NavFadeMs)) },
                popEnterTransition = { fadeIn(tween(NavFadeMs)) },
            ) {
                ProfileRoute(
                    onOpenExercises = { navController.navigate(Routes.ExerciseList) },
                    onOpenSettings = { navController.navigate(Routes.Settings) },
                    onOpenStats = { navController.navigate(Routes.Stats) },
                    onOpenCalendar = { navController.navigate(Routes.Calendar) },
                    onWorkoutClick = { navController.navigate(Routes.WorkoutDetail(it)) },
                )
            }
            composable<Routes.Settings> { SettingsRoute(onBack = navController::navigateUp) }
            composable<Routes.Stats> { StatsRoute(onBack = navController::navigateUp) }
            composable<Routes.Calendar> {
                CalendarRoute(
                    onBack = navController::navigateUp,
                    onWorkoutClick = { navController.navigate(Routes.WorkoutDetail(it)) },
                )
            }

            // Hareket kütüphanesi
            composable<Routes.ExerciseList> {
                ExerciseListRoute(
                    onBack = navController::navigateUp,
                    onExerciseClick = { navController.navigate(Routes.ExerciseDetail(it)) },
                    onAddExercise = { navController.navigate(Routes.ExerciseEdit()) },
                    onOpenDeleted = { navController.navigate(Routes.DeletedExercises) },
                )
            }
            composable<Routes.ExerciseDetail> {
                ExerciseDetailRoute(
                    onBack = navController::navigateUp,
                    onEdit = { navController.navigate(Routes.ExerciseEdit(it)) },
                    onOpenWorkout = { navController.navigate(Routes.WorkoutDetail(it)) },
                    onAnalyzeForm = { navController.navigate(Routes.FormAnalysis(it)) },
                )
            }
            composable<Routes.FormAnalysis> {
                FormAnalysisRoute(onBack = navController::navigateUp)
            }
            composable<Routes.ExerciseEdit> {
                ExerciseEditRoute(
                    onDone = navController::navigateUp,
                    // Silinen hareketin detayına dönmek anlamsız; listeye kadar geri git.
                    onDeleted = {
                        if (!navController.popBackStack(Routes.ExerciseList, inclusive = false)) {
                            navController.navigateUp()
                        }
                    },
                )
            }
            composable<Routes.ExercisePicker> {
                ExercisePickerRoute(
                    onClose = navController::navigateUp,
                    onDone = { ids ->
                        navController.previousBackStackEntry?.savedStateHandle
                            ?.set(PICKED_EXERCISES_KEY, ids.toLongArray())
                        navController.navigateUp()
                    },
                    onCreateExercise = { navController.navigate(Routes.ExerciseEdit()) },
                )
            }

            // Rutinler ve antrenman kaydı
            composable<Routes.RoutineEdit> { entry ->
                RoutineEditRoute(
                    onDone = navController::navigateUp,
                    onAddExercises = { navController.navigate(Routes.ExercisePicker) },
                    resultHandle = entry.savedStateHandle,
                )
            }
            composable<Routes.ActiveWorkout> { entry ->
                val isEdit = entry.toRoute<Routes.ActiveWorkout>().isEdit
                ActiveWorkoutRoute(
                    onClosed = { saved ->
                        navController.popBackStack()
                        // Yeni antrenman Ana Sayfa'da en üstte görünür; düzenlemede detay ekranına dönülür.
                        if (saved && !isEdit) navController.navigateToTab(TopLevelDestination.HOME)
                    },
                    onAddExercises = { navController.navigate(Routes.ExercisePicker) },
                    resultHandle = entry.savedStateHandle,
                )
            }
            composable<Routes.WorkoutDetail> {
                WorkoutDetailRoute(
                    onBack = navController::navigateUp,
                    onEdit = { navController.navigate(Routes.ActiveWorkout(workoutId = it)) },
                    onExerciseClick = { navController.navigate(Routes.ExerciseDetail(it)) },
                )
            }
            composable<Routes.DeletedExercises> {
                DeletedExercisesRoute(
                    onBack = navController::navigateUp,
                    onExerciseClick = { navController.navigate(Routes.ExerciseDetail(it)) },
                )
            }
        }
    }
}

@Composable
private fun BottomBar(
    currentDestination: NavDestination?,
    onSelect: (TopLevelDestination) -> Unit,
) {
    Column {
        HorizontalDivider(color = GrandLiftTheme.colors.divider)
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.background,
            tonalElevation = 0.dp,
        ) {
            TopLevelDestination.entries.forEach { tab ->
                NavigationBarItem(
                    selected = currentDestination.isOn(tab),
                    onClick = { onSelect(tab) },
                    icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                    label = { Text(stringResource(tab.label), style = MaterialTheme.typography.labelMedium) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = GrandLiftTheme.colors.textTertiary,
                        unselectedTextColor = GrandLiftTheme.colors.textTertiary,
                        // Material'in hap şeklindeki seçili göstergesi yerine sadece renk değişimi
                        indicatorColor = Color.Transparent,
                    ),
                )
            }
        }
    }
}

private fun NavDestination?.isOn(tab: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.hasRoute(tab.route::class) } == true

/** Sekmeye geçer; her sekmenin kendi geri yığını ve kaydırma konumu korunur. */
private fun NavHostController.navigateToTab(tab: TopLevelDestination) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
