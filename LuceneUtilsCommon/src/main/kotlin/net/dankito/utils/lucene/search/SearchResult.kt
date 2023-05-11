package net.dankito.utils.lucene.search

import org.apache.lucene.document.Document
import org.apache.lucene.search.FieldDoc
import org.apache.lucene.search.ScoreDoc


open class SearchResult(val score: Float, val document: Document, val scoreDoc: ScoreDoc) {

	val fieldDoc: FieldDoc? = scoreDoc as? FieldDoc

	override fun toString(): String {
		return "Score $score for $document"
	}

}