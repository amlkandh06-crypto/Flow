package io.github.aedev.flow.ui.tv.watchnext

/**
 * The rows of Flow's own TV provider, as plain values, so the filtering, ordering and projection the
 * launcher asks for can be tested without a device.
 *
 * A row is one published channel or preview program held as its column values. The provider stores
 * them as written, which keeps a column the app does not know about from being dropped when the
 * launcher asks for it.
 */
internal object TvProviderRows {
    /** Whether [row] satisfies [selection], a list of `column = ?` clauses joined by AND. */
    fun matches(
        selection: String?,
        selectionArgs: Array<String>?,
        row: Map<String, String?>,
    ): Boolean {
        val clauses = selection?.split(" AND ", " and ")?.map { it.trim() }?.filter { it.isNotEmpty() }
        if (clauses.isNullOrEmpty()) return true
        val args = selectionArgs.orEmpty()
        var next = 0
        for (clause in clauses) {
            val parts = clause.split(" ", limit = 3).filter { it.isNotBlank() }
            if (parts.size < 2) continue
            val column = parts[0]
            val operator = parts[1]
            val hasArgument = parts.size == 3 && parts[2].contains("?")
            val expected = if (hasArgument) args.getOrNull(next++) else parts.getOrNull(2)?.trim('\'', '"')
            if (!compares(column, operator, expected, row)) return false
        }
        return true
    }

    /** [rows] in the order [sortOrder] asks for; one `column ASC|DESC` term is honoured. */
    fun sort(
        rows: List<Map<String, String?>>,
        sortOrder: String?,
    ): List<Map<String, String?>> {
        val term = sortOrder?.trim()?.split(" ")?.filter { it.isNotBlank() } ?: return rows
        val column = term.firstOrNull() ?: return rows
        val descending = term.getOrNull(1)?.equals("DESC", ignoreCase = true) == true
        val sorted = rows.sortedWith { left, right -> compareValues(left[column], right[column]) }
        return if (descending) sorted.reversed() else sorted
    }

    /**
     * [rows] cut down to [projection]. `_id` is always kept: a cursor the launcher cannot identify a
     * row by is a cursor it cannot use.
     */
    fun project(
        rows: List<Map<String, String?>>,
        projection: Array<String>?,
    ): Pair<List<String>, List<List<String?>>> {
        val columns =
            projection?.toList()?.takeIf { it.isNotEmpty() }?.let { wanted ->
                if (wanted.any { it == ID }) wanted else listOf(ID) + wanted
            } ?: everyColumn(rows)
        return columns to rows.map { row -> columns.map { column -> row[column] } }
    }

    /**
     * Every column the rows carry, for a query that names no projection. A provider that answers only
     * `_id` there leaves its reader looking for a column that is not in the cursor.
     */
    private fun everyColumn(rows: List<Map<String, String?>>): List<String> {
        val columns = linkedSetOf(ID)
        rows.forEach { row -> columns += row.keys }
        return columns.toList()
    }

    const val ID = "_id"

    private fun compares(
        column: String,
        operator: String,
        expected: String?,
        row: Map<String, String?>,
    ): Boolean {
        val actual = row[column]
        if (operator == "IS" && expected.equals("NULL", ignoreCase = true)) return actual == null
        if (actual == null) return false
        if (expected == null) return false
        val actualNumber = actual.toLongOrNull()
        val expectedNumber = expected.toLongOrNull()
        if (actualNumber != null && expectedNumber != null) {
            return when (operator) {
                "=" -> actualNumber == expectedNumber
                "!=", "<>" -> actualNumber != expectedNumber
                ">" -> actualNumber > expectedNumber
                ">=" -> actualNumber >= expectedNumber
                "<" -> actualNumber < expectedNumber
                "<=" -> actualNumber <= expectedNumber
                else -> false
            }
        }
        return when (operator) {
            "=" -> actual == expected
            "!=", "<>" -> actual != expected
            ">" -> actual > expected
            ">=" -> actual >= expected
            "<" -> actual < expected
            "<=" -> actual <= expected
            else -> false
        }
    }
}
