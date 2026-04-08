package com.example.facemuse

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.Serializable

class RoutineActivity : AppCompatActivity() {

    private lateinit var stepsContainer: LinearLayout
    private var morningRoutine: List<RoutineStep> = emptyList()
    private var nightRoutine: List<RoutineStep> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_routine)

        // **THE FIX: Check for the dynamic routine from the Intent**
        val routine = getSerializable(intent, "ROUTINE_EXTRA", SkincareRoutine::class.java)
        if (routine != null) {
            morningRoutine = routine.morning
            nightRoutine = routine.night
        } else {
            // Fallback to default data if none is provided (for testing)
            morningRoutine = listOf(
                RoutineStep(1, "Default Cleanser", "..."),
                RoutineStep(2, "Default Moisturizer", "...")
            )
            nightRoutine = listOf(
                RoutineStep(1, "Default Night Cream", "...")
            )
        }

        stepsContainer = findViewById(R.id.llRoutineSteps)
        val morningTab = findViewById<TextView>(R.id.tabMorning)
        val nightTab = findViewById<TextView>(R.id.tabNight)
        val backButton = findViewById<TextView>(R.id.tvBack)
        val askChatbotButton = findViewById<Button>(R.id.btnAskChatbot)
        val feedbackLink = findViewById<TextView>(R.id.tvShareFeedback)

        // Set initial routine
        updateRoutine(morningRoutine)

        morningTab.setOnClickListener {
            it.background = getDrawable(R.drawable.tab_selected_background)
            nightTab.background = getDrawable(R.drawable.tab_unselected_background)
            updateRoutine(morningRoutine)
        }

        nightTab.setOnClickListener {
            it.background = getDrawable(R.drawable.tab_selected_background)
            morningTab.background = getDrawable(R.drawable.tab_unselected_background)
            updateRoutine(nightRoutine)
        }

        backButton.setOnClickListener { finish() }
        askChatbotButton.setOnClickListener { startActivity(Intent(this, ChatBotActivity::class.java)) }
        feedbackLink.setOnClickListener { startActivity(Intent(this, FeedbackActivity::class.java)) }
    }

    private fun updateRoutine(steps: List<RoutineStep>) {
        stepsContainer.removeAllViews()
        for (step in steps) {
            val stepView = LayoutInflater.from(this).inflate(R.layout.item_routine_step, stepsContainer, false)
            stepView.findViewById<TextView>(R.id.tvStepNumber).text = step.step.toString()
            stepView.findViewById<TextView>(R.id.tvStepTitle).text = step.product
            stepView.findViewById<TextView>(R.id.tvStepDescription).text = step.instructions
            stepsContainer.addView(stepView)
        }
    }

    // Helper function for backwards compatibility with older Android versions
    private fun <T : Serializable?> getSerializable(intent: Intent, key: String, clazz: Class<T>): T? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra(key, clazz)
        } else {
            intent.getSerializableExtra(key) as? T
        }
    }
}
