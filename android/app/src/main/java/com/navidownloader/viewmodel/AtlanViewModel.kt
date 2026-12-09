package com.navidownloader.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.navidownloader.data.api.AtlanApi
import com.navidownloader.data.model.*
import com.navidownloader.data.repository.DownloadRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File

class AtlanViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = DownloadRepository()

    private val _selectedDevice = MutableStateFlow<String?>(null)
    val selectedDevice: StateFlow<String?> = _selectedDevice

    private val _versionInfo = MutableStateFlow<AtlanVersionInfo?>(null)
    val versionInfo: StateFlow<AtlanVersionInfo?> = _versionInfo

    private val _latestVersionInfo = MutableStateFlow<AtlanVersionInfo?>(null)
    val latestVersionInfo: StateFlow<AtlanVersionInfo?> = _latestVersionInfo

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _downloadState = MutableStateFlow(DownloadState())
    val downloadState: StateFlow<DownloadState> = _downloadState

    private val _logs = MutableStateFlow<List<String>>(emptyList())
    val logs: StateFlow<List<String>> = _logs

    private val _isLatestMode = MutableStateFlow(false)
    val isLatestMode: StateFlow<Boolean> = _isLatestMode

    private val _deviceList = MutableStateFlow<List<String>>(emptyList())
    val deviceList: StateFlow<List<String>> = _deviceList

    val downloadProgress = repo.progress

    init {
        fetchDeviceList()
    }

    private fun fetchDeviceList() {
        viewModelScope.launch {
            try {
                val configText = AtlanApi.fetchVersion(AtlanApi.LATEST_REF_TYPE)
                _deviceList.value = listOf(AtlanApi.LATEST_REF_TYPE)
            } catch (_: Exception) {
                _deviceList.value = listOf(AtlanApi.LATEST_REF_TYPE)
            }
        }
    }

    fun selectDevice(device: String) {
        _selectedDevice.value = device
        _versionInfo.value = null
        _latestVersionInfo.value = null
        fetchVersionInfo(device)
    }

    private fun fetchVersionInfo(deviceType: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val version = AtlanApi.fetchVersion(deviceType)
                _versionInfo.value = version
                log("$deviceType: 최종버전 ${version.mainVer}.${version.subVer}")

                try {
                    val latestVersion = AtlanApi.fetchVersion(AtlanApi.LATEST_REF_TYPE)
                    _latestVersionInfo.value = latestVersion
                    log("최신버전 (${AtlanApi.LATEST_REF_TYPE} 기준): ${latestVersion.mainVer}.${latestVersion.subVer}")
                } catch (e: Exception) {
                    log("최신버전 조회 실패: ${e.message}")
                }
            } catch (e: Exception) {
                _error.value = "버전 조회 실패: ${e.message}"
                log("오류: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun setLatestMode(latest: Boolean) {
        _isLatestMode.value = latest
    }

    fun startDownload(targetDir: File, concurrentLimit: Int = 4) {
        val device = _selectedDevice.value ?: return
        val version = _versionInfo.value ?: return

        repo.reset()
        _downloadState.value = DownloadState(isRunning = true)

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val useLatest = _isLatestMode.value
                val latestVer = _latestVersionInfo.value

                log("모델정보 조회 중: $device")
                val modelInfo = AtlanApi.fetchModelInfo(device, version.mainVer)
                log("패키지 수: ${modelInfo.packages.size}")

                val items = if (useLatest && latestVer != null) {
                    log("최신버전 모드: ${latestVer.mainVer}.${latestVer.subVer}")
                    AtlanApi.buildDownloadUrls(modelInfo, version.mainVer, version.subVer, latestVer.mainVer, latestVer.subVer)
                } else {
                    log("최종버전 모드: ${version.mainVer}.${version.subVer}")
                    AtlanApi.buildDownloadUrls(modelInfo, version.mainVer, version.subVer)
                }

                _downloadState.value = _downloadState.value.copy(
                    items = items.map { DownloadProgress(it) }
                )

                val semaphore = Semaphore(concurrentLimit)
                var completed = 0
                var failed = 0

                val jobs = items.map { item ->
                    launch {
                        semaphore.withPermit {
                            if (repo.isStopped) return@launch
                            val success = repo.downloadAndExtract(item, targetDir)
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
