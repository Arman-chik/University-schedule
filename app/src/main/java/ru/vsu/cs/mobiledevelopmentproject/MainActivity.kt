package ru.vsu.cs.mobiledevelopmentproject

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.button.MaterialButton
import ru.vsu.cs.mobiledevelopmentproject.data.local.SampleSchedule
import ru.vsu.cs.mobiledevelopmentproject.databinding.ActivityMainBinding
import ru.vsu.cs.mobiledevelopmentproject.ui.applyScreenInsets
import ru.vsu.cs.mobiledevelopmentproject.ui.schedule.ScheduleActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applyScreenInsets()

        val groupButtons = SampleSchedule.groupNumbers.associateWith { groupNumber ->
            MaterialButton(this).apply {
                text = getString(R.string.group_number, groupNumber)
                setOnClickListener {
                    startActivity(ScheduleActivity.createIntent(this@MainActivity, groupNumber))
                }
                binding.groupList.addView(this)
            }
        }

        binding.groupSearch.doAfterTextChanged { input ->
            val query = input.toString().trim()
            groupButtons.forEach { (groupNumber, button) ->
                button.isVisible = groupNumber.toString().contains(query)
            }
            binding.noGroups.isVisible = groupButtons.values.none { it.isVisible }
        }
    }
}
