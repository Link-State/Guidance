package com.example.guidance.ui.screen.result

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.example.guidance.Config
import com.example.guidance.ui.components.QuestionView
import com.example.guidance.model.CommentMode
import com.example.guidance.ui.components.QuestViewGenerator
import com.example.guidance.model.History
import com.example.guidance.model.LastPageMode
import com.example.guidance.model.OptionMode
import com.example.guidance.model.ScoreLibrary
import com.example.guidance.ui.theme.GuidanceTheme
import java.io.File
import java.time.LocalDateTime

class ResultScreen : ComponentActivity() {
    private var examName: String = ""
    private var fileName: String = ""
    private var isScoring: Boolean = false
    private var examInstance: QuestViewGenerator? = null
    private var resultViewer: QuestionView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        this.examName = intent.getStringExtra("examName") ?: ""
        this.fileName = intent.getStringExtra("fileName") ?: ""
        this.isScoring = intent.getBooleanExtra("isScoring", false)
        if (this.examName.isEmpty() || this.fileName.isEmpty()) {
            finish()
        }

        val completedFile = File(filesDir, "${Config.USR_PATH}/${this.fileName}")
        // 문제 인스턴스 생성
        this.examInstance = QuestViewGenerator(filesDir, this.examName)
        if (!this.examInstance!!.fetchCompletedFile(completedFile)) {
            finish()
        }

        // 점수 반영
        if (this.isScoring) {
            this.isScoring = false
            recordScore()
        }

        val courseNames = mutableMapOf<Int, String>()
        for (i in this.examInstance!!.meta.courseNames.indices) {
            courseNames[i+1] = this.examInstance!!.meta.courseNames[i]
        }

        // 뷰 생성
        this.resultViewer = QuestionView(this, this.examName, this.examInstance!!.getQuestions(), courseNames, 0, CommentMode.ALWAYS, LastPageMode.RESULT, OptionMode.RESULT)

        setResult(Activity.RESULT_OK)
        enableEdgeToEdge()
        setContent {
            GuidanceTheme() {
                Scaffold() { innerPadding ->
                    resultViewer?.QuestionLoading(Modifier.padding(innerPadding))
                }
            }
        }
    }

    fun recordScore() {
        this.examInstance?.let { examInstance ->
            val incorrectLibrary: ScoreLibrary = ScoreLibrary(this.filesDir, this.examName)
            val history = incorrectLibrary.history
            val questions = examInstance.getQuestions()
            questions.forEach { question ->
                if (!question.isCorrect()) {
                    if (!history.contains(question.fileName)) {
                        history[question.fileName] = History(question.fileName, LocalDateTime.now(), 0, 0)
                    }
                    history[question.fileName]!!.recentWrong = LocalDateTime.now()
                    history[question.fileName]!!.accWrongCount++
                    history[question.fileName]!!.comboWrongCount++
                } else {
                    if (history.contains(question.fileName)) {
                        history[question.fileName]!!.comboWrongCount = 0
                    }
                }
            }
            incorrectLibrary.saveHistories()
        }
    }
}