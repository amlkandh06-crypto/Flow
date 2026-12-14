package io.github.aedev.flow.sync2

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * `noteMerged` starts a link's age on its first merge and adds every batch's bytes after that. It is
 * the one statement in the app that had to be rewritten for the SQLite Android 8, 9 and 10 ship, so
 * its semantics are pinned here (#2674).
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class SnapshotDaoTest {
    @Test
    fun `the first merge starts the link's age`() =
        runTest {
            val snapshots = emptyDb().snapshots()
            snapshots.noteMerged(LINK, bytes = 100, nowMs = 1_000)
            val row = requireNotNull(snapshots.forLink(LINK))
            assertEquals(1_000L, row.writtenMs)
            assertEquals(100L, row.mergedBytes)
        }

    @Test
    fun `later merges add their bytes and keep the age`() =
        runTest {
            val snapshots = emptyDb().snapshots()
            snapshots.noteMerged(LINK, bytes = 100, nowMs = 1_000)
            snapshots.noteMerged(LINK, bytes = 250, nowMs = 9_000)
            val row = requireNotNull(snapshots.forLink(LINK))
            assertEquals(1_000L, row.writtenMs)
            assertEquals(350L, row.mergedBytes)
        }

    @Test
    fun `a written snapshot starts the count over`() =
        runTest {
            val snapshots = emptyDb().snapshots()
            snapshots.noteMerged(LINK, bytes = 100, nowMs = 1_000)
            snapshots.written(LINK, nowMs = 5_000)
            snapshots.noteMerged(LINK, bytes = 40, nowMs = 6_000)
            val row = requireNotNull(snapshots.forLink(LINK))
            assertEquals(5_000L, row.writtenMs)
            assertEquals(40L, row.mergedBytes)
        }

    @Test
    fun `each link keeps its own count`() =
        runTest {
            val snapshots = emptyDb().snapshots()
            snapshots.noteMerged("", bytes = 10, nowMs = 1_000)
            snapshots.noteMerged(LINK, bytes = 20, nowMs = 2_000)
            snapshots.noteMerged("", bytes = 5, nowMs = 7_000)
            assertEquals(15L, requireNotNull(snapshots.forLink("")).mergedBytes)
            assertEquals(1_000L, requireNotNull(snapshots.forLink("")).writtenMs)
            assertEquals(20L, requireNotNull(snapshots.forLink(LINK)).mergedBytes)
        }
}
