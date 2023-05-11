package net.dankito.utils.lucene.search

import net.dankito.utils.lucene.Constants.Companion.IdFieldName
import net.dankito.utils.lucene.mapper.Identifiable
import net.dankito.utils.lucene.mapper.ObjectMapper
import org.apache.lucene.index.IndexReader
import org.apache.lucene.search.*
import org.slf4j.LoggerFactory


abstract class SearcherBase : AutoCloseable {


	abstract fun getIndexReader(): IndexReader

	protected abstract fun getCountTotalHits(topDocs: TopDocs): Long


	protected val fieldMapper = FieldMapper()

	protected val mapper = ObjectMapper(fieldMapper)

	private val log = LoggerFactory.getLogger(SearcherBase::class.java)


	open fun createIndexSearcher(): IndexSearcher =
		IndexSearcher(getIndexReader())

	override fun close() {
		getIndexReader().close()
	}


	open fun search(query: Query): SearchResults {
		return search(SearchConfig(query))
	}

	open fun search(config: SearchConfig): SearchResults {

		return search(config, { error -> SearchResults(error) }) { searcher, topDocs ->
			mapSearchResults(topDocs, searcher)
		}
	}

	protected open fun mapSearchResults(topDocs: TopDocs, searcher: IndexSearcher): SearchResults {
		val hits = topDocs.scoreDocs.map { mapSearchResult(it, searcher) }

		return SearchResults(getCountTotalHits(topDocs), hits)
	}

	protected open fun mapSearchResult(scoreDoc: ScoreDoc, searcher: IndexSearcher) =
		SearchResult(scoreDoc.score, searcher.doc(scoreDoc.doc), scoreDoc)


	open fun <T> searchAndMap(config: MappedSearchConfig<T>): List<T> {

		return search(config, { listOf() }) { searcher, topDocs ->
			val fieldsToLoad = config.properties.map { it.documentFieldName }.toSet()
			val documents = topDocs.scoreDocs.map { searcher.doc(it.doc, fieldsToLoad) }

			mapper.map(documents, config.objectClass, config.properties)
		}
	}

	open fun <ID, T : Identifiable<ID>> searchAndMapCached(config: MapCachedSearchConfig<ID, T>): List<T> {

		return search(config, { listOf() }) { searcher, topDocs ->
			val documentIdsToItemIds = mapper.mapIds(searcher, topDocs, config)

			val fieldsToLoad = config.properties.map { it.documentFieldName }.toMutableSet()
			fieldsToLoad.add(IdFieldName)

			documentIdsToItemIds.map { entry ->
				mapToItemCached(config, entry.key, entry.value, searcher, fieldsToLoad)
			}
		}
	}

	protected open fun <ID, T : Identifiable<ID>> mapToItemCached(config: MapCachedSearchConfig<ID, T>, docId: Int, itemId: ID, searcher: IndexSearcher, fieldsToLoad: MutableSet<String>): T {
		config.cache.get(itemId)?.let {
			return it as T
		}

		val document = searcher.doc(docId, fieldsToLoad)

		val item = mapper.toObject(document, config.objectClass, config.properties)

		config.cache.add(item)

		return item
	}


	open fun <T> searchAndMapLazily(config: MappedSearchConfig<T>): List<T> {

		return search(config, { listOf() }) { searcher, topDocs ->
			val documentIds = topDocs.scoreDocs.map { it.doc }

			LazyLoadingSearchResultsList(documentIds, searcher, config.objectClass, config.properties, config.countResultToPreload, mapper)
		}
	}


	open fun <ID, T : Identifiable<ID>> searchAndMapCachedLazily(config: MapCachedSearchConfig<ID, T>): List<T> {

		return search(config, { listOf() }) { searcher, topDocs ->
			val itemIds = mapper.mapIds(searcher, topDocs, config)

			LazyLoadingSearchResultsListWithCache(itemIds, searcher, config.objectClass, config.properties, config.cache, config.countResultToPreload, mapper)
		}
	}


	protected open fun <T> search(config: SearchConfig, errorOccurred: (Exception) -> T, mapper: (IndexSearcher, TopDocs) -> T): T {
		try {
			val indexSearcher = createIndexSearcher()

			val topDocs = if (config.hasNoSortFields) indexSearcher.search(config.query, config.countMaxResults)
				else indexSearcher.search(config.query, config.countMaxResults, createSort(config))

			return mapper(indexSearcher, topDocs)
		} catch (e: Exception) {
			log.error("Could not execute query ${config.query}", e)

			return errorOccurred(e)
		}
	}

	protected open fun createSort(config: SearchConfig): Sort =
		if (config.hasNoSortFields) Sort()
		else Sort(*config.sortFields.toTypedArray())

}