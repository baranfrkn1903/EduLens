package com.example.edulens // BURAYI KENDİ PAKET ADINLA DEĞİŞTİR

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class MainActivity : AppCompatActivity() {

    // Kendi OpenAI API Key'ini buraya yapıştır
    private val OPENAI_API_KEY = "BURAYA_KENDI_API_KEYINI_YAZ"

    private lateinit var tvScannedText: TextView
    private lateinit var etUserMessage: EditText
    private lateinit var tvAiResponse: TextView
    private var scannedTextContent = ""

    // Retrofit Kurulumu
    private val retrofit = Retrofit.Builder()
        .baseUrl("https://api.openai.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val apiService = retrofit.create(OpenAIApiService::class.java)

    // Kamera Sonucunu Yakalayan Yapı
    private val takePictureLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val imageBitmap = result.data?.extras?.get("data") as? Bitmap
            if (imageBitmap != null) {
                recognizeTextFromImage(imageBitmap)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val btnCapture = findViewById<Button>(R.id.btnCapture)
        val btnSend = findViewById<Button>(R.id.btnSend)
        tvScannedText = findViewById(R.id.tvScannedText)
        etUserMessage = findViewById(R.id.etUserMessage)
        tvAiResponse = findViewById(R.id.tvAiResponse)

        btnCapture.setOnClickListener {
            dispatchTakePictureIntent()
        }

        btnSend.setOnClickListener {
            val userMsg = etUserMessage.text.toString()
            if (userMsg.isNotEmpty() && scannedTextContent.isNotEmpty()) {
                sendToOpenAI(scannedTextContent, userMsg)
            } else {
                Toast.makeText(this, "Lütfen önce metin tarayın ve bir mesaj yazın.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Kamerayı Açan Fonksiyon
    private fun dispatchTakePictureIntent() {
        val takePictureIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        try {
            takePictureLauncher.launch(takePictureIntent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "Kamera açılamadı", Toast.LENGTH_SHORT).show()
        }
    }

    // Firebase ML Kit ile Metin Okuyan Fonksiyon
    private fun recognizeTextFromImage(bitmap: Bitmap) {
        val image = InputImage.fromBitmap(bitmap, 0)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

        tvScannedText.text = "Metin işleniyor..."

        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                scannedTextContent = visionText.text
                if (scannedTextContent.isEmpty()) {
                    tvScannedText.text = "Metin bulunamadı."
                } else {
                    tvScannedText.text = "Taranan: \n$scannedTextContent"
                }
            }
            .addOnFailureListener { e ->
                tvScannedText.text = "Okuma hatası: ${e.message}"
            }
    }

    // OpenAI API'ye İstek Atan Fonksiyon
    private fun sendToOpenAI(scannedText: String, userMessage: String) {
        tvAiResponse.text = "Yapay zeka düşünüyor..."

        // Akıllı Prompt Tasarımı: Yapay Zekaya kimliğini veriyoruz
        val systemPrompt = "Sen bir dil öğretmenisin. Kullanıcı sana taranmış bir metin ve bu metinle ilgili bir soru gönderecek. Görevin, metni açıklamak ve kullanıcının sorusuna eğitici bir şekilde cevap vermektir."

        val combinedMessage = "Taranan Metin: $scannedText \n\nKullanıcının Sorusu: $userMessage"

        val request = ChatRequest(
            messages = listOf(
                Message(role = "system", content = systemPrompt),
                Message(role = "user", content = combinedMessage)
            )
        )

        // Arka Planda API İsteği
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val response = apiService.sendMessage("Bearer $OPENAI_API_KEY", request)
                withContext(Dispatchers.Main) {
                    if (response.isSuccessful && response.body() != null) {
                        val aiReply = response.body()!!.choices[0].message.content
                        tvAiResponse.text = aiReply
                    } else {
                        tvAiResponse.text = "Hata oluştu: ${response.code()}"
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    tvAiResponse.text = "Bağlantı hatası: ${e.message}"
                }
            }
        }
    }
}