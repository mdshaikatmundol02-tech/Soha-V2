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
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var status: TextView
    private lateinit var transcript: TextView
    private lateinit var listenButton: Button
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private val audioPermissionRequest = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        buildScreen()
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "এই ডিভাইসে Speech Recognition service পাওয়া যায়নি।"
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
            text = "SOHA"; textSize = 34f; gravity = Gravity.CENTER
        })
        status = TextView(this).apply {
            text = "আমি SOHA। কথা বলতে নিচের বোতাম চাপুন।"
            textSize = 18f; gravity = Gravity.CENTER; setPadding(0, 24, 0, 24)
        }
        transcript = TextView(this).apply {
            text = "আপনার কথা এখানে দেখা যাবে।"; textSize = 20f; setPadding(12, 18, 12, 18)
        }
        listenButton = Button(this).apply {
            text = "কথা বলুন"; textSize = 18f
            setOnClickListener { checkPermissionAndListen() }
        }
        val speak = Button(this).apply {
            text = "লেখাটি পড়ে শোনাও"
            setOnClickListener {
                tts?.speak(transcript.text.toString(), TextToSpeech.QUEUE_FLUSH, null, "soha-tts")
            }
        }
        root.addView(status)
        root.addView(listenButton)
        root.addView(speak)
        root.addView(transcript)
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun checkPermissionAndListen() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), audioPermissionRequest)
        } else startListening()
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "Speech Recognition service পাওয়া যায়নি।"; return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this).also { sr ->
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { status.text = "শুনছি..." }
                override fun onBeginningOfSpeech() { status.text = "আপনার কথা শুনছি..." }
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { status.text = "প্রক্রিয়া করা হচ্ছে..." }
                override fun onError(error: Int) { status.text = "শোনা যায়নি (ত্রুটি: $error)। আবার চেষ্টা করুন।" }
                override fun onResults(results: Bundle?) {
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull().orEmpty()
                    transcript.text = spoken.ifBlank { "কোনো কথা শনাক্ত হয়নি।" }
                    status.text = "শোনা শেষ।"
                    if (spoken.isNotBlank()) {
                        tts?.speak("আপনি বলেছেন, $spoken", TextToSpeech.QUEUE_FLUSH, null, "soha-reply")
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        recognizer?.startListening(intent)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == audioPermissionRequest && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            startListening()
        } else if (requestCode == audioPermissionRequest) {
            status.text = "মাইক্রোফোন অনুমতি ছাড়া ভয়েস ইনপুট কাজ করবে না।"
        }
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
            val languageResult = tts?.setLanguage(Locale.forLanguageTag("bn-BD"))
            if (languageResult == TextToSpeech.LANG_MISSING_DATA ||
                languageResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                status.text = "এই ফোনে বাংলা TTS voice ইনস্টল/সমর্থিত নয়।"
            }
        }
    }

    override fun onDestroy() {
        recognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
