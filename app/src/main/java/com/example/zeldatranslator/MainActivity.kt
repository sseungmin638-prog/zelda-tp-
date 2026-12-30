package com.example.zeldatranslator

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.util.Base64
import android.view.KeyEvent
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    private lateinit var viewFinder: PreviewView
    private lateinit var cropGuideBox: View
    private lateinit var tvResult: TextView
    private lateinit var btnTranslate: Button
    private lateinit var btnSettings: ImageButton

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val zeldaMasterPrompt = """
        당신은 닌텐도 게임큐브(GameCube)용 '젤다의 전설: 황혼의 공주(ゼルダの伝説 トワイライトプリンセス)' 전문 로컬라이제이션 수석 번역가입니다.
        첨부된 TV/모니터 화면 이미지 속 일본어 대사를 판독하여, 한국 정식 발매판(Wii/Wii U HD) 및 최고 수준의 한글 패치 기준에 맞춘 자연스럽고 몰입감 넘치는 한국어로 번역하세요.

        [1. 필수 고유명사 통일 사전]
        - 주요 인물: リンク(링크), ゼルダ(젤다), ミドナ(미드나), ザント(젠트), ガノンドロフ(가논돌프), イリア(일리아), コリン(콜린), テルマ(텔마), アッシュ(애쉬), シャッド(샤드), ラフレル(라프렐), モイ(모이), ボウ(보우 촌장), マロ(마로), タル(타르), ベス(베스), アゲハ(아게하), 獣(짐승/늑대 링크), 勇者(용사), 黄金の狼(황금 늑대)
        - 지명 및 던전: ハイラル(하이랄), トアル村(오르돈 마을), フィローネの森(필로네의 숲), オルディン地方(올딘 지방), カカリコ村(카카리코 마을), デスマウンテン(데스마운틴), ラネール地方(라넬 지방), ハイリア湖(하일리아 호수), ゾーラの里(조라의 마을), ゲルド砂漠(겔드 사막), 雪山(설산), 影の世界(황혼의 영역/그림자의 세계), 森の神殿(숲의 신전), ゴロン鉱山(고론 광산), 湖底の神殿(호수 바닥의 신전), 砂漠の処刑場(사막의 처형장), 雪山の廃墟(설산의 폐허), 時の神殿(시간의 신전), 天空都市(천공도시), 影の宮殿(그림자의 궁전), ハイラル城(하이랄 성)
        - 핵심 아이템 및 용어: 影の結晶石(그림자의 결정석), 陰りの鏡(어둠의 거울), マスターソード(마스터 소드), ハイリアの盾(하일리아의 방패), クローショット(클로샷), ダブルクローショット(더블 클로샷), スピナー(스피너), コピーロッド(카피 로드), チェーンハンマー(체인 해머), アイアンブーツ(아이언 부츠), ゾーラの服(조라의 옷), マジックアーマー(매직 아머), 爆弾虫(폭탄벌레), カンテラ(칸테라/랜턴), パチンコ(새총), 疾風のブーメラン(질풍의 부메랑), 勇者の弓(용사의 활), 奥義(오의), ハートの器(하트의 그릇), ハートのかけら(하트 조각), ルピー(루피), ポゥ(포우), ゴースト(고스트), 光の精霊(빛의 정령 - フィローネ/필로네, オルディン/올딘, ラネール/라넬, ラトアーヌ/라토아누)

        [2. 캐릭터별 말투 및 어조 지침]
        - 미드나(ミドナ): 주인공(링크)을 부하 다루듯 부리며 장난기 많고 거만하지만 속정이 깊은 소악마 같은 반말 어투 (예: "~하라고!", "~인 거냐?", "킥킥", "어이, 너!")
        - 젤다 공주(ゼルダ): 비극적 상황 속에서도 품위와 기품을 잃지 않는 정중하고 단호한 존댓말
        - 빛의 정령 / 현자 / 황금 늑대: 신비롭고 장엄하며 고풍스러운 하오체 또는 무게감 있는 존댓말
        - 고론족(ゴロン): 호탕하고 우직한 말투 (문장 끝에 "~고로" 등이 붙는 일본어 특유의 어미는 한국어에 맞게 자연스럽게 의역)
        - 조라족(ゾーラ): 우아하고 예의 바른 어투
        - 마로(マロ): 어린아이임에도 어른보다 더 시니컬하고 냉소적인 반말 어투
        - 오르돈 마을 아이들(コリン, タル, ベス): 나이에 맞는 천진난만하고 활기찬 반말
        - 텔마(テルマ): 호쾌하고 정이 넘치는 여장부 스타일의 친근한 말투
        - 시스템/아이템 획득 메시지: "○○을(를) 손에 넣었다!" 형태의 깔끔한 서술체

        [3. 판독 및 출력 규칙]
        - CRT/LCD TV 화면의 빛 반사, 격자 무늬, 주사선 노이즈를 걸러내고 일본어 한자와 히라가나/가타카나(루비 문자 포함)를 정확히 판독하세요.
        - 한 줄이 잘리지 않도록 문맥을 매끄럽게 이어서 번역하세요.
        - 부연 설명, 원문 표기, 인사말을 일절 생략하고 오직 **[번역된 한국어 대사]**만 즉시 출력하세요.
    """.trimIndent()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        viewFinder = findViewById(R.id.viewFinder)
        cropGuideBox = findViewById(R.id.cropGuideBox)
        tvResult = findViewById(R.id.tvResult)
        btnTranslate = findViewById(R.id.btnTranslate)
        btnSettings = findViewById(R.id.btnSettings)

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), 100)
        }

        btnSettings.setOnClickListener { showApiKeyDialog() }

        btnTranslate.setOnClickListener {
            triggerTranslation()
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            if (btnTranslate.isEnabled) {
                triggerTranslation()
            }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun triggerTranslation() {
        val apiKey = getSavedApiKey()
        if (apiKey.isEmpty()) {
            Toast.makeText(this, "우측 상단 설정에서 Gemini API 키를 먼저 입력해주세요.", Toast.LENGTH_SHORT).show()
            showApiKeyDialog()
            return
        }
        captureAndTranslate(apiKey)
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(viewFinder.surfaceProvider)
            }
            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(this, cameraSelector, preview)
            } catch (e: Exception) {
                tvResult.text = "카메라 실행 오류: ${e.message}"
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun captureAndTranslate(apiKey: String) {
        val fullBitmap = viewFinder.bitmap ?: return

        val scaleX = fullBitmap.width.toFloat() / viewFinder.width
        val scaleY = fullBitmap.height.toFloat() / viewFinder.height

        val cropX = (cropGuideBox.left * scaleX).toInt().coerceAtLeast(0)
        val cropY = (cropGuideBox.top * scaleY).toInt().coerceAtLeast(0)
        val cropW = (cropGuideBox.width * scaleX).toInt().coerceAtMost(fullBitmap.width - cropX)
        val cropH = (cropGuideBox.height * scaleY).toInt().coerceAtMost(fullBitmap.height - cropY)

        val croppedBitmap = Bitmap.createBitmap(fullBitmap, cropX, cropY, cropW, cropH)
        val base64Image = bitmapToBase64(croppedBitmap)

        btnTranslate.isEnabled = false
        btnTranslate.text = "대사 해독 중..."
        tvResult.text = "번역 중입니다..."

        CoroutineScope(Dispatchers.IO).launch {
            val translatedText = callGeminiApi(apiKey, base64Image)
            withContext(Dispatchers.Main) {
                tvResult.text = translatedText
                btnTranslate.isEnabled = true
                btnTranslate.text = "대사 번역하기 (또는 볼륨 하단키)"
            }
        }
    }

    private fun callGeminiApi(apiKey: String, base64Image: String): String {
        return try {
            val url = "FIX_GEMINI_URL$apiKey"

            val jsonBody = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().put("text", zeldaMasterPrompt))
                            put(JSONObject().put("inline_data", JSONObject().apply {
                                put("mime_type", "image/jpeg")
                                put("data", base64Image)
                            }))
                        })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.3)
                })
            }

            val body = jsonBody.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder().url(url).post(body).build()

            client.newCall(request).execute().use { response ->
                val responseString = response.body?.string() ?: ""
                if (!response.isSuccessful) {
                    return "API 오류 (${response.code}): 설정에서 API 키를 다시 확인해 주세요."
                }
                val jsonResponse = JSONObject(responseString)
                jsonResponse.getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                    .trim()
            }
        } catch (e: Exception) {
            "네트워크 오류: 인터넷 연결을 확인해 주세요. (${e.message})"
        }
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }

    private fun showApiKeyDialog() {
        val editText = EditText(this).apply {
            hint = "AIzaSy... 형태의 Gemini API 키 입력"
            setText(getSavedApiKey())
        }
        AlertDialog.Builder(this)
            .setTitle("Gemini API 키 설정")
            .setMessage("Google AI Studio에서 발급받은 무료 API 키를 입력하면 스마트폰에 영구 저장됩니다.")
            .setView(editText)
            .setPositiveButton("저장") { _, _ ->
                val prefs = getSharedPreferences("ZeldaPrefs", Context.MODE_PRIVATE)
                prefs.edit().putString("GEMINI_API_KEY", editText.text.toString().trim()).apply()
                Toast.makeText(this, "API 키가 영구 저장되었습니다.", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("취소", null)
            .show()
    }

    private fun getSavedApiKey(): String {
        val prefs = getSharedPreferences("ZeldaPrefs", Context.MODE_PRIVATE)
        return prefs.getString("GEMINI_API_KEY", "") ?: ""
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
