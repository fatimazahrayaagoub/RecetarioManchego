package com.example.recetariomanchego

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.recetariomanchego.data.Ajustes
import com.example.recetariomanchego.data.AjustesRepositorio
import com.example.recetariomanchego.data.ModoTema
import com.example.recetariomanchego.data.ajustesDataStore
import com.example.recetariomanchego.ui.AjustesScreen
import com.example.recetariomanchego.ui.AjustesViewModel
import com.example.recetariomanchego.ui.FichaRecetaScreen
import com.example.recetariomanchego.ui.ListaRecetasScreen
import com.example.recetariomanchego.ui.RecetasViewModel
import com.example.recetariomanchego.ui.theme.RecetarioManchegoTheme

sealed class Screen(val route: String) {
    data object Lista : Screen("lista")
    data object Ficha : Screen("ficha/{id}") {
        fun createRoute(id: Int): String = "ficha/$id"
    }
    data object Ajustes : Screen("ajustes")
}

@Composable
fun AppNavigation(
    ajustes: Ajustes = Ajustes(),
    ajustesViewModel: AjustesViewModel = viewModel(),
    viewModel: RecetasViewModel = viewModel()
) {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = Screen.Lista.route
    ) {
        composable(Screen.Lista.route) {
            ListaRecetasScreen(
                viewModel = viewModel,
                ajustes = ajustes,
                onAbrirAjustes = { navController.navigate(Screen.Ajustes.route) },
                onCambiarDificultad = ajustesViewModel::cambiarDificultad,
                onVerFicha = { id -> navController.navigate(Screen.Ficha.createRoute(id)) }
            )
        }
        composable(
            route = Screen.Ficha.route,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: -1

            val recetas by viewModel.recetas.collectAsStateWithLifecycle()

            val receta = recetas.firstOrNull { it.id == id }
            
            if (receta != null) {
                FichaRecetaScreen(
                    receta = receta,
                    onVolver = { navController.popBackStack() },
                    onAlternarFavorito = { viewModel.alternarFavorita(receta.id) }
                )
            } else {
                Text(
                    text = stringResource(R.string.receta_no_encontrada),
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
        composable(Screen.Ajustes.route) {
            AjustesScreen(
                ajustes = ajustes,
                onCambiarModoTema = ajustesViewModel::cambiarModoTema,
                onCambiarColoresDinamicos = ajustesViewModel::cambiarColoresDinamicos,
                onCambiarOrden = ajustesViewModel::cambiarOrden,
                onVolver = { navController.popBackStack() }
            )
        }
    }
}

class MainActivity : ComponentActivity() {

    private val ajustesViewModel: AjustesViewModel by viewModels {
        viewModelFactory {
            initializer {
                AjustesViewModel(AjustesRepositorio(applicationContext.ajustesDataStore))
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Debe ir antes de super.onCreate
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // La pantalla de inicio sigue visible hasta que llegan los ajustes guardados
        splashScreen.setKeepOnScreenCondition { ajustesViewModel.ajustes.value == null }

        setContent {
            val ajustes by ajustesViewModel.ajustes.collectAsStateWithLifecycle()
            val actuales = ajustes
            if (actuales != null) {
                val oscuro = when (actuales.modoTema) {
                    ModoTema.SISTEMA -> isSystemInDarkTheme()
                    ModoTema.CLARO -> false
                    ModoTema.OSCURO -> true
                }
                RecetarioManchegoTheme(
                    darkTheme = oscuro,
                    dynamicColor = actuales.coloresDinamicos
                ) {
                    AppNavigation(ajustes = actuales, ajustesViewModel = ajustesViewModel)
                }
            }
        }
    }
}
