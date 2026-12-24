package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.example.sm27.data.CareerRepository
import com.example.sm27.data.CareerSerializer
import com.example.sm27.data.SeedData
import com.example.sm27.data.Sm27Database
import com.example.sm27.engine.CareerWorldEngine
import com.example.sm27.engine.MatchEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Sm27CrashDiagTest {

    @Test
    fun `payload serializes cleanly and compresses well below SQLite limit`() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = Sm27Database.getInstance(ctx)
        val repo = CareerRepository(db.dao(), ctx)

        val career = SeedData.createNewCareer("أحمد", "real_madrid")
        val rawBytes = CareerSerializer.encode(career).toByteArray(Charsets.UTF_8).size
        assertTrue("Expected > 90 clubs", career.clubs.size >= 90)

        for (slot in 0..3) {
            repo.saveCareer(career.copy(currentMatchday = slot + 1), slotId = slot)
        }

        val gzFile = File(ctx.filesDir, "sm27_saves/slot_0.json.gz")
        assertTrue("GZIP save file must exist", gzFile.exists())
        assertTrue(
            "GZIP save should be much smaller than 2MB limit (was ${gzFile.length()} bytes vs raw $rawBytes bytes)",
            gzFile.length() < 600_000L
        )

        val slots = repo.slotSummaries.first()
        assertEquals(4, slots.size)
        assertTrue("All 4 slots should be populated", slots.none { it.isEmpty })

        val loadedLatest = repo.loadCareer()
        assertNotNull("Latest loaded career must not be null", loadedLatest)
        assertEquals("real_madrid", loadedLatest?.userClubId)

        val loadedSlot2 = repo.loadFromSlot(2)
        assertNotNull("Slot 2 career must not be null", loadedSlot2)
        assertEquals(3, loadedSlot2?.currentMatchday)

        repo.deleteCareer()
        val slotsAfterDelete = repo.slotSummaries.first()
        assertTrue("All slots should be empty after delete", slotsAfterDelete.all { it.isEmpty })
        db.close()
    }

    @Test
    fun `legacy v2 database with oversized blob migrates cleanly to v3`() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = ctx.getDatabasePath("sm27_career.db")
        dbFile.parentFile?.mkdirs()
        if (dbFile.exists()) dbFile.delete()

        val legacy = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        legacy.execSQL(
            """
            CREATE TABLE career_saves (
                id INTEGER NOT NULL PRIMARY KEY,
                jsonPayload TEXT NOT NULL,
                updatedAt INTEGER NOT NULL,
                slotName TEXT NOT NULL,
                managerName TEXT NOT NULL,
                clubNameAr TEXT NOT NULL,
                seasonLabel TEXT NOT NULL,
                matchday INTEGER NOT NULL,
                dayNumber INTEGER NOT NULL
            )
            """.trimIndent()
        )
        legacy.execSQL(
            "INSERT INTO career_saves VALUES (0, ?, 123456, 'auto', 'أحمد', 'ريال مدريد', '2026/27', 1, 1)",
            arrayOf("X".repeat(2_200_000))
        )
        legacy.version = 2
        legacy.close()

        val db = Sm27Database.getInstance(ctx)
        val repo = CareerRepository(db.dao(), ctx)
        val slots = repo.slotSummaries.first()
        assertEquals(4, slots.size)
        val career = SeedData.createNewCareer("أحمد", SeedData.initialClubs().first().id)
        repo.saveCareer(career, slotId = 0)
        assertNotNull(repo.loadCareer())
        db.close()
    }

    @Test
    fun `match engine and world ecosystem tick run without crashing`() {
        val clubs = SeedData.initialClubs()
        val homeId = clubs[0].id
        val awayId = clubs[1].id
        val career = SeedData.createNewCareer("أحمد", homeId)
        val home = career.clubById(homeId)!!
        val away = career.clubById(awayId)!!

        val live = MatchEngine.createInitialState("test_fx", home, away, com.example.sm27.model.CompetitionType.LEAGUE, "الجولة 1")
        var current = live
        var steps = 0
        while (!current.isFinished && steps < 200) {
            current = MatchEngine.stepMinute(current, home, away, homeId)
            if (current.activeVar != null) {
                current = MatchEngine.resolveVarIncident(current, home, away)
            }
            steps++
        }
        assertTrue("Match should finish cleanly", current.isFinished)

        val fx = com.example.sm27.model.Fixture(
            id = "fx_quick",
            matchday = 1,
            homeClubId = home.id,
            awayClubId = away.id
        )
        val quick = MatchEngine.quickSimulateFixture(fx, home, away)
        assertTrue(quick.fixture.homeGoals >= 0 && quick.fixture.awayGoals >= 0)

        val ticked = CareerWorldEngine.processMatchdayEcosystem(career, career.clubs, 2, 1)
        assertNotNull(ticked)
    }

    @Test
    fun `MainActivity creates and starts without crashing`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java)
            .create()
            .start()
            .resume()
        assertNotNull(controller.get())
        controller.pause().stop().destroy()
    }
}
