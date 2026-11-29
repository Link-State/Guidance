package com.example.guidance.ui.screen.setting

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.util.Log
import android.widget.Button
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowColumn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import androidx.core.net.toUri
import com.example.guidance.Config
import com.example.guidance.model.FolderPickerContract
import com.example.guidance.model.PathParameter
import com.example.guidance.model.Result
import com.example.guidance.ui.theme.GuidanceTheme
import kotlin.system.exitProcess

class SettingScreen : ComponentActivity() {
    private var initAssetsLoad by mutableStateOf(true)
    private val examList = mutableStateListOf<String>()
    private val usrFileList = mutableStateListOf<String>()
    private val metaFileList = mutableStateMapOf<String, Boolean>()
    private var savingAssets by mutableStateOf(false)

    private var selectedAssetExam by mutableStateOf("")
    private var selectedUsrExam by mutableStateOf("")

    private var hasAlert by mutableStateOf(false)
    private var alertMsg by mutableStateOf("")
    private var dismissBtnMsg by mutableStateOf("")
    private var confirmBtnMsg by mutableStateOf("")
    private var confirmTxtCor by mutableStateOf(Color.Unspecified)
    private var confirmEvent by mutableStateOf({})


    private val editorActivityLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            //
        }
    }
    private val exportAssetPicker = registerForActivityResult(FolderPickerContract()) { dest ->
        if (dest.uri != null) {
            val sourceDirs = dest.dirNames

            contentResolver.takePersistableUriPermission(
                dest.uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )

            lifecycleScope.launch {
                withContext(Dispatchers.IO) {
                    sourceDirs?.forEach { dir ->
                        exportAsset(dest.uri, dir)
                    }
                }
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@SettingScreen, "저장 완료", Toast.LENGTH_SHORT).show()
                    savingAssets = false
                }
            }
        } else {
            savingAssets = false
        }
    }
    private val importAssetPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )

            lifecycleScope.launch {
                var result: Result
                withContext(Dispatchers.IO) {

                    result = importAsset(uri)
                }
                withContext(Dispatchers.Main) {
                    updateBtnState()
                    Toast.makeText(this@SettingScreen, result.message, Toast.LENGTH_SHORT).show()
                    savingAssets = false
                }
            }
        } else {
            savingAssets = false
        }
    }
    private val exportAllDataPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )

            lifecycleScope.launch {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@SettingScreen, "이 작업은 오래걸립니다.", Toast.LENGTH_LONG).show()
                }
                withContext(Dispatchers.IO) {
                    exportAllData(uri)
                }
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@SettingScreen, "저장 완료", Toast.LENGTH_SHORT).show()
                    savingAssets = false
                }
            }
        } else {
            savingAssets = false
        }
    }

    private val importAllDataPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )

            lifecycleScope.launch {
                var resultCode: Int
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@SettingScreen, "이 작업은 오래걸립니다.", Toast.LENGTH_LONG).show()
                }
                withContext(Dispatchers.IO) {
                    resultCode = importAllData(uri)
                }
                withContext(Dispatchers.Main) {
                    when (resultCode) {
                        0 -> {
                            updateBtnState()
                            Toast.makeText(this@SettingScreen, "덮어쓰기 완료", Toast.LENGTH_LONG).show()
                        }
                        1 -> {
                            Toast.makeText(this@SettingScreen, "실패 : 롤리팝 미만 버전 사용", Toast.LENGTH_LONG).show()
                        }
                        2 -> {
                            Toast.makeText(this@SettingScreen, "실패 : 불러올 폴더에 /${Config.ASSET_PATH} 폴더 없음", Toast.LENGTH_LONG).show()
                        }
                        3 -> {
                            Toast.makeText(this@SettingScreen, "실패 : 불러올 폴더에 /${Config.EXAM_PATH} 폴더 없음", Toast.LENGTH_LONG)
                                .show()
                        }
                        4 -> {
                            Toast.makeText(this@SettingScreen, "실패 : 불러올 폴더에 /${Config.IMAGE_PATH} 폴더 없음", Toast.LENGTH_LONG)
                                .show()
                        }
                        5 -> {
                            Toast.makeText(this@SettingScreen, "실패 : 불러올 폴더에 /${Config.META_PATH} 폴더 없음", Toast.LENGTH_LONG)
                                .show()
                        }
                        6 -> {
                            Toast.makeText(this@SettingScreen, "실패 : 불러올 폴더에 /${Config.USR_PATH} 폴더 없음", Toast.LENGTH_LONG).show()
                        }
                        7 -> {
                            Toast.makeText(this@SettingScreen, "실패 : 불러올 폴더에 ${Config.SETTING_PATH} 파일 없음", Toast.LENGTH_LONG)
                                .show()
                        }
                        8 -> {
                            updateBtnState()
                            Toast.makeText(this@SettingScreen, "${Config.ASSET_PATH}, ${Config.USR_PATH} 덮어쓰기 완료, ${Config.SETTING_PATH} 불러오기 실패", Toast.LENGTH_LONG).show()
                        }
                    }
                    savingAssets = false
                }
            }
        } else {
            savingAssets = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        updateBtnState()
        setResult(Activity.RESULT_OK)

        setContent {
            GuidanceTheme() {
                Scaffold() { innerPadding ->
                    SettingLoading(Modifier.padding(innerPadding))
                }
            }
        }
    }

    @Composable
    fun SettingLoading(modifier: Modifier) {
        Column(
            modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            // assets 설정
            HorizontalDivider(modifier = Modifier.padding(top = 16.dp, bottom = 12.dp, start = 32.dp, end = 32.dp), thickness = 2.dp)
            Text(text = "assets", fontWeight = FontWeight.Bold, fontSize = 24.sp)
            HorizontalDivider(modifier = Modifier.padding(top = 12.dp, bottom = 12.dp, start = 32.dp, end = 32.dp), thickness = 2.dp)
            FlowColumn(
                modifier = Modifier.fillMaxWidth().padding(5.dp),
                horizontalArrangement = Arrangement.Center,
                verticalArrangement = Arrangement.Center,
                maxItemsInEachColumn = 10
            ) {
                // 전체 assets
                Text(text = "일반 ${Config.ASSET_PATH} 관리", modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(5.dp).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "초기 ${Config.ASSET_PATH} 로드")
                        Switch(
                            checked = initAssetsLoad,
                            onCheckedChange = {
                                initAssetsLoad = it
                                Config.initAssetsLoad = initAssetsLoad
                                Config.save(this@SettingScreen.filesDir)
                            }
                        )
                    }

                    // assets 저장
                    Button(
                        modifier = Modifier.height(40.dp),
                        enabled = !savingAssets,
                        onClick = {
                            savingAssets = true
                            exportAssetPicker.launch(
                                PathParameter(
                                    "content://com.android.externalstorage.documents/tree/primary%3ADownload".toUri(),
                                    listOf(Config.EXAM_PATH, Config.IMAGE_PATH)
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.hsv(111f, 0.57f, 0.36f)),
                        shape = RoundedCornerShape(5.dp)
                    ) {
                        Text(text = "${Config.ASSET_PATH} 내보내기")
                    }

                    // assets 추가
                    Button(
                        modifier = Modifier.height(40.dp),
                        enabled = !savingAssets,
                        onClick = {
                            savingAssets = true
                            alertMsg = "불러올 assets 폴더 구조 형식\n\n선택한 루트 폴더\n\t├ exam\n\t│\t├ A시험\n\t│\t│\t├ YYYY-MM-DD#N.txt\n\t│\t│\t├ YYYY-MM-DD#N+1.txt\n\t│\t│\t└ ...\n\t│\t├ B시험\n\t│\t└ ...\n\t├ image\n\t│\t└ A시험\n\t│\t\t├ YYYYMMDD\n\t│\t\t│\t├ imageN.png\n\t│\t\t│\t├ imageN+1.png\n\t│\t\t│\t└ ...\n\t│\t\t├ YYYYMMDD\n\t│\t\t│\t└ ...\n\t│\t\t└ ...\n\t└ meta\n\t\t├ A시험.txt\n\t\t├ B시험.txt\n\t\t└ ...\n\nexam 폴더 : 필수\nimage 폴더 : 시험 문제에 이미지가 있는 경우 필수\nmeta 폴더 : 새로 추가되는 시험의 경우 필수"
                            dismissBtnMsg = "취소"
                            confirmBtnMsg = "폴더 선택"
                            confirmEvent = {
                                if (Environment.isExternalStorageManager()) {
                                    savingAssets = true
                                    importAssetPicker.launch(null)
                                } else {
                                    val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, "package:$packageName".toUri())
                                    startActivity(intent)
                                }
                            }
                            confirmTxtCor = Color.Unspecified
                            hasAlert = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.hsv(129f, 0.57f, 0.36f)),
                        shape = RoundedCornerShape(5.dp)
                    ) {
                        Text(text = "${Config.ASSET_PATH} 불러오기")
                    }

                    // assets 초기화
                    Button(
                        modifier = Modifier.height(40.dp),
                        enabled = !savingAssets,
                        onClick = {
                            savingAssets = true
                            alertMsg = "모든 ${Config.ASSET_PATH}을 삭제하고 초기 상태로 복구할까요? 이 작업은 앱의 재시작이 필요합니다."
                            dismissBtnMsg = "취소"
                            confirmBtnMsg = "초기화"
                            confirmEvent = { resetAssets() }
                            confirmTxtCor = Color.hsv(0f, 0.84f, 0.73f)
                            hasAlert = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.hsv(0f, 0.84f, 0.73f)),
                        shape = RoundedCornerShape(5.dp)
                    ) {
                        Text(text = "${Config.ASSET_PATH} 초기화")
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 96.dp, vertical = 16.dp), thickness = 1.dp)

                // 개별 assets
                Text(text = "개별 ${Config.ASSET_PATH} 관리", modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(5.dp).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        examList.forEach { examName ->
                            Button(
                                modifier = Modifier.height(40.dp),
                                onClick = {
                                    selectedAssetExam = examName
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = if (examName.contentEquals(selectedAssetExam)) {Color.Unspecified} else {Color.Gray}),
                                shape = RoundedCornerShape(5.dp)
                            ) {
                                Text(text = examName)
                            }
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxSize().padding(5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
                    ) {
                        if (selectedAssetExam.isNotEmpty()) {
                            Button(
                                modifier = Modifier.height(30.dp),
                                enabled = !savingAssets,
                                onClick = {
                                    savingAssets = true
                                    exportAssetPicker.launch(PathParameter("content://com.android.externalstorage.documents/tree/primary%3ADownload".toUri(), listOf("${Config.EXAM_PATH}/${selectedAssetExam}", "${Config.IMAGE_PATH}/${selectedAssetExam}")))
                                },
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.hsv(145f, 0.57f, 0.36f)),
                                shape = RoundedCornerShape(7.dp)
                            ) {
                                Text(text = "$selectedAssetExam 저장")
                            }

                            Button(
                                modifier = Modifier.height(30.dp),
                                enabled = !savingAssets,
                                onClick = {
                                    alertMsg = "$selectedAssetExam 관련 ${Config.ASSET_PATH}을 삭제할까요?"
                                    dismissBtnMsg = "취소"
                                    confirmBtnMsg = "삭제"
                                    confirmEvent = {
                                        deleteAsset(selectedAssetExam)
                                    }
                                    confirmTxtCor = Color.hsv(0f, 0.84f, 0.73f)
                                    hasAlert = true
                                },
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.hsv(0f, 0.84f, 0.73f)),
                                shape = RoundedCornerShape(7.dp)
                            ) {
                                Text(text = "$selectedAssetExam 삭제")
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 96.dp, vertical = 16.dp), thickness = 1.dp)

                // meta 수정
                Text(text = "${File(Config.META_PATH).name} 설정", modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                Column(
                    modifier = Modifier.fillMaxWidth().padding(5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                ) {
                    val existFile = Color.hsv(160f, 0.57f, 0.36f)
                    val notExistFile = Color.hsv(25f, 0.78f, 0.69f)
                    metaFileList.keys.forEach { key ->
                        Button(
                            modifier = Modifier.height(40.dp),
                            onClick = {
                                openEditor("${Config.META_PATH}/${key}.txt", if (!metaFileList[key]!!) {"문제 수 : 15\n과목 : 일반A;일반B;일반C\n과목 당 문제 수 : 3;5;7\n선지 수 : 4"} else {""})
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = if (metaFileList[key]!!) {existFile} else {notExistFile}),
                            shape = RoundedCornerShape(5.dp)
                        ) {
                            Text(text = key)
                        }
                    }
                }
            }

            // usr 설정
            HorizontalDivider(modifier = Modifier.padding(top = 64.dp, bottom = 12.dp, start = 32.dp, end = 32.dp), thickness = 2.dp)
            Text(text = "${Config.USR_PATH}", fontWeight = FontWeight.Bold, fontSize = 24.sp)
            HorizontalDivider(modifier = Modifier.padding(top = 12.dp, bottom = 12.dp, start = 32.dp, end = 32.dp), thickness = 2.dp)
            FlowColumn(
                modifier = Modifier.fillMaxWidth().padding(5.dp),
                horizontalArrangement = Arrangement.Center,
                verticalArrangement = Arrangement.Center,
                maxItemsInEachColumn = 10
            ) {
                // usr
                Text(text = "  시험별 ${Config.USR_PATH} 설정", modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                Column(
                    modifier = Modifier.fillMaxWidth().padding(5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(5.dp).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        examList.forEach { examName ->
                            Button(
                                modifier = Modifier.height(40.dp),
                                onClick = {
                                    selectedUsrExam = examName
                                    getUsrFileList(examName)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = if (examName.contentEquals(selectedUsrExam)) {Color.Unspecified} else {Color.Gray}),
                                shape = RoundedCornerShape(5.dp)
                            ) {
                                Text(text = examName)
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxSize().padding(5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
                    ) {
                        usrFileList.forEach { fileName ->
                            Button(
                                modifier = Modifier.height(30.dp),
                                onClick = {
                                    openEditor("${Config.USR_PATH}/${fileName}")
                                },
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.hsv(173f, 0.57f, 0.36f)),
                                shape = RoundedCornerShape(7.dp)
                            ) {
                                Text(text = fileName)
                            }
                        }
                    }
                }
            }

            // 내부저장소
            HorizontalDivider(modifier = Modifier.padding(top = 64.dp, bottom = 12.dp, start = 32.dp, end = 32.dp), thickness = 2.dp)
            Text(text = "Internal Storage", fontWeight = FontWeight.Bold, fontSize = 24.sp)
            HorizontalDivider(modifier = Modifier.padding(top = 12.dp, bottom = 12.dp, start = 32.dp, end = 32.dp), thickness = 2.dp)
            FlowColumn(
                modifier = Modifier.fillMaxWidth().padding(5.dp),
                horizontalArrangement = Arrangement.Center,
                verticalArrangement = Arrangement.Center,
                maxItemsInEachColumn = 10
            ) {
                // 앱 데이터 관리
                Text(text = "앱 데이터", modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                Column(
                    modifier = Modifier.fillMaxWidth().padding(5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(5.dp).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Button(
                            modifier = Modifier.height(40.dp),
                            enabled = !savingAssets,
                            onClick = {
                                savingAssets = true
                                alertMsg = "모든 파일을 삭제 후, 지정한 데이터로 모두 덮어씌웁니다."
                                dismissBtnMsg = "취소"
                                confirmBtnMsg = "덮어쓰기"
                                confirmEvent = { importAllDataPicker.launch(null) }
                                confirmTxtCor = Color.hsv(0f, 0.84f, 0.73f)
                                hasAlert = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.hsv(155f, 0.57f, 0.36f)),
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            Text(text = "전체 앱데이터 불러오기")
                        }

                        Button(
                            modifier = Modifier.height(40.dp),
                            enabled = !savingAssets,
                            onClick = {
                                savingAssets = true
                                exportAllDataPicker.launch(null)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.hsv(155f, 0.57f, 0.36f)),
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            Text(text = "전체 앱데이터 내보내기")
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 96.dp, vertical = 16.dp), thickness = 1.dp)

                // 정규표현식
                Text(text = "정규표현식", modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                Column(
                    modifier = Modifier.fillMaxWidth().padding(5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                ) {
                    var examFileNameRegex by remember { mutableStateOf(Config.questionFileNameRegex) }
                    Row(
                        modifier = Modifier.fillMaxSize().padding(5.dp).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextField(
                            value = examFileNameRegex,
                            modifier = Modifier.fillMaxWidth().weight(1f).onFocusChanged { focusState ->
                                if (!focusState.isFocused && !Config.questionFileNameRegex.contentEquals(examFileNameRegex)) {
                                    Config.questionFileNameRegex = examFileNameRegex
                                    Config.save(this@SettingScreen.filesDir)
                                }
                            },
                            label = {
                                Text(text = "파일명")
                            },
                            onValueChange = { input ->
                                examFileNameRegex = input
                            },
                            textStyle = TextStyle(fontSize = 14.sp, lineHeight = 14.sp),
                            shape = RoundedCornerShape(10.dp),
                            singleLine = true
                        )
                    }
                    var examOptionRegex by remember { mutableStateOf(Config.examOptionRegex) }
                    Row(
                        modifier = Modifier.fillMaxSize().padding(5.dp).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextField(
                            value = examOptionRegex,
                            modifier = Modifier.fillMaxWidth().weight(1f).onFocusChanged { focusState ->
                                if (!focusState.isFocused && !Config.examOptionRegex.contentEquals(examOptionRegex)) {
                                    Config.examOptionRegex = examOptionRegex
                                    Config.save(this@SettingScreen.filesDir)
                                }
                            },
                            label = {
                                Text(text = "문제 옵션")
                            },
                            onValueChange = { input ->
                                examOptionRegex = input
                            },
                            textStyle = TextStyle(fontSize = 14.sp, lineHeight = 14.sp),
                            shape = RoundedCornerShape(10.dp),
                            prefix = {
                                Text(
                                    text = $$"${for (옵션번호 in (1 ... 옵션갯수))}",
                                    fontSize = 14.sp,
                                    lineHeight = 14.sp
                                )
                            },
                            singleLine = true
                        )
                    }
                    var examRegexPrefix by remember { mutableStateOf(Config.examRegex.split("<!OPTION_REGEX>")[0].replace("<!OPTION_REGEX>", "")) }
                    var examRegexPostfix by remember { mutableStateOf(Config.examRegex.split("<!OPTION_REGEX>")[1]) }
                    Row(
                        modifier = Modifier.fillMaxSize().padding(5.dp).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(0.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextField(
                            value = examRegexPrefix,
                            modifier = Modifier.fillMaxWidth().onFocusChanged { focusState ->
                                if (!focusState.isFocused && !Config.examRegex.split("<!OPTION_REGEX>")[0].replace("<!OPTION_REGEX>", "").contentEquals(examRegexPrefix)) {
                                    Config.examRegex = "${examRegexPrefix.replace("<!OPTION_REGEX>", "")}<!OPTION_REGEX>${examRegexPostfix.replace("<!OPTION_REGEX>", "")}"
                                    Config.save(this@SettingScreen.filesDir)
                                }
                            },
                            label = {
                                Text(text = "문제 내용")
                            },
                            onValueChange = { input ->
                                examRegexPrefix = input
                            },
                            textStyle = TextStyle(fontSize = 14.sp, lineHeight = 14.sp),
                            shape = RoundedCornerShape(10.dp),
                            singleLine = true
                        )
                        TextField(
                            value = examRegexPostfix,
                            modifier = Modifier.fillMaxWidth().onFocusChanged { focusState ->
                                if (!focusState.isFocused && !Config.examRegex.split("<!OPTION_REGEX>")[1].contentEquals(examRegexPostfix)) {
                                    Config.examRegex = "${examRegexPrefix.replace("<!OPTION_REGEX>", "")}<!OPTION_REGEX>${examRegexPostfix.replace("<!OPTION_REGEX>", "")}"
                                    Config.save(this@SettingScreen.filesDir)
                                }
                            },
                            label = {
                                Text(text = " ")
                            },
                            onValueChange = { input ->
                                examRegexPostfix = input
                            },
                            textStyle = TextStyle(fontSize = 14.sp, lineHeight = 14.sp),
                            shape = RoundedCornerShape(10.dp),
                            prefix = {
                                Text(
                                    text = $$"${문제 옵션 정규식}",
                                    fontSize = 14.sp,
                                    lineHeight = 14.sp
                                )
                            },
                            singleLine = true
                        )
                    }
                    var bookmarkRegex by remember { mutableStateOf(Config.bookmarkRegex) }
                    Row(
                        modifier = Modifier.fillMaxSize().padding(5.dp).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextField(
                            value = bookmarkRegex,
                            modifier = Modifier.fillMaxWidth().weight(1f).onFocusChanged { focusState ->
                                if (!focusState.isFocused && !Config.bookmarkRegex.contentEquals(bookmarkRegex)) {
                                    Config.bookmarkRegex = bookmarkRegex
                                    Config.save(this@SettingScreen.filesDir)
                                }
                            },
                            label = {
                                Text(text = "북마크")
                            },
                            onValueChange = { input ->
                                bookmarkRegex = input
                            },
                            textStyle = TextStyle(fontSize = 14.sp, lineHeight = 14.sp),
                            shape = RoundedCornerShape(10.dp),
                            singleLine = true
                        )
                    }
                    var historyRegex by remember { mutableStateOf(Config.historyRegex) }
                    Row(
                        modifier = Modifier.fillMaxSize().padding(5.dp).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextField(
                            value = historyRegex,
                            modifier = Modifier.fillMaxWidth().weight(1f).onFocusChanged { focusState ->
                                if (!focusState.isFocused && !Config.historyRegex.contentEquals(historyRegex)) {
                                    Config.historyRegex = historyRegex
                                    Config.save(this@SettingScreen.filesDir)
                                }
                            },
                            label = {
                                Text(text = "오답 기록표")
                            },
                            onValueChange = { input ->
                                historyRegex = input
                            },
                            textStyle = TextStyle(fontSize = 14.sp, lineHeight = 14.sp),
                            shape = RoundedCornerShape(10.dp),
                            singleLine = true
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxSize().padding(5.dp).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            modifier = Modifier.height(40.dp),
                            enabled = !savingAssets,
                            onClick = {
                                savingAssets = true
                                alertMsg = "모든 설정을 초기상태로 되돌립니다. 이 작업을 완료 후 앱이 재시작 됩니다."
                                dismissBtnMsg = "취소"
                                confirmBtnMsg = "되돌리기"
                                confirmEvent = { resetSetting() }
                                confirmTxtCor = Color.hsv(0f, 0.84f, 0.73f)
                                hasAlert = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.hsv(0f, 0.84f, 0.73f)),
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            Text(text = "설정 초기화")
                        }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(top = 64.dp, bottom = 12.dp, start = 32.dp, end = 32.dp), thickness = 2.dp)
        }

        if (hasAlert) {
            AlertDialog(onDismissRequest = {
                hasAlert = false
                alertMsg = ""
                confirmBtnMsg = ""
                dismissBtnMsg = ""
                confirmEvent = {}
                confirmTxtCor = Color.Unspecified
                savingAssets = false
            }, title = {
                Text(text = "")
            }, text = {
                Text(text = alertMsg)
            }, confirmButton = {
                TextButton(
                    onClick = {
                        confirmEvent()

                        hasAlert = false
                        alertMsg = ""
                        confirmBtnMsg = ""
                        dismissBtnMsg = ""
                        confirmEvent = {}
                        confirmTxtCor = Color.Unspecified
                    }
                ) {
                    Text(text = confirmBtnMsg, color = confirmTxtCor)
                }
            }, dismissButton = {
                TextButton(onClick = {
                    hasAlert = false
                    alertMsg = ""
                    confirmBtnMsg = ""
                    dismissBtnMsg = ""
                    confirmEvent = {}
                    confirmTxtCor = Color.Unspecified
                    savingAssets = false
                }) {
                    Text(text = dismissBtnMsg)
                }
            })
        }
    }


    private fun importAllData(sourceUri: Uri): Int {
        val sourceDir = DocumentFile.fromTreeUri(this@SettingScreen, sourceUri) ?: return 1
        val destAssetsDir = File(filesDir, Config.ASSET_PATH)
        val destUsrDir = File(filesDir, Config.USR_PATH)
        val destSettingFile = File(filesDir, Config.SETTING_PATH)

        // assets 폴더 존재 확인
        var sourceAssetsFolder: DocumentFile? = null
        for (file in sourceDir.listFiles()) {
            if (file.isDirectory && !file.name.isNullOrEmpty() && file.name.contentEquals(Config.ASSET_PATH)) {
                sourceAssetsFolder = file
                break
            }
        }
        if (sourceAssetsFolder == null) {
            return 2
        }

        // assets 폴더 내 exam 폴더 존재 확인
        var sourceExamFolder: DocumentFile? = null
        for (file in sourceAssetsFolder.listFiles()) {
            if (file.isDirectory && !file.name.isNullOrEmpty() && file.name.contentEquals(File(Config.EXAM_PATH).name)) {
                sourceExamFolder = file
                break
            }
        }
        if (sourceExamFolder == null) {
            return 3
        }

        // assets 폴더 내 image 폴더 존재 확인
        var sourceImageFolder: DocumentFile? = null
        for (file in sourceAssetsFolder.listFiles()) {
            if (file.isDirectory && !file.name.isNullOrEmpty() && file.name.contentEquals(File(Config.IMAGE_PATH).name)) {
                sourceImageFolder = file
                break
            }
        }
        if (sourceImageFolder == null) {
            return 4
        }

        // assets 폴더 내 meta 폴더 존재 확인
        var sourceMetaFolder: DocumentFile? = null
        for (file in sourceAssetsFolder.listFiles()) {
            if (file.isDirectory && !file.name.isNullOrEmpty() && file.name.contentEquals(File(Config.META_PATH).name)) {
                sourceMetaFolder = file
                break
            }
        }
        if (sourceMetaFolder == null) {
            return 5
        }

        // usr 폴더 존재 확인
        var sourceUsrFolder: DocumentFile? = null
        for (file in sourceDir.listFiles()) {
            if (file.isDirectory && !file.name.isNullOrEmpty() && file.name.contentEquals(Config.USR_PATH)) {
                sourceUsrFolder = file
                break
            }
        }
        if (sourceUsrFolder == null) {
            return 6
        }

        // setting.txt 파일 존재 확인
        var sourceSettingFile: DocumentFile? = null
        for (file in sourceDir.listFiles()) {
            if (file.isFile && !file.name.isNullOrEmpty() && file.name.contentEquals(Config.SETTING_PATH)) {
                sourceSettingFile = file
                break
            }
        }
        if (sourceSettingFile == null) {
            return 7
        }

        // 모두 삭제
        deleteDirectory(File(filesDir, Config.ASSET_PATH))
        deleteDirectory(File(filesDir, Config.USR_PATH))
        File(filesDir, Config.SETTING_PATH).delete()

        // 폴더 재생성
        destAssetsDir.mkdirs()
        destUsrDir.mkdirs()

        // assets, usr, setting.txt 불러오기
        copyDirectory(sourceAssetsFolder, destAssetsDir)
        copyDirectory(sourceUsrFolder, destUsrDir)
        contentResolver.openInputStream(sourceSettingFile.uri)?.use { input ->
            destSettingFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        return 0
    }

    private fun exportAllData(destUri: Uri) {
        val assetsDir = File(filesDir, Config.ASSET_PATH)
        if (!assetsDir.exists() || !assetsDir.isDirectory) {
            return
        }

        val usrDir = File(filesDir, Config.USR_PATH)
        if (!usrDir.exists() || !usrDir.isDirectory) {
            return
        }

        val settingFile = File(filesDir, Config.SETTING_PATH)
        if (!settingFile.exists() || !settingFile.isFile) {
            return
        }

        var newFolder = DocumentFile.fromTreeUri(this, destUri) ?: return
        newFolder = newFolder.findFile(Config.APP_NAME)?.takeIf { it.isDirectory } ?: newFolder.createDirectory(Config.APP_NAME) ?: return
        val newAssets = newFolder.findFile(Config.ASSET_PATH)?.takeIf { it.isDirectory } ?: newFolder.createDirectory(Config.ASSET_PATH) ?: return
        val newUsr = newFolder.findFile(Config.USR_PATH)?.takeIf { it.isDirectory } ?: newFolder.createDirectory(Config.USR_PATH) ?: return

        copyDirectory(assetsDir, newAssets)
        copyDirectory(usrDir, newUsr)
        val newFile = newFolder.createFile("application/octet-stream", settingFile.name) ?: return
        contentResolver.openOutputStream(newFile.uri)?.use { output ->
            settingFile.inputStream().use { input ->
                input.copyTo(output)
            }
        }
    }

    private fun deleteAsset(assetName: String) {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                deleteDirectory(File(filesDir, "${Config.EXAM_PATH}/${assetName}"))
                deleteDirectory(File(filesDir, "${Config.IMAGE_PATH}/${assetName}"))
            }
            withContext(Dispatchers.Main) {
                updateBtnState()
                Toast.makeText(this@SettingScreen, "삭제 완료", Toast.LENGTH_LONG).show()
                savingAssets = false
            }
        }
    }

    private fun resetAssets() {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                deleteDirectory(File(filesDir, Config.EXAM_PATH))
                deleteDirectory(File(filesDir, Config.IMAGE_PATH))
            }
            withContext(Dispatchers.Main) {
                savingAssets = false
                initAssetsLoad = true
                Config.initAssetsLoad = initAssetsLoad
                Config.save(this@SettingScreen.filesDir)
                Toast.makeText(this@SettingScreen, "초기화 완료, 앱을 재시작 해주세요.", Toast.LENGTH_LONG).show()

                this@SettingScreen.setResult(Activity.RESULT_CANCELED)
                this@SettingScreen.finishAffinity()
            }
        }
    }

    private fun importAsset(sourceUri: Uri): Result {
        val sourceDir = DocumentFile.fromTreeUri(this@SettingScreen, sourceUri) ?: return Result(false, "안드로이드 OS 버전이 너무 낮습니다. 롤리팝 이후 버전에서 시도해주세요.")
        val destExamDir = File(filesDir, Config.EXAM_PATH)
        val destImageDir = File(filesDir, Config.IMAGE_PATH)
        val destMetaDir = File(filesDir, Config.META_PATH)

        if (!destExamDir.exists()) {
            destExamDir.mkdirs()
        }

        if (!destImageDir.exists()) {
            destImageDir.mkdirs()
        }

        if (!destMetaDir.exists()) {
            destMetaDir.mkdirs()
        }

        // exam 폴더 존재 확인
        var sourceExamFolder: DocumentFile? = null
        for (file in sourceDir.listFiles()) {
            if (file.isDirectory && !file.name.isNullOrEmpty() && file.name.contentEquals(File(Config.EXAM_PATH).name)) {
                sourceExamFolder = file
                break
            }
        }
        if (sourceExamFolder == null) {
            return Result(false, "선택한 폴더에 exam폴더 없음")
        }

        // 새로 추가된 시험 탐색
        val newExam = mutableListOf<String>()
        for (file in sourceExamFolder.listFiles()) {
            if (file.isDirectory) {
                val filtered = destExamDir.listFiles()?.filter { it.isDirectory && it.name.contentEquals(file.name) }.orEmpty()
                if (filtered.isEmpty()) {
                    newExam.add(file.name ?: "UNKNOWN")
                }
            }
        }

        // image 폴더 존재 확인
        var sourceImageFolder: DocumentFile? = null
        for (file in sourceDir.listFiles()) {
            if (file.isDirectory && !file.name.isNullOrEmpty() && file.name.contentEquals(File(Config.IMAGE_PATH).name)) {
                sourceImageFolder = file
                break
            }
        }

        // meta 폴더 존재 확인
        var sourceMetaFolder: DocumentFile? = null
        for (file in sourceDir.listFiles()) {
            if (file.isDirectory && !file.name.isNullOrEmpty() && file.name.contentEquals(File(Config.META_PATH).name)) {
                sourceMetaFolder = file
                break
            }
        }
        if (newExam.isNotEmpty()) {
            if (sourceMetaFolder == null) {
                return Result(false, "${newExam.joinToString(", ")}의 meta 파일이 존재하지 않습니다.")
            } else {
                val notExist = mutableListOf<String>()
                val metaList = sourceMetaFolder.listFiles().filter { meta ->
                    (meta.name != null) && meta.isFile
                }.map { meta -> meta.name!! }
                for (filename in newExam) {
                    if (!metaList.contains("$filename.txt")) {
                        notExist.add("$filename.txt")
                    }
                }
                if (notExist.isNotEmpty()) {
                    return Result(false, "${notExist.joinToString(", ")}의 meta 파일이 존재하지 않습니다.")
                }
            }
        }

        copyDirectory(sourceExamFolder, destExamDir)
        if (sourceImageFolder != null) {
            copyDirectory(sourceImageFolder, destImageDir)
        }
        if (sourceMetaFolder != null) {
            copyDirectory(sourceMetaFolder, destMetaDir)
        }
        return Result(true, "추가 완료")
    }

    private fun exportAsset(destUri: Uri, sourceDirName: String) {
        val sourceDir = File(filesDir, sourceDirName)
        if (!sourceDir.exists() || !sourceDir.isDirectory) {
            return
        }

        var newFolder = DocumentFile.fromTreeUri(this, destUri) ?: return
        ("${Config.APP_NAME}/${sourceDirName}").split("/").forEach { path ->
            newFolder = newFolder.findFile(path)?.takeIf { it.isDirectory } ?: newFolder.createDirectory(path) ?: return
        }

        copyDirectory(sourceDir, newFolder)
    }

    private fun resetSetting() {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                Config.reset(this@SettingScreen.filesDir)
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(this@SettingScreen, "설정 초기화 완료, 앱을 재시작 해주세요.", Toast.LENGTH_LONG).show()

                this@SettingScreen.setResult(Activity.RESULT_CANCELED)
                this@SettingScreen.finishAffinity()
            }
        }
    }

    private fun deleteDirectory(target: File) {
        target.listFiles()?.forEach { file ->
            if (file.isDirectory) {
                deleteDirectory(file)
            } else {
                file.delete()
            }
        }
        target.delete()
    }

    private fun copyDirectory(source: DocumentFile, dest: File) {
        source.listFiles().forEach { file ->
            if (file.isDirectory) {
                val newDest = File(dest, file.name!!)
                newDest.mkdirs()
                copyDirectory(file, newDest)
            } else {
                val fileName = file.name ?: return@forEach
                val destFile = File(dest, fileName)
                contentResolver.openInputStream(file.uri)?.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
            }
        }
    }

    private fun copyDirectory(source: File, dest: DocumentFile) {
        source.listFiles()?.forEach { file ->
            if (file.isDirectory) {
                val newDir = dest.createDirectory(file.name) ?: return@forEach
                copyDirectory(file, newDir)
            } else {
                val newFile = dest.createFile("application/octet-stream", file.name) ?: return@forEach
                contentResolver.openOutputStream(newFile.uri)?.use { output ->
                    file.inputStream().use { input ->
                        input.copyTo(output)
                    }
                }
            }
        }
    }

    fun openEditor(path: String, defaultContent: String = "") {
        val intent = Intent(this@SettingScreen, EditTextScreen::class.java)
        intent.putExtra("path", path)
        intent.putExtra("defaultContent", defaultContent)
        editorActivityLauncher.launch(intent)
    }

    fun updateBtnState() {
        getExamList()
        if (examList.isNotEmpty()) {
            selectedAssetExam = if (examList.contains(selectedAssetExam)) {selectedAssetExam}  else {examList[0]}
            selectedUsrExam = if (examList.contains(selectedUsrExam)) {selectedUsrExam} else {examList[0]}
            getUsrFileList(selectedUsrExam)
        } else {
            selectedAssetExam = ""
            selectedUsrExam = ""
            usrFileList.clear()
        }
        getMetaFileList()
        getSettings()
    }

    fun getSettings() {
        initAssetsLoad = Config.initAssetsLoad
    }

    fun getExamList() {
        val examFolder = File(filesDir, "${Config.EXAM_PATH}/")

        if (!examFolder.exists()) {
            examFolder.mkdirs()
        }

        examList.clear()
        examFolder.list()!!.forEach { folder ->
            examList.add(folder)
        }
    }

    fun getUsrFileList(examName: String) {
        val usrFolder = File(filesDir, "${Config.USR_PATH}/")

        if (!usrFolder.exists()) {
            usrFolder.mkdirs()
        }

        usrFileList.clear()
        usrFolder.list()!!.forEach { file ->
            if (file.contains(File(Config.getUndoneFilePath(examName)).name)) {
                usrFileList.add(file)
            }
            if (file.contains("[0-9]{13}_${examName}_[0-9]{1,13}[.]txt".toRegex())) {
                usrFileList.add(file)
            }
            if (file.contains(File(Config.getHistoryFilePath(examName)).name)) {
                usrFileList.add(file)
            }
        }
    }

    fun getMetaFileList() {
        val metaFolder = File(filesDir, "${Config.META_PATH}/")

        if (metaFolder.exists()) {
            metaFolder.mkdirs()
        }

        metaFileList.clear()
        examList.forEach { folder ->
            val examMetaFile = File(metaFolder, "${folder}.txt")
            metaFileList[folder] = examMetaFile.exists()
        }
    }
}