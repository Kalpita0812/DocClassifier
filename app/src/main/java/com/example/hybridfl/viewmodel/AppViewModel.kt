package com.example.hybridfl.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.hybridfl.network.FLUpdatePayload
import com.example.hybridfl.network.NetworkClient
import com.example.hybridfl.tflite.TFLiteHelper
import com.example.hybridfl.tflite.TextProcessor
import com.example.hybridfl.utils.ResourceMonitor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val tfliteHelper = TFLiteHelper(application)

    private val _probabilities = MutableStateFlow<List<Float>>(List(14) { 0f })
    val probabilities: StateFlow<List<Float>> = _probabilities.asStateFlow()

    private val _flStatus = MutableStateFlow("Waiting")
    val flStatus: StateFlow<String> = _flStatus.asStateFlow()

    private val _batteryPercentage = MutableStateFlow(0f)
    val batteryPercentage: StateFlow<Float> = _batteryPercentage.asStateFlow()

    private val _computeState = MutableStateFlow("")
    val computeState: StateFlow<String> = _computeState.asStateFlow()

    private val _serverResponse = MutableStateFlow("")
    val serverResponse: StateFlow<String> = _serverResponse.asStateFlow()

    private val _processingStatus = MutableStateFlow("Idle")
    val processingStatus: StateFlow<String> = _processingStatus.asStateFlow()

    fun processTextAndRunFL(text: String) {
        viewModelScope.launch {
            _processingStatus.value = "Processing text..."
            
            // 1. Text Preprocessing
            val inputSequence = TextProcessor.processText(text)
            Log.d("FL_VALIDATION", "Input tensor shape: [1, ${inputSequence.size}]")
            
            // 2. Inference
            _processingStatus.value = "Running inference..."
            val outputProbabilities = tfliteHelper.predict(inputSequence)
            
            if (outputProbabilities == null) {
                _processingStatus.value = "Inference failed."
                return@launch
            }
            
            _probabilities.value = outputProbabilities.toList()
            Log.d("FL_VALIDATION", "Output probability distribution: ${outputProbabilities.joinToString(", ")}")
            
            // Find max class
            val maxIndex = outputProbabilities.indices.maxByOrNull { outputProbabilities[it] } ?: 0
            val predictedClass = "Class_$maxIndex"
            Log.d("FL_VALIDATION", "Selected class index: $maxIndex ($predictedClass)")

            _processingStatus.value = "Checking resources..."

            // 3. Resource Monitoring
            val resourceState = ResourceMonitor.getResourceState(getApplication())
            val computeSnapshot = "Cores: ${resourceState.availableProcessors}, Mem: ${resourceState.availableMemoryMB}MB, Low Mem: ${resourceState.isLowMemory}"
            _batteryPercentage.value = resourceState.batteryPercentage
            _computeState.value = computeSnapshot
            
            Log.d("FL_VALIDATION", "Battery snapshot: ${resourceState.batteryPercentage}%, Compute snapshot: $computeSnapshot")

            // 4. FL Participation Decision
            if (!resourceState.canParticipate) {
                _flStatus.value = "Skipped (low resources)"
                _processingStatus.value = "FL Update Skipped."
                return@launch
            }

            _flStatus.value = "Updating..."
            _processingStatus.value = "Sending FL Update..."

            // 5. Network Update
            try {
                val payload = FLUpdatePayload(counts = mapOf(predictedClass to 1))
                Log.d("FL_VALIDATION", "Payload sent to server: $payload")
                
                val response = NetworkClient.api.sendUpdate(payload)
                
                if (response.isSuccessful) {
                    _flStatus.value = "Updated"
                    _serverResponse.value = response.body().toString()
                    _processingStatus.value = "FL Update Successful!"
                } else {
                    _flStatus.value = "Failed: Server Error"
                    _serverResponse.value = "Error: ${response.code()}"
                    _processingStatus.value = "FL Update Failed."
                }
            } catch (e: Exception) {
                _flStatus.value = "Failed: Network Error"
                _serverResponse.value = e.message ?: "Unknown Error"
                _processingStatus.value = "Network exception occurred."
                Log.e("AppViewModel", "Network error", e)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        tfliteHelper.close()
    }
}
