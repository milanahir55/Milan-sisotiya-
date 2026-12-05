package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.TechnicalCalculator
import com.example.localization.AppLanguage
import com.example.localization.LocalizedStrings
import com.example.model.Candle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context matches MS Trading`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("MS Trading", appName)
    }

    @Test
    fun `technical indicators calculate correctly for candle series`() {
        val candles = (1..30).map { i ->
            Candle(
                timestamp = 1000L * i,
                open = 100.0 + i,
                high = 105.0 + i,
                low = 98.0 + i,
                close = 102.0 + i,
                volume = 1000L * i
            )
        }
        val indicators = TechnicalCalculator.calculateAll(candles)
        assertNotNull(indicators)
        assertEquals(30, indicators.sma20.size)
        // 20th item onwards should have non-null SMA
        assertNotNull(indicators.sma20[25])
        assertNotNull(indicators.rsi14[25])
    }

    @Test
    fun `multilingual dictionary provides Gujarati and Hindi translations`() {
        val gujarati = LocalizedStrings.get(AppLanguage.GUJARATI)
        assertEquals("એમએસ ટ્રેડિંગ", gujarati.appName)
        assertEquals("ખરીદો", gujarati.buy)
        assertEquals("વેચો", gujarati.sell)

        val hindi = LocalizedStrings.get(AppLanguage.HINDI)
        assertEquals("एमएस ट्रेडिंग", hindi.appName)
        assertEquals("खरीदें", hindi.buy)
        assertEquals("बेचें", hindi.sell)

        val english = LocalizedStrings.get(AppLanguage.ENGLISH)
        assertEquals("MS Trading", english.appName)
    }
}
