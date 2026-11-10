package com.example.krillclone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.krillclone.ui.theme.KrillCloneTheme

data class Question(val query: String, val answer: Int)

class GameActivity : ComponentActivity() {
    private val questionPool = listOf(
        Question("When did World War II start?", 1939),
        Question("What year did the Titanic sink?", 1912),
        Question("In what year was the first iPhone released?", 2007),
        Question("When was the Berlin Wall torn down?", 1989),
        Question("What year did Columbus reach the Americas?", 1492)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KrillCloneTheme {
                GameScreen(questionPool) { finish() }
            }
        }
    }
}

@Composable
fun GameScreen(questions: List<Question>, onGameFinished: () -> Unit) {
    var currentIndex by remember { mutableStateOf(0) }
    var userAnswer by remember { mutableStateOf("") }
    var cumulativeScore by remember { mutableStateOf(0) }
    var gameEnded by remember { mutableStateOf(false) }

    if (gameEnded) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Run Completed!", style = MaterialTheme.typography.headlineMedium)
                Text("Total Points: $cumulativeScore / 500", style = MaterialTheme.typography.bodyLarge)
                Spacer(modifier = Modifier.height(24.dp))
                Button(onClick = onGameFinished) { Text("Return to Menu") }
            }
        }
    } else {
        val currentQuestion = questions[currentIndex]
        Column(modifier = Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("Question ${currentIndex + 1} of 5", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Text(currentQuestion.query, style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = userAnswer,
                onValueChange = { userAnswer = it },
                label = { Text("Enter year") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = {
                    val inputVal = userAnswer.toIntOrNull() ?: 0
                    val variance = kotlin.math.abs(inputVal - currentQuestion.answer)

                    val points = when {
                        variance == 0 -> 100
                        variance <= 10 -> 75
                        variance <= 25 -> 50
                        variance <= 50 -> 25
                        else -> 0
                    }

                    cumulativeScore += points
                    userAnswer = ""

                    if (currentIndex < questions.size - 1) {
                        currentIndex++
                    } else {
                        gameEnded = true
                    }
                },
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(if (currentIndex == questions.size - 1) "Finish" else "Next Question")
            }
        }
    }
}
