package io.github.aedev.flow.ui.tv.watchnext

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.net.Uri
import android.util.Log
import io.github.aedev.flow.BuildConfig
import org.json.JSONObject

/**
 * Flow's own preview provider, the one the TV launcher reads its Watch Next row from.
 *
 * `androidx.tvprovider` does not ship the provider class its contract describes, and a manifest that
 * names a class the package does not contain kills the process while Android installs providers,
 * before the application starts. So the class lives here: channels and preview programs are held as
 * their own column values and answered back in whatever projection the launcher asks for.
 *
 * Everything here is defensive on purpose. This object is created before the application's own
 * `onCreate`, so an exception thrown here is a launch with no window and no crash handler; a provider
 * that cannot open its database answers empty instead of dying.
 */
class TvWatchNextProvider : ContentProvider() {
    private var helper: Helper? = null

    override fun onCreate(): Boolean {
        val app = context?.applicationContext
        if (app != null) helper = runCatching { Helper(app) }.getOrNull()
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        selectionArgs: Array<String>?,
        sortOrder: String?,
    ): Cursor? {
        val kind = kindOf(uri) ?: return null
        val rows =
            runCatching {
                val filtered = read(kind).filter { TvProviderRows.matches(selection, selectionArgs, it) }
                TvProviderRows.sort(withId(uri, filtered), sortOrder)
            }.getOrElse {
                Log.w(TAG, "query failed for $uri", it)
                emptyList()
            }
        val (columns, values) = TvProviderRows.project(rows, projection)
        return MatrixCursor(columns.toTypedArray()).apply {
            values.forEach { row -> addRow(row.toTypedArray()) }
        }
    }

    override fun getType(uri: Uri): String? =
        when (kindOf(uri)) {
            KIND_CHANNEL -> "vnd.android.cursor.dir/vnd.android.tv.channel"
            KIND_PROGRAM -> "vnd.android.cursor.dir/vnd.android.tv.preview_program"
            else -> null
        }

