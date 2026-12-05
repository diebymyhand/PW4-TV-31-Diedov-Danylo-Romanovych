package com.example.thermalpowerstation.stations

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun StationCard(
    station: Station,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showForecast: Boolean = false,
    expanded: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().semantics { this.selected = selected },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) colors.primaryContainer else colors.surfaceContainer,
            contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface
        )
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(station.name, style = MaterialTheme.typography.titleMedium)
            Text("${station.type.label} · ${station.status.label}",
                style = MaterialTheme.typography.bodyMedium)
            val power = if (showForecast) "${station.forecastMw} МВт · прогноз"
                else "${station.powerMw} МВт"
            Text(power, style = MaterialTheme.typography.headlineSmall)
            if (selected && expanded) {
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Text(station.type.description, style = MaterialTheme.typography.titleSmall)
                Text(station.description, style = MaterialTheme.typography.bodyMedium)
                Text("Витрата газу · ${station.gasPerHour} тис. м³/год")
                Text("Прогноз · ${station.forecastMw} МВт")
                Text("Оновлено · ${station.updatedOn}")
            }
        }
    }
}

@Composable
fun StationFilters(
    filter: StationFilter,
    sorts: List<StationSort>,
    onChange: (StationFilter) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OptionMenu("Тип", filter.type, listOf(null) + UnitType.entries,
                { it?.label ?: "Усі типи" }, { onChange(filter.copy(type = it)) },
                Modifier.weight(1f))
            OptionMenu("Статус", filter.status, listOf(null) + StationStatus.entries,
                { it?.label ?: "Усі статуси" }, { onChange(filter.copy(status = it)) },
                Modifier.weight(1f))
        }
        OptionMenu("Сортування", filter.sort, sorts, { it.label },
            { onChange(filter.copy(sort = it)) }, Modifier.fillMaxWidth())
    }
}

@Composable
private fun <T> OptionMenu(
    label: String,
    selected: T,
    options: List<T>,
    title: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall)
                Text(title(selected), style = MaterialTheme.typography.labelLarge)
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(title(option)) },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}
