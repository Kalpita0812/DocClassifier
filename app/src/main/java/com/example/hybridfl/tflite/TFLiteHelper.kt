package com.example.hybridfl.tflite

import android.content.Context
import android.util.Log
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.exp

class TFLiteHelper(private val context: Context) {

    private var interpreter: Interpreter? = null
    private val MODEL_NAME = "model.tflite"
    private val TAG = "TFLiteHelper"

    init {
        loadModel()
    }

    private fun loadModel() {
        try {
            val mappedByteBuffer = loadModelFile(context, MODEL_NAME)
            val options = Interpreter.Options()
            options.setNumThreads(4)
            interpreter = Interpreter(mappedByteBuffer, options)
            Log.d(TAG, "TFLite model loaded successfully.")
        } catch (e: Exception) {
            Log.e(TAG, "Error loading model: ${e.message}")
            interpreter = null
        }
    }

    private fun loadModelFile(context: Context, modelName: String): MappedByteBuffer {
        val fileDescriptor = context.assets.openFd(modelName)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        val startOffset = fileDescriptor.startOffset
        val declaredLength = fileDescriptor.declaredLength
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)
    }

    fun predict(inputSequence: FloatArray): FloatArray? {
        if (interpreter == null) {
            Log.e(TAG, "Interpreter is not initialized.")
            return null
        }

        if (inputSequence.size != 100) {
            Log.e(TAG, "Input sequence shape mismatch. Expected 100, got ${inputSequence.size}")
            return null
        }

        return try {
            // Model input shape: [1, 100]
            val inputArray = Array(1) { inputSequence }
            
            // Model output shape: [1, 14]
            val outputArray = Array(1) { FloatArray(14) }

            interpreter?.run(inputArray, outputArray)

            val rawOutput = outputArray[0]
            
            // Log raw output for debugging
            Log.d(TAG, "Raw model output: ${rawOutput.joinToString(", ")}")
            
            // Apply Softmax to ensure valid probability distribution
            applySoftmax(rawOutput)
        } catch (e: Exception) {
            Log.e(TAG, "Inference failed: ${e.message}")
            null
        }
    }

    private fun applySoftmax(logits: FloatArray): FloatArray {
        val maxLogit = logits.maxOrNull() ?: 0f
        var sum = 0f
        val expValues = FloatArray(logits.size)
        
        for (i in logits.indices) {
            val expVal = exp(logits[i] - maxLogit)
            expValues[i] = expVal
            sum += expVal
        }
        
        for (i in expValues.indices) {
            expValues[i] = expValues[i] / sum
        }
        return expValues
    }

    fun close() {
        interpreter?.close()
        interpreter = null
    }
}