    override fun insert(
        uri: Uri,
        values: ContentValues?,
    ): Uri? {
        val kind = kindOf(uri) ?: return null
        val payload = payloadOf(values) ?: return null
        val id =
            runCatching { write(kind, payload) }.getOrElse {
                Log.w(TAG, "insert failed for $uri", it)
                return null
            }
        context?.contentResolver?.notifyChange(uri, null)
        return ContentUris.withAppendedId(uri, id)
    }

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<String>?,
    ): Int {
        val kind = kindOf(uri) ?: return 0
        val payload = payloadOf(values) ?: return 0
        val changed =
            runCatching {
                var count = 0
                for ((id, row) in readWithIds(kind)) {
                    if (!withId(uri, listOf(row)).isNotEmpty()) continue
                    if (!TvProviderRows.matches(selection, selectionArgs, row)) continue
                    merge(id, payload)
                    count++
                }
                count
            }.getOrElse {
                Log.w(TAG, "update failed for $uri", it)
                0
            }
        if (changed > 0) context?.contentResolver?.notifyChange(uri, null)
        return changed
    }

    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<String>?,
    ): Int {
        val kind = kindOf(uri) ?: return 0
        val removed =
            runCatching {
                var count = 0
                for ((id, row) in readWithIds(kind)) {
                    if (!withId(uri, listOf(row)).isNotEmpty()) continue
                    if (!TvProviderRows.matches(selection, selectionArgs, row)) continue
                    erase(id)
                    count++
                }
                count
            }.getOrElse {
                Log.w(TAG, "delete failed for $uri", it)
                0
            }
        if (removed > 0) context?.contentResolver?.notifyChange(uri, null)
        return removed
    }

    private fun kindOf(uri: Uri): String? =
        when (matcher.match(uri)) {
            CHANNEL, CHANNEL_ID -> KIND_CHANNEL
            PROGRAM, PROGRAM_ID -> KIND_PROGRAM
            else -> null
        }

    /** A uri that names one row answers only that row. */
    private fun withId(
        uri: Uri,
        rows: List<Map<String, String?>>,
    ): List<Map<String, String?>> {
        val id = uri.lastPathSegment?.toLongOrNull() ?: return rows
        return rows.filter { it[TvProviderRows.ID]?.toLongOrNull() == id }
    }

    private fun read(kind: String): List<Map<String, String?>> = readWithIds(kind).map { it.second }

    private fun readWithIds(kind: String): List<Pair<Long, Map<String, String?>>> {
        val database = runCatching { helper?.readableDatabase }.getOrNull() ?: return emptyList()
        val rows = mutableListOf<Pair<Long, Map<String, String?>>>()
        runCatching {
            database
                .query(TABLE, arrayOf(ID_COLUMN, PAYLOAD_COLUMN), "$KIND_COLUMN = ?", arrayOf(kind), null, null, null)
                .use { cursor ->
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(0)
                        val payload = cursor.getString(1) ?: continue
                        rows += id to decode(id, payload)
                    }
                }
        }.onFailure { Log.w(TAG, "read failed for $kind", it) }
        return rows
    }

    private fun write(
        kind: String,
        payload: Map<String, String?>,
    ): Long {
        val database = helper?.writableDatabase ?: return 0L
        val values =
            ContentValues().apply {
                put(KIND_COLUMN, kind)
                put(PAYLOAD_COLUMN, encode(payload))
            }
        return database.insert(TABLE, null, values)
    }

    private fun merge(
        id: Long,
        payload: Map<String, String?>,
    ) {
        val database = helper?.writableDatabase ?: return
        val existing = readById(id) ?: return
        database.update(
            TABLE,
            ContentValues().apply { put(PAYLOAD_COLUMN, encode(existing + payload)) },
            "$ID_COLUMN = ?",
            arrayOf(id.toString()),
        )
    }

    private fun erase(id: Long) {
        helper?.writableDatabase?.delete(TABLE, "$ID_COLUMN = ?", arrayOf(id.toString()))
    }

    private fun readById(id: Long): Map<String, String?>? {
        val database = helper?.readableDatabase ?: return null
        var row: Map<String, String?>? = null
        runCatching {
            database.query(TABLE, arrayOf(PAYLOAD_COLUMN), "$ID_COLUMN = ?", arrayOf(id.toString()), null, null, null).use { cursor ->
                if (cursor.moveToFirst()) {
                    row = cursor.getString(0)?.let { decode(id, it) }
                }
            }
        }.onFailure { Log.w(TAG, "read failed for row $id", it) }
        return row
    }

    private fun encode(payload: Map<String, String?>): String {
        val json = JSONObject()
        for ((key, value) in payload) {
            if (value == null) json.put(key, JSONObject.NULL) else json.put(key, value)
        }
        return json.toString()
    }

    private fun decode(
        id: Long,
        payload: String,
    ): Map<String, String?> {
        val row = mutableMapOf<String, String?>(TvProviderRows.ID to id.toString())
        val json = runCatching { JSONObject(payload) }.getOrNull() ?: return row
        for (key in json.keys()) {
            row[key] = if (json.isNull(key)) null else json.optString(key)
        }
        return row
    }

    private fun payloadOf(values: ContentValues?): Map<String, String?>? {
        if (values == null || values.size() == 0) return null
        val payload = mutableMapOf<String, String?>()
        for (key in values.keySet()) {
            payload[key] = values.getAsString(key)
        }
        return payload
    }

    private class Helper(
        context: Context,
    ) : SQLiteOpenHelper(context, DATABASE, null, VERSION) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE $TABLE ($ID_COLUMN INTEGER PRIMARY KEY AUTOINCREMENT, $KIND_COLUMN TEXT NOT NULL, $PAYLOAD_COLUMN TEXT NOT NULL)",
            )
        }

        override fun onUpgrade(
            db: SQLiteDatabase,
            oldVersion: Int,
            newVersion: Int,
        ) = Unit
    }

    private companion object {
        const val TAG = "TvWatchNextProvider"
        const val DATABASE = "tv_watch_next.db"
        const val VERSION = 1
        const val TABLE = "rows"
        const val ID_COLUMN = "_id"
        const val KIND_COLUMN = "kind"
        const val PAYLOAD_COLUMN = "payload"
        const val KIND_CHANNEL = "channel"
        const val KIND_PROGRAM = "program"

        const val CHANNEL = 1
        const val CHANNEL_ID = 2
        const val PROGRAM = 3
        const val PROGRAM_ID = 4

        val AUTHORITY = BuildConfig.APPLICATION_ID + ".tvprovider"

        val matcher =
            UriMatcher(UriMatcher.NO_MATCH).apply {
                addURI(AUTHORITY, "channel", CHANNEL)
                addURI(AUTHORITY, "channel/#", CHANNEL_ID)
                addURI(AUTHORITY, "preview_program", PROGRAM)
                addURI(AUTHORITY, "preview_program/#", PROGRAM_ID)
                addURI(AUTHORITY, "watch_next_program", PROGRAM)
                addURI(AUTHORITY, "watch_next_program/#", PROGRAM_ID)
            }
    }
}
