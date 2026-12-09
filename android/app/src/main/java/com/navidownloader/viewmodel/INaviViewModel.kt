package com.navidownloader.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.navidownloader.data.api.INaviApi
import com.navidownloader.data.model.*
import com.navidownloader.data.repository.DownloadRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File

class INaviViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = DownloadRepository()

    private val _selectedModel = MutableStateFlow<String?>(null)
    val selectedModel: StateFlow<String?> = _selectedModel

    private val _versions = MutableStateFlow<List<INaviVersion>>(emptyList())
    val versions: StateFlow<List<INaviVersion>> = _versions

    private val _selectedVersion = MutableStateFlow<INaviVersion?>(null)
    val selectedVersion: StateFlow<INaviVersion?> = _selectedVersion

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _downloadState = MutableStateFlow(DownloadState())
    val downloadState: StateFlow<DownloadState> = _downloadState

    private val _logs = MutableStateFlow<List<String>>(emptyList())
    val logs: StateFlow<List<String>> = _logs

    val downloadProgress = repo.progress

    fun selectModel(model: String) {
        _selectedModel.value = model
        _versions.value = emptyList()
        _selectedVersion.value = null
        fetchVersions(model)
    }

    private fun fetchVersions(modelCode: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val result = INaviApi.fetchVersions(modelCode)
                _versions.value = result
                if (result.isNotEmpty()) {
                    _selectedVersion.value = result.firstOrNull { it.recentData } ?: result.first()
                }
                log("버전 조회 완료: ${result.size}개")
            } catch (e: Exception) {
                _error.value = "버전 조회 실패: ${e.message}"
                log("오류: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun selectVersion(version: INaviVersion) {
        _selectedVersion.value = version
    }

    fun startDownload(targetDir: File, concurrentLimit: Int = 4) {
        val model = _selectedModel.value ?: return
        val version = _selectedVersion.value ?: return

        repo.reset()
        _downloadState.value = DownloadState(isRunning = true)

        viewModelScope.launch(Dispatchers.IO) {
            try {
                log("데이터셋 조회 중: $model v${version.serviceVersion}")
                val dataSets = INaviApi.fetchDataSets(model, version.serviceVersion, version.memory)
                val items = INaviApi.buildDownloadItems(dataSets)
                log("다운로드 시작: ${items.size}개 파일")

                _downloadState.value = _downloadState.value.copy(
                    items = items.map { DownloadProgress(it) }
                )

                val semaphore = Semaphore(concurrentLimit)
                var completed = 0
                var failed = 0
                var totalBytes = 0L

                val jobs = items.map { item ->
                    launch {
                        semaphore.withPermit {
                            if (repo.isStopped) return@launch
                            val success = repo.downloadAndExtract(item, targetDir) { bytes ->
                                totalBytes += bytes
                            }
                            if (success) completed++ else failed++
                            _downloadState.value = _downloadState.value.copy(
                                completedCount = completed,
                                failedCount = failed,
                                overallProgress = (completed + failed).toFloat() / items.size
                            )
                            log(if (success) "[완료] ${item.name}" else "[실패] ${item.name}")
                        }
                    }
                }
                jobs.forEach { it.join() }
                log("다운로드 완료: 성공 $completed / 실패 $failed (총 ${items.size}개)")
            } catch (e: Exception) {
                log("오류: ${e.message}")
                _error.value = e.message
            } finally {
                _downloadState.value = _downloadState.value.copy(isRunning = false)
            }
        }
    }

    fun stopDownload() {
        repo.stop()
        log("다운로드 중지됨")
    }

    private fun log(msg: String) {
        _logs.value = _logs.value + msg
    }

    fun clearError() { _error.value = null }
}
