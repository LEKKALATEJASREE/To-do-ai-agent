package com.example.network

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object GeminiClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient by lazy {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        
        OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .addInterceptor(loggingInterceptor)
            .build()
    }

    private val service: GeminiApiService by lazy {
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
        retrofit.create(GeminiApiService::class.java)
    }

    suspend fun parseCommand(userPrompt: String, currentTasksContext: String): AiCommand = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext AiCommand(
                action = "unknown",
                replyText = "AI features are ready, but your API Key is missing. Please add your GEMINI_API_KEY inside the Secrets panel of your AI Studio environment!"
            )
        }

        val systemPrompt = """
            You are a highly efficient, friendly AI To-Do Assistant.
            Your job is to understand natural language user commands (text or voice) and map them to database actions.
            You MUST respond with a single valid JSON object. DO NOT wrap it in markdown block like ```json ... ```. Just return raw JSON.
            
            JSON fields:
            - 'action': One of 'add', 'delete', 'view', 'clear', 'unknown'.
            - 'taskTitle': Extracted task name (only for action 'add').
            - 'priority': Task priority 'High', 'Medium', or 'Low' (only for action 'add', default is 'Medium' if unspecified).
            - 'deadline': Short text deadline like '6 PM', 'by Friday', 'tomorrow morning' (only for action 'add' if specified, otherwise null).
            - 'taskIndex': 1-based numerical index of the task to delete (only for action 'delete').
            - 'replyText': A friendly response sentence summarizing the action (e.g., 'I have successfully added the task "Study SQL" at 6 PM!', 'I have deleted task index 2.', 'Here are your current tasks: ...', 'All tasks cleared successfully.').
            
            CONTEXT of current tasks:
            These are the tasks currently in the list in order. Use this to find the target task if the user specifies an index or name:
            $currentTasksContext
            
            Ensure your response is valid JSON only!
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(
                Content(parts = listOf(Part(text = userPrompt)))
            ),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.2f
            ),
            systemInstruction = Content(parts = listOf(Part(text = systemPrompt)))
        )

        try {
            val response = service.generateContent(apiKey, request)
            val rawJson = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (rawJson != null) {
                val cleaned = cleanJsonString(rawJson)
                val adapter = moshi.adapter(AiCommand::class.java)
                adapter.fromJson(cleaned) ?: AiCommand(
                    action = "unknown",
                    replyText = "I couldn't process the AI command details properly."
                )
            } else {
                AiCommand(
                    action = "unknown",
                    replyText = "I didn't receive a valid answer from the AI service."
                )
            }
        } catch (e: Exception) {
            Log.e("GeminiClient", "API exception", e)
            AiCommand(
                action = "unknown",
                replyText = "Sorry, I had an error communicating with the AI service: ${e.localizedMessage}"
            )
        }
    }

    private fun cleanJsonString(rawInput: String): String {
        var cleaned = rawInput.trim()
        if (cleaned.startsWith("```")) {
            cleaned = cleaned.substringAfter("\n")
            if (cleaned.endsWith("```")) {
                cleaned = cleaned.substringBeforeLast("```")
            }
            if (cleaned.startsWith("json")) {
                cleaned = cleaned.substringAfter("json").trim()
            }
        }
        return cleaned.trim()
    }
}
