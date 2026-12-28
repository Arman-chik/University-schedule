package ru.vsu.cs.schedule

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ru.vsu.cs.schedule.ui.navigation.AppNavHost
import ru.vsu.cs.schedule.ui.theme.VSUScheduleTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ScheduleApp).container
        setContent {
            VSUScheduleTheme {
                AppNavHost(container)
            }
        }
    }
}
