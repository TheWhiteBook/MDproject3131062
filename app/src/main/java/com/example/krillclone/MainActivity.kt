package com.example.krillclone

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import kotlin.math.sqrt

class MainActivity : AppCompatActivity(), SensorEventListener {

    private data class TriviaQuestion(
        val category: String,
        val question: String,
        val options: List<String>,
        val correctIndex: Int,
        val hint: String
    )

    // Teal & Orange Theme Palette
    private val colorTealDark = Color.parseColor("#004D40")
    private val colorTealPrimary = Color.parseColor("#00796B")
    private val colorTealLight = Color.parseColor("#E0F2F1")
    private val colorTealSoftBorder = Color.parseColor("#80CBC4")

    private val colorOrangePrimary = Color.parseColor("#EF6C00")
    private val colorOrangeBright = Color.parseColor("#FF8F00")
    private val colorOrangeLight = Color.parseColor("#FFF3E0")

    private val colorTextDark = Color.parseColor("#102A27")
    private val colorTextMuted = Color.parseColor("#4F6D6A")
    private val colorWhite = Color.parseColor("#FFFFFF")
    private val colorCorrectGreen = Color.parseColor("#1B5E20")
    private val colorWrongRed = Color.parseColor("#B71C1C")

    // Sensor fields for 3D accelerometer shake-to-hint
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var lastAcceleration = SensorManager.GRAVITY_EARTH
    private var currentAcceleration = SensorManager.GRAVITY_EARTH
    private var shakeDelta = 0.0f
    private var lastShakeTime = 0L

    // Game & Score state
    private val questions: List<TriviaQuestion> = listOf(
        TriviaQuestion(
            "Science",
            "Which planet in our solar system has the most moons?",
            listOf("Jupiter", "Saturn", "Mars", "Neptune"),
            1,
            "Hint: It is famous for its prominent ring system."
        ),
        TriviaQuestion(
            "Geography",
            "What is the smallest independent country in the world by area?",
            listOf("Monaco", "San Marino", "Vatican City", "Liechtenstein"),
            2,
            "Hint: It is completely enclosed within Rome, Italy."
        ),
        TriviaQuestion(
            "Computing",
            "What does HTTP stand for in web communication?",
            listOf(
                "HyperText Transfer Protocol",
                "High Transfer Text Process",
                "Hyperlink Transmission Tool Protocol",
                "Host Transfer Terminal Program"
            ),
            0,
            "Hint: The first two words describe linked web documents."
        ),
        TriviaQuestion(
            "Marine Life",
            "What do Antarctic krill primarily feed on?",
            listOf("Small fish", "Phytoplankton", "Sea sponges", "Kelp holdfasts"),
            1,
            "Hint: Microscopic marine algae drifting near the surface."
        ),
        TriviaQuestion(
            "History",
            "In which year did humans first land on the Moon?",
            listOf("1965", "1969", "1972", "1975"),
            1,
            "Hint: Apollo 11 touched down in the late 1960s."
        ),
        TriviaQuestion(
            "Mathematics",
            "What is the value of 12 squared (12²)?",
            listOf("124", "144", "132", "156"),
            1,
            "Hint: Multiply 12 by 10, then add 12 times 2."
        ),
        TriviaQuestion(
            "Literature",
            "Who wrote the novel '1984'?",
            listOf("Aldous Huxley", "George Orwell", "Ray Bradbury", "H.G. Wells"),
            1,
            "Hint: His real name was Eric Arthur Blair."
        ),
        TriviaQuestion(
            "Chemistry",
            "What chemical symbol represents gold on the periodic table?",
            listOf("Go", "Gd", "Au", "Ag"),
            2,
            "Hint: It comes from the Latin word 'aurum'."
        ),
        TriviaQuestion(
            "Android Dev",
            "Which component is used to persist small key-value pairs locally?",
            listOf("ContentProvider", "SharedPreferences", "BroadcastReceiver", "WorkManager"),
            1,
            "Hint: Commonly used for settings, flags, and high scores."
        ),
        TriviaQuestion(
            "World Landmarks",
            "In which city is the Acropolis located?",
            listOf("Rome", "Cairo", "Athens", "Istanbul"),
            2,
            "Hint: Capital city of Greece."
        ),
        TriviaQuestion(
            "Music",
            "How many semitones are in a standard musical octave?",
            listOf("8", "10", "12", "14"),
            2,
            "Hint: Count all black and white keys from C to the next C on a piano."
        ),
        TriviaQuestion(
            "Nature",
            "Which tree species is known for its distinctive white papery bark?",
            listOf("Oak", "Birch", "Cedar", "Mahogany"),
            1,
            "Hint: Often found in cool northern forests."
        )
    )

