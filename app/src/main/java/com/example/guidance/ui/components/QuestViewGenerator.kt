package com.example.guidance.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.guidance.BookMark
import com.example.guidance.Config
import com.example.guidance.model.ExamMeta
import com.example.guidance.model.Question
import java.io.File

class QuestViewGenerator(
    private val filesDir: File,
    val examName: String
) {
    // 시험 메타정보 불러오기
    val meta: ExamMeta = ExamMeta(this.filesDir, this.examName)

    private val questions: MutableList<Question> = mutableListOf()
    private var isCompleted: Boolean by mutableStateOf(false)

    // 새 문제 생성
    fun new() {
        // 과목별 기출문제파일
        val questListPerCourse = mutableMapOf<Int, MutableList<String>>()

        // 과목별 기출문제파일 분류
        File(this.filesDir, "${Config.EXAM_PATH}/${this.examName}/").list()?.forEach { fileName ->
            Config.questionFileNameRegex.toRegex().find(fileName)?.groups[1]?.value?.let { strNum ->
                var num = strNum.toInt()
                if (num > this.meta.questAmount) {
                    num %= this.meta.questAmount
                    num++
                    // 오류알림 : 문제번호 초과 -> 과목 재할당
                }

                val courseOrder = this.meta.questNo2CourseIdx(num-1)
                if (!questListPerCourse.contains(courseOrder)) {
                    questListPerCourse[courseOrder] = mutableListOf()
                }
                questListPerCourse[courseOrder]!!.add(fileName)
            }
        }

        // 랜덤 문제 출제
        var questNo = 0
        questListPerCourse.keys.forEach { key ->
            for (no in (1.. this.meta.questAmountPerCourse[key-1])) {
                val gotcha = questListPerCourse[key]!!.indices.random()
                val questFileName = questListPerCourse[key]!![gotcha]
                questListPerCourse[key]!!.removeAt(gotcha)
                questions.add(
                    Question(
                        this.meta.optionAmount,
                        this.examName,
                        this.filesDir,
                        questFileName,
                        questNo
                    )
                )
                questNo++
            }
        }
    }

    // 기존 미완료 문제 불러오기
    fun fetchUndoneFile(): Boolean {
        val undonePaperFile = File(this.filesDir, Config.getUndoneFilePath(this.examName))
        return this.fetchFile(undonePaperFile)
    }

    // 완료된 문제 불러오기
    fun fetchCompletedFile(completedPaperFile: File): Boolean {
        if (this.fetchFile(completedPaperFile)) {
            this.isCompleted = true
            return true
        }

        return false
    }

    private fun fetchFile(paperFile: File): Boolean {
        if (!paperFile.exists()) {
            return false
        }

        // existingFile 파일을 열어서 해당 과목에 해당하는 문제(행)들 불러오기
        var questNo = 0
        val mappingRegex = ("\\[(" + (List<String>(this.meta.optionAmount) { "[0-9]*" }).joinToString(",") + ")\\]").toRegex()
        val content = paperFile.readText().split("\n")
        content.forEach { line ->
            val token = line.split(" ")
            val match = mappingRegex.find(token[1])!!.groups
            if (match[1] != null) {
                val fileName = token[0].trim()
                val randomMapping = match[1]!!.value.split(",").map { i -> i.toInt() }.toTypedArray()
                val prevMarker = token[2].trim().toInt()
                this.questions.add(
                    Question(
                        this.meta.optionAmount,
                        this.examName,
                        this.filesDir,
                        fileName,
                        questNo,
                        prevMarker,
                        randomMapping
                    )
                )
                questNo++
            }
        }

        return true
    }

    // 북마크 불러오기
    fun fetchBookMark(): Boolean {
        val bookmark: BookMark = BookMark(this.filesDir, this.examName)
        val questionFileNames = bookmark.markedList()
        if (questionFileNames.isEmpty()) {
            return false
        }

        for (i in questionFileNames.indices) {
            this.questions.add(
                Question(
                    this.meta.optionAmount,
                    this.examName,
                    this.filesDir,
                    questionFileNames[i],
                    i
                )
            )
        }

        return true
    }

    fun getQuestions(): Array<Question> {
        return this.questions.toTypedArray()
    }
}