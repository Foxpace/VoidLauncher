package com.tomasrepcik.voidlauncher.storage.database

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LauncherDatabaseTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private var database: LauncherDatabase? = null

    @After
    fun closeDatabase() {
        database?.close()
        context.deleteDatabase(LAUNCHER_DATABASE_NAME)
    }

    @Test
    fun givenVersionSeven_whenUpgraded_thenExistingPreferencesSurviveAndAssistantIsUnset() = runBlocking {
        // GIVEN
        val current = openLauncherDatabase(context)
        try {
            val db = current.openHelper.writableDatabase
            db.execSQL("DROP TABLE launcher_preferences")
            db.execSQL(
                """CREATE TABLE launcher_preferences (
                    id INTEGER NOT NULL PRIMARY KEY, homeAppCount INTEGER NOT NULL,
                    hasSeenNavigationTutorial INTEGER NOT NULL, homeBackgroundUri TEXT,
                    useBackgroundColors INTEGER NOT NULL
                )""",
            )
            db.execSQL("INSERT INTO launcher_preferences VALUES (0, 8, 1, 'content://background', 1)")
            db.version = 7
        } finally {
            current.close()
        }

        // WHEN
        val upgraded = openLauncherDatabase(context)
        database = upgraded
        val preferences = requireNotNull(upgraded.preferencesDao().get()).model

        // THEN
        assertTrue(preferences.hasSeenNavigationTutorial)
        assertEquals("content://background", preferences.homeBackgroundUri)
        assertTrue(preferences.useBackgroundColors)
        assertEquals(null, preferences.defaultAssistant)
    }

    @Test
    fun givenNoLauncherDatabase_whenCurrentSchemaIsOpened_thenWritableDatabaseUsesCurrentVersion() {
        // GIVEN
        context.deleteDatabase(LAUNCHER_DATABASE_NAME)

        // WHEN
        database = openLauncherDatabase(context)
        val writableDatabase = requireNotNull(database).openHelper.writableDatabase

        // THEN
        assertEquals(LAUNCHER_DATABASE_VERSION, writableDatabase.version)
        assertTrue(writableDatabase.isOpen)
    }
}
