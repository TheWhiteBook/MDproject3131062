package com.example.krillclone

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.krillclone.ui.theme.KrillCloneTheme

class ScoreTrackerActivity : ComponentActivity() {
    private val historicalRuns = listOf(
        "Monday, Nov 9" to "425 Pts",
        "Sunday, Nov 8" to "350 Pts",
        "Saturday, Nov 7" to "500 Pts (Perfect!)"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KrillCloneTheme {
                ScoreTrackerScreen(historicalRuns) { performance ->
                    val sendIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TEXT, "I scored $performance on Krillion Trivia today! Can you beat me?")
                        type = "text/plain"
                    }
                    startActivity(Intent.createChooser(sendIntent, "Share Score Via"))
                }
            }
        }
    }
}

@Composable
fun ScoreTrackerScreen(runs: List<Pair<String, String>>, onShareClick: (String) -> Unit) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text("Your Performance Ledger", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(16.dp))
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(runs) { run ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(run.first, style = MaterialTheme.typography.bodyLarge)
                        Button(onClick = { onShareClick(run.second) }) {
                            Text("Share")
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}
