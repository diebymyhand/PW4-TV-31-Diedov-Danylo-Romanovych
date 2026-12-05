package com.example.thermalpowerstation.pw13

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlin.random.Random

data class BlockOutput(val gasTurbine: Int, val steamTurbine: Int) {
    val total: Int get() = gasTurbine + steamTurbine
}

data class PowerSample(val actual: BlockOutput, val forecast: BlockOutput, val recovering: Boolean) {
    val deviation: Int get() = actual.total - forecast.total
}

private data class ActualReading(val output: BlockOutput, val recovering: Boolean = false)

class PowerViewModel : ViewModel() {
    private val actual = flow {
        var last = BlockOutput(0, 0)
        repeat(8) {
            last = BlockOutput(Random.nextInt(100, 201), Random.nextInt(55, 101))
            emit(ActualReading(last))
            delay(1_200)
        }
        emit(ActualReading(last, recovering = true))
        throw IOException("Втрачено зв’язок із датчиком")
    }.retryWhen { cause, _ ->
        // Повторюємо збір лише після збою датчика. Затримка не блокує UI.
        if (cause is IOException) {
            delay(3_000)
            true
        } else {
            false
        }
    }.shareIn(viewModelScope, SharingStarted.Lazily, replay = 1)

    private val forecast = flow {
        while (true) {
            emit(BlockOutput(Random.nextInt(130, 181), Random.nextInt(65, 91)))
            delay(2_000)
        }
    }.shareIn(viewModelScope, SharingStarted.Lazily, replay = 1)

    // Два джерела працюють незалежно. combine бере останнє значення кожного.
    val sample: StateFlow<PowerSample?> = combine(actual, forecast) { measured, predicted ->
        PowerSample(measured.output, predicted, measured.recovering)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun Pw13Screen(model: PowerViewModel = viewModel()) {
    val sample by model.sample.collectAsStateWithLifecycle()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Телеметрія енергоблоку", style = MaterialTheme.typography.headlineSmall)
            Text("Навчальна симуляція", style = MaterialTheme.typography.bodyMedium)
        }
        val reading = sample
        if (reading == null) {
            item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        } else {
            item {
                Text(
                    if (reading.recovering) "Збій датчика. Відновлення зв’язку…"
                    else "Датчик передає показники",
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = if (reading.recovering) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary
                )
            }
            item {
                PowerMetric(
                    if (reading.recovering) "Остання сумарна потужність" else "Сумарна потужність",
                    reading.actual.total.toString(), featured = true
                )
            }
            item {
                Text(
                    "Газова турбіна · ${reading.actual.gasTurbine} МВт\nПарова турбіна · ${reading.actual.steamTurbine} МВт",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            item { PowerMetric("Сумарний прогноз", reading.forecast.total.toString()) }
            item {
                val value = reading.deviation
                PowerMetric(
                    if (reading.recovering) "Відхилення за останнім виміром" else "Відхилення від прогнозу",
                    if (value > 0) "+$value" else value.toString()
                )
            }
        }
    }
}

@Composable
private fun PowerMetric(label: String, value: String, featured: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (featured) colors.primaryContainer else colors.surfaceContainer,
            contentColor = if (featured) colors.onPrimaryContainer else colors.onSurface
        )
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            Text("$value МВт", style = if (featured) MaterialTheme.typography.displayMedium
                else MaterialTheme.typography.headlineMedium)
        }
    }
}
