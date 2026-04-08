package com.example.facemuse

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import kotlinx.coroutines.launch

data class ErrorResponse(val error: String)

class ResultActivity : AppCompatActivity() {

    private val geminiRepository = GeminiRepository()
    private var currentRoutine: SkincareRoutine? = null
    private var analysisSummary: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_result)

        val ivResult = findViewById<ImageView>(R.id.ivResult)
        val analysisItemsLayout = findViewById<LinearLayout>(R.id.llAnalysisItems)
        val routineButton = findViewById<Button>(R.id.btnRoutine)
        val askButton = findViewById<Button>(R.id.btnAskQuestions)
        val historyLink = findViewById<TextView>(R.id.tvViewHistory)

        val imageUri = intent.data

        if (imageUri != null) {
            ivResult.setImageURI(imageUri)
            try {
                val bitmap = uriToBitmap(imageUri)
                getAndDisplayAnalysis(imageUri.toString(), bitmap, analysisItemsLayout, routineButton)
            } catch (e: Exception) {
                analysisItemsLayout.addView(createErrorView("Failed to load image for analysis."))
                Log.e("ResultActivity", "Bitmap Loading Error", e)
            }
        } else {
            analysisItemsLayout.addView(createErrorView("No image was provided for analysis."))
        }

        routineButton.setOnClickListener {
            if (currentRoutine != null) {
                val intent = Intent(this, RoutineActivity::class.java)
                intent.putExtra("ROUTINE_EXTRA", currentRoutine)
                startActivity(intent)
            }
        }

        askButton.setOnClickListener {
            val intent = Intent(this, ChatBotActivity::class.java)
            intent.putExtra("ANALYSIS_SUMMARY", analysisSummary)
            startActivity(intent)
        }
        
historyLink.setOnClickListener { startActivity(Intent(this, HistoryActivity::class.java)) }
    }

    private fun getAndDisplayAnalysis(
        imageUriString: String,
        imageBitmap: Bitmap,
        layout: LinearLayout,
        routineButton: Button
    ) {
        layout.removeAllViews()
        layout.addView(createLoadingView())
        routineButton.isEnabled = false

        lifecycleScope.launch {
            val prompt = """
            Analyze the user's face from the image for a skincare routine. Focus on hydration, texture, and skin tone.
            Based on your analysis, provide a personalized morning and night skincare routine.
            Your response MUST BE ONLY a valid JSON object with the following structure:
            {
              "analysis_summary": "A 2-3 sentence summary of the skin analysis.",
              "hydration": {"status": "<Good/Fair/Needs Attention>", "score": <0-100>},
              "texture": {"status": "<Good/Fair/Needs Attention>", "score": <0-100>},
              "skin_tone": {"status": "<Good/Fair/Needs Attention>", "score": <0-100>},
              "routine": {
                "morning_routine": [
                  {"step": 1, "product": "<Product Name>", "instructions": "<Brief instructions>"}
                ],
                "night_routine": [
                  {"step": 1, "product": "<Product Name>", "instructions": "<Brief instructions>"}
                ]
              }
            }
            Do not include any text, markdown, or formatting before or after the JSON.
            """

            // **THE FIX: Calling the dedicated image analysis method**
            val aiResponse = geminiRepository.getAnalysisWithImage(prompt, imageBitmap)
            layout.removeAllViews()

            if (aiResponse.contains("error")) {
                try {
                    val errorResult = Gson().fromJson(aiResponse, ErrorResponse::class.java)
                    layout.addView(createErrorView(errorResult.error))
                } catch (jsonError: JsonSyntaxException) {
                    layout.addView(createErrorView("An unknown error occurred."))
                }
                return@launch
            }

            try {
                val gson = Gson()
                val resultData = gson.fromJson(aiResponse, AiResponse::class.java)

                addAnalysisItem(layout, "Hydration", resultData.hydration.status, resultData.hydration.score)
                addAnalysisItem(layout, "Texture", resultData.texture.status, resultData.texture.score)
                addAnalysisItem(layout, "Skin Tone", resultData.skinTone.status, resultData.skinTone.score)

                currentRoutine = resultData.routine
                analysisSummary = resultData.analysisSummary
                routineButton.isEnabled = true

                val analysisResultForHistory = AnalysisResult(System.currentTimeMillis(), imageUriString, resultData.analysisSummary, resultData.routine)
                HistoryManager.saveAnalysis(this@ResultActivity, analysisResultForHistory)

            } catch (e: JsonSyntaxException) {
                layout.addView(createErrorView("The AI returned an invalid response. Please try again."))
                Log.e("ResultActivity", "JSON Parsing Error: $aiResponse", e)
            }
        }
    }

    private fun uriToBitmap(uri: Uri): Bitmap {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(this.contentResolver, uri))
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(this.contentResolver, uri)
        }
    }

    private fun addAnalysisItem(layout: LinearLayout, name: String, status: String, percentage: Int) {
        val itemView = LayoutInflater.from(this).inflate(R.layout.item_analysis_row, layout, false)
        itemView.findViewById<TextView>(R.id.tvAnalysisName).text = name
        itemView.findViewById<TextView>(R.id.tvAnalysisStatus).text = status
        itemView.findViewById<TextView>(R.id.tvAnalysisPercentage).text = "$percentage%"
        layout.addView(itemView)
    }

    private fun createLoadingView(): View = LayoutInflater.from(this).inflate(R.layout.item_loading, null)

    private fun createErrorView(message: String): View {
        val errorView = TextView(this)
        errorView.text = message
        errorView.setPadding(48, 48, 48, 48)
        errorView.gravity = android.view.Gravity.CENTER
        return errorView
    }
}
