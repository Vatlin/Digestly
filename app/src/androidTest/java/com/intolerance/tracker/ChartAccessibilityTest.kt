package com.intolerance.tracker

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.intolerance.tracker.ui.common.SafeColumnChart
import com.intolerance.tracker.ui.common.SafeLineChart
import com.intolerance.tracker.ui.diary.CompactDateTimeField
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Screen readers get a text summary for charts and a label for the date/time fields. */
@RunWith(AndroidJUnit4::class)
class ChartAccessibilityTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun summary(vararg values: Any) = context.getString(R.string.chart_summary, *values)

    @Test
    fun lineChart_exposesATextSummary() {
        compose.setContent {
            MaterialTheme { SafeLineChart(values = listOf(1f, 2f, 3f)) }
        }
        compose.onNodeWithContentDescription(summary(3, "1", "3", "3")).assertExists()
    }

    @Test
    fun columnChart_exposesATextSummary() {
        compose.setContent {
            MaterialTheme { SafeColumnChart(values = listOf(4f, 8f)) }
        }
        compose.onNodeWithContentDescription(summary(2, "4", "8", "8")).assertExists()
    }

    @Test
    fun dateField_announcesItsLabelAndValue() {
        compose.setContent {
            MaterialTheme {
                CompactDateTimeField(
                    value = "Oct 12",
                    onClick = {},
                    icon = Icons.Default.CalendarToday,
                    label = "Date"
                )
            }
        }
        compose.onNodeWithContentDescription("Date: Oct 12").assertExists()
    }
}
