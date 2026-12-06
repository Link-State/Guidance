package com.example.guidance.ui.screen.exam

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.example.guidance.ui.components.QuestionView
import com.example.guidance.model.CommentMode
import com.example.guidance.model.LastPageMode
import com.example.guidance.model.OptionMode
import com.example.guidance.ui.components.QuestViewGenerator
import com.example.guidance.ui.theme.GuidanceTheme

class ExamScreen : ComponentActivity() {
    private var examName: String = ""
    private var examInstance: QuestViewGenerator? = null
    private var resultViewer: QuestionView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        this.examName = intent.getStringExtra("examName") ?: ""
        if (this.examName.isEmpty()) {
            finish()
        }

        // 문제 인스턴스 생성
        this.examInstance = QuestViewGenerator(filesDir, this.examName)
        if (!this.examInstance!!.fetchUndoneFile()) {
            this.examInstance!!.new()
        }

        val courseNames = mutableMapOf<Int, String>()
        for (i in this.examInstance!!.meta.courseNames.indices) {
            courseNames[i+1] = this.examInstance!!.meta.courseNames[i]
        }

        var lastPage = 0
        for (i in this.examInstance!!.getQuestions().indices) {
            if ((this.examInstance!!.getQuestions()[i].options?.getSelected() ?: 0) <= 0) {
                lastPage = i
                break
            }
        }

        // 뷰 생성
        this.resultViewer = QuestionView(this, this.examName, this.examInstance!!.getQuestions(), courseNames, lastPage, CommentMode.UNNECESSARY, LastPageMode.NOT_CHECKED, OptionMode.EXAM)

        enableEdgeToEdge()
        setContent {
            GuidanceTheme() {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    this.resultViewer?.QuestionLoading(Modifier.padding(innerPadding))
                }
            }
        }
    }
}
