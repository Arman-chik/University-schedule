package ru.vsu.cs.mobiledevelopmentproject.ui.schedule

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import ru.vsu.cs.mobiledevelopmentproject.R
import ru.vsu.cs.mobiledevelopmentproject.data.local.SampleSchedule
import ru.vsu.cs.mobiledevelopmentproject.databinding.ActivityScheduleBinding
import ru.vsu.cs.mobiledevelopmentproject.domain.model.WeekType
import ru.vsu.cs.mobiledevelopmentproject.ui.applyScreenInsets

class ScheduleActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val groupNumber = intent.getIntExtra(EXTRA_GROUP, 0)
        if (groupNumber !in SampleSchedule.groupNumbers) {
            finish()
            return
        }

        enableEdgeToEdge()
        val binding = ActivityScheduleBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applyScreenInsets()
        binding.changeGroup.setOnClickListener { finish() }
        binding.groupTitle.text = getString(R.string.group_heading, groupNumber)
        binding.scheduleFile.isVisible = groupNumber == 6
        binding.scheduleFile.setOnClickListener {
            startActivity(Intent(this, ScheduleFileActivity::class.java))
        }

        val lessons = SampleSchedule.lessonsFor(groupNumber)
        val lessonAdapter = LessonAdapter { lesson ->
            startActivity(LessonDetailsActivity.createIntent(this, lesson))
        }
        binding.lessonsList.layoutManager = LinearLayoutManager(this)
        binding.lessonsList.adapter = lessonAdapter

        val weekTypes = listOf(WeekType.NUMERATOR, WeekType.DENOMINATOR)
        binding.weekFilter.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            weekTypes.map { getString(it.label) },
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

        fun renderLessons() {
            val day = binding.dayFilter.selectedItem?.toString() ?: return
            val week = weekTypes.getOrNull(binding.weekFilter.selectedItemPosition) ?: return
            val visibleLessons = lessons.filter {
                it.day == day && (it.week == week || it.week == WeekType.EVERY)
            }
            lessonAdapter.submitList(visibleLessons)
            binding.noLessons.isVisible = visibleLessons.isEmpty()
        }

        val filterListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                renderLessons()
            }

            override fun onNothingSelected(parent: AdapterView<*>) = Unit
        }
        binding.dayFilter.onItemSelectedListener = filterListener
        binding.weekFilter.onItemSelectedListener = filterListener
        renderLessons()
    }

    companion object {
        private const val EXTRA_GROUP = "group"

        fun createIntent(context: Context, groupNumber: Int): Intent =
            Intent(context, ScheduleActivity::class.java).putExtra(EXTRA_GROUP, groupNumber)
    }
}

internal val WeekType.label: Int
    get() = when (this) {
        WeekType.EVERY -> R.string.week_every
        WeekType.NUMERATOR -> R.string.week_numerator
        WeekType.DENOMINATOR -> R.string.week_denominator
    }
