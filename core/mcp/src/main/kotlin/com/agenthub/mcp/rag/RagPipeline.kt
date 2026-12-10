package com.agenthub.mcp.rag

import kotlin.math.sqrt

data class DocumentChunk(
    val id: String,
    val sourceTitle: String,
    val content: String,
    val embedding: FloatArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as DocumentChunk
        if (id != other.id) return false
        if (sourceTitle != other.sourceTitle) return false
        if (content != other.content) return false
        if (!embedding.contentEquals(other.embedding)) return false
        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + sourceTitle.hashCode()
        result = 31 * result + content.hashCode()
        result = 31 * result + embedding.contentHashCode()
        return result
    }
}

class VectorStore {
    private val chunks = mutableListOf<DocumentChunk>()

    fun addChunk(chunk: DocumentChunk) {
        chunks.add(chunk)
    }

    fun search(queryEmbedding: FloatArray, topK: Int = 3): List<DocumentChunk> {
        if (chunks.isEmpty()) return emptyList()
        return chunks.map { chunk ->
            val score = cosineSimilarity(queryEmbedding, chunk.embedding)
            chunk to score
        }
            .sortedByDescending { it.second }
            .take(topK)
            .map { it.first }
    }

    private fun cosineSimilarity(v1: FloatArray, v2: FloatArray): Float {
        var dotProduct = 0f
        var norm1 = 0f
        var norm2 = 0f
        for (i in v1.indices) {
            dotProduct += v1[i] * v2[i]
            norm1 += v1[i] * v1[i]
            norm2 += v2[i] * v2[i]
        }
        val denom = sqrt(norm1) * sqrt(norm2)
        return if (denom == 0f) 0f else dotProduct / denom
    }
}

class RagPipeline(private val vectorStore: VectorStore = VectorStore()) {

    fun ingestDocument(idPrefix: String, title: String, text: String, chunkSize: Int = 200) {
        val words = text.split("\\s+".toRegex())
        var chunkIndex = 0
        for (i in words.indices step chunkSize) {
            val chunkText = words.subList(i, minOf(i + chunkSize, words.size)).joinToString(" ")
            val embedding = generateMockEmbedding(chunkText)
            vectorStore.addChunk(
                DocumentChunk(
                    id = "$idPrefix-$chunkIndex",
                    sourceTitle = title,
                    content = chunkText,
                    embedding = embedding
                )
            )
            chunkIndex++
        }
    }

    fun retrieveContext(query: String, topK: Int = 3): String {
        val queryEmbedding = generateMockEmbedding(query)
        val relevantChunks = vectorStore.search(queryEmbedding, topK)
        if (relevantChunks.isEmpty()) return ""

        return buildString {
            appendLine("=== Retrieved Knowledge Base Context ===")
            relevantChunks.forEach { chunk ->
                appendLine("[Source: ${chunk.sourceTitle}]")
                appendLine(chunk.content)
                appendLine()
            }
        }
    }

    private fun generateMockEmbedding(text: String): FloatArray {
        val vector = FloatArray(16)
        for (i in 0 until 16) {
            var sum = 0f
            text.forEachIndexed { idx, ch ->
                sum += (ch.code * (idx + i + 1)).toFloat()
            }
            vector[i] = kotlin.math.sin(sum)
        }
        return vector
    }
}
