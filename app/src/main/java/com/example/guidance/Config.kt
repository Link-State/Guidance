package com.example.guidance

import java.io.File

object Config {
    private var isInitialized = false

    // 디렉토리 경로
    const val APP_NAME = "Guidance"
    const val ASSET_PATH = "assets"
    const val EXAM_PATH = "${ASSET_PATH}/exam"
    const val IMAGE_PATH = "${ASSET_PATH}/image"
    const val META_PATH = "${ASSET_PATH}/meta"
    const val USR_PATH = "usr"
    const val SETTING_PATH = "setting.txt"

    // 초기 에셋
    var initAssetsLoad = true
    // 파일명 정규표현식
    var questionFileNameRegex = "[0-9]{4}-[0-9]{2}-[0-9]{2}#([0-9]*).txt"
    // 문제 정규표현식
    var examOptionRegex = """번\s?:\s?(.*)\r?\n"""
    var examRegex = """시험명\s?:\s?.*\r?\n기출연도\s?:\s?([0-9]{4}-[0-9]{2}-[0-9]{2})\r?\n과목\s?:\s?([0-9]*)\r?\n문제번호\s?:\s?([0-9]{1,4})\r?\n문제지문\s?:\s?(.*)\r?\n사진\s?:\s?(.*)\r?\n<!OPTION_REGEX>정답\s?:\s?([0-9]*)\r?\n해설\s?:\s?(.*)"""
    var bookmarkRegex = """([0-9]{4}-[0-9]{2}-[0-9]{2}#[0-9]+[.]txt)\s([0-9]+)"""
    var historyRegex = """([0-9]{4}-[0-9]{2}-[0-9]{2}#[0-9]+[.]txt)\s([0-9]{4}-[0-9]{2}-[0-9]{2}\s[0-9]{2}:[0-9]{2}:[0-9]{2})\s([0-9]+)\s([0-9]+)\r?\n"""

    fun load(filesDir: File): Int {
        val settingFile = File(filesDir, SETTING_PATH)
        var returnCode = 0
        if (!isInitialized) {
            isInitialized = true
            if (settingFile.exists()) {
                val settings = settingFile.readText().split("\n")
                if (settings.size >= 6) {
                    if (settings[0].indexOf("loading init assets : ") == 0) {
                        initAssetsLoad = settings[0].replace("loading init assets : ", "").trim().contentEquals("true")
                    } else {
                        returnCode += 1
                    }
                    if (settings[1].indexOf("exam filename regex : ") == 0) {
                        questionFileNameRegex = settings[1].replace("exam filename regex : ", "").trim()
                    } else {
                        returnCode += 2
                    }
                    if (settings[2].indexOf("exam option regex : ") == 0) {
                        examOptionRegex = settings[2].replace("exam option regex : ", "").trim()
                    } else {
                        returnCode += 4
                    }
                    if (settings[3].indexOf("exam contents regex : ") == 0) {
                        examRegex = settings[3].replace("exam contents regex : ", "").trim()
                    } else {
                        returnCode += 8
                    }
                    if (settings[4].indexOf("bookmark regex : ") == 0) {
                        bookmarkRegex = settings[4].replace("bookmark regex : ", "").trim()
                    } else {
                        returnCode += 16
                    }
                    if (settings[5].indexOf("history regex : ") == 0) {
                        historyRegex = settings[5].replace("history regex : ", "").trim()
                    } else {
                        returnCode += 32
                    }
                } else {
                    returnCode += 64
                }
            } else {
                save(filesDir)
            }
        }

        return returnCode
    }

    fun getUndoneFilePath(examName: String): String {
        return "${USR_PATH}/undonepaper_${examName}.txt"
    }

    fun getHistoryFilePath(examName: String): String {
        return "${USR_PATH}/${examName}_history.txt"
    }

    fun getBookmarkFilePath(examName: String): String {
        return "${USR_PATH}/${examName}_bookmark.txt"
    }

    fun getQuestContentRegex(optionAmount: Int): Regex {
        val optionRegex = (List<String>(optionAmount) { opc ->
            "${opc+1}${examOptionRegex}"
        }).joinToString(separator = "")
        return examRegex.replace("<!OPTION_REGEX>", optionRegex).toRegex()
    }

    fun save(filesDir: File) {
        val settingFile = File(filesDir, SETTING_PATH)
        val content = "loading init assets : ${initAssetsLoad}\nexam filename regex : ${questionFileNameRegex}\nexam option regex : ${examOptionRegex}\nexam contents regex : ${examRegex}\nbookmark regex : ${bookmarkRegex}\nhistory regex : ${historyRegex}"
        settingFile.writeText(content)
    }

    fun reset(filesDir: File) {
        val settingFile = File(filesDir, SETTING_PATH)
        settingFile.delete()
    }
}