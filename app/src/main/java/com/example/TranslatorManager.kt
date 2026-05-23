package com.example

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import com.google.android.gms.tasks.Task

suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWithException(it) }
    addOnCanceledListener { cont.cancel() }
}

class TranslatorManager(private val context: Context) {
    private var tts: TextToSpeech? = null
    private val _downloadState = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val downloadState: StateFlow<Map<String, Boolean>> = _downloadState

    init {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                Log.d("Translator", "TTS Initialized")
            }
        }
        checkDownloadedModels()
    }

    private fun checkDownloadedModels() {
        val modelManager = RemoteModelManager.getInstance()
        modelManager.getDownloadedModels(TranslateRemoteModel::class.java)
            .addOnSuccessListener { models ->
                val states = models.associate { it.language to true }.toMutableMap()
                _downloadState.value = states
            }
    }

    suspend fun translate(text: String, sourceLang: String, targetLang: String): String {
        if (text.isBlank()) return ""
        if (sourceLang == targetLang) return text

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceLang)
            .setTargetLanguage(targetLang)
            .build()
        
        val translator = Translation.getClient(options)
        
        val conditions = DownloadConditions.Builder()
            .build()

        try {
            translator.downloadModelIfNeeded(conditions).awaitTask()
            _downloadState.value = _downloadState.value.toMutableMap().apply { 
                put(sourceLang, true)
                put(targetLang, true)
            }
            val result = translator.translate(text).awaitTask()
            translator.close()
            return result
        } catch (e: Exception) {
            translator.close()
            throw e
        }
    }

    fun speak(text: String, languageCode: String) {
        val locale = Locale(languageCode)
        val result = tts?.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            Log.e("Translator", "TTS language not supported: $languageCode")
        } else {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
        }
    }

    fun stopSpeaking() {
        tts?.stop()
    }

    fun release() {
        tts?.shutdown()
    }
}

val supportedLanguages = TranslateLanguage.getAllLanguages().map { code ->
    LanguageItem(code, Locale(code).displayLanguage.replaceFirstChar { it.uppercase() })
}.sortedBy { it.name }

data class LanguageItem(val code: String, val name: String)
