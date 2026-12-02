package com.example.mpaz_pro_2.ui

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.mpaz_pro_2.data.local.AppDatabase
import com.example.mpaz_pro_2.data.local.AppRepository
import com.example.mpaz_pro_2.data.remote.TokenStore
import com.example.mpaz_pro_2.ui.screens.AuthScreen
import com.example.mpaz_pro_2.ui.screens.StudentScreen
import com.example.mpaz_pro_2.ui.screens.TeacherScreen
import com.example.mpaz_pro_2.ui.screens.UtpScreen
import com.example.mpaz_pro_2.ui.viewmodel.AuthViewModel
import com.example.mpaz_pro_2.ui.viewmodel.AuthViewModelFactory
import com.example.mpaz_pro_2.ui.viewmodel.MainViewModel
import com.example.mpaz_pro_2.ui.viewmodel.MainViewModelFactory

private fun routeFor(role: String, username: String): String {
    val base = when (role) {
        "UTP" -> "utp"
        "DOCENTE" -> "teacher"
        else -> "student"
    }
    return "$base/${Uri.encode(username)}"
}

@Composable
fun AppNavigation() {
    val context = LocalContext.current

    val database = remember { AppDatabase.getDatabase(context) }
    val repository = remember {
        AppRepository(
            sessionDao = database.sessionDao(),
            profileDao = database.localProfileDao()
        )
    }

    val authViewModel: AuthViewModel = viewModel(factory = AuthViewModelFactory(repository))
    val mainViewModel: MainViewModel = viewModel(factory = MainViewModelFactory(repository))

    val navController = rememberNavController()

    // Si el servidor rechaza el token (expiró), se cierra la sesión y se vuelve al login.
    LaunchedEffect(Unit) {
        TokenStore.unauthorized.collect {
            authViewModel.onSessionExpired()
            navController.navigate("auth") { popUpTo(0) { inclusive = true } }
        }
    }

    val logout: () -> Unit = {
        authViewModel.logout()
        navController.navigate("auth") { popUpTo(0) { inclusive = true } }
    }

    NavHost(navController = navController, startDestination = "splash") {
        // Pantalla de arranque: restaura la sesión guardada en Room (si el token sigue vigente).
        composable("splash") {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            LaunchedEffect(Unit) {
                val session = repository.restoreSession()
                val target = if (session == null) "auth" else routeFor(session.role, session.username)
                navController.navigate(target) { popUpTo("splash") { inclusive = true } }
            }
        }
        composable("auth") {
            AuthScreen(
                viewModel = authViewModel,
                onAuthSuccess = { user ->
                    navController.navigate(routeFor(user.role, user.username)) {
                        popUpTo("auth") { inclusive = true }
                    }
                }
            )
        }
        composable("utp/{username}") { backStackEntry ->
            val username = backStackEntry.arguments?.getString("username") ?: ""
            UtpScreen(username = username, viewModel = mainViewModel, onNavigateBack = logout)
        }
        composable("teacher/{username}") { backStackEntry ->
            val username = backStackEntry.arguments?.getString("username") ?: ""
            TeacherScreen(username = username, viewModel = mainViewModel, onNavigateBack = logout)
        }
        composable("student/{username}") { backStackEntry ->
            val username = backStackEntry.arguments?.getString("username") ?: ""
            StudentScreen(username = username, viewModel = mainViewModel, onNavigateBack = logout)
        }
    }
}