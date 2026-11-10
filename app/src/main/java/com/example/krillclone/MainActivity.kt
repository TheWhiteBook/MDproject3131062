package com.example.krillclone

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.sqrt

class MainActivity : AppCompatActivity(), SensorEventListener {
    private lateinit var sensorManager: SensorManager
    private var acceleration = 0f
    private var currentAcceleration = SensorManager.GRAVITY_EARTH
    private var lastAcceleration = SensorManager.GRAVITY_EARTH

    private val questions = listOf(
        "When did World War II start?" to 1939,
        "What year did the Titanic sink?" to 1912,
        "In what year was the first iPhone released?" to 2007,
        "When was the Berlin Wall torn down?" to 1989,
        "What year did Columbus reach America?" to 1492
    )
    private var gameIndex = 0
    private var gameScore = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        sensorManager.registerListener(
            this,
            sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER),
            SensorManager.SENSOR_DELAY_NORMAL
        )
        showMenuLayout()
    }

    private fun showMenuLayout() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(50, 50, 50, 50)
        }
        val title = TextView(this).apply {
            text = "KRILLION TRIVIA"
            textSize = 32f
            gravity = Gravity.CENTER
        }
        val hintText = TextView(this).apply {
            text = "👋 Shake device for today's tip!"
            textSize = 16f
            setPadding(0, 20, 0, 80)
        }
        val playBtn = Button(this).apply {
            text = "Play Today's Run"
            setOnClickListener { showGameLayout() }
        }
        val trackerBtn = Button(this).apply {
            text = "Daily Score Tracker"
            setOnClickListener { showTrackerLayout() }
        }

        root.addView(title)
        root.addView(hintText)
        root.addView(playBtn)
        root.addView(trackerBtn)
        setContentView(root)
    }

    private fun showGameLayout() {
        if (gameIndex >= questions.size) {
            val sharedPrefs = getSharedPreferences("KrillionPrefs", Context.MODE_PRIVATE)
            val todayKey = SimpleDateFormat("EEEE, Nov d", Locale.getDefault()).format(Date())
            sharedPrefs.edit().putString(todayKey, "$gameScore Pts").apply()

            val root = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(50, 50, 50, 50)
            }
            val finishedText = TextView(this).apply {
                text = "Run Completed!\nTotal: $gameScore / 500 Pts"
                textSize = 24f
                gravity = Gravity.CENTER
            }
            val returnBtn = Button(this).apply {
                text = "Return to Menu"
                setOnClickListener {
                    gameIndex = 0
                    gameScore = 0
                    showMenuLayout()
                }
            }
            root.addView(finishedText)
            root.addView(returnBtn)
            setContentView(root)
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 50, 50, 50)
        }
        val qNum = TextView(this).apply { text = "Question ${gameIndex + 1} of 5" }
        val qText = TextView(this).apply {
            text = questions[gameIndex].first
            textSize = 22f
            setPadding(0, 20, 0, 40)
        }
        val input = EditText(this).apply {
            hint = "Enter year"
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        val nextBtn = Button(this).apply {
            text = if (gameIndex == questions.size - 1) "Finish" else "Next Question"
            setOnClickListener {
                val ans = input.text.toString().toIntOrNull() ?: 0
                val variance = kotlin.math.abs(ans - questions[gameIndex].second)
                gameScore += when {
                    variance == 0 -> 100
                    variance <= 10 -> 75
                    variance <= 25 -> 50
                    variance <= 50 -> 25
                    else -> 0
                }
                gameIndex++
                showGameLayout()
            }
        }
        root.addView(qNum)
        root.addView(qText)
        root.addView(input)
        root.addView(nextBtn)
        setContentView(root)
    }

    private fun showTrackerLayout() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 50, 50, 50)
        }
        val title = TextView(this).apply {
            text = "Your Performance Ledger"
            textSize = 24f
        }
        root.addView(title)

        val sharedPrefs = getSharedPreferences("KrillionPrefs", Context.MODE_PRIVATE)
        val entries = sharedPrefs.all
        if (entries.isEmpty()) {
            root.addView(TextView(this).apply { text = "No runs recorded yet." })
        } else {
            for ((key, value) in entries) {
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                val txt = TextView(this).apply { text = "$key: $value   " }
                val share = Button(this).apply {
                    text = "Share"
                    setOnClickListener {
                        val intent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "I scored $value on Krillion Trivia! Can you beat me?"
                            )
                            type = "text/plain"
                        }
                        startActivity(Intent.createChooser(intent, "Share Score"))
                    }
                }
                row.addView(txt)
                row.addView(share)
                root.addView(row)
            }
        }

        val back = Button(this).apply {
            text = "Back to Menu"
            setOnClickListener { showMenuLayout() }
        }
        root.addView(back)
        setContentView(root)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event != null) {
            val x = event.values[0]
            val y = event.values[1]
            val z = event.values[2]
            lastAcceleration = currentAcceleration
            currentAcceleration = sqrt(x * x + y * y + z * z)
            val delta = currentAcceleration - lastAcceleration
            acceleration = acceleration * 0.9f + delta
            if (acceleration > 12) {
                Toast.makeText(
                    this,
                    "💡 Daily Hint: Practice your 20th-century history!",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onDestroy() {
        super.onDestroy()
        sensorManager.unregisterListener(this)
    }
}