package io.github.aedev.flow.ui.tv.watchnext

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TvProviderRowsTest {
    private val first = mapOf("_id" to "1", "channel_id" to "7", "title" to "First", "last_engagement_time" to "100")
    private val second = mapOf("_id" to "2", "channel_id" to "7", "title" to "Second", "last_engagement_time" to "300")

    @Test
    fun `a selection matches on the column it names`() {
        assertThat(TvProviderRows.matches("channel_id = ?", arrayOf("7"), first)).isTrue()
        assertThat(TvProviderRows.matches("channel_id = ?", arrayOf("8"), first)).isFalse()
        assertThat(TvProviderRows.matches("title = ?", arrayOf("First"), first)).isTrue()
    }

    @Test
    fun `clauses joined by AND all have to hold`() {
        assertThat(TvProviderRows.matches("channel_id = ? AND title = ?", arrayOf("7", "First"), first)).isTrue()
        assertThat(TvProviderRows.matches("channel_id = ? AND title = ?", arrayOf("7", "Second"), first)).isFalse()
    }

    @Test
    fun `numbers compare as numbers, not as text`() {
        assertThat(TvProviderRows.matches("last_engagement_time >= ?", arrayOf("300"), second)).isTrue()
        assertThat(TvProviderRows.matches("last_engagement_time > ?", arrayOf("300"), second)).isFalse()
    }

    @Test
    fun `no selection keeps every row`() {
        assertThat(TvProviderRows.matches(null, null, first)).isTrue()
    }

    @Test
    fun `sort order is honoured in both directions`() {
        val rows = listOf(first, second)

        assertThat(TvProviderRows.sort(rows, "last_engagement_time DESC").map { it["_id"] }).containsExactly("2", "1").inOrder()
        assertThat(TvProviderRows.sort(rows, "last_engagement_time ASC").map { it["_id"] }).containsExactly("1", "2").inOrder()
        assertThat(TvProviderRows.sort(rows, null)).isEqualTo(rows)
    }

    @Test
    fun `a projection is answered in the order it asks for and keeps the id`() {
        val (columns, values) = TvProviderRows.project(listOf(first), arrayOf("title", "_id"))

        assertThat(columns).containsExactly("title", "_id").inOrder()
        assertThat(values.single()).containsExactly("First", "1").inOrder()
    }

    @Test
    fun `a projection without an id gains one`() {
        val (columns, _) = TvProviderRows.project(listOf(first), arrayOf("title"))

        assertThat(columns).containsExactly("_id", "title").inOrder()
    }

    @Test
    fun `a query with no projection answers every column the row carries`() {
        val (columns, values) = TvProviderRows.project(listOf(first, second), null)

        assertThat(columns).containsAtLeast("_id", "channel_id", "title", "last_engagement_time")
        assertThat(values).hasSize(2)
    }
}
