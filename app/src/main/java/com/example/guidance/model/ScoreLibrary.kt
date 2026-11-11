package com.example.guidance.model

import com.example.guidance.Config
import java.io.File
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ScoreLibrary(
    private val filesDir: File,
    val examName: String
) {
    val history = mutableMapOf<String, History>()

    //
    init {
        val historyFile = File(this.filesDir, Config.getHistoryFilePath(this.examName))
        if (!historyFile.exists()) {
            historyFile.writeText("")
        }

        val historyContent = historyFile.readText()
        if (historyContent.isNotEmpty()) {
            Config.historyRegex.toRegex().findAll(historyContent).forEach { line ->
                val fileName = line.groups[1]?.value
                val formattedDate = line.groups[2]?.value
                val accWrong = line.groups[3]?.value?.toIntOrNull()
                val comboWrong = line.groups[4]?.value?.toIntOrNull()
                if (fileName != null && formattedDate != null && accWrong != null && comboWrong != null) {
                    val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
                    val localDateTime = LocalDateTime.parse(formattedDate, formatter)
                    this.history[fileName] = History(fileName, localDateTime, accWrong, comboWrong)
                }
            }
        }
    }

    // 기존 파일 덮어쓰기 후 저장
    fun saveHistories() {
        val histFile = File(this.filesDir, Config.getHistoryFilePath(this.examName))
        histFile.writeText("")
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        this.history.keys.forEach { key ->
            histFile.appendText("${this.history[key]!!.fileName} ${formatter.format(this.history[key]!!.recentWrong)} ${this.history[key]!!.accWrongCount} ${this.history[key]!!.comboWrongCount}\n")
        }
    }

    fun hasQuestion(question: Question): Boolean {
        return this.history.contains(question.fileName)
    }

    fun hasQuestion(fileName: String): Boolean {
        return this.history.contains(fileName)
    }

    fun getHistory(question: Question): History? {
        return this.history[question.fileName]
    }

    fun getHistory(fileName: String): History? {
        return this.history[fileName]
    }

}