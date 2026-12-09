package com.navidownloader.ui.screens

import android.os.Environment
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.navidownloader.data.model.DownloadStatus
import com.navidownloader.ui.components.*
import com.navidownloader.ui.theme.*
import com.navidownloader.viewmodel.AtlanViewModel
import java.io.File

@Composable
fun AtlanScreen(
    vm: AtlanViewModel = viewModel(),
    concurrentDownloads: Int = 4,
    atlanDeviceTypes: List<String> = emptyList()
) {
    val selectedDevice by vm.selectedDevice.collectAsState()
    val versionInfo by vm.versionInfo.collectAsState()
    val latestVersionInfo by vm.latestVersionInfo.collectAsState()
    val isLoading by vm.isLoading.collectAsState()
    val error by vm.error.collectAsState()
    val downloadState by vm.downloadState.collectAsState()
    val logs by vm.logs.collectAsState()
    val isLatestMode by vm.isLatestMode.collectAsState()
    val progressMap by vm.downloadProgress.collectAsState()

    var downloadPath by remember {
        mutableStateOf(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                .absolutePath + "/Atlan"
        )
    }

    val fabScale = remember { Animatable(1f) }
    LaunchedEffect(downloadState.isRunning) {
        if (downloadState.isRunning) {
            fabScale.animateTo(0.9f, tween(100))
            fabScale.animateTo(1f, spring(Spring.DampingRatioMediumBouncy))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(DarkPurple, MidnightBlue, GradientEnd)
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(AtlanBrand.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Map, null, tint = AccentPurple, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("아틀란", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text("ATLAN 내비게이션 맵 다운로더", fontSize = 13.sp, color = TextSecondary)
                    }
                }
            }

            item {
                GlassCard(animated = isLoading, glowColor = AccentPurple.copy(alpha = 0.15f)) {
                    Text("기기 선택", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(Modifier.height(12.dp))

                    val deviceNames = if (atlanDeviceTypes.isNotEmpty()) atlanDeviceTypes
                        else listOf("Finedrive-Q100BLACK", "Finedrive-Q200", "Finedrive-Q500",
                            "Finedrive-Q700", "Finedrive-Q900", "Finedrive-T100",
                            "Finedrive-T200", "Finedrive-T500", "Finedrive-iQ1000",
                            "Finedrive-iQ2000", "Finedrive-iQ3000", "Finedrive-iQ3D",
                            "Finedrive-iQ7W", "Finedrive-BT100", "Finedrive-BT200",
                            "Finedrive-BT500", "Finedrive-BT1000")

                    SearchableDropdown(
                        items = deviceNames,
                        selectedItem = selectedDevice,
                        onItemSelected = { vm.selectDevice(it) },
                        placeholder = "기기를 검색하세요"
                    )
                }
            }

            item {
                AnimatedVisibility(
                    visible = isLoading,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = AccentPurple
                            )
                            Spacer(Modifier.width(12.dp))
                            Text("버전 정보 조회 중...", color = AccentPurple, fontSize = 14.sp)
                        }
                    }
                }
            }

            if (versionInfo != null) {
                item {
                    GlassCard {
                        Text("버전 정보", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Spacer(Modifier.height(12.dp))

                        GlassSurface {
                            Column {
                                InfoRow("최종버전", "${versionInfo!!.mainVer}.${versionInfo!!.subVer}")
                                latestVersionInfo?.let {
                                    InfoRow("최신버전 (기준)", "${it.mainVer}.${it.subVer}")
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        Text("업데이트 모드", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextSecondary)
                        Spacer(Modifier.height(8.dp))

                        VersionModeSelector(
                            isLatestMode = isLatestMode,
                            onModeChange = { vm.setLatestMode(it) }
                        )
                    }
                }
            }

            item {
                GlassCard {
                    Text("설치장소", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = downloadPath.ifEmpty { "경로를 선택하세요" },
                        color = if (downloadPath.isNotEmpty()) TextPrimary else TextMuted,
                        fontSize = 13.sp
                    )
                }
            }

            if (downloadState.isRunning || downloadState.completedCount > 0 || downloadState.failedCount > 0) {
                item {
                    GlassCard(glowColor = AccentPurple.copy(alpha = 0.2f), animated = downloadState.isRunning) {
                        Text("다운로드 진행 상태", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Spacer(Modifier.height(16.dp))

                        AnimatedProgressBar(
                            progress = downloadState.overallProgress,
                            label = "전체 진행률",
                            gradientColors = listOf(AccentPurple, AccentViolet, GlowPurple)
                        )

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatChip("완료", "${downloadState.completedCount}", SuccessGreen)
                            StatChip("실패", "${downloadState.failedCount}", ErrorRed)
                            StatChip("전체", "${downloadState.items.size}", AccentPurple)
                        }
                    }
                }

                items(progressMap.values.toList()) { prog ->
                    GlassSurface(modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    prog.item.name,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                AnimatedStatusIndicator(prog.status)
                            }
                            if (prog.status == DownloadStatus.DOWNLOADING) {
                                Spacer(Modifier.height(8.dp))
                                MiniProgressBar(
                                    progress = if (prog.totalBytes > 0) prog.bytesDownloaded.toFloat() / prog.totalBytes else 0f,
                                    color = AccentPurple
                                )
                            }
                        }
                    }
                }
            }

            if (logs.isNotEmpty()) {
                item {
                    GlassCard {
                        Text("로그", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Spacer(Modifier.height(8.dp))
                        logs.takeLast(20).forEach { logMsg ->
                            Text(logMsg, fontSize = 11.sp, color = TextMuted, lineHeight = 16.sp)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }

        FloatingActionButton(
            onClick = {
                if (downloadState.isRunning) {
                    vm.stopDownload()
                } else if (selectedDevice != null && versionInfo != null) {
                    vm.startDownload(File(downloadPath), concurrentDownloads)
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .scale(fabScale.value),
            containerColor = if (downloadState.isRunning) ErrorRed else AccentPurple,
            shape = CircleShape
        ) {
            Icon(
                imageVector = if (downloadState.isRunning) Icons.Default.Stop else Icons.Default.Download,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }

        error?.let { msg ->
            Snackbar(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp),
                containerColor = ErrorRed.copy(alpha = 0.9f),
                contentColor = Color.White,
                action = {
                    TextButton(onClick = { vm.clearError() }) {
                        Text("닫기", color = Color.White)
                    }
                }
            ) { Text(msg) }
        }
    }
}

@Composable
fun VersionModeSelector(
    isLatestMode: Boolean,
    onModeChange: (Boolean) -> Unit
) {
    val transition = updateTransition(isLatestMode, label = "modeTransition")
    val indicatorOffset by transition.animateDp(
        transitionSpec = { spring(dampingRatio = Spring.DampingRatioMediumBouncy) },
        label = "offset"
    ) { if (it) 1.dp else 0.dp }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CardGlass)
            .border(1.dp, CardGlassBorder, RoundedCornerShape(12.dp)),
    ) {
        listOf(false to "최종버전", true to "최신버전").forEach { (mode, label) ->
            val selected = isLatestMode == mode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onModeChange(mode) }
                    .background(
                        if (selected) Brush.horizontalGradient(
                            if (mode) listOf(AccentPurple.copy(alpha = 0.3f), AccentViolet.copy(alpha = 0.3f))
                            else listOf(AccentBlue.copy(alpha = 0.3f), AccentCyan.copy(alpha = 0.3f))
                        )
                        else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                    )
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (selected) TextPrimary else TextMuted,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 14.sp
                )
            }
        }
    }
}
