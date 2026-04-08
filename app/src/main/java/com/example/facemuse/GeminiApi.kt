package com.example.facemuse

import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query

// This interface defines the API endpoints for Gemini.
interface GeminiApi {

    // **THE FIX: A dedicated endpoint for the stable vision model.**
    @POST("v1beta/models/gemini-pro-vision:generateContent")
    suspend fun generateWithImage(
        @Query("key") apiKey: String,
        @Body body: GeminiRequest
    ): GeminiResponse

    // **THE FIX: A dedicated endpoint for the text-only 'gemini-pro' model as requested.**
    @POST("v1beta/models/gemini-pro:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body body: GeminiRequest
    ): GeminiResponse
}
