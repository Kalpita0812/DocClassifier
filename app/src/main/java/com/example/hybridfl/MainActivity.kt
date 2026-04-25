package com.example.hybridfl

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.hybridfl.viewmodel.AppViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    HybridFLApp(viewModel)
                }
            }
        }
    }
}

@Composable
fun HybridFLApp(viewModel: AppViewModel) {
    val probabilities by viewModel.probabilities.collectAsState()
    val flStatus by viewModel.flStatus.collectAsState()
    val batteryPercentage by viewModel.batteryPercentage.collectAsState()
    val computeState by viewModel.computeState.collectAsState()
    val serverResponse by viewModel.serverResponse.collectAsState()
    val processingStatus by viewModel.processingStatus.collectAsState()

    var inputText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("Hybrid Federated Learning", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = inputText,
            onValueChange = { inputText = it },
            label = { Text("Input Document Text") },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 5
        )

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = { viewModel.processTextAndRunFL(inputText) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Process & Participate")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("System Status", fontWeight = FontWeight.Bold)
                Text("Status: $processingStatus")
                Text("Battery: $batteryPercentage%")
                Text("Compute: $computeState")
                Text("FL Status: $flStatus", color = if (flStatus == "Updated") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text("Class Probabilities (14 Classes)", fontWeight = FontWeight.Bold)
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            itemsIndexed(probabilities) { index, prob ->
                val probPercent = String.format("%.2f%%", prob * 100)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Class $index:")
                    Text(probPercent)
                }
            }
        }

        if (serverResponse.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Server Response", fontWeight = FontWeight.Bold)
                    Text(serverResponse)
                }
            }
        }
    }
}
