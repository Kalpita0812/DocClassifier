package com.example.hybridfl.tflite

object TextProcessor {
    private const val VOCAB_SIZE = 8000
    private const val MAX_SEQUENCE_LENGTH = 100

    fun processText(text: String): FloatArray {
        // 1. Lowercase text
        var processed = text.lowercase()

        // 2. Remove special characters (keep alphanumeric and whitespace)
        val re = Regex("[^a-z0-9\\s]")
        processed = processed.replace(re, "")

        // 3. Tokenize by whitespace
        val tokens = processed.split("\\s+".toRegex()).filter { it.isNotEmpty() }

        // 4 & 5. Hash tokens -> (hash % 8000) and Pad/truncate -> length 100
        val sequence = FloatArray(MAX_SEQUENCE_LENGTH) { 0f }
        
        for (i in 0 until minOf(tokens.size, MAX_SEQUENCE_LENGTH)) {
            val token = tokens[i]
            // Consistent hashing: use abs(hashCode)
            val hash = kotlin.math.abs(token.hashCode()) % VOCAB_SIZE
            sequence[i] = hash.toFloat()
        }

        return sequence
    }
}
