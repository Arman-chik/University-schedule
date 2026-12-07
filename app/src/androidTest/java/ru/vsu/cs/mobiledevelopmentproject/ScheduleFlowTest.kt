package ru.vsu.cs.mobiledevelopmentproject

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onData
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.Visibility.GONE
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.hamcrest.CoreMatchers.equalTo
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScheduleFlowTest {
    @Test
    fun findGroupFilterScheduleAndOpenLesson() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.group_search)).perform(replaceText("6"), closeSoftKeyboard())
            onView(withText("5 группа")).check(matches(withEffectiveVisibility(GONE)))
            onView(withText("6 группа")).check(matches(isDisplayed())).perform(click())
            onView(withText("Расписание 6 группы")).check(matches(isDisplayed()))
            onView(withText("Теория информации")).check(matches(isDisplayed()))

            onView(withId(R.id.week_filter)).perform(click())
            onData(equalTo("Знаменатель")).perform(click())
            onView(withText("Электродинамика")).check(matches(isDisplayed()))
            onView(withText("Теория информации")).check(doesNotExist())

            onView(withId(R.id.day_filter)).perform(click())
            onData(equalTo("Вс")).perform(click())
            onView(withText("Пар нет")).check(matches(isDisplayed()))

            onView(withId(R.id.day_filter)).perform(click())
            onData(equalTo("Ср")).perform(click())
            onView(withText("Ср · 11:30–13:05")).perform(click())
            onView(withId(R.id.lesson_location)).check(matches(withText("Дистанционно")))
            onView(withId(R.id.lesson_teacher)).check(matches(withText("доц. Скоробогатова Л.Г.")))

            onView(withId(R.id.back_to_schedule)).perform(click())
            onView(withText("Ср · 11:30–13:05")).check(matches(isDisplayed()))
            onView(withId(R.id.week_filter)).check(matches(hasDescendant(withText("Знаменатель"))))
        }
    }
}
