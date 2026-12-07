package ru.vsu.cs.mobiledevelopmentproject.ui.schedule

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import ru.vsu.cs.mobiledevelopmentproject.R
import ru.vsu.cs.mobiledevelopmentproject.databinding.ActivityLessonDetailsBinding
import ru.vsu.cs.mobiledevelopmentproject.domain.model.Lesson
import ru.vsu.cs.mobiledevelopmentproject.ui.applyScreenInsets

class LessonDetailsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val binding = ActivityLessonDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applyScreenInsets()

        binding.backToSchedule.setOnClickListener { finish() }
        binding.lessonTitle.text = intent.getStringExtra(EXTRA_TITLE)
        binding.lessonTime.text = intent.getStringExtra(EXTRA_TIME)
        binding.lessonTeacher.text = intent.getStringExtra(EXTRA_TEACHER)
            ?: getString(R.string.teacher_unknown)
        binding.lessonLocation.text = intent.getStringExtra(EXTRA_LOCATION)
            ?: getString(R.string.location_unknown)
    }

    companion object {
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_TIME = "time"
        private const val EXTRA_TEACHER = "teacher"
        private const val EXTRA_LOCATION = "location"

        fun createIntent(context: Context, lesson: Lesson): Intent =
            Intent(context, LessonDetailsActivity::class.java)
                .putExtra(EXTRA_TITLE, lesson.title)
                .putExtra(
                    EXTRA_TIME,
                    context.getString(
                        R.string.lesson_time,
                        lesson.day,
                        lesson.time,
                        context.getString(lesson.week.label),
                    ),
                )
                .putExtra(EXTRA_TEACHER, lesson.teacher)
                .putExtra(EXTRA_LOCATION, lesson.location)
    }
}
