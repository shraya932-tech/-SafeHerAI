package com.safeherai.ui.auth

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.safeherai.R
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProfileActivityTest {

    @get:Rule
    var activityRule = ActivityScenarioRule(ProfileActivity::class.java)

    @Before
    fun setUp() {
        Intents.init()
    }

    @After
    fun tearDown() {
        Intents.release()
    }

    @Test
    fun testProfileDataIsDisplayed() {
        // This is a simplified test. In a real-world scenario, you would use a mock
        // user or a test account to verify the data.
        onView(withId(R.id.tvName)).check(matches(isDisplayed()))
        onView(withId(R.id.tvEmail)).check(matches(isDisplayed()))
        onView(withId(R.id.tvPhone)).check(matches(isDisplayed()))
    }

    @Test
    fun testLogout() {
        onView(withId(R.id.btnLogout)).perform(click())
        Intents.intended(hasComponent(SignInActivity::class.java.name))
    }
}