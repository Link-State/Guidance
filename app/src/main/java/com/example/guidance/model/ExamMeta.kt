package com.example.guidance.model

import com.example.guidance.Config
import java.io.File

data class ExamMeta(
    private val filesDir: File,
    val examName: String
) {
    val questAmount: Int
    val courseNames: List<String>
    val questAmountPerCourse: List<Int>
    val optionAmount: Int

    // 문제 번호 입력 시 그에 해당하는 과목 인덱스 출력하는 배열 생성
    private val questNoToCourseIdx: Array<Int>

    init {
        // 시험 메타정보 불러오기
        val metaFile = File(this.filesDir, "${Config.META_PATH}/${this.examName}.txt")
        if (!metaFile.exists()) {
            // 종료
        }

        val metaContent = metaFile.readText().split("\n")
        this.questAmount = metaContent[0].replace("문제 수 : ", "").trim().toInt()
        this.courseNames = metaContent[1].replace("과목 : ", "").trim().split(";").map { cor ->
            cor.trim()
        }
        this.questAmountPerCourse = metaContent[2].replace("과목 당 문제 수 : ", "").trim().split(";").map { per ->
            per.trim().toInt()
        }
        this.optionAmount = metaContent[3].replace("선지 수 : ", "").trim().toInt()

        if (questAmountPerCourse.sum() != questAmount || courseNames.size != questAmountPerCourse.size) {
            // 종료
        }

        // 문제번호 입력 => 과목번호 출력
        this.questNoToCourseIdx = Array<Int>(this.questAmount) { 0 }
        var courseIdx = 0
        var range = this.questAmountPerCourse[courseIdx]
        for (questNo in this.questNoToCourseIdx.indices) {
            while (questNo+1 > range) {
                courseIdx++
                range += this.questAmountPerCourse[courseIdx]
            }
            this.questNoToCourseIdx[questNo] = courseIdx+1
        }
    }

    // questNo는 0부터 시작, 반환값은 과목번호로 1부터 시작
    fun questNo2CourseIdx(questNo: Int): Int {
        return this.questNoToCourseIdx[questNo]
    }
}