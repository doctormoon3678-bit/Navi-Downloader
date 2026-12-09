package com.navidownloader.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(app: Application) : AndroidViewModel(app) {
    private val _concurrentDownloads = MutableStateFlow(4)
    val concurrentDownloads: StateFlow<Int> = _concurrentDownloads

    private val _amoledBlack = MutableStateFlow(false)
    val amoledBlack: StateFlow<Boolean> = _amoledBlack

    private val _downloadPath = MutableStateFlow("")
    val downloadPath: StateFlow<String> = _downloadPath

    fun setConcurrentDownloads(value: Int) {
        _concurrentDownloads.value = value.coerceIn(1, 64)
    }

    fun setAmoledBlack(enabled: Boolean) {
        _amoledBlack.value = enabled
    }

    fun setDownloadPath(path: String) {
        _downloadPath.value = path
    }
}
