package ru.vsu.cs.schedule.data.local

import android.content.Context
import ru.vsu.cs.schedule.domain.repository.SettingsRepository

/** Запоминает выбранную группу, чтобы при следующем запуске сразу открыть её расписание. */
class PrefsSettingsRepository(context: Context) : SettingsRepository {

    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    override fun getSelectedGroupId(): String? = prefs.getString(KEY_GROUP, null)

    override fun setSelectedGroupId(groupId: String) {
        prefs.edit().putString(KEY_GROUP, groupId).apply()
    }

    private companion object {
        const val KEY_GROUP = "selected_group_id"
    }
}
