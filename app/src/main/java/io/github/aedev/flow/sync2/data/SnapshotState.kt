package io.github.aedev.flow.sync2.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query

/** When this device last wrote a snapshot of each link, and how many batch bytes it merged since. */
@Entity(tableName = "snapshots")
data class SnapshotRow(
    @PrimaryKey val link: String,
    val writtenMs: Long,
    val mergedBytes: Long = 0,
)

@Dao
interface SnapshotDao {
    /**
     * Counts merged or uploaded batch bytes toward the next snapshot; the first call starts the link's age.
     *
     * Written as `INSERT OR REPLACE` over two subqueries rather than `ON CONFLICT ... DO UPDATE`, which
     * needs SQLite 3.24: Android 8, 9 and 10 ship 3.22, and there every linked-devices sync ended in
     * `near "ON": syntax error` and a retry that never stopped (#2674, reported on an Android 9 TV). The
     * row has these three columns and no relation, so replacing it drops nothing else; a column added
     * here has to be added to this statement too.
     */
    @Query(
        "INSERT OR REPLACE INTO snapshots (link, writtenMs, mergedBytes) VALUES (:link, " +
            "COALESCE((SELECT writtenMs FROM snapshots WHERE link = :link), :nowMs), " +
            "COALESCE((SELECT mergedBytes FROM snapshots WHERE link = :link), 0) + :bytes)",
    )
    suspend fun noteMerged(
        link: String,
        bytes: Long,
        nowMs: Long,
    )

    @Query("SELECT * FROM snapshots WHERE link = :link")
    suspend fun forLink(link: String): SnapshotRow?

    /** After this device removed another, its next sync writes a snapshot under the new epoch. */
    @Query("UPDATE snapshots SET writtenMs = 0")
    suspend fun snapshotSoon()

    @Query("UPDATE snapshots SET writtenMs = :nowMs, mergedBytes = 0 WHERE link = :link")
    suspend fun written(
        link: String,
        nowMs: Long,
    )
}
