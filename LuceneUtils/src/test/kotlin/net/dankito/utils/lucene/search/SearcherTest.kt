package net.dankito.utils.lucene.search

import net.dankito.utils.lucene.ILuceneTestInstancesCreator
import net.dankito.utils.lucene.LuceneTestInstancesCreator
import net.dankito.utils.lucene.index.DocumentsWriter
import net.dankito.utils.lucene.index.FieldBuilder
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test


class SearcherTest : SearcherTestBase() {

    override fun createInstancesCreator(): ILuceneTestInstancesCreator<FieldBuilder, DocumentsWriter, QueryBuilder, Searcher> {
        return LuceneTestInstancesCreator()
    }


    @Test
    fun searchPaginated() {
        val pageSize = 50 // so we expect two chunks with 50 search results and one empty chunk
        val totalSize = 100L
        val searcher = this.searcher as Searcher

        for (i in 1..totalSize) {
            index(fieldName, i)
        }


        val chunk1 = searcher.searchPaginated(SearchConfig(queries.allDocuments()), pageSize)
        assertThat(chunk1.hits).hasSize(pageSize)
        assertThat(chunk1.totalHits).isEqualTo(totalSize)

        val chunk2 = searcher.searchPaginated(SearchConfig(queries.allDocuments()), pageSize, chunk1.hits.lastOrNull())
        assertThat(chunk2.hits).hasSize(pageSize)
        assertThat(chunk2.totalHits).isEqualTo(totalSize)
        assertThat(chunk2.hits).doesNotContainAnyElementsOf(chunk1.hits)

        val chunk3 = searcher.searchPaginated(SearchConfig(queries.allDocuments()), pageSize, chunk2.hits.lastOrNull())
        assertThat(chunk3.hits).isEmpty()
        assertThat(chunk3.totalHits).isEqualTo(totalSize)
    }

    @Test
    fun searchChunked() {
        val pageSize = 25 // so we expect four chunks with 25 search results
        val totalSize = 100L
        val retrievedChunks = mutableListOf<Collection<SearchResult>>()
        val searcher = this.searcher as Searcher

        for (i in 1..totalSize) {
            index(fieldName, i)
        }


        searcher.searchChunked(SearchConfig(queries.allDocuments()), pageSize) { chunk ->
            retrievedChunks.add(chunk)
        }


        assertThat(retrievedChunks).hasSize(4)

        for (i in 0 until 4) {
            val chunk = retrievedChunks[i]
            assertThat(chunk).hasSize(pageSize)

            if (i != 3) {
                assertThat(chunk).doesNotContainAnyElementsOf(retrievedChunks[i + 1])
            }
        }
    }

}