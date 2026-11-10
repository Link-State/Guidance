package com.example.guidance.ui.screen.bookmark

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.example.guidance.BookMark
import com.example.guidance.controller.QuestionView
import com.example.guidance.model.CommentMode
import com.example.guidance.model.LastPageMode
import com.example.guidance.model.OptionMode
import com.example.guidance.model.QuestViewGenerator
import com.example.guidance.ui.theme.GuidanceTheme
import java.io.File

class BookMarkScreen: ComponentActivity() {
    private var examName: String = ""
    private var examInstance: QuestViewGenerator? = null
    private var bookmarkViewer: QuestionView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        this.examName = intent.getStringExtra("examName") ?: ""
        if (this.examName.isEmpty()) {
            finish()
        }

        // 북마크 불러오기
        this.examInstance = QuestViewGenerator(filesDir, this.examName)
        if (!(this.examInstance?.fetchBookMark() ?: false)) {
            finish()
        }

        val courseNames = mutableMapOf<Int, String>()
        for (i in this.examInstance!!.meta.courseNames.indices) {
            courseNames[i+1] = this.examInstance!!.meta.courseNames[i]
        }

        // 뷰 생성
        this.bookmarkViewer = QuestionView(this, this.examName, this.examInstance!!.getQuestions(), courseNames, CommentMode.ALWAYS, LastPageMode.NOT_CHECKED, OptionMode.IMMEDIATELY)

        enableEdgeToEdge()
        setContent {
            GuidanceTheme() {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    this.bookmarkViewer?.QuestionLoading(Modifier.padding(innerPadding))
                }
            }
        }
    }
}