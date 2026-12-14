package com.example.recetariomanchego.ui

import android.content.res.Configuration
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.recetariomanchego.R
import com.example.recetariomanchego.data.Ajustes
import com.example.recetariomanchego.data.CriterioOrden
import com.example.recetariomanchego.data.Dificultad
import com.example.recetariomanchego.data.Receta

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListaRecetasScreen(
    viewModel: RecetasViewModel,
    ajustes: Ajustes,
    onAbrirAjustes: () -> Unit,
    onVerFicha: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onCambiarDificultad: (Dificultad?) -> Unit
) {
    val recetas by viewModel.recetas.collectAsStateWithLifecycle()
    val expandidaId by viewModel.expandidaId.collectAsStateWithLifecycle()

    var textoBusqueda by rememberSaveable { mutableStateOf("") }

    val recetasFiltradas = recetas.filter { receta ->
        receta.nombre.contains(textoBusqueda.trim(), ignoreCase = true) &&
                (ajustes.dificultad == null || receta.dificultad == ajustes.dificultad)
    }
    val visibles = when (ajustes.orden) {
        CriterioOrden.NOMBRE -> recetasFiltradas.sortedBy { it.nombre }
        CriterioOrden.TIEMPO -> recetasFiltradas.sortedBy { it.tiempoMinutos }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.titulo_lista)) },
                actions = {
                    IconButton(onClick = onAbrirAjustes) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.cd_abrir_ajustes)
                        )
                    }
                }
            )
        }
    ) { padding ->

        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {

            OutlinedTextField(
                value = textoBusqueda,
                onValueChange = { textoBusqueda = it },
                label = { Text(stringResource(R.string.buscar_receta)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                trailingIcon = {
                    if (textoBusqueda.isNotEmpty()) {
                        IconButton(onClick = { textoBusqueda = "" }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Borrar búsqueda"
                            )
                        }
                    }
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = ajustes.dificultad == null,
                    onClick = { onCambiarDificultad(null) },
                    label = { Text(stringResource(R.string.filtro_todas)) }
                )
                Dificultad.entries.forEach { nivel ->
                    FilterChip(
                        selected = ajustes.dificultad == nivel,
                        onClick = { onCambiarDificultad(nivel) },
                        label = { Text(stringResource(nivel.etiquetaRes)) }
                    )
                }
            }

            if (visibles.isEmpty()) {
                Text(
                    text = stringResource(R.string.sin_resultados),
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items = visibles, key = { it.id }) { receta ->
                        TarjetaReceta(
                            receta = receta,
                            expandida = expandidaId == receta.id,
                            onAlternar = {
                                viewModel.alternarExpandida(receta.id)
                            },
                            onVerFicha = {
                                onVerFicha(receta.id)
                            },
                            onAlternarFavorito = {
                                viewModel.alternarFavorita(receta.id)
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FichaRecetaScreen(
    receta: Receta,
    onVolver: () -> Unit,
    onAlternarFavorito: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Punto crítico de adaptabilidad: se decide la disposición según la orientación.
    val configuracion = LocalConfiguration.current
    val esHorizontal = configuracion.orientation == Configuration.ORIENTATION_LANDSCAPE


    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(receta.nombre) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.volver)
                        )
                    }
                }
            )
        }
    ) { padding ->
        if (esHorizontal) {
            DisposicionHorizontal(receta = receta, modifier = modifier.padding(padding))
        } else {
            DisposicionVertical(receta = receta, modifier = modifier.padding(padding))
        }
    }
}

@Composable
private fun DisposicionVertical(receta: Receta, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        BloqueFoto(receta = receta, modifier = Modifier.fillMaxWidth().height(220.dp))
        Spacer(modifier = Modifier.height(16.dp))
        ContenidoReceta(receta = receta)
    }
}

@Composable
private fun DisposicionHorizontal(receta: Receta, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        BloqueFoto(
            receta = receta,
            modifier = Modifier
                .weight(0.4f)
                .fillMaxHeight()
        )
        Column(
            modifier = Modifier
                .weight(0.6f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
        ) {
            ContenidoReceta(receta = receta)
        }
    }
}

@Composable
private fun ContenidoReceta(receta: Receta) {
    BloqueResumen(receta = receta)
    Spacer(modifier = Modifier.height(16.dp))
    BloqueIngredientes(ingredientes = receta.ingredientes)
    Spacer(modifier = Modifier.height(16.dp))
    BloquePasos(pasos = receta.pasos)
}
