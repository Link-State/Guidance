package com.example.guidance.ui.components

import android.app.Activity
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.guidance.BookMark
import com.example.guidance.Config
import com.example.guidance.model.CommentMode
import com.example.guidance.model.LastPageMode
import com.example.guidance.model.OptionMode
import com.example.guidance.model.Question
import com.example.guidance.model.ScoreLibrary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.io.File
import java.util.SortedMap
import kotlin.collections.set
import kotlin.math.pow

class QuestionView(
    private val activity: Activity,
    private val examName: String,
    private val questions: Array<Question>,
    private val courseNames: MutableMap<Int, String> = mutableMapOf(),
    private val openPage: Int = 0,
    private val COMMENTMODE: CommentMode = CommentMode.UNNECESSARY,
    private val LASTPAGEMODE: LastPageMode = LastPageMode.NOT_CHECKED,
    private val OPTIONMODE: OptionMode = OptionMode.EXAM
    ) {
    private val incorrectLibrary: ScoreLibrary = ScoreLibrary(this.activity.filesDir, this.examName)
    private val bookmark: BookMark = BookMark(this.activity.filesDir, this.examName)
    private var hasUndonePaper = false
    private var isEditMode: Boolean by mutableStateOf(false)

    @Composable
    fun QuestionLoading(modifier: Modifier) {
        val pagerState = rememberPagerState(pageCount = {this.questions.size + 1})
        val coroutineScope = rememberCoroutineScope()

        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth(), beyondViewportPageCount = 0) { questNo ->
            Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                if (questNo < this@QuestionView.questions.size) {
                    var quest: Question? by remember { mutableStateOf(this@QuestionView.questions[questNo]) }
                    Text(this@QuestionView.examName)

                    Column(modifier = Modifier.fillMaxWidth().padding(all = 6.dp)) {
                        // 머릿글
                        this@QuestionView.HeaderParts(questNo, quest, this@QuestionView.incorrectLibrary, this@QuestionView.bookmark)

                        // 본문
                        this@QuestionView.BodyParts(questNo, quest)

                        // 바닥글
                        this@QuestionView.FooterParts(this@QuestionView.questions.size, coroutineScope, pagerState)
                    }
                } else {
                    // 마지막 페이지
                    if (this@QuestionView.LASTPAGEMODE == LastPageMode.NOT_CHECKED) {
                        this@QuestionView.RemainPage(modifier, pagerState, coroutineScope, questNo)
                    }
                    else if (this@QuestionView.LASTPAGEMODE == LastPageMode.RESULT) {
                        this@QuestionView.ResultPage(modifier)
                    }
                    return@HorizontalPager
                }
            }

            if (!this@QuestionView.isEditMode) {
                saveChanged()
            }
        }

        LaunchedEffect(Unit) {
            if (openPage > 0) {
                pagerState.scrollToPage(openPage)
            }
        }
    }

    // 머릿글
    @Composable
    private fun HeaderParts(questNo: Int, quest: Question?, scoreLibrary: ScoreLibrary, bookmark: BookMark) {
        // 헤더
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(modifier = Modifier.weight(2f), horizontalArrangement = Arrangement.Start, verticalAlignment = Alignment.CenterVertically) {
                Text(text = "${questNo+1}.", modifier = Modifier.alignByBaseline())
            }
            Column(modifier = Modifier.weight(4f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                    Text(text = quest?.examDate ?: "None", modifier = Modifier.alignByBaseline(), fontSize = 10.sp, color = Color.DarkGray)
                    Text(text = "${quest?.examNum ?: "None"}번", modifier = Modifier.alignByBaseline(), fontSize = 10.sp, color = Color.DarkGray)
                }
                quest?.let { quest ->
                    if (scoreLibrary.hasQuestion(quest)) {
                        val history = scoreLibrary.getHistory(quest)!!
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "누적 ${history.accWrongCount}회 오답!", modifier = Modifier.alignByBaseline(), fontSize = 10.sp, color = Color.DarkGray)
                            val comboWrong = history.comboWrongCount
                            if (comboWrong > 1) {
                                Text(text = "연속 ${comboWrong}회 오답!", modifier = Modifier.alignByBaseline(), fontSize = 10.sp, color = Color.hsv(360f, 0.6f, 0.62f))
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.weight(4f), horizontalArrangement = Arrangement.spacedBy(15.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                // 북마크
                var hasBookmark by rememberSaveable(questNo) { mutableStateOf(quest != null && bookmark.hasQuestion(quest)) }
                Button(
                    onClick = {
                        if (quest != null) {
                            if (bookmark.hasQuestion(quest)) {
                                bookmark.removeQuestion(quest)
                            } else {
                                bookmark.addQuestion(quest)
                            }
                            hasBookmark = bookmark.hasQuestion(quest)
                        }
                    },
                    colors =  ButtonDefaults.buttonColors(containerColor = if (hasBookmark) {Color.hsv(54f, 0.48f, 0.86f)} else {Color.Unspecified}),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.width(50.dp).aspectRatio(1.1618f),
                    shape = RoundedCornerShape(5.dp)
                ) {
                    Text(text = "북마크", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = if (hasBookmark) {Color.Black} else {Color.White})
                }
                // 문제 수정
                Button(
                    onClick = {
                        this@QuestionView.isEditMode = !this@QuestionView.isEditMode
                    },
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.width(50.dp).aspectRatio(1.1618f),
                    shape = RoundedCornerShape(5.dp)
                ) {
                    Text(text = if (this@QuestionView.isEditMode) {"완료"} else {"수정"}, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
            }
        }
    }

    // 본문
    @Composable
    private fun BodyParts(questNo: Int, quest: Question?) {
        // 지문
        var statementContent by rememberSaveable(questNo) { mutableStateOf(quest?.statement ?: "None") }
        Row(modifier = Modifier.fillMaxWidth().padding(all = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (this@QuestionView.isEditMode) {
                val originStatement = quest?.statement ?: "None"
                TextField(
                    value = statementContent,
                    onValueChange = { input ->
                        statementContent = input
                        quest?.let { quest ->
                            quest.changeState["STATEMENT"] = !originStatement.contentEquals(statementContent)
                            quest.statement = statementContent
                        }
                    }
                )
            } else {
                Text(text = statementContent)
            }
        }

        // 이미지
        quest?.bitmapPicture?.let { bitmap ->
            Image(bitmap = bitmap, contentDescription = "문제사진", modifier = Modifier.fillMaxWidth().wrapContentHeight().padding(bottom = 10.dp), contentScale = ContentScale.FillWidth)
        }

        // 이미지설명
        quest?.let { quest ->
            if (quest.altPicture.trim().isNotEmpty()) {
                var altPictureContent by rememberSaveable(questNo) { mutableStateOf(quest.altPicture) }
                val originAltPicture = if (this@QuestionView.isEditMode) {quest.altPicture} else {""}
                TextField(
                    value = altPictureContent,
                    modifier = Modifier.fillMaxWidth().padding(all = 12.dp),
                    readOnly = !this@QuestionView.isEditMode,
                    onValueChange = { input ->
                        altPictureContent = input
                        quest.changeState["ALT_PICTURE"] = !originAltPicture.contentEquals(altPictureContent)
                        quest.altPicture = altPictureContent
                    },
                    textStyle = TextStyle(fontSize = 12.sp, lineHeight = 12.sp),
                    shape = RoundedCornerShape(10.dp)
                )
            }
        }

        // 옵션
        quest?.options?.let {
            this@QuestionView.OptionParts(questNo, quest)
        }

        HorizontalDivider(modifier = Modifier.padding(horizontal = 32.dp, vertical = 32.dp), thickness = 1.dp)

        // 해설
        quest?.let {
            this@QuestionView.CommentParts(questNo, quest)
        }
    }

    // 바닥글
    @Composable
    private fun FooterParts(questAmount: Int, coroutineScope: CoroutineScope, pagerState: PagerState) {
        var pageInput by remember { mutableStateOf("") }

        // 검색
        Row(
            modifier = Modifier.fillMaxWidth().padding(all = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(modifier = Modifier.weight(2f))
            Row(modifier = Modifier.weight(11f), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                TextField(
                    value = pageInput,
                    onValueChange = { input ->
                        pageInput = input.filter { it.isDigit() }
                    },
                    textStyle = TextStyle(fontSize = 12.sp, lineHeight = 12.sp),
                    placeholder = { Text(text = "페이지 입력", lineHeight = 12.sp, fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.height(48.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Go
                    ),
                    shape = RoundedCornerShape(10.dp)
                )

                Button(
                    onClick = {
                        var pageNum = pageInput.toIntOrNull()
                        if (pageNum != null) {
                            if (pageNum < 0) {
                                pageNum = 0
                            }
                            if (pageNum > questAmount+1) {
                                pageNum = questAmount+1
                            }
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pageNum-1)
                            }
                        }
                    },
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.height(48.dp).aspectRatio(1f),
                    shape = RoundedCornerShape(5.dp)
                ) {
                    Text(text = "이동")
                }
            }
            Spacer(modifier = Modifier.weight(2f))
        }
    }

    // 옵션
    @Composable
    private fun OptionParts(questNo: Int, quest: Question) {
        var count by rememberSaveable(questNo) { mutableIntStateOf(0) }

        quest.options!!.optionMapping.keys.sorted().forEach { optNum ->
            var checked by rememberSaveable(questNo) { mutableIntStateOf(quest.options.getSelected()) }
            var btnClickFx = {}
            var numBtn = ButtonDefaults.buttonColors(containerColor = Color.Unspecified)
            var txtDecor = TextDecoration.None
            var fontWg = FontWeight.Normal

            // 시험 모드
            if (this.OPTIONMODE == OptionMode.EXAM) {
                btnClickFx = {
                    if (quest.options.isSelected(optNum)) {
                        quest.options.deselect(optNum)
                    } else {
                        quest.options.select(optNum)
                    }
                    checked = quest.options.getSelected()

                    this@QuestionView.savePaper()
                }

                if (checked.and((2.0f).pow(optNum-1).toInt()) > 0) {
                    numBtn = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)
                }
            }
            // 해설지 모드
            else if (this.OPTIONMODE == OptionMode.RESULT) {
                // 정답인 옵션
                if (quest.options.answerMapping.contains(optNum)) {
                    // 선택한 옵션
                    if (quest.options.isSelected(optNum)) {
                        numBtn = ButtonDefaults.buttonColors(containerColor = Color.hsv(110f, 0.41f, 0.49f))
                    }
                    // 선택 안한 옵션
                    else {
                        numBtn = ButtonDefaults.buttonColors(containerColor = Color.hsv(193f, 0.42f, 0.59f))
                    }
                    fontWg = FontWeight.Bold
                }
                // 정답이 아닌 옵션
                else {
                    // 선택한 옵션
                    if (quest.options.isSelected(optNum)) {
                        numBtn = ButtonDefaults.buttonColors(containerColor = Color.hsv(360f, 0.64f, 0.66f))
                        txtDecor = TextDecoration.LineThrough
                    }
                }
            }
            // 누르면 바로 정답표시
            else if (this.OPTIONMODE == OptionMode.IMMEDIATELY) {
                btnClickFx = {
                    if (quest.options.isSelected(optNum)) {
                        quest.options.deselect(optNum)
                        count--
                    } else {
                        quest.options.select(optNum)
                        count++
                    }
                    checked = quest.options.getSelected()
                }

                // 정답 공개
                if (count >= quest.options.answerMapping.size) {
                    // 정답인 옵션
                    if (quest.options.answerMapping.contains(optNum)) {
                        // 선택한 옵션
                        if (quest.options.isSelected(optNum)) {
                            numBtn = ButtonDefaults.buttonColors(containerColor = Color.hsv(110f, 0.41f, 0.49f))
                        }
                        // 선택 안한 옵션
                        else {
                            numBtn = ButtonDefaults.buttonColors(containerColor = Color.hsv(193f, 0.42f, 0.59f))
                        }
                        fontWg = FontWeight.Bold
                    }
                    // 정답이 아닌 옵션
                    else {
                        // 선택한 옵션
                        if (quest.options.isSelected(optNum)) {
                            numBtn = ButtonDefaults.buttonColors(containerColor = Color.hsv(360f, 0.64f, 0.66f))
                            txtDecor = TextDecoration.LineThrough
                        }
                    }
                }
                // 정답 숨김
                else {
                    if (checked.and((2.0f).pow(optNum-1).toInt()) > 0) {
                        numBtn = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth().padding(all = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = { btnClickFx() },
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(35.dp).align(Alignment.Top),
                    shape = RoundedCornerShape(5.dp),
                    colors = numBtn) {
                    Text(text = optNum.toString(), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
                var optionContent by rememberSaveable(questNo) { mutableStateOf(quest.options.optionMapping[optNum]!!.content ) }
                Row(modifier = Modifier.weight(1f).padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (this@QuestionView.isEditMode) {
                        val originOption = quest.options.optionMapping[optNum]!!.content
                        TextField(value = optionContent,
                            onValueChange = { input ->
                                optionContent = input
                                quest.changeState["OPTION_${optNum}"] = !originOption.contentEquals(optionContent)
                                quest.options.optionMapping[optNum]!!.content = optionContent
                            }
                        )
                    } else {
                        Text(
                            text = optionContent,
                            textDecoration = txtDecor,
                            fontWeight = fontWg)
                    }
                }
            }
        }
    }

    // 마지막 페이지 (남은 문제 수)
    @Composable
    private fun RemainPage(modifier: Modifier, pagerState: PagerState, coroutineScope: CoroutineScope, questNo: Int) {
        var isEnabled by rememberSaveable(questNo) { mutableStateOf(true) }
        val remainQuest: MutableList<Question> = mutableListOf()
        this@QuestionView.questions.forEach { qst ->
            qst.let { quest ->
                if ((quest.options?.getSelected() ?: 1) <= 0) {
                    remainQuest.add(quest)
                }
            }
        }

        Column(modifier = modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(text = "남은 문제 수 : ${remainQuest.size}개")
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
                maxItemsInEachRow = 5
            ) {
                if (remainQuest.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 32.dp, vertical = 32.dp), thickness = 1.dp)
                }
                remainQuest.forEach { quest ->
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(quest.questNo)
                            }
                        },
                        modifier = Modifier.size(40.dp).padding(5.dp),
                        contentPadding = PaddingValues(all = 0.dp),
                        shape = RoundedCornerShape(5.dp)
                    ) {
                        Text(text = "${quest.questNo+1}")
                    }
                }
            }
            Button(
                modifier = modifier,
                onClick = {
                    isEnabled = false
                    if (this@QuestionView.OPTIONMODE == OptionMode.EXAM) {
                        val result = examFinish()
                        isEnabled = true
                        if (result) {
                            this@QuestionView.activity.finish()
                        }
                    } else {
                        this@QuestionView.activity.finish()
                    }
                },
                shape = RoundedCornerShape(7.dp),
                enabled = isEnabled
            ) {
                Text(text = "완료")
            }
        }
    }

    // 마지막 페이지 (해설 마지막)
    @Composable
    private fun ResultPage(modifier: Modifier) {
        // 먼저 계산 후 출력
        val correctQuestionsPerCourse: SortedMap<Int, Int> = sortedMapOf()
        val totalQuestionsPerCourse: SortedMap<Int, Int> = sortedMapOf()
        this@QuestionView.questions.forEach { quest ->
            if (!totalQuestionsPerCourse.contains(quest.courseOrder)) {
                totalQuestionsPerCourse[quest.courseOrder] = 0
            }
            if (!correctQuestionsPerCourse.contains(quest.courseOrder)) {
                correctQuestionsPerCourse[quest.courseOrder] = 0
            }

            totalQuestionsPerCourse[quest.courseOrder] = totalQuestionsPerCourse[quest.courseOrder]!! + 1
            if (quest.isCorrect()) {
                correctQuestionsPerCourse[quest.courseOrder] = correctQuestionsPerCourse[quest.courseOrder]!! + 1
            }
        }

        Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Top) {
            Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Top) {
                totalQuestionsPerCourse.keys.forEach { courseOrder ->
                    Text(modifier = modifier, text = "${ this@QuestionView.courseNames[courseOrder] ?: "일반${(courseOrder+64).toChar()}" } : ${((correctQuestionsPerCourse[courseOrder]!!.toFloat() / totalQuestionsPerCourse[courseOrder]!!.toFloat())*100f).toInt()}점 (${correctQuestionsPerCourse[courseOrder]}개)")
                }
                Text(modifier = modifier, text = "총 합 : ${((correctQuestionsPerCourse.values.sum().toFloat() / totalQuestionsPerCourse.values.sum().toFloat())*100f).toInt()}점")
            }
            Button(
                modifier = modifier,
                onClick = {
                    this@QuestionView.activity.finish()
                },
                shape = RoundedCornerShape(5.dp)
            ) {
                Text(text = "나가기")
            }
        }
    }

    // 해설
    @Composable
    private fun CommentParts(questNo: Int, quest: Question) {
        // 해설
        if (this@QuestionView.COMMENTMODE != CommentMode.UNNECESSARY) {
            var commentContent by rememberSaveable(questNo) { mutableStateOf(quest.comment) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.Top
            ) {
                Spacer(modifier = Modifier.weight(1f))
                val originComment = if (this@QuestionView.isEditMode) {quest.comment} else {""}
                TextField(
                    value = commentContent,
                    readOnly = !this@QuestionView.isEditMode,
                    onValueChange = { input ->
                        commentContent = input
                        quest.changeState["COMMENT"] = !originComment.contentEquals(commentContent)
                        quest.comment = commentContent
                    },
                    placeholder = { Text(text = "해설없음") },
                    modifier = Modifier.weight(13f)
                )
                Spacer(modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.padding(all = 12.dp))
        }
    }

    fun saveChanged() {
        this.questions.forEach { quest ->
            quest.options?.let {
                if (quest.changeState.containsValue(true)) {
                    val sortedOption = quest.options.optionMapping.values.sortedBy { it.originNo }
                    var optionContents = ""
                    sortedOption.forEach { optionData ->
                        optionContents += "${optionData.originNo}번 : ${optionData.content.trim()}\n"
                    }
                    optionContents = optionContents.trim()

                    var picture = quest.pictureUniqueTag
                    if (!picture.contains("<!PICTURE@image[0-9]{1,3}>".toRegex())) {
                        picture = quest.altPicture.trim().replace("\n", "<#nbsp;>")
                    }
                    val newContent = "시험명 : ${this.examName}\n기출연도 : ${quest.examDate}\n과목 : ${quest.courseOrder}\n문제번호 : ${quest.examNum}\n문제지문 : ${quest.statement.trim()}\n사진 : ${picture}\n${optionContents}\n정답 : ${quest.options.answerOptionIdx}\n해설 : ${quest.comment.trim().replace("\n", "<#nbsp;>")}"
                    val newAssets = File(this.activity.filesDir, "${Config.EXAM_PATH}/${this.examName}/${quest.fileName}")
                    newAssets.writeText(newContent)
                }

                quest.changeState.keys.forEach { key ->
                    quest.changeState[key] = false
                }
            }
        }
    }


    fun savePaper() {
        var contents = ""
        this.questions.forEach { quest ->
            if (quest.options != null) {
                contents += "${quest.fileName} [${quest.options.getMappingArray().joinToString(",")}] ${quest.options.getSelected()}\n"
            }
        }
        contents = contents.trim()

        val undonePaperFile = File(this.activity.filesDir, Config.getUndoneFilePath(this.examName))
        undonePaperFile.writeText(contents)
        if (!this.hasUndonePaper) {
            this.hasUndonePaper = true
            val resultIntent = Intent().apply {
                putExtra("create_undone_paper", true)
            }
            this.activity.setResult(Activity.RESULT_OK, resultIntent)
        }
    }

    fun examFinish(): Boolean {
        // 저장
        savePaper()

        // 파일 순서번호 찾기
        var idx = 1
        val finishedTime = System.currentTimeMillis()
        while (idx < Int.MAX_VALUE) {
            if (!File(this.activity.filesDir, "${Config.USR_PATH}/${finishedTime}_${this.examName}_${idx}.txt").exists()) {
                break
            }
            idx++
        }

        // 파일명 변경
        val oldFile = File(this.activity.filesDir, Config.getUndoneFilePath(this.examName))
        val newFile = File(this.activity.filesDir, "${Config.USR_PATH}/${finishedTime}_${this.examName}_${idx}.txt")
        if (oldFile.exists()) {
            oldFile.renameTo(newFile)

            val resultIntent = Intent().apply {
                putExtra("exam_complete", "${finishedTime}_${this@QuestionView.examName}_${idx}.txt")
            }
            this.activity.setResult(Activity.RESULT_OK, resultIntent)
            return true
        }

        return false
    }
}