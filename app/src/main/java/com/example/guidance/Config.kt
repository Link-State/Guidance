package com.example.guidance

object Config {
    var questionFileNameRegex = "[0-9]{4}-[0-9]{2}-[0-9]{2}#([0-9]*).txt"
    var examRegex1 = """시험명\s?:\s?"""
    var examRegex2 = """\$\{examName\}"""
    var examRegex3 = """\r?\n"""
    var examRegex4 = """기출연도\s?:\s?([0-9]{4}-[0-9]{2}-[0-9]{2})\r?\n과목\s?:\s?([0-9]*)\r?\n문제번호\s?:\s?([0-9]{1,4})\r?\n문제지문\s?:\s?(.*)\r?\n사진\s?:\s?(.*)\r?\n"""
    var examRegex5 = """\$\{opc+1\}"""
    var examRegex6 = """번\s?:\s?(.*)\r?\n"""
    var examRegex7 = """정답\s?:\s?([0-9]*)\r?\n해설\s?:\s?(.*)"""

    fun getUndoneFilePath(examName: String): String {
        return "usr/undonepaper_${examName}.txt"
    }

    fun getQuestionContentFolderPath(examName: String): String {
        return "assets/exam/${examName}"
    }

    fun getQuestionImageFolderPath(examName: String): String {
        return "assets/image/${examName}"
    }

    fun getQuestionFileRegex(optionAmount: Int, examName: String) {
        val optionRegex = (List<String>(optionAmount) { opc ->
            "\r?\n${opc+1}번 : (.*)"
        }).joinToString(separator = "")
        val examRegex = "시험명 : ${examName}\r?\n기출연도 : ([0-9]{4}-[0-9]{2}-[0-9]{2})\r?\n과목 : [0-9]\r?\n문제번호 : ([0-9]{1,4})\r?\n문제지문 : (.*)\r?\n사진 : (.*)${optionRegex}\r?\n정답 : ([0-9]*)\r?\n해설 : (.*)".toRegex()
    }
}