package com.example.grandliftbarbell.ui.auth

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.grandliftbarbell.ui.navigation.Routes

/**
 * Hesap akışının kendi geri yığını: karşılama → kayıt / giriş → parola sıfırlama.
 *
 * Ana uygulamanın grafiğinden ayrı duruyor; oturum açılınca kök ([com.example.grandliftbarbell.ui.GrandLiftApp])
 * bu grafiği tümden bırakıp ana uygulamaya geçiyor, dolayısıyla "başarıdan sonra nereye gidilecek"
 * sorusu burada hiç sorulmuyor.
 */
@Composable
fun AuthNavHost(navController: NavHostController = rememberNavController()) {
    NavHost(navController = navController, startDestination = Routes.Welcome) {
        composable<Routes.Welcome> {
            WelcomeScreen(
                onSignUp = { navController.navigate(Routes.SignUp) },
                onSignIn = { navController.navigate(Routes.SignIn) },
            )
        }
        composable<Routes.SignIn> {
            SignInRoute(
                onBack = navController::navigateUp,
                onForgotPassword = { navController.navigate(Routes.PasswordReset) },
                onSignUp = { navController.swapTo(Routes.SignUp) },
            )
        }
        composable<Routes.SignUp> {
            SignUpRoute(
                onBack = navController::navigateUp,
                onSignIn = { navController.swapTo(Routes.SignIn) },
            )
        }
        composable<Routes.PasswordReset> {
            PasswordResetRoute(onBack = navController::navigateUp)
        }
    }
}

/**
 * Giriş ile kayıt arasındaki geçiş. Yığına eklemek yerine karşılamanın üstündekini değiştirir:
 * iki ekran arasında gidip gelmek yığını şişirmesin, geri tuşu her hâlükârda karşılamaya dönsün.
 */
private fun NavHostController.swapTo(route: Any) {
    navigate(route) {
        popUpTo(Routes.Welcome)
        launchSingleTop = true
    }
}
