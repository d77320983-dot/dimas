package com.example

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.nl.translate.TranslateLanguage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val translatorManager = TranslatorManager(application)

    private val _sourceText = MutableStateFlow("")
    val sourceText = _sourceText.asStateFlow()

    private val _targetText = MutableStateFlow("")
    val targetText = _targetText.asStateFlow()

    private val _sourceLang = MutableStateFlow(LanguageItem(TranslateLanguage.ENGLISH, "English"))
    val sourceLang = _sourceLang.asStateFlow()

    private val _targetLang = MutableStateFlow(LanguageItem(TranslateLanguage.RUSSIAN, "Russian"))
    val targetLang = _targetLang.asStateFlow()

    private val _isTranslating = MutableStateFlow(false)
    val isTranslating = _isTranslating.asStateFlow()

    private var translateJob: Job? = null

    val allLanguages = supportedLanguages
    val downloadState = translatorManager.downloadState

    fun updateSourceText(text: String) {
        _sourceText.value = text
        translate()
    }

    fun setSourceLang(lang: LanguageItem) {
        _sourceLang.value = lang
        translate()
    }

    fun setTargetLang(lang: LanguageItem) {
        _targetLang.value = lang
        translate()
    }

    fun swapLanguages() {
        val tempLang = _sourceLang.value
        _sourceLang.value = _targetLang.value
        _targetLang.value = tempLang
        
        val tempText = _sourceText.value
        _sourceText.value = _targetText.value
        _targetText.value = tempText // though this might not be a perfect back-translation, it's what users expect
        
        translate()
    }

    private fun translate() {
        val text = _sourceText.value
        if (text.isBlank()) {
            _targetText.value = ""
            return
        }

        translateJob?.cancel()
        translateJob = viewModelScope.launch {
            _isTranslating.value = true
            try {
                val result = translatorManager.translate(
                    text = text,
                    sourceLang = _sourceLang.value.code,
                    targetLang = _targetLang.value.code
                )
                _targetText.value = result
            } catch (e: Exception) {
                // If translation fails (e.g., model not downloaded and no internet), we reset or show error
                _targetText.value = "Translation Error / Needs Download"
            } finally {
                _isTranslating.value = false
            }
        }
    }

    fun speakSource() {
        if (_sourceText.value.isNotBlank()) {
            translatorManager.speak(_sourceText.value, _sourceLang.value.code)
        }
    }

    fun speakTarget() {
        if (_targetText.value.isNotBlank()) {
            translatorManager.speak(_targetText.value, _targetLang.value.code)
        }
    }

    override fun onCleared() {
        super.onCleared()
        translatorManager.release()
    }
}
