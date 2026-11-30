package com.example

import com.example.data.LocalPreferencesStore
import com.example.model.ScheduleItem
import com.example.model.ScheduleType
import com.example.model.ThemeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleRobolectricTest {

    @Test
    fun `default profile uses forest mint theme and valid pin hash`() {
        val profile = LocalPreferencesStore.defaultProfile("uid_test", "Sam")
        assertEquals("Sam", profile.childName)
        assertEquals(ThemeId.FOREST_MINT, profile.resolvedThemeId())
        assertEquals(LocalPreferencesStore.hashPin("1234"), profile.guardianPinHash)
    }

    @Test
    fun `default schedules include 10am hydration, 6am alarm, 10_30pm winddown, and 11pm bedtime`() {
        val schedules = LocalPreferencesStore.defaultSchedules("uid_test")
        val hydration = schedules.first { it.resolvedType() == ScheduleType.HYDRATION }
        val alarm = schedules.first { it.resolvedType() == ScheduleType.ALARM }
        val windDown = schedules.first { it.resolvedType() == ScheduleType.WIND_DOWN }
        val bedtime = schedules.first { it.resolvedType() == ScheduleType.BEDTIME }

        assertEquals("10:00 AM", hydration.formattedTime())
        assertEquals("6:00 AM", alarm.formattedTime())
        assertEquals("10:30 PM", windDown.formattedTime())
        assertEquals("11:00 PM", bedtime.formattedTime())
        assertTrue(schedules.all { it.toCreateMap("uid_test")["userId"] == "uid_test" })
    }

    @Test
    fun `schedule formattedTime renders midnight and noon accurately`() {
        assertEquals("12:05 AM", ScheduleItem(hour = 0L, minute = 5L).formattedTime())
        assertEquals("12:30 PM", ScheduleItem(hour = 12L, minute = 30L).formattedTime())
    }
}
