package io.github.tardosakan.jobfinder

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import io.github.tardosakan.jobfinder.data.sampleJobs
import io.github.tardosakan.jobfinder.ui.feed.FeedScreen
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme
import java.time.LocalTime

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = greeting(null, LocalTime.now().hour)
        Log.d("JobFinder", text)
        enableEdgeToEdge()
        setContent {
            JobFinderTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    FeedScreen(
                        jobs = sampleJobs,
                        header = text,
                        contentPadding = innerPadding
                    )
                }
            }
        }
    }
}
