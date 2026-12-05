package com.soha.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.openwakeword.OpenWakeWord
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var status: TextView
    private lateinit var transcript: TextView
    private lateinit var listenButton: Button

    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var wakeWordDetector: OpenWakeWord? = null

    private val audioPermissionRequest = 1001
    private val wakeWordPermissionRequest = 1002
    private val executor = Executors.newSingleThreadExecutor()

    private var conversation = JSONArray().apply {
        put(JSONObject().apply {
            put("role", "system")
            put(
                "content",
                """
                তোমার নাম SOHA।
                তুমি একজন বন্ধুসুলভ, ভদ্র ও বুদ্ধিমান AI সহকারী।
                ব্যবহারকারীর সঙ্গে স্বাভাবিকভাবে কথা বলবে।
                বাংলা, Banglish, Hindi এবং English বুঝতে চেষ্টা করবে।
                ব্যবহারকারীকে তুমি অথবা আপনি বলে সম্বোধন করতে পারবে।
                উত্তর সংক্ষিপ্ত, পরিষ্কার ও প্রাসঙ্গিক রাখবে।
                ব্যবহারকারীর অনুমতি ছাড়া কোনো কাজ করার দাবি করবে না।
                নিজের পরিচয় SOHA হিসেবেই দেবে।
                """.trimIndent()
            )
        })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this, this)
        loadConversation()
        buildScreen()

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "এই ডিভাইসে Speech Recognition পাওয়া যায়নি।"
            listenButton.isEnabled = false
        }
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(28, 48, 28, 28)
        }

        root.addView(TextView(this).apply {
            text = "SOHA"
            textSize = 34f
            gravity = Gravity.CENTER
        })

        status = TextView(this).apply {
            text = "আমি SOHA। কথা বলতে নিচের বোতাম চাপুন।"
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 24)
        }

        transcript = TextView(this).apply {
            text = "আপনার কথা এখানে দেখা যাবে।"
            textSize = 20f
            setPadding(12, 18, 12, 18)
        }

        listenButton = Button(this).apply {
            text = "কথা বলুন"
            textSize = 18f
            setOnClickListener { checkPermissionAndListen() }
        }

        val speak = Button(this).apply {
            text = "লেখাটি পড়ে শোনাও"
            setOnClickListener {
                tts?.speak(
                    transcript.text.toString(),
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    "soha-tts"
                )
            }
        }

        root.addView(status)
        root.addView(listenButton)
        root.addView(Button(this).apply {
            text = "Hey Jarvis চালু করুন"
            setOnClickListener { checkPermissionAndStartWakeWord() }
        })
        root.addView(Button(this).apply {
            text = "Wake Word বন্ধ করুন"
            setOnClickListener { stopWakeWordDetection() }
        })
        root.addView(speak)
        root.addView(transcript)

        setContentView(ScrollView(this).apply {
            addView(root)
        })
    }


    private fun checkPermissionAndStartWakeWord() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO),
                wakeWordPermissionRequest
            )
        } else {
            startWakeWordDetection()
        }
    }

    private fun startWakeWordDetection() {
        if (wakeWordDetector != null) {
            status.text = "Hey Jarvis ইতিমধ্যে চালু আছে।"
            return
        }

        try {
            val detector = OpenWakeWord.Builder(this)
                .setModel(OpenWakeWord.BuiltInModel.HEY_JARVIS)
                .setThreshold(0.5f)
                .build()

            wakeWordDetector = detector

            detector.start { score ->
                runOnUiThread {
                    status.text = "Hey Jarvis শনাক্ত হয়েছে! স্কোর: ${
                        "%.2f".format(Locale.US, score)
                    }"
                }
            }

            status.text = "Hey Jarvis শুনছি..."
        } catch (e: Exception) {
            wakeWordDetector = null
            status.text = "Wake Word চালু করা যায়নি: ${e.message}"
        }
    }

    private fun stopWakeWordDetection() {
        val detector = wakeWordDetector
        if (detector == null) {
            status.text = "Wake Word আগে থেকেই বন্ধ আছে।"
            return
        }

        wakeWordDetector = null

        try {
            detector.stop()
        } catch (_: Exception) {
        }

        try {
            detector.release()
        } catch (_: Exception) {
        }

        status.text = "Wake Word বন্ধ করা হয়েছে।"
    }

    private fun checkPermissionAndListen() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO),
                audioPermissionRequest
            )
        } else {
            startListening()
        }
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "Speech Recognition পাওয়া যায়নি।"
            return
        }

        if (wakeWordDetector != null) {
            stopWakeWordDetection()
        }

        recognizer?.destroy()

        recognizer = SpeechRecognizer.createSpeechRecognizer(this).also { sr ->
            sr.setRecognitionListener(object : RecognitionListener {

                override fun onReadyForSpeech(params: Bundle?) {
                    status.text = "শুনছি..."
                }

                override fun onBeginningOfSpeech() {
                    status.text = "আপনার কথা শুনছি..."
                }

                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    status.text = "আপনার কথা বুঝছি..."
                }

                override fun onError(error: Int) {
                    status.text = when (error) {
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "ইন্টারনেট সংযোগের সময় শেষ হয়েছে।"
                        SpeechRecognizer.ERROR_NETWORK -> "Speech Recognition নেটওয়ার্ক সমস্যা।"
                        SpeechRecognizer.ERROR_AUDIO -> "মাইক্রোফোন থেকে অডিও পাওয়া যাচ্ছে না।"
                        SpeechRecognizer.ERROR_SERVER -> "Speech Recognition সার্ভার সমস্যা।"
                        SpeechRecognizer.ERROR_CLIENT -> "Speech Recognition বন্ধ হয়েছে। আবার চেষ্টা করুন।"
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "কোনো কথা শোনা যায়নি। আবার বলুন।"
                        SpeechRecognizer.ERROR_NO_MATCH -> "আপনার কথা বুঝতে পারেনি। স্পষ্ট করে বলুন।"
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "মাইক্রোফোন ব্যস্ত। একটু পরে চেষ্টা করুন।"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "মাইক্রোফোন অনুমতি দেওয়া নেই।"
                        SpeechRecognizer.ERROR_TOO_MANY_REQUESTS -> "অনেকবার চেষ্টা হয়েছে। একটু অপেক্ষা করুন।"
                        else -> "Speech Recognition Error: $error"
                    }
                }

                override fun onResults(results: Bundle?) {
                    val spoken = results
                        ?.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION
                        )
                        ?.firstOrNull()
                        .orEmpty()

                    if (spoken.isBlank()) {
                        status.text = "কোনো কথা শনাক্ত হয়নি।"
                        return
                    }

                    transcript.text = "আপনি: $spoken"
                    askSoha(spoken)
                }

                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }

        recognizer?.startListening(intent)
    }


    private fun loadConversation() {
        val saved = getSharedPreferences("soha_memory", MODE_PRIVATE)
            .getString("conversation", null) ?: return

        try {
            val restored = JSONArray(saved)
            if (restored.length() > 0 &&
                restored.optJSONObject(0)?.optString("role") == "system"
            ) {
                conversation = restored
            }
        } catch (_: Exception) {
        }
    }

    private fun saveConversation() {
        getSharedPreferences("soha_memory", MODE_PRIVATE)
            .edit()
            .putString("conversation", conversation.toString())
            .apply()
    }

    private fun askSoha(userMessage: String) {
        status.text = "SOHA উত্তর তৈরি করছে..."

        executor.execute {
            try {
                conversation.put(JSONObject().apply {
                    put("role", "user")
                    put("content", userMessage)
                })
                saveConversation()

                val connection = URL(
                    "https://ai-gateway.kilo.ai/api/v1/chat/completions"
                ).openConnection() as HttpURLConnection

                connection.requestMethod = "POST"
                connection.connectTimeout = 20000
                connection.readTimeout = 60000
                connection.doOutput = true
                connection.setRequestProperty(
                    "Content-Type",
                    "application/json"
                )

                val request = JSONObject().apply {
                    put("model", "recursive/flint-v1.1:free")
                    put("messages", conversation)
                    put("max_tokens", 700)
                    put("stream", false)
                }

                connection.outputStream.use { output ->
                    output.write(request.toString().toByteArray(Charsets.UTF_8))
                }

                val responseCode = connection.responseCode
                val responseStream = if (responseCode in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }

                val responseText = responseStream
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    .orEmpty()

                connection.disconnect()

                if (responseCode !in 200..299) {
                    throw Exception("সার্ভার Error $responseCode: $responseText")
                }

                val json = JSONObject(responseText)
                val answer = json
                    .getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .optString("content")
                    .trim()

                if (answer.isBlank()) {
                    throw Exception("AI থেকে কোনো উত্তর পাওয়া যায়নি।")
                }

                conversation.put(JSONObject().apply {
                    put("role", "assistant")
                    put("content", answer)
                })
                saveConversation()

                runOnUiThread {
                    transcript.text = "আপনি: $userMessage\n\nSOHA: $answer"
                    status.text = "SOHA প্রস্তুত।"
                    tts?.speak(
                        answer,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "soha-reply"
                    )
                }

            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "AI সংযোগ সমস্যা: ${e.message}"
                }
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == wakeWordPermissionRequest &&
            grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
        ) {
            startWakeWordDetection()
        } else if (requestCode == wakeWordPermissionRequest) {
            status.text = "Wake Word ব্যবহারের জন্য মাইক্রোফোন অনুমতি প্রয়োজন।"
        } else if (requestCode == audioPermissionRequest &&
            grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
        ) {
            startListening()
        } else if (requestCode == audioPermissionRequest) {
            status.text = "মাইক্রোফোন অনুমতি প্রয়োজন।"
        }
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
            val languageResult = tts?.setLanguage(
                Locale.forLanguageTag("bn-BD")
            )

            if (languageResult == TextToSpeech.LANG_MISSING_DATA ||
                languageResult == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                if (::status.isInitialized) {
                    status.text = "এই ফোনে বাংলা TTS voice সমর্থিত নয়।"
                }
            }
        }
    }

    override fun onDestroy() {
        stopWakeWordDetection()
        recognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        executor.shutdownNow()
        super.onDestroy()
    }
}
