package ru.vsu.cs.schedule

import android.app.Application
import ru.vsu.cs.schedule.di.AppContainer

class ScheduleApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
