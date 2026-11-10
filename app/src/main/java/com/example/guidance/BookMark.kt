package com.example.guidance

import com.example.guidance.model.Question
import java.io.File
import java.time.LocalDateTime

class BookMark(
    private val filesDir: File,
    private var examName: String
) {
    private val bookmark: MutableMap<String, Long> = mutableMapOf()

    init {
        if (this.examName.isNotEmpty()) {
            // 북마크 정보 추출
            val bookmarkFile = File(this.filesDir, "usr/${this.examName}_bookmark.txt")
            if (!bookmarkFile.exists()) {
                bookmarkFile.writeText("")
            }

            val content = bookmarkFile.readText()
            val regex = "([0-9]{4}-[0-9]{2}-[0-9]{2}#[0-9]*.txt) ([0-9]*)".toRegex()
            regex.findAll(content).forEach { matchResult ->
                val groups = matchResult.groupValues
                val fileName = groups[1].trim()
                val localTime = groups[2].trim().toLong()
                this.bookmark[fileName] = localTime
            }
        }
    }

    fun addQuestion(quest: Question): Boolean {
        return this.addQuestion(quest.fileName)
    }

    fun addQuestion(fileName: String): Boolean {
        if (this.bookmark.contains(fileName)) {
            return false
        }

        this.bookmark[fileName] = System.currentTimeMillis()
        this.saveBookmark()
        return true
    }

    fun removeQuestion(quest: Question): Boolean {
        return this.removeQuestion(quest.fileName)
    }

    fun removeQuestion(fileName: String): Boolean {
        if (this.bookmark.contains(fileName)) {
            this.bookmark.remove(fileName)
            this.saveBookmark()
            return true
        }

        return false
    }

    fun hasQuestion(quest: Question): Boolean {
        return this.hasQuestion(quest.fileName)
    }

    fun hasQuestion(fileName: String): Boolean {
        return this.bookmark.contains(fileName)
    }

    fun markedList(): List<String> {
        return this.bookmark.keys.toList()
    }

    private fun saveBookmark() {
        val bookmarkFile = File(this.filesDir, "usr/${this.examName}_bookmark.txt")
        bookmarkFile.writeText("")

        val sortedBookmark = this.bookmark.toList().sortedByDescending { it.second }.toMap()
        sortedBookmark.keys.forEach { key ->
            bookmarkFile.appendText("${key} ${sortedBookmark[key]}\n")
        }
    }
}