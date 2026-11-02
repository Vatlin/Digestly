package com.intolerance.tracker

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.intolerance.tracker.data.local.AppDatabase
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java
    )

    @Test
    fun migrate1To3() {
        helper.createDatabase("test.db", 1).close()
        helper.runMigrationsAndValidate(
            "test.db", 3, true,
            AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3
        ).close()
    }
}
