package com.example.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// --- Gemini API Contracts ---

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    val contents: List<Content>,
    val generationConfig: GenerationConfig? = null,
    val systemInstruction: Content? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class Part(
    val text: String? = null
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    val responseMimeType: String? = null,
    val temperature: Float? = null,
    val topP: Float? = null,
    val topK: Int? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    val candidates: List<Candidate>? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: Content? = null
)

// --- Parsed Assistant Intent ---

@JsonClass(generateAdapter = true)
data class AiCommand(
    val action: String, // "add", "delete", "view", "clear", "unknown"
    val taskTitle: String? = null,
    val priority: String? = null, // "High", "Medium", "Low"
    val deadline: String? = null,
    val taskIndex: Int? = null,
    val replyText: String
)
