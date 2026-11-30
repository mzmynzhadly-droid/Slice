package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.GamePreferencesRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name is SLYCE and UI strings are Persian`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("SLYCE", context.getString(R.string.app_name))
        assertEquals("شروع بازی", context.getString(R.string.menu_play))
        assertEquals("بازی تمام شد", context.getString(R.string.game_over_title))
        assertEquals("دوباره بازی کن", context.getString(R.string.game_over_retry))
    }

    @Test
    fun `preferences repository persists scores and settings locally`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = GamePreferencesRepository(context)

        val isNewBest = repo.recordGameResult(
            score = 240,
            sessionMaxCombo = 5,
            sessionSlices = 18,
            sessionPerfectSlices = 4,
        )
        assertTrue(isNewBest)

        repo.setSoundEnabled(false)
        repo.setHapticsEnabled(false)
        repo.setHighContrastEnabled(true)

        val reloaded = GamePreferencesRepository(context).progress.value
        assertEquals(240, reloaded.bestScore)
        assertEquals(5, reloaded.maxCombo)
        assertEquals(18, reloaded.totalSlices)
        assertEquals(4, reloaded.perfectSlices)
        assertEquals(1, reloaded.gamesPlayed)
        assertFalse(reloaded.soundEnabled)
        assertFalse(reloaded.hapticsEnabled)
        assertTrue(reloaded.highContrastEnabled)
    }
}
