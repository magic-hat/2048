package com.jameshunter.twentyfortyeight.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates a Baseline Profile by launching the app and exercising the hot paths (startup + a few
 * moves). Run with `./gradlew :app:generateBaselineProfile` on a connected device/emulator.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(
        packageName = "com.jameshunter.twentyfortyeight",
        includeInStartupProfile = true, // also emit startup-profile rules for faster cold start
    ) {
        pressHome()
        startActivityAndWait()
        // Drive a handful of moves; the app maps DPAD keys to directions.
        repeat(8) {
            device.pressDPadDown()
            device.waitForIdle()
            device.pressDPadLeft()
            device.waitForIdle()
        }
    }
}
