package com.example

import com.example.prayer.CalculationMethod
import com.example.prayer.PrayerTimesCalculator
import com.example.prayer.PrayerType
import com.example.prayer.QiblaCalculator
import com.example.prayer.normalizeArabicSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class PrayerCalculationsTest {

    @Test
    fun makkahPrayerTimesAreOrderedAndReasonable() {
        val date = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 23, 12, 0, 0)
        }
        val schedule = PrayerTimesCalculator.calculate(
            latitude = 21.4225,
            longitude = 39.8262,
            date = date,
            method = CalculationMethod.UMM_AL_QURA,
            timeZoneOffsetHours = 3.0
        )

        assertEquals(5, schedule.prayers.size)
        val fajr = schedule.timeFor(PrayerType.FAJR)!!
        val dhuhr = schedule.timeFor(PrayerType.DHUHR)!!
        val asr = schedule.timeFor(PrayerType.ASR)!!
        val maghrib = schedule.timeFor(PrayerType.MAGHRIB)!!
        val isha = schedule.timeFor(PrayerType.ISHA)!!

        // Fajr in Makkah winter ~05:30, Dhuhr ~12:15, Maghrib ~17:40, Isha +90m ~19:10
        assertTrue("Fajr hour=${fajr.hour}", fajr.hour in 4..6)
        assertTrue("Dhuhr hour=${dhuhr.hour}", dhuhr.hour in 11..13)
        assertTrue("Asr hour=${asr.hour}", asr.hour in 14..16)
        assertTrue("Maghrib hour=${maghrib.hour}", maghrib.hour in 16..18)
        assertTrue("Isha hour=${isha.hour}", isha.hour in 18..20)
        assertTrue(fajr.hour < dhuhr.hour && dhuhr.hour < asr.hour && asr.hour < maghrib.hour)
    }

    @Test
    fun cairoQiblaBearingPointsSoutheast() {
        val bearing = QiblaCalculator.bearingDegrees(30.0444, 31.2357)
        // Cairo to Makkah is ~136 degrees (SE)
        assertTrue("Expected ~136°, got $bearing", bearing in 130.0..142.0)

        val distance = QiblaCalculator.distanceKm(30.0444, 31.2357)
        // Cairo to Makkah is ~1280 km
        assertTrue("Expected ~1280 km, got $distance", distance in 1200.0..1400.0)
    }

    @Test
    fun countryGroupedCatalogContainsArabCountriesAndNormalizesSearch() {
        val syria = com.example.prayer.OFFLINE_COUNTRIES_GROUPED.firstOrNull { it.nameArabic == "سوريا" }
        assertTrue(syria != null && syria.cities.any { it.nameArabic == "دمشق" })
        assertTrue(syria!!.cities.any { it.nameArabic == "حلب" })
        assertTrue(syria.cities.any { it.nameArabic == "حمص" })

        val saudi = com.example.prayer.OFFLINE_COUNTRIES_GROUPED.firstOrNull { it.nameArabic == "السعودية" }
        assertEquals(CalculationMethod.UMM_AL_QURA, saudi?.suggestedMethod)

        val egypt = com.example.prayer.OFFLINE_COUNTRIES_GROUPED.firstOrNull { it.nameArabic == "مصر" }
        assertEquals(CalculationMethod.EGYPT, egypt?.suggestedMethod)

        val normalizedMatches = com.example.prayer.OFFLINE_CITIES_CATALOG.any {
            it.nameArabic.normalizeArabicSearch().contains("ادلب")
        }
        assertTrue(normalizedMatches)
    }
}
