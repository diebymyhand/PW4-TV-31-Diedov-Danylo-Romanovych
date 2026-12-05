package com.example.thermalpowerstation.pw15

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.thermalpowerstation.stations.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class CatalogState(
    val filter: StationFilter = StationFilter(),
    val stations: List<Station> = filter.apply(),
    val selectedId: Int? = null
)

class CatalogViewModel : ViewModel() {
    private val mutableState = MutableStateFlow(CatalogState())
    val state = mutableState.asStateFlow()

    fun filterBy(filter: StationFilter) {
        // Результати й вибір оновлюються одним станом, тож прихована картка не лишається вибраною.
        mutableState.update { previous ->
            val results = filter.apply()
            CatalogState(filter, results, previous.selectedId?.takeIf { id -> results.any { it.id == id } })
        }
    }

    fun select(id: Int) {
        mutableState.update { state -> state.copy(selectedId = id) }
    }

    fun toggleDetails(id: Int) {
        mutableState.update { state -> state.copy(selectedId = id.takeUnless { it == state.selectedId }) }
    }
}

@Composable
fun Pw15Screen(model: CatalogViewModel = viewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Каталог станцій", style = MaterialTheme.typography.headlineSmall)
            Text("Навчальні дані", style = MaterialTheme.typography.bodyMedium)
        }
        item {
            OutlinedTextField(
                value = state.filter.query,
                onValueChange = { model.filterBy(state.filter.copy(query = it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Пошук за назвою") },
                singleLine = true
            )
        }
        item { StationFilters(state.filter, StationSort.entries, model::filterBy) }
        item {
            Text(
                if (state.stations.isEmpty()) "За цими умовами станцій не знайдено"
                else "Знайдено станцій · ${state.stations.size}",
                style = MaterialTheme.typography.titleSmall
            )
        }
        items(state.stations, key = { it.id }) { station ->
            StationCard(station, state.selectedId == station.id, { model.toggleDetails(station.id) },
                expanded = true)
        }
    }
}
