package com.example.facemuse

import com.google.gson.annotations.SerializedName
import java.io.Serializable

// --- CORE DATA MODELS ---

data class AnalysisResult(
    val date: Long,
    val imageUri: String,
    val analysisText: String,
    val routine: SkincareRoutine? = null
) : Serializable

data class SkincareRoutine(
    @SerializedName("morning_routine") val morning: List<RoutineStep>,
    @SerializedName("night_routine") val night: List<RoutineStep>
) : Serializable

data class RoutineStep(
    val step: Int,
    val product: String,
    val instructions: String
) : Serializable

// --- DATA MODELS FOR GEMINI API ---

// Request Models
data class GeminiRequest(
    val contents: List<Content>
)

data class Content(
    val parts: List<Part>
)

// **THE FIX: Part can now contain either text or image data (or both)**
data class Part(
    val text: String? = null,
    val inlineData: InlineData? = null
)

data class InlineData(
    val mimeType: String,
    val data: String // Base64-encoded image
)

// Response Models
data class GeminiResponse(
    val candidates: List<Candidate>?
)

data class Candidate(
    val content: Content
)

data class AiResponse(
    @SerializedName("analysis_summary") val analysisSummary: String,
    val hydration: AnalysisMetric,
    val texture: AnalysisMetric,
    @SerializedName("skin_tone") val skinTone: AnalysisMetric,
    val routine: SkincareRoutine
)

data class AnalysisMetric(val status: String, val score: Int)
