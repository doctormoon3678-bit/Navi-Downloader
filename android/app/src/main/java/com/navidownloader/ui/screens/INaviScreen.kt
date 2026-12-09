package com.navidownloader.ui.screens

import android.os.Environment
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.navidownloader.data.model.DownloadStatus
import com.navidownloader.data.model.INaviDevices
import com.navidownloader.ui.components.*
import com.navidownloader.ui.theme.*
import com.navidownloader.viewmodel.INaviViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun INaviScreen(
    vm: INaviViewModel = viewModel(),
    concurrentDownloads: Int = 4
) {
    val selectedModel by vm.selectedModel.collectAsState()
    val versions by vm.versions.collectAsState()
    val selectedVersion by vm.selectedVersion.collectAsState()
    val isLoading by vm.isLoading.collectAsState()
    val error by vm.error.collectAsState()
    val downloadState by vm.downloadState.collectAsState()
    val logs by vm.logs.collectAsState()
    val progressMap by vm.downloadProgress.collectAsState()
    val context = LocalContext.current

    var downloadPath by remember {
        mutableStateOf(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                .absolutePath + "/iNavi"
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
                    listOf(GradientStart, GradientMid, GradientEnd)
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
                            .background(INaviBrand.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Navigation, null, tint = AccentBlue, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("아이나비", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text("iNavi MAP 다운로더", fontSize = 13.sp, color = TextSecondary)
                    }
                }
            }

            item {
                GlassCard(animated = isLoading) {
                    Text("기기 선택", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(Modifier.height(12.dp))
                    SearchableDropdown(
                        items = INaviDevices.models.map { it.code },
                        selectedItem = selectedModel,
                        onItemSelected = { vm.selectModel(it) },
                        placeholder = "모델을 검색하세요 (${INaviDevices.models.size}종)"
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
                                color = AccentCyan
                            )
                            Spacer(Modifier.width(12.dp))
                            Text("버전 정보 조회 중...", color = AccentCyan, fontSize = 14.sp)
                        }
                    }
                }
            }

            if (versions.isNotEmpty()) {
                item {
                    GlassCard {
                        Text("버전 선택", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Spacer(Modifier.height(12.dp))
                        SearchableDropdown(
                            items = versions.map { v ->
                                "v${v.serviceVersion} (${v.memory}) ${if (v.recentData) "★" else ""}"
                            },
                            selectedItem = selectedVersion?.let { v ->
                                "v${v.serviceVersion} (${v.memory}) ${if (v.recentData) "★" else ""}"
                            },
                            onItemSelected = { selected ->
                                val idx = versions.indexOfFirst { v ->
                                    "v${v.serviceVersion} (${v.memory}) ${if (v.recentData) "★" else ""}" == selected
                                }
                                if (idx >= 0) vm.selectVersion(versions[idx])
                            },
                            placeholder = "버전을 선택하세요"
                        )

                        selectedVersion?.let { v ->
                            Spacer(Modifier.height(12.dp))
                            GlassSurface {
                                Column {
                                    InfoRow("서비스 버전", v.serviceVersion)
                                    InfoRow("메모리", v.memory)
                                    InfoRow("날짜", v.serviceDate)
                                    InfoRow("맵 버전", v.mapVer)
                                }
                            }
                        }
                    }
                }
            }

            item {
                GlassCard {
                    Text("설치장소", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = downloadPath.ifEmpty { "경로를 선택하세요" },
                            color = if (downloadPath.isNotEmpty()) TextPrimary else TextMuted,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (downloadState.isRunning || downloadState.completedCount > 0 || downloadState.failedCount > 0) {
                item {
                    GlassCard(glowColor = AccentCyan.copy(alpha = 0.2f), animated = downloadState.isRunning) {
                        Text("다운로드 진행 상태", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Spacer(Modifier.height(16.dp))

                        AnimatedProgressBar(
                            progress = downloadState.overallProgress,
                            label = "전체 진행률",
                            gradientColors = listOf(AccentBlue, AccentCyan, SuccessGreen)
                        )

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatChip("완료", "${downloadState.completedCount}", SuccessGreen)
                            StatChip("실패", "${downloadState.failedCount}", ErrorRed)
                            StatChip("전체", "${downloadState.items.size}", AccentBlue)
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
                                    color = AccentBlue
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
                } else if (selectedModel != null && selectedVersion != null) {
                    vm.startDownload(File(downloadPath), concurrentDownloads)
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .scale(fabScale.value),
            containerColor = if (downloadState.isRunning) ErrorRed else AccentBlue,
            shape = CircleShape
        ) {
            Icon(
                imageVector = if (downloadState.isRunning) Icons.Default.Stop else Icons.Default.Download,
                contentDescription = if (downloadState.isRunning) "중지" else "다운로드 시작",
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
            ) {
                Text(msg)
            }
        }
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = TextSecondary, fontSize = 12.sp)
        Text(value, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun StatChip(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(label, color = TextMuted, fontSize = 11.sp)
    }
}
