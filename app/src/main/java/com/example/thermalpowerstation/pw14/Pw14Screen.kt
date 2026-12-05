package com.example.thermalpowerstation.pw14

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.thermalpowerstation.stations.*

class GridViewModel(private val savedState: SavedStateHandle) : ViewModel() {
    val stations = com.example.thermalpowerstation.stations.stations
        .filter { it.type != UnitType.Condensing }
    val selectedId = savedState.getStateFlow("station", stations.first().id)

    fun select(id: Int) {
        savedState["station"] = id
    }
}

@Composable
fun Pw14Screen(model: GridViewModel = viewModel()) {
    val selectedId by model.selectedId.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    // Натискання маркера прокручує список навіть за повторного вибору тієї ж ТЕС.
    var markerTap by remember { mutableStateOf<Pair<Int, Long>?>(null) }
    LaunchedEffect(markerTap) {
        markerTap?.let { (id, _) ->
            val index = model.stations.indexOfFirst { it.id == id }
            if (index >= 0) listState.animateScrollToItem(index)
        }
    }
    val selected = model.stations.first { it.id == selectedId }
    Column(
        Modifier.fillMaxSize().padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Координатна сітка ТЕС", style = MaterialTheme.typography.headlineSmall)
        StationGrid(model.stations, selectedId, { id ->
            model.select(id)
            markerTap = id to ((markerTap?.second ?: 0) + 1)
        }, Modifier.fillMaxWidth().weight(1f))
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().weight(1.2f),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(model.stations, key = { it.id }) { station ->
                StationCard(station, station.id == selected.id, {
                    markerTap = null
                    model.select(station.id)
                }, showForecast = true, expanded = true)
            }
        }
    }
}

@Composable
internal fun StationGrid(
    stations: List<Station>,
    selectedId: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(4.dp)) {
            val pinSize = minOf(48.dp, maxHeight / 3, maxWidth / 4)
            val plotWidth = maxWidth - pinSize
            val plotHeight = maxHeight - pinSize
            val active = stations.firstOrNull { it.id == selectedId }
            Canvas(Modifier.matchParentSize()) {
                val margin = pinSize.toPx() / 2
                val width = plotWidth.toPx()
                val height = plotHeight.toPx()
                repeat(6) { index ->
                    val fraction = index / 5f
                    val x = margin + width * fraction
                    val y = margin + height * fraction
                    drawLine(colors.outline.copy(alpha = 0.30f), Offset(x, margin), Offset(x, margin + height))
                    drawLine(colors.outline.copy(alpha = 0.30f), Offset(margin, y), Offset(margin + width, y))
                }
                active?.let {
                    val x = margin + width * it.gridX()
                    val y = margin + height * it.gridY()
                    drawLine(colors.primary, Offset(x, margin), Offset(x, margin + height))
                    drawLine(colors.primary, Offset(margin, y), Offset(margin + width, y))
                }
            }
            // Вибраний маркер малюється останнім, поверх сусідніх маркерів.
            stations.sortedBy { it.id == selectedId }.forEach { station ->
                val selected = station.id == selectedId
                FilledIconButton(
                    onClick = { onSelect(station.id) },
                    modifier = Modifier.absoluteOffset(plotWidth * station.gridX(), plotHeight * station.gridY())
                        .size(pinSize).semantics {
                            contentDescription = station.name
                            this.selected = selected
                        },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (selected) colors.primary else colors.secondaryContainer,
                        contentColor = if (selected) colors.onPrimary else colors.onSecondaryContainer
                    )
                ) { Text(station.id.toString(), style = MaterialTheme.typography.labelLarge) }
            }
            if (stations.isEmpty()) {
                Text("Немає станцій для показу", Modifier.align(Alignment.Center))
            }
        }
    }
}

// Довгота зростає вправо, широта — вгору. Межі сталі під час фільтрації.
private fun Station.gridX() = ((coordinates.longitude - 24.0) / 14.0).toFloat().coerceIn(0f, 1f)
private fun Station.gridY() = ((53.0 - coordinates.latitude) / 8.0).toFloat().coerceIn(0f, 1f)