    private var sessionQuestions: List<TriviaQuestion> = emptyList()
    private var currentQuestionIndex = 0
    private var currentScore = 0
    private var bestScore = 0
    private var totalCorrectAnswers = 0
    private var gamesPlayed = 0
    private var isAnsweringLocked = false

    // Dynamic UI references for live updates
    private var liveScoreText: TextView? = null
    private var questionCounterText: TextView? = null
    private var categoryBadgeText: TextView? = null
    private var questionTextView: TextView? = null
    private var feedbackTextView: TextView? = null
    private var optionButtons: List<Button> = emptyList()
    private var nextButton: Button? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        loadSavedStats()

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        // Support optional explicit intent screen extra if launched from another screen/component
        val targetScreen = intent.getStringExtra("target_screen") ?: "MENU"
        when (targetScreen) {
            "GAME" -> startNewGameSession()
            "LEDGER" -> showLedgerScreen()
            else -> showMenuScreen()
        }
    }

    override fun onResume() {
        super.onResume()
        accelerometer?.let { sensor ->
            sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    // --- 3D Accelerometer Shake-to-Hint ---
    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        lastAcceleration = currentAcceleration
        currentAcceleration = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
        val delta = currentAcceleration - lastAcceleration
        shakeDelta = shakeDelta * 0.9f + delta

        val now = System.currentTimeMillis()
        if (shakeDelta > 12.0f && (now - lastShakeTime) > 1200L) {
            lastShakeTime = now
            val activeQuestion = sessionQuestions.getOrNull(currentQuestionIndex)
            val message = activeQuestion?.hint
                ?: "Shake detected! Jump into Play Trivia and shake for a question hint."
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op for standard UI sensor listener
    }

    // --- SharedPreferences Persistence ---
    private fun prefs() = getSharedPreferences("KrillClonePrefs", Context.MODE_PRIVATE)

    private fun loadSavedStats() {
        val sp = prefs()
        bestScore = sp.getInt("best_score", 0)
        totalCorrectAnswers = sp.getInt("total_correct", 0)
        gamesPlayed = sp.getInt("games_played", 0)
    }

    private fun saveGameResult(finalScore: Int, correctInRound: Int) {
        gamesPlayed += 1
        totalCorrectAnswers += correctInRound
        if (finalScore > bestScore) {
            bestScore = finalScore
        }
        prefs().edit()
            .putInt("best_score", bestScore)
            .putInt("total_correct", totalCorrectAnswers)
            .putInt("games_played", gamesPlayed)
            .apply()
    }

    private fun resetSavedStats() {
        bestScore = 0
        totalCorrectAnswers = 0
        gamesPlayed = 0
        prefs().edit()
            .putInt("best_score", 0)
            .putInt("total_correct", 0)
            .putInt("games_played", 0)
            .apply()
    }

    // --- Screen 1: Teal & Orange Menu ---
    private fun showMenuScreen() {
        clearDynamicViews()

        val root = createScreenContainer()

        // Hero Banner Card (Teal + Orange accent)
        val heroCard = createCardLayout(colorTealDark, colorOrangeBright, dp(22))
        val badge = TextView(this).apply {
            text = "MILESTONE 2 • 12 QUESTIONS"
            setTextColor(colorOrangeLight)
            textSize = 11f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(10), dp(4), dp(10), dp(4))
            background = createPillDrawable(colorOrangePrimary)
        }
        val title = TextView(this).apply {
            text = "KRILLCLONE TRIVIA"
            setTextColor(colorWhite)
            textSize = 28f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(10), 0, dp(4))
        }
        val subtitle = TextView(this).apply {
            text = "Teal & Orange Edition • Shake device during play for a hint!"
            setTextColor(colorTealLight)
            textSize = 14f
        }
        heroCard.addView(badge)
        heroCard.addView(title)
        heroCard.addView(subtitle)
        root.addView(heroCard)

        // Score Summary Strip
        val scoreCard = createCardLayout(colorTealLight, colorTealSoftBorder, dp(16))
        val scoreTitle = TextView(this).apply {
            text = "YOUR SCOREBOARD"
            setTextColor(colorTealDark)
            textSize = 12f
            setTypeface(typeface, Typeface.BOLD)
        }
        val scoreValue = TextView(this).apply {
            text = "Best Score: $bestScore pts  |  Correct: $totalCorrectAnswers"
            setTextColor(colorOrangePrimary)
            textSize = 17f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(4), 0, 0)
        }
        scoreCard.addView(scoreTitle)
        scoreCard.addView(scoreValue)
        root.addView(scoreCard)

        // Primary Action: Play Game (Orange CTA)
        val playBtn = createActionButton(
            label = "PLAY TRIVIA (${questions.size} QUESTIONS)",
            bgColor = colorOrangePrimary,
            textColor = colorWhite
        ).apply {
            setOnClickListener { startNewGameSession() }
        }
        root.addView(playBtn)

        // Secondary Action: Score Ledger (Teal)
        val ledgerBtn = createActionButton(
            label = "SCORE LEDGER & STATS",
            bgColor = colorTealPrimary,
            textColor = colorWhite
        ).apply {
            setOnClickListener { showLedgerScreen() }
        }
        root.addView(ledgerBtn)

        // Implicit Intent Action: Share Score
        val shareBtn = createOutlinedButton(
            label = "SHARE BEST SCORE (INTENT)",
            strokeColor = colorOrangePrimary,
            textColor = colorOrangePrimary,
            bgColor = colorOrangeLight
        ).apply {
            setOnClickListener { shareScoreImplicitIntent() }
        }
        root.addView(shareBtn)

        // Explicit Intent Action: Relaunch / Refresh Activity
        val refreshBtn = createOutlinedButton(
            label = "RELAUNCH ACTIVITY (EXPLICIT INTENT)",
            strokeColor = colorTealPrimary,
            textColor = colorTealDark,
            bgColor = colorWhite
        ).apply {
            setOnClickListener {
                val explicitIntent = Intent(this@MainActivity, MainActivity::class.java).apply {
                    putExtra("target_screen", "MENU")
                }
                startActivity(explicitIntent)
                finish()
            }
        }
        root.addView(refreshBtn)

        setContentView(wrapInScrollView(root))
    }

    // --- Screen 2: Trivia Game with Live Score ---
    private fun startNewGameSession() {
        sessionQuestions = questions.shuffled()
        currentQuestionIndex = 0
        currentScore = 0
        isAnsweringLocked = false
        showGameScreen()
        renderCurrentQuestion()
    }

    private fun showGameScreen() {
        clearDynamicViews()
        val root = createScreenContainer()

        // Top Bar: Back to Menu + Live Score Pill
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(12) }
        }

        val menuBtn = Button(this).apply {
            text = "← Menu"
            setTextColor(colorTealDark)
            textSize = 13f
            setTypeface(typeface, Typeface.BOLD)
            background = createCardDrawable(colorTealLight, colorTealSoftBorder, dp(10))
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setOnClickListener { showMenuScreen() }
        }

        val scorePill = TextView(this).apply {
            text = "SCORE: 0"
            setTextColor(colorWhite)
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            background = createPillDrawable(colorOrangePrimary)
            setPadding(dp(16), dp(8), dp(16), dp(8))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(10) }
        }
        liveScoreText = scorePill

        topBar.addView(menuBtn)
        topBar.addView(scorePill)
        root.addView(topBar)

        // Question Card
        val qCard = createCardLayout(colorWhite, colorTealPrimary, dp(18))

        val counterTv = TextView(this).apply {
            textSize = 12f
            setTextColor(colorTextMuted)
            setTypeface(typeface, Typeface.BOLD)
        }
        questionCounterText = counterTv

        val catBadge = TextView(this).apply {
            textSize = 11f
            setTextColor(colorOrangePrimary)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(2), 0, dp(8))
        }
        categoryBadgeText = catBadge

        val qTv = TextView(this).apply {
            textSize = 19f
            setTextColor(colorTextDark)
            setTypeface(typeface, Typeface.BOLD)
            setLineSpacing(6f, 1.15f)
        }
        questionTextView = qTv

        val hintTip = TextView(this).apply {
            text = "Tip: Shake phone for a hint"
            textSize = 12f
            setTextColor(colorTealPrimary)
            setPadding(0, dp(10), 0, 0)
        }

        qCard.addView(counterTv)
        qCard.addView(catBadge)
        qCard.addView(qTv)
        qCard.addView(hintTip)
        root.addView(qCard)

        // Answer Option Buttons
        val createdButtons = mutableListOf<Button>()
        for (i in 0 until 4) {
            val btn = Button(this).apply {
                textSize = 15f
                setTextColor(colorTextDark)
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                background = createCardDrawable(colorTealLight, colorTealSoftBorder, dp(12))
                setPadding(dp(16), dp(14), dp(16), dp(14))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(8) }
                setOnClickListener { handleAnswerSelected(i) }
            }
            createdButtons.add(btn)
            root.addView(btn)
        }
        optionButtons = createdButtons

        // Feedback banner
        val feedbackTv = TextView(this).apply {
            textSize = 14f
            setTypeface(typeface, Typeface.BOLD)
            visibility = View.GONE
            setPadding(dp(4), dp(12), dp(4), dp(4))
        }
        feedbackTextView = feedbackTv
        root.addView(feedbackTv)

        // Next / Finish Button
        val nextBtn = createActionButton(
            label = "NEXT QUESTION →",
            bgColor = colorTealPrimary,
            textColor = colorWhite
        ).apply {
            visibility = View.GONE
            setOnClickListener {
                currentQuestionIndex += 1
                if (currentQuestionIndex < sessionQuestions.size) {
                    renderCurrentQuestion()
                } else {
                    showRoundSummaryScreen()
                }
            }
        }
        nextButton = nextBtn
        root.addView(nextBtn)

        setContentView(wrapInScrollView(root))
    }

    private fun renderCurrentQuestion() {
        val q = sessionQuestions[currentQuestionIndex]
        isAnsweringLocked = false

        liveScoreText?.text = "SCORE: $currentScore"
        questionCounterText?.text = "QUESTION ${currentQuestionIndex + 1} OF ${sessionQuestions.size}"
        categoryBadgeText?.text = "CATEGORY: ${q.category.uppercase()}"
        questionTextView?.text = q.question

        feedbackTextView?.visibility = View.GONE
        nextButton?.visibility = View.GONE
        nextButton?.text = if (currentQuestionIndex == sessionQuestions.size - 1) {
            "SEE FINAL SCORE"
        } else {
            "NEXT QUESTION →"
        }

        optionButtons.forEachIndexed { idx, btn ->
            btn.isEnabled = true
            btn.text = q.options.getOrElse(idx) { "" }
            btn.setTextColor(colorTextDark)
            btn.background = createCardDrawable(colorTealLight, colorTealSoftBorder, dp(12))
        }
    }

    private fun handleAnswerSelected(selectedIndex: Int) {
        if (isAnsweringLocked) return
        isAnsweringLocked = true

        val q = sessionQuestions[currentQuestionIndex]
        val isCorrect = selectedIndex == q.correctIndex

        optionButtons.forEach { it.isEnabled = false }

        if (isCorrect) {
            currentScore += 10
            liveScoreText?.text = "SCORE: $currentScore"
            optionButtons[selectedIndex].background =
                createCardDrawable(Color.parseColor("#E8F5E9"), colorCorrectGreen, dp(12))
            optionButtons[selectedIndex].setTextColor(colorCorrectGreen)
            feedbackTextView?.text = "Correct! +10 points"
            feedbackTextView?.setTextColor(colorCorrectGreen)
        } else {
            optionButtons[selectedIndex].background =
                createCardDrawable(Color.parseColor("#FFEBEE"), colorWrongRed, dp(12))
            optionButtons[selectedIndex].setTextColor(colorWrongRed)

            optionButtons[q.correctIndex].background =
                createCardDrawable(Color.parseColor("#E8F5E9"), colorCorrectGreen, dp(12))
            optionButtons[q.correctIndex].setTextColor(colorCorrectGreen)

            feedbackTextView?.text = "Not quite! Correct answer: ${q.options[q.correctIndex]}"
            feedbackTextView?.setTextColor(colorWrongRed)
        }

        feedbackTextView?.visibility = View.VISIBLE
        nextButton?.visibility = View.VISIBLE
    }

    private fun showRoundSummaryScreen() {
        clearDynamicViews()

        val correctCount = currentScore / 10
        val maxPossibleScore = sessionQuestions.size * 10
        saveGameResult(currentScore, correctCount)

        val root = createScreenContainer()

        val summaryCard = createCardLayout(colorTealDark, colorOrangeBright, dp(22))
        val header = TextView(this).apply {
            text = "ROUND COMPLETE!"
            setTextColor(colorOrangeLight)
            textSize = 13f
            setTypeface(typeface, Typeface.BOLD)
        }
        val finalScoreTv = TextView(this).apply {
            text = "$currentScore / $maxPossibleScore pts"
            setTextColor(colorWhite)
            textSize = 30f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(6), 0, dp(4))
        }
        val detailTv = TextView(this).apply {
            text = "Answered $correctCount of ${sessionQuestions.size} correctly • Best: $bestScore pts"
            setTextColor(colorTealLight)
            textSize = 14f
        }
        summaryCard.addView(header)
        summaryCard.addView(finalScoreTv)
        summaryCard.addView(detailTv)
        root.addView(summaryCard)

        val playAgainBtn = createActionButton(
            label = "PLAY AGAIN",
            bgColor = colorOrangePrimary,
            textColor = colorWhite
        ).apply {
            setOnClickListener { startNewGameSession() }
        }
        root.addView(playAgainBtn)

        val shareBtn = createActionButton(
            label = "SHARE SCORE",
            bgColor = colorTealPrimary,
            textColor = colorWhite
        ).apply {
            setOnClickListener { shareScoreImplicitIntent(currentScore) }
        }
        root.addView(shareBtn)

        val menuBtn = createOutlinedButton(
            label = "BACK TO MAIN MENU",
            strokeColor = colorTealPrimary,
            textColor = colorTealDark,
            bgColor = colorTealLight
        ).apply {
            setOnClickListener { showMenuScreen() }
        }
        root.addView(menuBtn)

        setContentView(wrapInScrollView(root))
    }

    // --- Screen 3: Score Ledger ---
    private fun showLedgerScreen() {
        clearDynamicViews()
        loadSavedStats()

        val root = createScreenContainer()

        val titleTv = TextView(this).apply {
            text = "SCORE LEDGER"
            setTextColor(colorTealDark)
            textSize = 24f
            setTypeface(typeface, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(12) }
        }
        root.addView(titleTv)

        val ledgerCard = createCardLayout(colorTealLight, colorTealPrimary, dp(18))
        val rows = listOf(
            "All-Time Best Score" to "$bestScore points",
            "Total Correct Answers" to "$totalCorrectAnswers",
            "Completed Rounds" to "$gamesPlayed",
            "Question Bank Size" to "${questions.size} questions"
        )
        rows.forEachIndexed { index, (label, value) ->
            val rowView = TextView(this).apply {
                text = "$label:  $value"
                setTextColor(if (index == 0) colorOrangePrimary else colorTextDark)
                textSize = if (index == 0) 17f else 15f
                setTypeface(typeface, if (index == 0) Typeface.BOLD else Typeface.NORMAL)
                setPadding(0, if (index == 0) 0 else dp(8), 0, 0)
            }
            ledgerCard.addView(rowView)
        }
        root.addView(ledgerCard)

        val resetBtn = createOutlinedButton(
            label = "RESET SAVED SCORE",
            strokeColor = colorWrongRed,
            textColor = colorWrongRed,
            bgColor = Color.parseColor("#FFEBEE")
        ).apply {
            setOnClickListener {
                resetSavedStats()
                showLedgerScreen()
                Toast.makeText(this@MainActivity, "Score ledger reset", Toast.LENGTH_SHORT).show()
            }
        }
        root.addView(resetBtn)

        val backBtn = createActionButton(
            label = "BACK TO MAIN MENU",
            bgColor = colorTealPrimary,
            textColor = colorWhite
        ).apply {
            setOnClickListener { showMenuScreen() }
        }
        root.addView(backBtn)

        setContentView(wrapInScrollView(root))
    }

    // --- Implicit Intent Helper ---
    private fun shareScoreImplicitIntent(scoreToShare: Int = bestScore) {
        val shareText =
            "I scored $scoreToShare points in KrillClone Trivia (Best: $bestScore pts across ${questions.size} questions)!"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        startActivity(Intent.createChooser(intent, "Share KrillClone Score"))
    }

    // --- View & Styling Helpers ---
    private fun clearDynamicViews() {
        liveScoreText = null
        questionCounterText = null
        categoryBadgeText = null
        questionTextView = null
        feedbackTextView = null
        optionButtons = emptyList()
        nextButton = null
    }

    private fun wrapInScrollView(content: View): ScrollView {
        return ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#F4FAF9"))
            isFillViewport = true
            addView(content)
        }
    }

    private fun createScreenContainer(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(24))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
    }

    private fun createCardLayout(bgColor: Int, strokeColor: Int, radiusPx: Int): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(16))
            background = createCardDrawable(bgColor, strokeColor, radiusPx)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(14) }
        }
    }

    private fun createActionButton(label: String, bgColor: Int, textColor: Int): Button {
        return Button(this).apply {
            text = label
            setTextColor(textColor)
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            background = createCardDrawable(bgColor, bgColor, dp(12))
            setPadding(dp(16), dp(14), dp(16), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        }
    }

    private fun createOutlinedButton(
        label: String,
        strokeColor: Int,
        textColor: Int,
        bgColor: Int
    ): Button {
        return Button(this).apply {
            text = label
            setTextColor(textColor)
            textSize = 14f
            setTypeface(typeface, Typeface.BOLD)
            background = createCardDrawable(bgColor, strokeColor, dp(12))
            setPadding(dp(16), dp(13), dp(16), dp(13))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        }
    }

    private fun createCardDrawable(bgColor: Int, strokeColor: Int, radiusPx: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(bgColor)
            setStroke(dp(2), strokeColor)
            cornerRadius = radiusPx.toFloat()
        }
    }

    private fun createPillDrawable(bgColor: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(bgColor)
            cornerRadius = dp(999).toFloat()
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}