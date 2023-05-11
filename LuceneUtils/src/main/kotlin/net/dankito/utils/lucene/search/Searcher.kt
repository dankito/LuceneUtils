package net.dankito.utils.lucene.search

import net.dankito.utils.lucene.index.DocumentsWriter
import org.apache.lucene.index.DirectoryReader
import org.apache.lucene.index.IndexReader
import org.apache.lucene.index.IndexWriter
import org.apache.lucene.search.TopDocs
import org.apache.lucene.store.Directory
import org.apache.lucene.store.FSDirectory
import java.io.File
import java.nio.file.Path


open class Searcher private constructor(
	 private val directory: Directory? = null,
	 private val indexWriter: IndexWriter? = null,
	 private val getsNotifiedAboutIndexChanges: Boolean = false
) : SearcherBase() {

	constructor(directory: Directory) : this(directory, null)

	constructor(indexDirectory: File) : this(indexDirectory.toPath())

	constructor(indexDirectory: Path) : this(FSDirectory.open(indexDirectory))

	constructor(writer: IndexWriter) : this(null, writer)

	constructor(writer: DocumentsWriter) : this(null, writer.indexWriter, true) {
		writer.addIndexChangedListener {
			cachedIndexReader = null
		}
	}


	private var cachedIndexReader: IndexReader? = null

	override fun getIndexReader(): IndexReader {
		// if we're not getting notified about index changes, create IndexReader each time so that it sees the current index state
		if (getsNotifiedAboutIndexChanges == false) {
			return createIndexReader()
		}

		cachedIndexReader?.let {
			return it
		}

		return createIndexReader().apply {
			// only cache IndexReader if we get notified about index changes. Otherwise it won't see the current state of the index
			cachedIndexReader = this
		}
	}

	private fun createIndexReader(): IndexReader {
		return if (directory != null) {
			DirectoryReader.open(directory)
		} else if (indexWriter != null) {
			DirectoryReader.open(indexWriter)
		} else {
			// should never come to this as constructors prohibit setting an illegal state
			throw IllegalArgumentException("Either directory or indexWriter has to be set")
		}
	}

	override fun getCountTotalHits(topDocs: TopDocs): Long {
		return topDocs.totalHits.value
	}

}