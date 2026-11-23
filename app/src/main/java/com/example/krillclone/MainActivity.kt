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
        val optionPoints: List<Int>,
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
    private val colorNearOrange = Color.parseColor("#E65100")
    private val colorWrongRed = Color.parseColor("#B71C1C")

    // Sensor fields for 3D accelerometer shake-to-hint
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var lastAcceleration = SensorManager.GRAVITY_EARTH
    private var currentAcceleration = SensorManager.GRAVITY_EARTH
    private var shakeDelta = 0.0f
    private var lastShakeTime = 0L

    // Pool of 20 questions; 5 are chosen randomly each round
    private val questionsPerRound = 5

    private val questionPool: List<TriviaQuestion> = listOf(
        TriviaQuestion(
            "Science",
            "Which planet in our solar system has the most moons?",
            listOf("Jupiter", "Saturn", "Mars", "Neptune"),
            listOf(85, 100, 20, 60),
            1,
            "Hint: It is famous for its wide ring system."
        ),
        TriviaQuestion(
            "Geography",
            "What is the smallest independent country in the world by area?",
            listOf("Monaco", "San Marino", "Vatican City", "Liechtenstein"),
            listOf(75, 50, 100, 30),
            2,
            "Hint: It sits inside Rome, Italy."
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
            listOf(100, 45, 70, 20),
            0,
            "Hint: It starts with HyperText and ends with Protocol."
        ),
        TriviaQuestion(
            "Marine Life",
            "What do Antarctic krill primarily feed on?",
            listOf("Small fish", "Phytoplankton", "Sea sponges", "Kelp holdfasts"),
            listOf(30, 100, 55, 65),
            1,
            "Hint: Microscopic drifting marine algae."
        ),
        TriviaQuestion(
            "History",
            "In which year did humans first land on the Moon?",
            listOf("1965", "1969", "1972", "1975"),
            listOf(60, 100, 75, 35),
            1,
            "Hint: Apollo 11 landed in the late 1960s."
        ),
        TriviaQuestion(
            "Mathematics",
            "What is the value of 12 squared (12 x 12)?",
            listOf("124", "144", "132", "156"),
            listOf(70, 100, 80, 50),
            1,
            "Hint: 12 x 10 plus 12 x 2."
        ),
        TriviaQuestion(
            "Literature",
            "Who wrote the novel '1984'?",
            listOf("Aldous Huxley", "George Orwell", "Ray Bradbury", "H.G. Wells"),
            listOf(75, 100, 65, 40),
            1,
            "Hint: His real name was Eric Arthur Blair."
        ),
        TriviaQuestion(
            "Chemistry",
            "What chemical symbol represents gold on the periodic table?",
            listOf("Go", "Gd", "Au", "Ag"),
            listOf(40, 55, 100, 70),
            2,
            "Hint: Comes from the Latin word 'aurum'."
        ),
        TriviaQuestion(
            "Android Dev",
            "Which component is used to persist small key-value pairs locally?",
            listOf("ContentProvider", "SharedPreferences", "BroadcastReceiver", "WorkManager"),
            listOf(45, 100, 35, 50),
            1,
            "Hint: Commonly used for flags, settings, and scores."
        ),
        TriviaQuestion(
            "World Landmarks",
            "In which city is the Acropolis located?",
            listOf("Rome", "Cairo", "Athens", "Istanbul"),
            listOf(55, 30, 100, 45),
            2,
            "Hint: The capital city of Greece."
        ),
        TriviaQuestion(
            "Music",
            "How many semitones are in a standard musical octave?",
            listOf("8", "10", "12", "14"),
            listOf(65, 80, 100, 55),
            2,
            "Hint: Count all 12 keys from C to the next C."
        ),
        TriviaQuestion(
            "Nature",
            "Which tree species is known for its distinctive white papery bark?",
            listOf("Oak", "Birch", "Cedar", "Mahogany"),
            listOf(40, 100, 50, 25),
            1,
            "Hint: Common across cool northern forests."
        ),
        TriviaQuestion(
            "Geography",
            "Which river is traditionally cited as the longest in Africa?",
            listOf("Congo River", "Nile River", "Zambezi River", "Niger River"),
            listOf(75, 100, 45, 65),
            1,
            "Hint: Flows northward into the Mediterranean Sea."
        ),
        TriviaQuestion(
            "Science",
            "What is the freezing point of pure water at standard pressure in Celsius?",
            listOf("-10 C", "0 C", "32 C", "4 C"),
            listOf(35, 100, 60, 70),
            1,
            "Hint: 32 F equals this value on the Celsius scale."
        ),
        TriviaQuestion(
            "Astronomy",
            "Which planet is closest to the Sun?",
            listOf("Venus", "Mercury", "Mars", "Earth"),
            listOf(75, 100, 45, 60),
            1,
            "Hint: Smallest planet in the solar system."
        ),
        TriviaQuestion(
            "Computing",
            "How many bits make up one standard byte?",
            listOf("4", "8", "16", "32"),
            listOf(65, 100, 70, 35),
            1,
            "Hint: Half of a 16-bit word."
        ),
        TriviaQuestion(
            "Biology",
            "Which organ in the human body pumps blood throughout circulation?",
            listOf("Lungs", "Heart", "Liver", "Kidneys"),
            listOf(45, 100, 35, 30),
            1,
            "Hint: Located slightly left of center in the chest."
        ),
        TriviaQuestion(
            "Geography",
            "What is the capital city of Japan?",
            listOf("Kyoto", "Osaka", "Tokyo", "Sapporo"),
            listOf(70, 60, 100, 30),
            2,
            "Hint: Formerly known as Edo."
        ),
        TriviaQuestion(
            "Mathematics",
            "What is the square root of 81?",
            listOf("7", "9", "11", "13"),
            listOf(70, 100, 65, 40),
            1,
            "Hint: A single-digit odd number."
        ),
        TriviaQuestion(
            "History",
            "Which ancient civilization built Machu Picchu?",
            listOf("Aztec", "Maya", "Inca", "Olmec"),
            listOf(65, 70, 100, 40),
            2,
            "Hint: High in the Andes mountains of Peru."
        )
    )

    private var sessionQuestions: List<TriviaQuestion> = emptyList()
    private var currentQuestionIndex = 0
    private var currentScore = 0
    private var roundCorrectCount = 0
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
                ?: "Shake detected! Start a round to get a hint for your current question."
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op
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

    // --- Screen 1: Main Menu ---
    private fun showMenuScreen() {
        clearDynamicViews()

        val root = createScreenContainer()

        val heroCard = createCardLayout(colorTealDark, colorOrangeBright, dp(22))
        val badge = TextView(this).apply {
            text = "5 RANDOM PER ROUND"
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
            setPadding(0, dp(10), 0, 0)
        }
        heroCard.addView(badge)
        heroCard.addView(title)
        root.addView(heroCard)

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

        val playBtn = createActionButton(
            label = "PLAY TRIVIA",
            bgColor = colorOrangePrimary,
            textColor = colorWhite
        ).apply {
            setOnClickListener { startNewGameSession() }
        }
        root.addView(playBtn)

        val ledgerBtn = createActionButton(
            label = "SCORE LEDGER & STATS",
            bgColor = colorTealPrimary,
            textColor = colorWhite
        ).apply {
            setOnClickListener { showLedgerScreen() }
        }
        root.addView(ledgerBtn)

        val shareBtn = createOutlinedButton(
            label = "SHARE BEST SCORE",
            strokeColor = colorOrangePrimary,
            textColor = colorOrangePrimary,
            bgColor = colorOrangeLight
        ).apply {
            setOnClickListener { shareScoreImplicitIntent() }
        }
        root.addView(shareBtn)

        val refreshBtn = createOutlinedButton(
            label = "RELAUNCH ACTIVITY",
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

    // --- Screen 2: Trivia Game (5 Random Questions, 10-100 Closeness Score) ---
    private fun startNewGameSession() {
        sessionQuestions = questionPool.shuffled().take(questionsPerRound)
        currentQuestionIndex = 0
        currentScore = 0
        roundCorrectCount = 0
        isAnsweringLocked = false
        showGameScreen()
        renderCurrentQuestion()
    }

    private fun showGameScreen() {
        clearDynamicViews()
        val root = createScreenContainer()

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(12) }
        }

        val menuBtn = Button(this).apply {
            text = "<- Menu"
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

        qCard.addView(counterTv)
        qCard.addView(catBadge)
        qCard.addView(qTv)
        root.addView(qCard)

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

        val feedbackTv = TextView(this).apply {
            textSize = 14f
            setTypeface(typeface, Typeface.BOLD)
            visibility = View.GONE
            setPadding(dp(4), dp(12), dp(4), dp(4))
        }
        feedbackTextView = feedbackTv
        root.addView(feedbackTv)

        val nextBtn = createActionButton(
            label = "NEXT QUESTION ->",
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
            "NEXT QUESTION ->"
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
        val isExact = selectedIndex == q.correctIndex
        val rawPoints = q.optionPoints.getOrElse(selectedIndex) { if (isExact) 100 else 10 }
        val earnedPoints = rawPoints.coerceIn(10, 100)

        currentScore += earnedPoints
        if (isExact) {
            roundCorrectCount += 1
        }
        liveScoreText?.text = "SCORE: $currentScore"

        optionButtons.forEach { it.isEnabled = false }

        optionButtons[q.correctIndex].background =
            createCardDrawable(Color.parseColor("#E8F5E9"), colorCorrectGreen, dp(12))
        optionButtons[q.correctIndex].setTextColor(colorCorrectGreen)

        if (isExact) {
            feedbackTextView?.text = "Spot on! +$earnedPoints pts"
            feedbackTextView?.setTextColor(colorCorrectGreen)
        } else {
            val isClose = earnedPoints >= 60
            val highlightBg = if (isClose) colorOrangeLight else Color.parseColor("#FFEBEE")
            val highlightFg = if (isClose) colorNearOrange else colorWrongRed

            optionButtons[selectedIndex].background =
                createCardDrawable(highlightBg, highlightFg, dp(12))
            optionButtons[selectedIndex].setTextColor(highlightFg)

            val closenessLabel = when {
                earnedPoints >= 70 -> "Close answer"
                earnedPoints >= 40 -> "Somewhat close"
                else -> "Far off"
            }
            feedbackTextView?.text =
                "$closenessLabel (+$earnedPoints pts) - Exact answer: ${q.options[q.correctIndex]}"
            feedbackTextView?.setTextColor(highlightFg)
        }

        feedbackTextView?.visibility = View.VISIBLE
        nextButton?.visibility = View.VISIBLE
    }

    private fun showRoundSummaryScreen() {
        clearDynamicViews()

        val maxPossibleScore = sessionQuestions.size * 100
        saveGameResult(currentScore, roundCorrectCount)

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
            text = "Exact: $roundCorrectCount of ${sessionQuestions.size} - Best: $bestScore pts"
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
            "Total Exact Answers" to "$totalCorrectAnswers",
            "Completed Rounds" to "$gamesPlayed",
            "Question Pool Size" to "${questionPool.size} questions (${questionsPerRound} per round)"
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
            "I scored $scoreToShare points in KrillClone Trivia (Best: $bestScore pts)!"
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