package com.example.facemuse

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.ByteArrayOutputStream

class GeminiRepository {

    // **THE FIX: You MUST create a new key from Google AI Studio and paste it here.**
    private val apiKey = "AIzaSyD0b-BfF4bETgS-8Y4xvpKdxRcUXE0aFvc"

    private val api = Retrofit.Builder()
        .baseUrl("https://generativelanguage.googleapis.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(GeminiApi::class.java)

    // **FIX 1: A dedicated method for image analysis using gemini-pro-vision**
    suspend fun getAnalysisWithImage(prompt: String, image: Bitmap): String {
        if (apiKey.isBlank() || apiKey == "PASTE_YOUR_NEW_GOOGLE_AI_STUDIO_KEY_HERE") {
            return "{\"error\": \"API key is not set. Please create a new key in Google AI Studio and add it to GeminiRepository.kt\"}"
        }
        
        return try {
            val base64Image = bitmapToBase64(image)
            val request = GeminiRequest(contents = listOf(Content(parts = listOf(Part(text = prompt), Part(inlineData = InlineData(mimeType = "image/jpeg", data = base64Image))))))
            val response = api.generateWithImage(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "{\"error\": \"The AI returned an empty response.\"}"
        } catch (e: HttpException) {
            val errorBody = e.response()?.errorBody()?.string()
            Log.e("GeminiError", "API HTTP Error (Vision): ${e.code()} - $errorBody", e)
            "{\"error\": \"API Error (${e.code()}). Please enable the Generative Language API and billing in your Google Cloud project.\"}"
        } catch (e: Exception) {
            Log.e("GeminiError", "Image Analysis API Call Failed", e)
            "{\"error\": \"Service unavailable. Check connection. (${e.message})\"}"
        }
    }

    // **FIX 2: A dedicated method for text-only chat using gemini-pro**
    suspend fun getChatResponse(prompt: String): String {
        if (apiKey.isBlank() || apiKey == "PASTE_YOUR_NEW_GOOGLE_AI_STUDIO_KEY_HERE") return "API key is not set."

        return try {
            val request = GeminiRequest(contents = listOf(Content(parts = listOf(Part(text = prompt)))))
            val response = api.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "The AI returned an empty response."
        } catch (e: HttpException) {
            val errorBody = e.response()?.errorBody()?.string()
            Log.e("GeminiError", "API HTTP Error (Chat): ${e.code()} - $errorBody", e)
            "AI service unavailable. Please check your Google Cloud project configuration."
        } catch (e: Exception) {
            Log.e("GeminiError", "Chat API Call Failed", e)
            "AI service unavailable. (${e.message})"
        }
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val byteArrayOutputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, byteArrayOutputStream)
        val byteArray = byteArrayOutputStream.toByteArray()
        return Base64.encodeToString(byteArray, Base64.DEFAULT)
    }
}
