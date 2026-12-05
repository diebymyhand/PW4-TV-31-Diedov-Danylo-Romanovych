package com.example.thermalpowerstation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.thermalpowerstation.pw13.Pw13Screen
import com.example.thermalpowerstation.pw14.Pw14Screen
import com.example.thermalpowerstation.pw15.Pw15Screen
import com.example.thermalpowerstation.pw16.Pw16Screen
import com.example.thermalpowerstation.ui.theme.ThermalPowerStationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { ThermalPowerStationTheme { StationApp() } }
    }
}

@Composable
private fun StationApp() {
    var lesson by rememberSaveable { mutableIntStateOf(13) }
    val screenState = rememberSaveableStateHolder()
    // Безпечні відступи Scaffold враховують також відкриту клавіатуру.
    Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { insets ->
        Box(
            modifier = Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(Modifier.widthIn(max = 680.dp).fillMaxSize()) {
                Text(
                    "Газова теплова електростанція",
                    Modifier.padding(top = 12.dp),
                    style = MaterialTheme.typography.titleLarge
                )
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (number in 13..16) {
                        FilterChip(
                            selected = lesson == number,
                            onClick = { lesson = number },
                            label = { Text("ПЗ $number") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
                screenState.SaveableStateProvider(lesson) {
                    when (lesson) {
                        13 -> Pw13Screen()
                        14 -> Pw14Screen()
                        15 -> Pw15Screen()
                        16 -> Pw16Screen()
                    }
                }
            }
        }
    }
}
